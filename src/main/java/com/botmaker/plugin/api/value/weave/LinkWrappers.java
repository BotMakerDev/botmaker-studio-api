// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.value.weave;

import java.lang.classfile.AccessFlags;
import java.lang.classfile.Attributes;
import java.lang.classfile.ClassBuilder;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.CodeBuilder;
import java.lang.classfile.CodeModel;
import java.lang.classfile.MethodBuilder;
import java.lang.classfile.MethodElement;
import java.lang.classfile.MethodModel;
import java.lang.classfile.TypeKind;
import java.lang.classfile.attribute.RecordAttribute;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.DirectMethodHandleDesc;
import java.lang.constant.DynamicConstantDesc;
import java.lang.constant.MethodTypeDesc;
import java.lang.reflect.AccessFlag;
import java.util.List;
import java.util.function.Consumer;

import static java.lang.constant.ConstantDescs.CD_Class;
import static java.lang.constant.ConstantDescs.CD_Object;
import static java.lang.constant.ConstantDescs.CD_String;

/**
 * The recording wrappers: a link or a factory keeps its body as a private synthetic {@code name$link}, and a method
 * with its name, flags and signature calls it, then hands the result to {@code Chains.record}.
 */
final class LinkWrappers {

    static final String SUFFIX = "$link";
    static final ClassDesc CHAINS = ClassDesc.of("com.botmaker.bot.chains.Chains");
    private static final ClassDesc CD_Method = ClassDesc.of("java.lang.reflect.Method");
    private static final MethodTypeDesc RECORD = MethodTypeDesc.of(CD_Object, CD_Object, CD_Object, CD_Method,
            CD_Object.arrayType());
    /** {@code Chains.method}: a call site's method, resolved once as a dynamic constant. */
    private static final DirectMethodHandleDesc METHOD_BOOTSTRAP = ConstantDescs.ofConstantBootstrap(CHAINS, "method",
            CD_Method, CD_Class, CD_String, ConstantDescs.CD_MethodType);

    private LinkWrappers() {}

    /**
     * Whether {@code method} of {@code owner} is woven: public, with a body, not a bridge, synthetic or constructor,
     * and either static answering one of the plugin's values (a factory: of its own class, or of another one when it
     * takes arguments), or an instance method answering its own type or a value type it extends (a link). A
     * record's accessor is neither.
     */
    static boolean isLink(MethodModel method, ClassModel owner, PluginTypes types) {
        String name = method.methodName().stringValue();
        if (!method.flags().has(AccessFlag.PUBLIC) || method.flags().has(AccessFlag.BRIDGE)
                || method.flags().has(AccessFlag.SYNTHETIC) || method.flags().has(AccessFlag.ABSTRACT)
                || method.code().isEmpty() || name.startsWith("<") || name.contains("$")) {
            return false;
        }
        ClassDesc answers = method.methodTypeSymbol().returnType();
        if (!types.isValue(answers)) return false;
        ClassDesc self = owner.thisClass().asSymbol();
        // A static method of another class taking nothing is a constant (a managed value's seed, a holder's
        // instance), not a factory: recorded, it would stand in for the calls its body made.
        if (method.flags().has(AccessFlag.STATIC)) {
            return answers.equals(self) || method.methodTypeSymbol().parameterCount() > 0;
        }
        if (isAccessor(method, owner)) return false;
        return answers.equals(self) || types.supertypes(self).contains(answers);
    }

    private static boolean isAccessor(MethodModel method, ClassModel owner) {
        if (method.methodTypeSymbol().parameterCount() != 0) return false;
        return owner.findAttribute(Attributes.record()).map(RecordAttribute::components).orElse(List.of()).stream()
                .anyMatch(c -> c.name().equals(method.methodName()));
    }

    /** Wraps {@code method}, which {@link #isLink} accepted: its body moves, its other attributes stay on the wrapper. */
    static void wrap(ClassBuilder builder, ClassDesc owner, boolean ownerIsInterface, MethodModel method) {
        CodeModel body = method.code().orElseThrow();
        List<MethodElement> kept = method.elementList().stream()
                .filter(e -> !(e instanceof CodeModel) && !(e instanceof AccessFlags)).toList();
        wrap(builder, owner, ownerIsInterface, method.methodName().stringValue(), method.methodTypeSymbol(),
                method.flags().flagsMask(), kept, mb -> mb.with(body));
    }

    /**
     * Writes {@code name$link} with {@code body}, private and synthetic, and a wrapper {@code name} with {@code flags}
     * and {@code kept} (signature, annotations, parameter names) that records its call.
     */
    static void wrap(ClassBuilder builder, ClassDesc owner, boolean ownerIsInterface, String name,
                     MethodTypeDesc type, int flags, List<MethodElement> kept, Consumer<MethodBuilder> body) {
        boolean isStatic = (flags & ClassFile.ACC_STATIC) != 0;
        int own = (flags & ~(ClassFile.ACC_PUBLIC | ClassFile.ACC_PROTECTED | ClassFile.ACC_VARARGS))
                | ClassFile.ACC_PRIVATE | ClassFile.ACC_SYNTHETIC;
        builder.withMethod(name + SUFFIX, type, own, body);
        builder.withMethod(name, type, flags, mb -> {
            kept.forEach(mb::with);
            mb.withCode(code -> record(code, owner, ownerIsInterface, name, type, isStatic));
        });
    }

    private static void record(CodeBuilder code, ClassDesc owner, boolean ownerIsInterface, String name,
                               MethodTypeDesc type, boolean isStatic) {
        int first = isStatic ? 0 : 1;
        if (!isStatic) code.aload(0);
        int slot = first;
        List<ClassDesc> params = type.parameterList();
        for (ClassDesc param : params) {
            TypeKind kind = TypeKind.from(param);
            code.loadLocal(kind, slot);
            slot += kind.slotSize();
        }
        if (isStatic) code.invokestatic(owner, name + SUFFIX, type, ownerIsInterface);
        else code.invokespecial(owner, name + SUFFIX, type, ownerIsInterface);
        int result = slot;
        code.astore(result);
        if (isStatic) code.aconst_null();
        else code.aload(0);
        code.aload(result);
        code.ldc(DynamicConstantDesc.ofNamed(METHOD_BOOTSTRAP, "method", CD_Method, owner, name, type));
        code.loadConstant(params.size());
        code.anewarray(CD_Object);
        slot = first;
        for (int i = 0; i < params.size(); i++) {
            TypeKind kind = TypeKind.from(params.get(i));
            code.dup();
            code.loadConstant(i);
            code.loadLocal(kind, slot);
            box(code, params.get(i));
            code.aastore();
            slot += kind.slotSize();
        }
        code.invokestatic(CHAINS, "record", RECORD);
        code.checkcast(type.returnType());
        code.areturn();
    }

    private static void box(CodeBuilder code, ClassDesc type) {
        if (!type.isPrimitive()) return;
        ClassDesc boxed = switch (type.descriptorString()) {
            case "Z" -> ConstantDescs.CD_Boolean;
            case "B" -> ConstantDescs.CD_Byte;
            case "C" -> ConstantDescs.CD_Character;
            case "S" -> ConstantDescs.CD_Short;
            case "I" -> ConstantDescs.CD_Integer;
            case "J" -> ConstantDescs.CD_Long;
            case "F" -> ConstantDescs.CD_Float;
            case "D" -> ConstantDescs.CD_Double;
            default -> throw new IllegalArgumentException(type.descriptorString());
        };
        code.invokestatic(boxed, "valueOf", MethodTypeDesc.of(boxed, type));
    }
}
