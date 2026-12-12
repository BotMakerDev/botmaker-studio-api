// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.value.weave;

import java.lang.classfile.Attributes;
import java.lang.classfile.ClassModel;
import java.lang.classfile.FieldModel;
import java.lang.classfile.MethodModel;
import java.lang.classfile.attribute.PermittedSubclassesAttribute;
import java.lang.classfile.constantpool.ClassEntry;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.reflect.AccessFlag;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** The classes of one plugin's build, as the weaver needs to know them: which are values, what each extends. */
final class PluginTypes {

    static final ClassDesc RECORD = ClassDesc.of("java.lang.Record");

    private final Map<ClassDesc, ClassModel> models = new HashMap<>();
    private final Map<ClassDesc, Boolean> holdsName = new HashMap<>();
    private Set<ClassDesc> chainTypes;

    PluginTypes(Collection<ClassModel> classes) {
        for (ClassModel model : classes) models.put(model.thisClass().asSymbol(), model);
    }

    Optional<ClassModel> model(ClassDesc type) {
        return Optional.ofNullable(models.get(type));
    }

    /**
     * A public class, record or interface of the plugin, not an enum, an annotation or synthetic (the weaver's own
     * {@code $Named}): a value a bot may build.
     */
    boolean isValue(ClassDesc type) {
        ClassModel model = models.get(type);
        if (model == null || !model.flags().has(AccessFlag.PUBLIC)) return false;
        if (model.flags().has(AccessFlag.ENUM) || model.flags().has(AccessFlag.ANNOTATION)
                || model.flags().has(AccessFlag.SYNTHETIC)) {
            return false;
        }
        String name = type.displayName();
        return !name.equals("module-info") && !name.equals("package-info");
    }

    boolean isInterface(ClassDesc type) {
        ClassModel model = models.get(type);
        return model != null && model.flags().has(AccessFlag.INTERFACE);
    }

    /** Every class and interface of the plugin that {@code type} extends or implements, itself left out. */
    Set<ClassDesc> supertypes(ClassDesc type) {
        Set<ClassDesc> found = new LinkedHashSet<>();
        Deque<ClassDesc> todo = new ArrayDeque<>(List.of(type));
        while (!todo.isEmpty()) {
            ClassModel model = models.get(todo.pop());
            if (model == null) continue;
            model.superclass().ifPresent(s -> {
                if (found.add(s.asSymbol())) todo.push(s.asSymbol());
            });
            model.interfaces().forEach(i -> {
                if (found.add(i.asSymbol())) todo.push(i.asSymbol());
            });
        }
        found.retainAll(models.keySet());
        return found;
    }

    /**
     * Whether {@code type} gets a {@code $named} reference: it is a chain type, and {@link #canHoldName can hold one}.
     * A chain type is what a woven method answers, a type of the plugin it extends, a type of the plugin a woven
     * method takes (an array's element too), and the class a sealed one of those hands its name to; a holder or an
     * editor class gets none.
     */
    boolean getsName(ClassDesc type) {
        return chainTypes().contains(type) && canHoldName(type);
    }

    private Set<ClassDesc> chainTypes() {
        if (chainTypes != null) return chainTypes;
        Set<ClassDesc> found = new LinkedHashSet<>();
        for (ClassModel model : models.values()) {
            for (MethodModel method : model.methods()) {
                if (!LinkWrappers.isLink(method, model, this)) continue;
                ClassDesc answers = method.methodTypeSymbol().returnType();
                found.add(answers);
                found.addAll(supertypes(answers));
                for (ClassDesc param : method.methodTypeSymbol().parameterList()) {
                    while (param.isArray()) param = param.componentType();
                    if (isValue(param)) found.add(param);
                }
            }
        }
        for (ClassDesc type : List.copyOf(found)) {
            ClassDesc at = type;
            while (isInterface(at) && isSealed(at)) {
                Optional<ClassDesc> delegate = namedDelegate(at);
                if (delegate.isEmpty() || !found.add(delegate.get())) break;
                at = delegate.get();
            }
        }
        found.removeIf(t -> !isValue(t));
        chainTypes = found;
        return found;
    }

    /**
     * Whether {@code type} keeps its own calls in a {@code $calls} field: a class (any access, not an enum) that is a
     * chain type or implements or extends one, whose plugin superclass does not keep them already. A woven method's
     * result is then recorded with no lookup; any other value goes to {@code Chains}' weak map.
     */
    boolean keepsCalls(ClassDesc type) {
        ClassModel model = models.get(type);
        if (model == null || model.flags().has(AccessFlag.INTERFACE) || model.flags().has(AccessFlag.ENUM)
                || model.flags().has(AccessFlag.ANNOTATION) || model.flags().has(AccessFlag.SYNTHETIC)) {
            return false;
        }
        if (models.containsKey(superclass(model)) && keepsCalls(superclass(model))) return false;
        return isChainClass(type);
    }

