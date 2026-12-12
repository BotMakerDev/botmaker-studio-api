// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.value.weave;

import java.lang.classfile.Attributes;
import java.lang.classfile.ClassModel;
import java.lang.classfile.CodeBuilder;
import java.lang.classfile.CodeElement;
import java.lang.classfile.CodeModel;
import java.lang.classfile.CodeTransform;
import java.lang.classfile.MethodModel;
import java.lang.classfile.Opcode;
import java.lang.classfile.TypeKind;
import java.lang.classfile.attribute.RecordComponentInfo;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.classfile.instruction.NewObjectInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.DirectMethodHandleDesc;
import java.lang.constant.DynamicConstantDesc;
import java.lang.constant.MethodTypeDesc;
import java.lang.reflect.AccessFlag;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import static java.lang.constant.ConstantDescs.CD_Class;
import static java.lang.constant.ConstantDescs.CD_Object;
import static java.lang.constant.ConstantDescs.CD_void;

/**
 * The recording of a value built by its constructor: every {@code new Owner(…)} of a woven class's public constructor,
 * made outside the owner's own nest, hands the built value to {@code Chains.built}, so a picture written
 * {@code new ImageTemplate("images/ore.png").at(…)} keeps its calls like one built by a factory. A record's canonical
 * constructor records nothing: code rebuilding a record whole makes a copy, whose calls it says by editing the
 * original's ({@code Chains.without}, {@code withArgs}). Inside its nest a
 * construction records nothing: a link building its result by {@code new} records itself instead, and a constant the
 * class keeps for its factories stays the factory's.
 *
 * <p>The arguments are kept in new locals around the {@code invokespecial}, since the constructor consumes them; a
 * {@code super(…)} or {@code this(…)} call, which follows no {@code new}, is left alone.
 */
final class ConstructionSites {

    private static final ClassDesc CD_Constructor = ClassDesc.of("java.lang.reflect.Constructor");
    private static final MethodTypeDesc BUILT = MethodTypeDesc.of(CD_void, CD_Object, CD_Constructor,
            CD_Object.arrayType());
    /** {@code Chains.constructor}: a site's constructor, resolved once as a dynamic constant. */
    private static final DirectMethodHandleDesc CONSTRUCTOR_BOOTSTRAP = ConstantDescs.ofConstantBootstrap(
            LinkWrappers.CHAINS, "constructor", CD_Constructor, CD_Class, ConstantDescs.CD_MethodType);

    /** Each recorded class's public constructors, by descriptor, and the nest each class is a member of. */
    private final Map<ClassDesc, Set<String>> constructors = new HashMap<>();
    private final Map<ClassDesc, ClassDesc> nests = new HashMap<>();

    /**
     * @param models   the plugin's classes
     * @param recorded whether a class's constructions are recorded: a woven concrete class
     */
    ConstructionSites(List<ClassModel> models, Predicate<ClassModel> recorded) {
        for (ClassModel model : models) {
            ClassDesc self = model.thisClass().asSymbol();
            nests.put(self, nestOf(model));
            if (!recorded.test(model)) continue;
            Set<String> descriptors = new HashSet<>();
            String canonical = canonical(model);
            for (MethodModel method : model.methods()) {
                String descriptor = method.methodType().stringValue();
                if (method.methodName().equalsString(ConstantDescs.INIT_NAME) && method.flags().has(AccessFlag.PUBLIC)
                        && !descriptor.equals(canonical)) {
                    descriptors.add(descriptor);
                }
            }
            if (!descriptors.isEmpty()) constructors.put(self, Set.copyOf(descriptors));
        }
    }

    /**
     * The descriptor of a record's canonical constructor, or null for a class: code rebuilding a record whole
     * ({@code new Do(…every component…)}) makes a copy, not a chain head a bot would write.
     */
    private static String canonical(ClassModel model) {
        return model.findAttribute(Attributes.record())
                .map(record -> MethodTypeDesc.of(CD_void, record.components().stream()
                        .map(RecordComponentInfo::descriptorSymbol).toArray(ClassDesc[]::new)).descriptorString())
                .orElse(null);
    }

