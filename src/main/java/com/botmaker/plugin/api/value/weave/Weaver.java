// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.value.weave;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.lang.classfile.ClassBuilder;
import java.lang.classfile.ClassElement;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassHierarchyResolver;
import java.lang.classfile.ClassModel;
import java.lang.classfile.ClassTransform;
import java.lang.classfile.Interfaces;
import java.lang.classfile.MethodModel;
import java.lang.classfile.MethodTransform;
import java.lang.constant.ClassDesc;
import java.lang.reflect.AccessFlag;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Weaves a plugin's compiled classes so the host can read and write its values as the calls that built them (spec
 * {@code 2026-12-11-recorded-chains-design.md}). {@code botmaker-plugin-parent} runs it at {@code process-classes}
 * over the plugin's own output; the plugin's author writes nothing for it.
 *
 * <ul>
 *   <li>Every public method answering its own type, or a type of the plugin it extends, and every public static
 *       method answering one of the plugin's public types, keeps its body as a private {@code name$link} and records
 *       its call through {@code com.botmaker.bot.chains.Chains.record}.</li>
 *   <li>Every public value type that can gets a {@code $named(String)} reference ({@link NamedReferences}).</li>
 *   <li>Every class a woven method may answer keeps its calls in a field of its own ({@link KeptCalls}).</li>
 *   <li>A class already woven is left as it is, so a second run changes nothing.</li>
 * </ul>
 *
 * <p>Run as {@code Weaver <classesDir> [--package <prefix>]}; {@code --package} weaves only the classes under that
 * package, the rest of the folder still known as the plugin's types.
 */
public final class Weaver {

    private Weaver() {}

    public static void main(String[] args) throws IOException {
        if (args.length != 1 && !(args.length == 3 && args[1].equals("--package"))) {
            throw new IllegalArgumentException("usage: Weaver <classesDir> [--package <prefix>]");
        }
        Path root = Path.of(args[0]);
        if (!Files.isDirectory(root)) return;
        String prefix = args.length == 3 ? args[2].replace('.', '/') : "";
        Map<String, byte[]> classes = new LinkedHashMap<>();
        try (Stream<Path> files = Files.walk(root)) {
            for (Path file : files.filter(f -> f.toString().endsWith(".class")).toList()) {
                String name = root.relativize(file).toString().replace(file.getFileSystem().getSeparator(), "/");
                classes.put(name.substring(0, name.length() - ".class".length()), Files.readAllBytes(file));
            }
        }
        Map<String, byte[]> woven = weave(classes, prefix);
        for (Map.Entry<String, byte[]> entry : woven.entrySet()) {
            Files.write(root.resolve(entry.getKey() + ".class"), entry.getValue());
        }
        System.out.println("[botmaker] woven " + woven.size() + " class files in " + root);
    }

    /** {@link #weave(Map, String)} over every class. */
    public static Map<String, byte[]> weave(Map<String, byte[]> classes) {
        return weave(classes, "");
    }

    /**
     * Weaves {@code classes} (internal name to class-file bytes, the plugin's whole output) and answers the files that
     * changed or are new, by internal name; only those under the internal-name {@code prefix} are woven.
     */
    public static Map<String, byte[]> weave(Map<String, byte[]> classes, String prefix) {
        ClassFile reader = ClassFile.of();
        List<ClassModel> models = new ArrayList<>();
        Map<ClassDesc, byte[]> bytes = new HashMap<>();
        for (byte[] file : classes.values()) {
            ClassModel model = reader.parse(file);
            models.add(model);
            bytes.put(model.thisClass().asSymbol(), file);
        }
        PluginTypes types = new PluginTypes(models);
        ClassFile writer = ClassFile.of(ClassFile.ClassHierarchyResolverOption.of(
                ClassHierarchyResolver.ofResourceParsing(desc -> Optional.ofNullable(bytes.get(desc))
                                .map(ByteArrayInputStream::new).orElse(null))
                        .orElse(ClassHierarchyResolver.defaultResolver())));
        ConstructionSites sites = new ConstructionSites(models, model ->
                model.thisClass().asInternalName().startsWith(prefix)
                        && types.recordsConstruction(model.thisClass().asSymbol()));
        Map<String, byte[]> out = new LinkedHashMap<>();
        for (ClassModel model : models) {
            // Constructions are recorded wherever they are made; links and names only under the prefix.
            weave(writer, model, types, sites, model.thisClass().asInternalName().startsWith(prefix), out);
        }
        return out;
    }

