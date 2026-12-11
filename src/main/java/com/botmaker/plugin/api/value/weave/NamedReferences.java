// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.value.weave;

import java.lang.classfile.ClassBuilder;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.CodeBuilder;
import java.lang.classfile.Label;
import java.lang.classfile.attribute.RecordAttribute;
import java.lang.classfile.attribute.RecordComponentInfo;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import static java.lang.constant.ConstantDescs.CD_Object;
import static java.lang.constant.ConstantDescs.CD_String;
import static java.lang.constant.ConstantDescs.CD_boolean;
import static java.lang.constant.ConstantDescs.CD_int;
import static java.lang.constant.ConstantDescs.CD_void;

/**
 * The {@code $named(String)} reference every value type gets, so the host can read a bot's constant passed to a link
 * ({@code serves(Goals.GOOGLE_LINKED)}) as a value holding that name (spec § References).
 *
 * <ul>
 *   <li>A class or record: a private synthetic field {@code $named}, a private synthetic constructor that calls the
 *       superclass's no-argument one and sets only that field, and {@code equals}/{@code hashCode} wrapped so that
 *       a value holding a name equals exactly the values holding the same name.</li>
 *   <li>A sealed interface: {@code $named} hands the name to the first permitted value type that can hold one.</li>
 *   <li>Any other interface: a nested synthetic record {@code $Named(String name)} implementing it.</li>
 * </ul>
 */
final class NamedReferences {

    static final String FACTORY = "$named";
    static final String FIELD = "$named";
    static final String PLAIN = "$plain";
    private static final MethodTypeDesc CONSTRUCTOR = MethodTypeDesc.of(CD_void, CD_String, LinkWrappers.CHAINS);
    private static final MethodTypeDesc EQUALS = MethodTypeDesc.of(CD_boolean, CD_Object);
    private static final MethodTypeDesc HASH_CODE = MethodTypeDesc.of(CD_int);
    private static final ClassDesc OBJECTS = ClassDesc.of("java.util.Objects");
    private static final MethodTypeDesc OBJECTS_EQUALS = MethodTypeDesc.of(CD_boolean, CD_Object, CD_Object);

    private NamedReferences() {}

    /** The name a class's own {@code equals} or {@code hashCode} moves to when the weaver wraps it. */
    static String plain(String name) {
        return name + PLAIN;
    }

    static boolean isEquals(String name, MethodTypeDesc type) {
        return name.equals("equals") && type.equals(EQUALS);
    }

    static boolean isHashCode(String name, MethodTypeDesc type) {
        return name.equals("hashCode") && type.equals(HASH_CODE);
    }

    /**
     * Adds a class's or record's reference: the field, the constructor, {@code $named}, and the wrapped
     * {@code equals}/{@code hashCode}, which call the class's own (moved by the caller to {@link #plain}) when it
     * declared one, else the superclass's.
     */
    static void addToClass(ClassBuilder builder, ClassModel model, PluginTypes types, boolean ownEquals,
                           boolean ownHashCode, int equalsFlags, int hashCodeFlags) {
        ClassDesc self = model.thisClass().asSymbol();
        ClassDesc parent = types.superclass(model);
        builder.withField(FIELD, CD_String, ClassFile.ACC_PRIVATE | ClassFile.ACC_FINAL | ClassFile.ACC_SYNTHETIC);
        builder.withMethodBody(ConstantDescs.INIT_NAME, CONSTRUCTOR, ClassFile.ACC_PRIVATE | ClassFile.ACC_SYNTHETIC,
                code -> {
                    code.aload(0);
                    code.invokespecial(parent, ConstantDescs.INIT_NAME, ConstantDescs.MTD_void);
                    code.aload(0);
                    code.aload(1);
                    code.putfield(self, FIELD, CD_String);
                    code.return_();
                });
        factory(builder, self, false, code -> {
            code.new_(self);
            code.dup();
            code.aload(0);
            code.aconst_null();
            code.invokespecial(self, ConstantDescs.INIT_NAME, CONSTRUCTOR);
            code.areturn();
        });
        builder.withMethodBody("equals", EQUALS, equalsFlags, code -> {
            Label other = code.newLabel();
            Label named = code.newLabel();
            code.aload(0);
            code.getfield(self, FIELD, CD_String);
            code.astore(2);
            code.aconst_null();
            code.astore(3);
            code.aload(1);
            code.instanceOf(self);
            code.ifeq(other);
            code.aload(1);
            code.checkcast(self);
            code.getfield(self, FIELD, CD_String);
            code.astore(3);
            code.labelBinding(other);
            code.aload(2);
            code.ifnonnull(named);
            code.aload(3);
            code.ifnonnull(named);
            code.aload(0);
            code.aload(1);
            if (ownEquals) code.invokespecial(self, plain("equals"), EQUALS);
            else code.invokespecial(parent, "equals", EQUALS);
            code.ireturn();
            code.labelBinding(named);
            code.aload(2);
            code.aload(3);
            code.invokestatic(OBJECTS, "equals", OBJECTS_EQUALS);
            code.ireturn();
        });
        builder.withMethodBody("hashCode", HASH_CODE, hashCodeFlags, code -> {
            Label plain = code.newLabel();
            code.aload(0);
            code.getfield(self, FIELD, CD_String);
            code.ifnull(plain);
            code.aload(0);
            code.getfield(self, FIELD, CD_String);
            code.invokevirtual(CD_String, "hashCode", HASH_CODE);
            code.ireturn();
            code.labelBinding(plain);
            code.aload(0);
            if (ownHashCode) code.invokespecial(self, plain("hashCode"), HASH_CODE);
            else code.invokespecial(parent, "hashCode", HASH_CODE);
            code.ireturn();
        });
    }

