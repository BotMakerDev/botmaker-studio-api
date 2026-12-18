// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.value;

import java.lang.invoke.MethodType;
import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Executable;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * What a declared call is made of — the factory, how a value comes apart, how it is built back, the constants
 * a value equal to one is written as — and the derivations that let a declaration state only the factory and the
 * parts. Immutable; every {@code with} answers a copy. A plugin type's links are not declared: a window edits the
 * calls the bot wrote as an {@link Expr} (spec {@code 2026-12-13-plugin-expressions-design.md}).
 */
record CallShape<T>(Class<T> type, Executable factory, List<Class<?>> parts,
                    Function<T, List<Object>> components, Function<List<Object>, T> build, List<Field> constants,
                    Predicate<? super T> writes) {

    /** A call to {@code factory}, taken apart by {@code accessors} in its part order and built back by invoking it. */
    static <T> CallShape<T> of(Class<T> type, Ref factory, boolean spreadLast, List<Function<? super T, ?>> accessors) {
        return of(type, Ref.resolve(factory), spreadLast, accessors);
    }

    static <T> CallShape<T> of(Class<T> type, Executable factory, boolean spreadLast,
                               List<Function<? super T, ?>> accessors) {
        List<Class<?>> parts = partsOf(factory);
        if (accessors.size() != parts.size()) {
            throw new IllegalArgumentException(name(factory) + " takes " + parts.size() + " parts and "
                    + accessors.size() + " were given");
        }
        if (spreadLast && !factory.isVarArgs()) {
            throw new IllegalArgumentException(name(factory) + " is not varargs, so its last part is not spread");
        }
        checkResult(type, factory);
        return new CallShape<>(type, factory, parts, taking(accessors, spreadLast), invoking(type, factory),
                List.of(), value -> true);
    }

    /**
     * The accessors of {@code factory}'s parts, found by name and type: parameter {@code p} is read by
     * {@code type}'s public no-argument method {@code p()}, or {@code isP()} for a {@code boolean}, answering
     * what {@code p} takes. Refused for an instance method, whose receiver has no name; a varargs factory; an
     * inner class's constructor, whose outer instance is no part; and a class compiled without
     * {@code -parameters}, whose names are {@code arg0}.
     */
    static <T> List<Read<T>> accessorsOf(Class<T> type, Executable factory) {
        if (factory instanceof Method m && !Modifier.isStatic(m.getModifiers())) {
            throw new IllegalArgumentException(name(factory) + " is an instance method, whose receiver has no name"
                    + " to read it by: give an accessor per part");
        }
        if (factory.isVarArgs()) {
            throw new IllegalArgumentException(name(factory) + " is varargs: declare it with writtenAsEach");
        }
        List<Read<T>> out = new ArrayList<>();
        for (Parameter parameter : factory.getParameters()) {
            if (parameter.isImplicit() || parameter.isSynthetic()) {
                throw new IllegalArgumentException(name(factory) + " takes an outer instance no value holds: make "
                        + type.getName() + " a static class, or give an accessor per part");
            }
            if (!parameter.isNamePresent()) {
                throw new IllegalArgumentException(name(factory) + " was compiled without -parameters, so its parts"
                        + " cannot be read by name: compile with -parameters (botmaker-plugin-parent does), or give"
                        + " an accessor per part");
            }
            Read<T> reader = reader(type, parameter.getName(), parameter.getType());
            if (reader == null) {
                throw new IllegalArgumentException(name(factory) + "'s part " + parameter.getName() + " has no reader:"
                        + " " + type.getName() + " needs a public " + parameter.getName() + "()"
                        + (parameter.getType() == boolean.class ? " or is" + capital(parameter.getName()) + "()" : "")
                        + " answering a " + parameter.getType().getName() + ", or give an accessor per part");
            }
            out.add(reader);
        }
        return out;
    }

    /** A part's reader: the method's name, and the method as a function of the value. */
    record Read<T>(String name, Function<? super T, ?> get) {
    }

    /** The reader of a part named {@code name} taking a {@code part}: {@code name()}, or {@code isName()} for a boolean. */
    private static <T> Read<T> reader(Class<T> type, String name, Class<?> part) {
        Read<T> plain = method(type, name, part);
        return plain != null || box(part) != Boolean.class ? plain : method(type, "is" + capital(name), part);
    }

    /**
     * The public no-argument instance method {@code name} of {@code type} answering what {@code part} takes, as a
     * reader — or {@code null} when there is none.
     */
    private static <T> Read<T> method(Class<T> type, String name, Class<?> part) {
        Method method;
        try {
            method = type.getMethod(name);
        } catch (NoSuchMethodException absent) {
            return null;
        }
        if (Modifier.isStatic(method.getModifiers())) return null;
        if (!box(part).isAssignableFrom(box(method.getReturnType()))) return null;
        method.trySetAccessible();
        return new Read<>(name, value -> {
            try {
                return method.invoke(value);
            } catch (IllegalAccessException | InvocationTargetException e) {
                throw new IllegalStateException(type.getName() + "." + name + "() failed", e);
            }
        });
    }

    private static String capital(String name) {
        return name.isEmpty() ? name : Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    /** A record written as its canonical constructor, taken apart by its accessors. */
    static <T> CallShape<T> record(Class<T> type) {
        if (!type.isRecord()) throw new IllegalArgumentException(type.getName() + " is not a record");
        RecordComponent[] fields = type.getRecordComponents();
        Class<?>[] parameters = new Class<?>[fields.length];
        List<Function<? super T, ?>> accessors = new ArrayList<>(fields.length);
        for (int i = 0; i < fields.length; i++) {
            RecordComponent field = fields[i];
            parameters[i] = field.getType();
            accessors.add(value -> {
                try {
                    return field.getAccessor().invoke(value);
                } catch (IllegalAccessException | InvocationTargetException e) {
                    throw new IllegalStateException(type.getName() + "." + field.getName() + "() failed", e);
                }
            });
        }
        try {
            return of(type, type.getConstructor(parameters), false, accessors);
        } catch (NoSuchMethodException e) {
            throw new IllegalArgumentException(type.getName() + " is not a public record", e);
        }
    }

    /** This shape with the three parts a declaration's steps change; the factory and how it comes apart stay. */
    private CallShape<T> copy(Function<List<Object>, T> build, List<Field> constants, Predicate<? super T> writes) {
        return new CallShape<>(type, factory, parts, components, build, constants, writes);
    }

    CallShape<T> withBuild(Function<List<Object>, T> build) {
        return copy(build, constants, writes);
    }

    /** This shape built by invoking {@code reference}'s method, which takes the factory's parts, in its place. */
    CallShape<T> withBuiltBy(Ref reference) {
        Executable builder = Ref.resolve(reference);
        if (builder instanceof Method m && !Modifier.isStatic(m.getModifiers())) {
            throw new IllegalArgumentException(name(builder) + " is an instance method; builtBy needs a static one"
                    + " taking what " + name(factory) + " takes");
        }
        if (builder.isVarArgs() != factory.isVarArgs() || !partsOf(builder).equals(parts)) {
            throw new IllegalArgumentException(name(builder) + " takes " + partsOf(builder) + ", not " + parts
                    + " as " + name(factory) + " does");
        }
        checkResult(type, builder);
        // The plugin's own, so it may be private: only the factory is called from the bot.
        if (!builder.trySetAccessible()) {
            throw new IllegalArgumentException(name(builder) + " cannot be called by the host; open its package or"
                    + " make it public");
        }
        return withBuild(invoking(type, builder));
    }

    /** This shape, a call with no parts, built as {@code made} rather than by calling its factory. */
    CallShape<T> withBuiltAs(Supplier<? extends T> made) {
        if (made == null) throw new IllegalArgumentException("builtAs needs a supplier");
        if (!parts.isEmpty()) {
            throw new IllegalArgumentException(name(factory) + " takes " + parts.size() + " parts; builtAs is for a"
                    + " call with none, builtBy for one with parts");
        }
        return withBuild(given -> given != null && given.isEmpty() ? made.get() : null);
    }

    /** The {@code public static final} fields of {@link #type} holding exactly these values. */
    CallShape<T> withConstants(Object... values) {
        List<Field> found = new ArrayList<>(values.length);
        for (Object value : values) found.add(constant(value));
        return copy(build, List.copyOf(found), writes);
    }

    /** This shape writing only the values {@code writes} accepts; see {@link DeclaredCall#when}. */
    CallShape<T> withWrites(Predicate<? super T> writes) {
        return copy(build, constants, writes);
    }

    private Field constant(Object value) {
        for (Field field : type.getFields()) {
            int modifiers = field.getModifiers();
            if (!Modifier.isStatic(modifiers) || !Modifier.isFinal(modifiers)) continue;
            try {
                if (field.get(null) == value) return field;
            } catch (IllegalAccessException ignored) {
                // Not readable, so not a constant the host could write either.
            }
        }
        throw new IllegalArgumentException(value + " is not a public static final constant of " + type.getName());
    }

    /**
     * The parts a factory is written with: its parameters, after the receiver when it is an instance method.
     * A varargs factory's last part is the element type, which the host repeats for every further argument.
     */
    static List<Class<?>> partsOf(Executable factory) {
        List<Class<?>> out = new ArrayList<>();
        if (factory instanceof Method m && !Modifier.isStatic(m.getModifiers())) out.add(m.getDeclaringClass());
        Class<?>[] parameters = factory.getParameterTypes();
        for (int i = 0; i < parameters.length; i++) {
            boolean repeated = factory.isVarArgs() && i == parameters.length - 1;
            out.add(repeated ? parameters[i].getComponentType() : parameters[i]);
        }
        return List.copyOf(out);
    }

    private static void checkResult(Class<?> type, Executable factory) {
        Class<?> result = factory instanceof Method m ? m.getReturnType() : factory.getDeclaringClass();
        if (!box(result).isAssignableFrom(box(type)) && !box(type).isAssignableFrom(box(result))) {
            throw new IllegalArgumentException(name(factory) + " returns " + result.getName() + ", not a "
                    + type.getName());
        }
    }

    private static <T> Function<T, List<Object>> taking(List<Function<? super T, ?>> accessors, boolean spreadLast) {
        List<Function<? super T, ?>> fixed = List.copyOf(accessors);
        return value -> {
            List<Object> out = new ArrayList<>(fixed.size());
            for (int i = 0; i < fixed.size(); i++) {
                Object part = fixed.get(i).apply(value);
                if (spreadLast && i == fixed.size() - 1 && part instanceof Collection<?> each) out.addAll(each);
                else out.add(part);
            }
            return Collections.unmodifiableList(out);
        };
    }

    /**
     * The value back by invoking {@code factory} on the parts, each coerced to the parameter it fills — or
     * {@code null} for parts this call does not build: too few or too many, one of the wrong kind, or a
     * factory that refuses them. A null is the host's "not this shape", so the source stays as written.
     */
    private static <T> Function<List<Object>, T> invoking(Class<T> type, Executable factory) {
        boolean receiver = factory instanceof Method m && !Modifier.isStatic(m.getModifiers());
        Class<?>[] parameters = factory.getParameterTypes();
        int fixed = parameters.length - (factory.isVarArgs() ? 1 : 0);
        return parts -> {
            if (parts == null) return null;
            int offset = receiver ? 1 : 0;
            int count = parts.size() - offset;
            if (count < fixed || (!factory.isVarArgs() && count != parameters.length)) return null;
            Object on = null;
            if (receiver) {
                on = parts.getFirst();
                if (!factory.getDeclaringClass().isInstance(on)) return null;
            }
            Object[] arguments = new Object[parameters.length];
            for (int i = 0; i < fixed; i++) {
                Object argument = coerce(parts.get(offset + i), parameters[i]);
                if (argument == REFUSED) return null;
                arguments[i] = argument;
            }
            if (factory.isVarArgs()) {
                Class<?> element = parameters[fixed].getComponentType();
                Object tail = Array.newInstance(element, count - fixed);
                for (int i = 0; i < count - fixed; i++) {
                    Object argument = coerce(parts.get(offset + fixed + i), element);
                    if (argument == REFUSED || (argument == null && element.isPrimitive())) return null;
                    Array.set(tail, i, argument);
                }
                arguments[fixed] = tail;
            }
            try {
                Object built = factory instanceof Constructor<?> c ? c.newInstance(arguments)
                        : ((Method) factory).invoke(on, arguments);
                return type.isInstance(built) ? type.cast(built) : null;
            } catch (ReflectiveOperationException | IllegalArgumentException | ClassCastException refused) {
                return null;
            }
        };
    }

    static final Object REFUSED = new Object();

    /** {@code part} as a {@code to} argument, or {@link #REFUSED}. Numbers widen and round; nothing else converts. */
    static Object coerce(Object part, Class<?> to) {
        Class<?> boxed = box(to);
        if (part == null) return to.isPrimitive() ? REFUSED : null;
        if (boxed.isInstance(part)) return part;
        if (part instanceof Number n) {
            boolean integral = n instanceof Integer || n instanceof Long || n instanceof Short || n instanceof Byte;
            long whole = integral ? n.longValue() : Math.round(n.doubleValue());
            if (boxed == Integer.class) return (int) whole;
            if (boxed == Long.class) return whole;
            if (boxed == Short.class) return (short) whole;
            if (boxed == Byte.class) return (byte) whole;
            if (boxed == Double.class) return n.doubleValue();
            if (boxed == Float.class) return n.floatValue();
        }
        return REFUSED;
    }

    private static Class<?> box(Class<?> type) {
        return type.isPrimitive() ? MethodType.methodType(type).wrap().returnType() : type;
    }

    private static String name(Executable factory) {
        return factory.getDeclaringClass().getName() + (factory instanceof Constructor<?> ? ".<init>" : "." + factory.getName());
    }
}