    private static ClassDesc nestOf(ClassModel model) {
        return model.findAttribute(Attributes.nestHost()).map(host -> host.nestHost().asSymbol())
                .orElse(model.thisClass().asSymbol());
    }

    /** Whether {@code method} of {@code caller} builds a recorded class outside that class's nest. */
    boolean any(ClassModel caller, MethodModel method) {
        ClassDesc nest = nestOf(caller);
        return method.code().map(code -> code.elementList().stream()
                .anyMatch(e -> e instanceof InvokeInstruction call && recorded(call, nest))).orElse(false);
    }

    /** Whether any method of {@code caller} has such a site. */
    boolean any(ClassModel caller) {
        return caller.methods().stream().anyMatch(m -> any(caller, m));
    }

    /** Whether {@code code} already hands a value to {@code Chains.built}: a class this weaver rewrote. */
    static boolean woven(CodeModel code) {
        return code.elementList().stream().anyMatch(e -> e instanceof InvokeInstruction call
                && call.opcode() == Opcode.INVOKESTATIC && call.owner().asSymbol().equals(LinkWrappers.CHAINS)
                && call.name().equalsString("built"));
    }

    private boolean recorded(InvokeInstruction call, ClassDesc callerNest) {
        if (call.opcode() != Opcode.INVOKESPECIAL || !call.name().equalsString(ConstantDescs.INIT_NAME)) return false;
        ClassDesc owner = call.owner().asSymbol();
        Set<String> publicOnes = constructors.get(owner);
        return publicOnes != null && publicOnes.contains(call.type().stringValue())
                && !callerNest.equals(nests.get(owner));
    }

    /** The transform of one method of {@code caller}: each recorded construction followed by its recording. */
    CodeTransform transform(ClassModel caller) {
        ClassDesc nest = nestOf(caller);
        return new CodeTransform() {
            /** The classes of the {@code new} instructions whose constructor has not run yet, innermost on top. */
            private final Deque<ClassDesc> pending = new ArrayDeque<>();

            @Override
            public void accept(CodeBuilder code, CodeElement element) {
                if (element instanceof NewObjectInstruction created) {
                    pending.push(created.className().asSymbol());
                    code.with(element);
                    return;
                }
                if (!(element instanceof InvokeInstruction call) || call.opcode() != Opcode.INVOKESPECIAL
                        || !call.name().equalsString(ConstantDescs.INIT_NAME)) {
                    code.with(element);
                    return;
                }
                ClassDesc owner = call.owner().asSymbol();
                boolean afterNew = !pending.isEmpty() && pending.peek().equals(owner);
                if (afterNew) pending.pop();
                if (!afterNew || !recorded(call, nest)) {
                    code.with(element);
                    return;
                }
                record(code, call, owner);
            }
        };
    }

    private static void record(CodeBuilder code, InvokeInstruction call, ClassDesc owner) {
        MethodTypeDesc type = call.typeSymbol();
        List<ClassDesc> params = type.parameterList();
        int[] slots = new int[params.size()];
        for (int i = 0; i < params.size(); i++) slots[i] = code.allocateLocal(TypeKind.from(params.get(i)));
        for (int i = params.size() - 1; i >= 0; i--) code.storeLocal(TypeKind.from(params.get(i)), slots[i]);
        for (int i = 0; i < params.size(); i++) code.loadLocal(TypeKind.from(params.get(i)), slots[i]);
        code.with(call);
        code.dup();
        code.ldc(DynamicConstantDesc.ofNamed(CONSTRUCTOR_BOOTSTRAP, "constructor", CD_Constructor, owner, type));
        code.loadConstant(params.size());
        code.anewarray(CD_Object);
        for (int i = 0; i < params.size(); i++) {
            code.dup();
            code.loadConstant(i);
            code.loadLocal(TypeKind.from(params.get(i)), slots[i]);
            LinkWrappers.box(code, params.get(i));
            code.aastore();
        }
        code.invokestatic(LinkWrappers.CHAINS, "built", BUILT);
    }
}