    /**
     * Adds an interface's {@code $named}; answers the bytes of its nested {@code $Named} record when it needs one (a
     * sealed interface delegates instead).
     */
    static Optional<byte[]> addToInterface(ClassBuilder builder, ClassModel model, PluginTypes types) {
        ClassDesc self = model.thisClass().asSymbol();
        if (types.isSealed(self)) {
            ClassDesc delegate = types.namedDelegate(self).orElseThrow();
            factory(builder, self, true, code -> {
                code.aload(0);
                code.invokestatic(delegate, FACTORY, MethodTypeDesc.of(delegate, CD_String),
                        types.isInterface(delegate));
                code.areturn();
            });
            return Optional.empty();
        }
        ClassDesc record = recordOf(self);
        factory(builder, self, true, code -> {
            code.new_(record);
            code.dup();
            code.aload(0);
            code.invokespecial(record, ConstantDescs.INIT_NAME, MethodTypeDesc.of(CD_void, CD_String));
            code.areturn();
        });
        return Optional.of(namedRecord(model, record));
    }

    /** The binary name of the {@code $Named} record nested in {@code iface}. */
    static ClassDesc recordOf(ClassDesc iface) {
        return ClassDesc.of(iface.packageName().isEmpty()
                ? iface.displayName() + "$$Named"
                : iface.packageName() + "." + iface.displayName() + "$$Named");
    }

    private static void factory(ClassBuilder builder, ClassDesc self, boolean isInterface,
                                Consumer<CodeBuilder> body) {
        LinkWrappers.wrap(builder, self, isInterface, FACTORY, MethodTypeDesc.of(self, CD_String),
                ClassFile.ACC_PUBLIC | ClassFile.ACC_STATIC | ClassFile.ACC_SYNTHETIC, List.of(),
                mb -> mb.withCode(body));
    }

    private static byte[] namedRecord(ClassModel iface, ClassDesc record) {
        ClassDesc self = iface.thisClass().asSymbol();
        return ClassFile.of().build(record, cb -> {
            cb.withVersion(iface.majorVersion(), iface.minorVersion());
            cb.withFlags(ClassFile.ACC_PUBLIC | ClassFile.ACC_FINAL | ClassFile.ACC_SUPER | ClassFile.ACC_SYNTHETIC);
            cb.withSuperclass(PluginTypes.RECORD);
            cb.withInterfaceSymbols(self);
            cb.withField("name", CD_String, ClassFile.ACC_PRIVATE | ClassFile.ACC_FINAL);
            cb.with(RecordAttribute.of(RecordComponentInfo.of("name", CD_String)));
            cb.withMethodBody(ConstantDescs.INIT_NAME, MethodTypeDesc.of(CD_void, CD_String), ClassFile.ACC_PUBLIC,
                    code -> {
                        code.aload(0);
                        code.invokespecial(PluginTypes.RECORD, ConstantDescs.INIT_NAME, ConstantDescs.MTD_void);
                        code.aload(0);
                        code.aload(1);
                        code.putfield(record, "name", CD_String);
                        code.return_();
                    });
            cb.withMethodBody("name", MethodTypeDesc.of(CD_String), ClassFile.ACC_PUBLIC, code -> {
                code.aload(0);
                code.getfield(record, "name", CD_String);
                code.areturn();
            });
            cb.withMethodBody("equals", EQUALS, ClassFile.ACC_PUBLIC | ClassFile.ACC_FINAL, code -> {
                Label no = code.newLabel();
                code.aload(1);
                code.instanceOf(record);
                code.ifeq(no);
                code.aload(0);
                code.getfield(record, "name", CD_String);
                code.aload(1);
                code.checkcast(record);
                code.getfield(record, "name", CD_String);
                code.invokestatic(OBJECTS, "equals", OBJECTS_EQUALS);
                code.ireturn();
                code.labelBinding(no);
                code.iconst_0();
                code.ireturn();
            });
            cb.withMethodBody("hashCode", HASH_CODE, ClassFile.ACC_PUBLIC | ClassFile.ACC_FINAL, code -> {
                code.aload(0);
                code.getfield(record, "name", CD_String);
                code.invokestatic(OBJECTS, "hashCode",
                        MethodTypeDesc.of(CD_int, CD_Object));
                code.ireturn();
            });
            cb.withMethodBody("toString", MethodTypeDesc.of(CD_String), ClassFile.ACC_PUBLIC | ClassFile.ACC_FINAL,
                    code -> {
                        code.aload(0);
                        code.getfield(record, "name", CD_String);
                        code.areturn();
                    });
        });
    }
}