    private static void weave(ClassFile writer, ClassModel model, PluginTypes types, ConstructionSites sites,
                              boolean ownTypes, Map<String, byte[]> out) {
        if (PluginTypes.woven(model)) return;
        ClassDesc self = model.thisClass().asSymbol();
        boolean isInterface = model.flags().has(AccessFlag.INTERFACE);
        Set<String> links = !ownTypes ? Set.of() : model.methods().stream()
                .filter(m -> LinkWrappers.isLink(m, model, types)).map(Weaver::key).collect(Collectors.toSet());
        boolean named = ownTypes && types.getsName(self);
        boolean keeps = ownTypes && types.keepsCalls(self);
        boolean builds = sites.any(model);
        if (links.isEmpty() && !named && !keeps && !builds) return;
        MethodModel ownEquals = named && !isInterface ? declared(model, "equals") : null;
        MethodModel ownHashCode = named && !isInterface ? declared(model, "hashCode") : null;
        Set<String> moved = Stream.of(ownEquals, ownHashCode).filter(Objects::nonNull).map(Weaver::key)
                .collect(Collectors.toSet());
        List<byte[]> extra = new ArrayList<>();
        byte[] woven = writer.transformClass(model, new ClassTransform() {
            private boolean implemented;

            @Override
            public void accept(ClassBuilder builder, ClassElement element) {
                if (keeps && element instanceof Interfaces interfaces) {
                    KeptCalls.implement(builder, interfaces);
                    implemented = true;
                } else if (element instanceof MethodModel method && links.contains(key(method))) {
                    LinkWrappers.wrap(builder, self, isInterface, method);
                } else if (element instanceof MethodModel method && moved.contains(key(method))) {
                    String name = NamedReferences.plain(method.methodName().stringValue());
                    int flags = (method.flags().flagsMask() & ~(ClassFile.ACC_PUBLIC | ClassFile.ACC_PROTECTED))
                            | ClassFile.ACC_PRIVATE | ClassFile.ACC_SYNTHETIC;
                    builder.withMethod(name, method.methodTypeSymbol(), flags,
                            mb -> mb.with(method.code().orElseThrow()));
                } else if (element instanceof MethodModel method && builds && sites.any(model, method)) {
                    // A link's body keeps its constructions unrecorded: its own call is what the chain keeps.
                    builder.transformMethod(method, MethodTransform.transformingCode(sites.transform(model)));
                } else {
                    builder.with(element);
                }
            }

            @Override
            public void atEnd(ClassBuilder builder) {
                if (keeps) {
                    if (!implemented) builder.withInterfaceSymbols(KeptCalls.RECORDED);
                    KeptCalls.addTo(builder, self);
                }
                if (!named) return;
                if (isInterface) {
                    NamedReferences.addToInterface(builder, model, types).ifPresent(extra::add);
                } else {
                    NamedReferences.addToClass(builder, model, types, ownEquals != null, ownHashCode != null,
                            flagsOf(ownEquals), flagsOf(ownHashCode));
                }
            }
        });
        out.put(model.thisClass().asInternalName(), woven);
        for (byte[] file : extra) {
            out.put(ClassFile.of().parse(file).thisClass().asInternalName(), file);
        }
    }

    /** {@code model}'s own {@code equals(Object)} or {@code hashCode()} with a body, null when it inherits it. */
    private static MethodModel declared(ClassModel model, String name) {
        return model.methods().stream()
                .filter(m -> m.code().isPresent() && !m.flags().has(AccessFlag.STATIC))
                .filter(m -> NamedReferences.isEquals(name, m.methodTypeSymbol())
                        && m.methodName().equalsString(name)
                        || NamedReferences.isHashCode(name, m.methodTypeSymbol()) && m.methodName().equalsString(name))
                .findFirst().orElse(null);
    }

    private static String key(MethodModel method) {
        return method.methodName().stringValue() + method.methodType().stringValue();
    }

    private static int flagsOf(MethodModel method) {
        return method == null ? ClassFile.ACC_PUBLIC : method.flags().flagsMask();
    }
}