    /**
     * Whether a {@code new} of {@code type} is recorded ({@link ConstructionSites}): a public concrete class of the
     * plugin with links of its own, so a bot may write {@code new Type(…)} and chain them.
     */
    boolean recordsConstruction(ClassDesc type) {
        ClassModel model = models.get(type);
        if (!isValue(type) || isInterface(type) || model.flags().has(AccessFlag.ABSTRACT)) return false;
        if (hasInstanceLink(model)) return true;
        // A subclass whose links are all its supertypes' (Sub extends a base that links) starts chains too.
        for (ClassDesc supertype : supertypes(type)) {
            ClassModel above = models.get(supertype);
            if (above != null && hasInstanceLink(above)) return true;
        }
        return false;
    }

    private boolean hasInstanceLink(ClassModel model) {
        return model.methods().stream()
                .anyMatch(m -> !m.flags().has(AccessFlag.STATIC) && LinkWrappers.isLink(m, model, this));
    }

    private boolean isChainClass(ClassDesc type) {
        return chainTypes().contains(type) || supertypes(type).stream().anyMatch(chainTypes()::contains);
    }

    /**
     * Whether the weaver can give {@code type} a {@code $named} reference: an interface always (a sealed one through a
     * permitted class that can), a class that is not abstract and whose superclass has a no-argument constructor.
     */
    boolean canHoldName(ClassDesc type) {
        Boolean known = holdsName.get(type);
        if (known != null) return known;
        boolean can = isValue(type) && (isInterface(type)
                ? !isSealed(type) || namedDelegate(type).isPresent()
                : !models.get(type).flags().has(AccessFlag.ABSTRACT) && superHasNoArgConstructor(models.get(type))
                        && !inheritsFinalEquality(models.get(type)));
        holdsName.put(type, can);
        return can;
    }

    /**
     * Whether a plugin ancestor of {@code model} declares {@code equals} or {@code hashCode} final: the weaver's
     * override of either would make the class fail to load.
     */
    private boolean inheritsFinalEquality(ClassModel model) {
        for (ClassDesc up = superclass(model); models.containsKey(up); up = superclass(models.get(up))) {
            boolean finalEquality = models.get(up).methods().stream()
                    .anyMatch(m -> m.flags().has(AccessFlag.FINAL)
                            && (NamedReferences.isEquals(m.methodName().stringValue(), m.methodTypeSymbol())
                                || NamedReferences.isHashCode(m.methodName().stringValue(), m.methodTypeSymbol())));
            if (finalEquality) return true;
        }
        return false;
    }

    boolean isSealed(ClassDesc type) {
        ClassModel model = models.get(type);
        return model != null && model.findAttribute(Attributes.permittedSubclasses()).isPresent();
    }

    /**
     * The permitted class a sealed interface's {@code $named} hands its name to: a synthetic class of the
     * interface's own would be another permitted subclass, and javac counts it, so a bot's exhaustive switch over the
     * interface would stop compiling.
     */
    Optional<ClassDesc> namedDelegate(ClassDesc sealedInterface) {
        return models.get(sealedInterface).findAttribute(Attributes.permittedSubclasses())
                .map(PermittedSubclassesAttribute::permittedSubclasses).orElse(List.of()).stream()
                .map(ClassEntry::asSymbol)
                .filter(this::canHoldName)
                .findFirst();
    }

    /** The superclass {@code model}'s {@code $named} constructor calls: {@code Object}, {@code Record} or the plugin's. */
    ClassDesc superclass(ClassModel model) {
        return model.superclass().map(s -> s.asSymbol()).orElse(ConstantDescs.CD_Object);
    }

    private boolean superHasNoArgConstructor(ClassModel model) {
        ClassDesc parent = superclass(model);
        if (parent.equals(ConstantDescs.CD_Object) || parent.equals(RECORD)) return true;
        ClassModel parentModel = models.get(parent);
        if (parentModel == null) return false;
        return parentModel.methods().stream().anyMatch(m -> m.methodName().equalsString(ConstantDescs.INIT_NAME)
                && m.methodType().equalsString("()V") && !m.flags().has(AccessFlag.PRIVATE));
    }

    /**
     * A class this weaver already rewrote: it has a {@code $link} method, a {@code $named} member or a recorded
     * construction.
     */
    static boolean woven(ClassModel model) {
        for (MethodModel method : model.methods()) {
            String name = method.methodName().stringValue();
            if (name.endsWith(LinkWrappers.SUFFIX) || name.equals(NamedReferences.FACTORY)) return true;
            if (method.code().filter(ConstructionSites::woven).isPresent()) return true;
        }
        for (FieldModel field : model.fields()) {
            String name = field.fieldName().stringValue();
            if (name.equals(NamedReferences.FIELD) || name.equals(KeptCalls.FIELD)) return true;
        }
        return false;
    }
}
