// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.value;

import java.lang.reflect.Executable;
import java.lang.reflect.Field;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * The steps a declared call takes after its factory, and the {@link ComponentType} its shape answers — one copy
 * for {@link DeclaredCall} (a part) and {@link DeclaredCallType} (a type whose Java is a call), each step answering
 * its own class. Immutable; each step answers a copy, so a declaration stays a {@code static final} field.
 *
 * @param <T> the class the call builds
 * @param <S> the declaration a step answers
 */
abstract sealed class CallDeclaration<T, S extends CallDeclaration<T, S>> implements ComponentType<T>
        permits DeclaredCall, DeclaredCallType {

    final CallShape<T> shape;

    CallDeclaration(CallShape<T> shape) {
        this.shape = shape;
    }

    /** This declaration with {@code shape}. */
    abstract S next(CallShape<T> shape);

    /**
     * This call, plus the {@code public static final} constants of its type that a value equal to one is
     * written as: {@code .constants(FlowLayout.NONE)}. Named by value and typed, so a renamed constant or one of
     * another type is a compile error.
     */
    @SafeVarargs
    public final S constants(T... values) {
        return next(shape.withConstants(values));
    }

    /**
     * This call, built by {@code builder} rather than by invoking its factory — for a factory that asks of a part
     * what only a run can answer, such as the parameter a method reference names: the host holds a reference the bot
     * wrote as a stand-in, which knows its text and nothing more. {@code builder} is a static method or a
     * constructor of the plugin's own, private if it likes, taking the same parts as the factory:
     * {@code .builtBy((Ref.Of2<Fact, Object, Check>) Checks::atLeast)}. A {@code null} or a throw is "not this
     * call", and the source stays as written. The bot's Java still calls the factory.
     *
     * @throws IllegalArgumentException when {@code builder} is a lambda or an instance method, or takes other parts
     *                                  than the factory
     */
    public S builtBy(Ref builder) {
        return next(shape.withBuiltBy(builder));
    }

    /**
     * This call, a factory with no parts, built as {@code made} rather than by invoking the factory — whose value
     * would be what the editor's own process has: {@code Source.current()} built as the ambient source itself.
     *
     * @throws IllegalArgumentException when the factory takes parts
     */
    public S builtAs(Supplier<? extends T> made) {
        return next(shape.withBuiltAs(made));
    }

    /**
     * This call, writing only the values {@code writes} accepts. A class written by several factories is declared
     * once per factory, and the host reads a call of any of them; it writes a value with the declaration that
     * rebuilds it equal ({@link ComponentType#writer}), so most need no predicate. Give one for a choice equality
     * cannot make — a value written as a constant when one holds it, or a value holding a lambda, which no
     * declaration rebuilds equal. Without it a call writes every value of its class.
     */
    public S when(Predicate<? super T> writes) {
        if (writes == null) throw new IllegalArgumentException("when needs a predicate");
        return next(shape.withWrites(writes));
    }

    @Override
    public boolean writes(T value) {
        return shape.writes().test(value);
    }

    @Override
    public Class<T> type() {
        return shape.type();
    }

    @Override
    public Executable factory() {
        return shape.factory();
    }

    @Override
    public List<Class<?>> componentTypes() {
        return shape.parts();
    }

    @Override
    public List<Object> components(T value) {
        return shape.components().apply(value);
    }

    @Override
    public T build(List<Object> parts) {
        return shape.build().apply(parts);
    }

    @Override
    public List<Field> constants() {
        return shape.constants();
    }
}
