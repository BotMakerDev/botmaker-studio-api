// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.value.weave;

import java.lang.classfile.ClassBuilder;
import java.lang.classfile.ClassFile;
import java.lang.classfile.Interfaces;
import java.lang.classfile.constantpool.ClassEntry;
import java.lang.constant.ClassDesc;
import java.lang.constant.MethodTypeDesc;
import java.util.ArrayList;
import java.util.List;

import static java.lang.constant.ConstantDescs.CD_List;
import static java.lang.constant.ConstantDescs.CD_void;

/**
 * A value's calls kept in the value: a private synthetic field {@code $calls} and bot-api's {@code Chains.Recorded}
 * over it, so recording a woven call costs a field write instead of a weak map's lookup.
 */
final class KeptCalls {

    static final String FIELD = "$calls";
    static final ClassDesc RECORDED = ClassDesc.of("com.botmaker.bot.chains.Chains$Recorded");

    private KeptCalls() {}

    /** {@code interfaces} with {@code Chains.Recorded} added. */
    static void implement(ClassBuilder builder, Interfaces interfaces) {
        List<ClassDesc> all = new ArrayList<>(interfaces.interfaces().stream().map(ClassEntry::asSymbol).toList());
        all.add(RECORDED);
        builder.withInterfaceSymbols(all);
    }

    /** The field and the two methods {@code Chains.Recorded} asks for. */
    static void addTo(ClassBuilder builder, ClassDesc self) {
        builder.withField(FIELD, CD_List,
                ClassFile.ACC_PRIVATE | ClassFile.ACC_TRANSIENT | ClassFile.ACC_SYNTHETIC);
        // The two methods are not synthetic: javac skips a synthetic method when it checks that a class implements
        // an interface, so a bot class extending a woven one would fail to compile.
        builder.withMethodBody(FIELD, MethodTypeDesc.of(CD_List), ClassFile.ACC_PUBLIC, code -> {
            code.aload(0);
            code.getfield(self, FIELD, CD_List);
            code.areturn();
        });
        builder.withMethodBody(FIELD, MethodTypeDesc.of(CD_void, CD_List), ClassFile.ACC_PUBLIC, code -> {
            code.aload(0);
            code.aload(1);
            code.putfield(self, FIELD, CD_List);
            code.return_();
        });
    }
}
