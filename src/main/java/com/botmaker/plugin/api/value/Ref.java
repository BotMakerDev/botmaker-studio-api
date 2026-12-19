// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.value;

import com.botmaker.bot.params.Params;

import java.io.Serializable;
import java.lang.invoke.MethodType;
import java.lang.invoke.SerializedLambda;
import java.lang.reflect.Executable;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;
import java.util.StringJoiner;

/**
 * A method reference a declaration names a factory by, {@code Combo::of}, resolved to the {@link Executable}
 * the host writes and reads.
 *
 * <p><b>Why not a method name.</b> A factory used to be looked up as {@code method(Combo.class, "of",
 * Key[].class)}: a string javac never checks, beside a class list that had to match the overload by hand. A
 * reference is checked by javac, follows a rename in the IDE, and picks the overload from the types it is
 * used with. Nobody implements these interfaces or calls them: a plugin writes {@code Combo::of} where a
 * declaration step asks for one, and the step reads which method it names.
 *
 * <p><b>How it is read.</b> A {@link Serializable} method reference carries a {@link SerializedLambda}, which
 * names the class, the method and its descriptor; {@link #resolve} turns that into the {@link Method} or
 * {@link java.lang.reflect.Constructor}. For a declaration it runs once, where the declaration is built — a
 * {@code static final} field — so a reference that cannot be read fails the plugin's own class initialisation and
 * tests, never a bot's file. An {@link Expr} edit reads its reference at each call, and a bad one throws there,
 * with what to write instead.
 *
 * <p><b>A lambda is refused.</b> {@code (a, b) -> Combo.of(a, b)} compiles to a method of the declaring class
 * with no name the host can write, so the step throws, naming the class. Write the reference itself.
 *
 * <p><b>The one case Java cannot write.</b> A class with a static and an instance method of one name and the
 * same number of arguments counting the receiver — {@code CaptureSource.region(source, rect)} and
 * {@code source.region(rect)} — makes {@code CaptureSource::region} ambiguous in javac. {@link #member} names
 * such a factory by its parts instead, and is for that case only.
 */
public interface Ref extends Serializable {

    /** A factory with no argument: {@code CaptureSource::desktop}, {@code Vision::lastMatch}. */
    @FunctionalInterface
    interface Of0<R> extends Ref {
        R call();
    }

    /** One argument, or a receiver: {@code Duration::ofMillis}, {@code ImageTemplate::new}. */
    @FunctionalInterface
    interface Of1<A, R> extends Ref {
        R call(A a);
    }

    /** Two arguments, or a receiver and one: {@code ZoneOffset::ofHoursMinutes}, {@code Precision::minArea}. */
    @FunctionalInterface
    interface Of2<A, B, R> extends Ref {
        R call(A a, B b);
    }

    /** Three: {@code LocalDate::of}, {@code Color::new}. */
    @FunctionalInterface
    interface Of3<A, B, C, R> extends Ref {
        R call(A a, B b, C c);
    }

    /** Four. */
    @FunctionalInterface
    interface Of4<A, B, C, D, R> extends Ref {
        R call(A a, B b, C c, D d);
    }

    /** Five: {@code OffsetTime::of}. */
    @FunctionalInterface
    interface Of5<A, B, C, D, E, R> extends Ref {
        R call(A a, B b, C c, D d, E e);
    }

    /** Six: {@code BotSettings::of}. */
    @FunctionalInterface
    interface Of6<A, B, C, D, E, F, R> extends Ref {
        R call(A a, B b, C c, D d, E e, F f);
    }

    /** Seven: {@code Flow::activity}. */
    @FunctionalInterface
    interface Of7<A, B, C, D, E, F, G, R> extends Ref {
        R call(A a, B b, C c, D d, E e, F f, G g);
    }

    /** Eight. */
    @FunctionalInterface
    interface Of8<A, B, C, D, E, F, G, H, R> extends Ref {
        R call(A a, B b, C c, D d, E e, F f, G g, H h);
    }

    /** Nine. */
    @FunctionalInterface
    interface Of9<A, B, C, D, E, F, G, H, I, R> extends Ref {
        R call(A a, B b, C c, D d, E e, F f, G g, H h, I i);
    }

    /**
     * Ten, the most a typed {@code writtenAs} takes. A factory with more is named through a serializable
     * functional interface of the plugin's own that extends {@code Ref} — {@code interface Of12<…> extends
     * Ref { R call(…); }} — assigned to a variable of that type and passed to
     * {@link CallSteps#writtenAs(Ref, java.util.function.Function[])}. A record of any size needs none of
     * this: {@code writtenAsRecord()}.
     */
    @FunctionalInterface
    interface Of10<A, B, C, D, E, F, G, H, I, J, R> extends Ref {
        R call(A a, B b, C c, D d, E e, F f, G g, H h, I i, J j);
    }

    /**
     * A {@code void} method of no argument — for a step that names a {@code void} call, which an {@code Of}
     * cannot: {@code Mouse::click} is not an {@code Of1<Point, R>} for any {@code R}. A step taking these has a
     * name of its own rather than an {@code Of} overload, because javac cannot choose between the two for an
     * overloaded method; a step taking any {@code Ref} ({@code PaletteSteps.hidden}) takes either.
     */
    @FunctionalInterface
    interface Void0 extends Ref {
        void call();
    }

    /** A {@code void} method of one argument, or a receiver. */
    @FunctionalInterface
    interface Void1<A> extends Ref {
        void call(A a);
    }

    /** A {@code void} method of two. */
    @FunctionalInterface
    interface Void2<A, B> extends Ref {
        void call(A a, B b);
    }

    /** A {@code void} method of three. */
    @FunctionalInterface
    interface Void3<A, B, C> extends Ref {
        void call(A a, B b, C c);
    }

    /** A {@code void} method of four. */
    @FunctionalInterface
    interface Void4<A, B, C, D> extends Ref {
        void call(A a, B b, C c, D d);
    }

    /**
     * The method or constructor {@code ref} names.
     *
     * @throws IllegalArgumentException when {@code ref} is a lambda rather than a method reference, or its
     *                                  target cannot be found
     */
    static Executable resolve(Ref ref) {
        if (ref == null) throw new IllegalArgumentException("No method reference given");
        SerializedLambda form = serialized(ref);
        String name = form.getImplMethodName();
        String owner = form.getImplClass().replace('/', '.');
        if (name.startsWith("lambda$")) {
            // javac names a lambda lambda$method$N; ECJ (Eclipse, VS Code's Java) writes lambda$N, and also
            // compiles a serializable Owner::method into one, so the reference in the source is not the fault.
            boolean ecj = name.matches("lambda\\$\\d+");
            throw new IllegalArgumentException("A lambda in " + owner + " was given where a method reference"
                    + " (Owner::method) was expected: the host can only write a call it can name. javac also makes"
                    + " one of a varargs method given its elements one by one: give them as one List"
                    + (ecj ? ". This class was compiled by ECJ (Eclipse, VS Code), which turns a method reference"
                    + " into a lambda: build it with javac, mvn clean install" : ""));
        }
        ClassLoader loader = ref.getClass().getClassLoader();
        try {
            Class<?> declaring = Class.forName(owner, false, loader);
            MethodType signature = MethodType.fromMethodDescriptorString(form.getImplMethodSignature(), loader);
            Class<?>[] parameters = signature.parameterArray();
            if (name.equals("<init>")) return declaring.getDeclaredConstructor(parameters);
            return declaring.getDeclaredMethod(name, parameters);
        } catch (ReflectiveOperationException | TypeNotPresentException | IllegalArgumentException e) {
            throw new IllegalArgumentException("Cannot find " + owner + "." + name + " named by a method reference", e);
        }
    }

    /**
     * {@link #resolve}, for a call an {@link Expr} writes: the method or constructor must also be public, since the
     * bot calls it from its own package.
     *
     * @throws IllegalArgumentException as {@link #resolve} does, or naming the member that is not public
     */
    static Executable callable(Ref ref) {
        Executable target = resolve(ref);
        boolean reachable = Modifier.isPublic(target.getModifiers());
        for (Class<?> owner = target.getDeclaringClass(); owner != null && reachable; owner = owner.getEnclosingClass())
            reachable = Modifier.isPublic(owner.getModifiers());
        if (!reachable)
            throw new IllegalArgumentException(describe(target) + " is not public: a bot can only call a public"
                    + " method of a public class");
        return target;
    }

    /**
     * {@link #callable}, for one step of a chain on a value of {@code type}: an instance method of that type
     * answering it, {@code Tree::wheel} for a {@code Tree}.
     *
     * @throws IllegalArgumentException naming the method and what it answers when it is not such a step
     */
    static Method step(Ref ref, Class<?> type) {
        Executable target = callable(ref);
        if (target instanceof Method method && !Modifier.isStatic(method.getModifiers())
                && method.getDeclaringClass().isAssignableFrom(type)) {
            // A supertype's method the type overrides answering itself is its step: Input::tried on a Button, whose
            // tried() answers a Button, as the bot's .tried() on it compiles.
            Method own = overriding(method, type);
            if (type.isAssignableFrom(own.getReturnType())) return own;
        }
        throw new IllegalArgumentException(describe(target) + " is no step of a " + type.getSimpleName()
                + ": a step is a method of " + type.getSimpleName() + " answering a " + type.getSimpleName());
    }

    /** {@code method} as {@code type} declares or inherits it, the most specific answer chosen; itself when not public there. */
    private static Method overriding(Method method, Class<?> type) {
        try {
            return type.getMethod(method.getName(), method.getParameterTypes());
        } catch (NoSuchMethodException notPublic) {
            return method;
        }
    }

    /**
     * {@link #callable}, for a call on a value of {@code type} that answers another type ({@link Expr#then}): an
     * instance method of that type answering something, {@code When::isUnset} for a {@code When}.
     *
     * @throws IllegalArgumentException naming the method when it is no such call
     */
    static Method then(Ref ref, Class<?> type) {
        Executable target = callable(ref);
        if (!(target instanceof Method method) || Modifier.isStatic(method.getModifiers())
                || !method.getDeclaringClass().isAssignableFrom(type) || method.getReturnType() == void.class)
            throw new IllegalArgumentException(describe(target) + " is no call on a " + type.getSimpleName()
                    + ": it is a method of " + type.getSimpleName() + " answering a value");
        return method;
    }

    /**
     * Checks that {@code args} fit {@code target}'s parameters, one by one by their {@link Expr#type()}; a varargs
     * method's elements as separate arguments, or one array. A primitive parameter takes its box.
     *
     * @throws IllegalArgumentException naming the method, its parameters and the first argument that does not fit:
     *                                  "Look.of takes (ImageTemplate, State); argument 2 is a String"
     */
    static void check(Executable target, List<? extends Expr<?>> args) {
        Class<?>[] parameters = target.getParameterTypes();
        for (int i = 0; i < args.size(); i++)
            if (args.get(i) == null || args.get(i).type() == null)
                throw new IllegalArgumentException(describe(target) + ": argument " + (i + 1) + " has no type");
        int fixed = target.isVarArgs() ? parameters.length - 1 : parameters.length;
        boolean wholeArray = target.isVarArgs() && args.size() == parameters.length
                && parameters[fixed].isAssignableFrom(args.get(fixed).type());
        if (args.size() < fixed || (!target.isVarArgs() && args.size() != fixed))
            throw new IllegalArgumentException(describe(target) + " takes " + signature(parameters) + "; "
                    + args.size() + " argument" + (args.size() == 1 ? "" : "s") + " given");
        for (int i = 0; i < args.size(); i++) {
            Class<?> wanted = i < fixed || wholeArray ? parameters[i] : parameters[fixed].getComponentType();
            Class<?> given = args.get(i).type();
            // A parameter is written as its reference, Progress::gold, so it also fits where one is taken.
            boolean reference = args.get(i).parameter() && wanted.isAssignableFrom(Params.Of.class);
            if (!reference && !box(wanted).isAssignableFrom(box(given)))
                throw new IllegalArgumentException(describe(target) + " takes " + signature(parameters)
                        + "; argument " + (i + 1) + " is a " + given.getSimpleName());
        }
    }

    private static String describe(Executable target) {
        String owner = target.getDeclaringClass().getSimpleName();
        return target instanceof Method ? owner + "." + target.getName() : "new " + owner;
    }

    private static String signature(Class<?>[] parameters) {
        StringJoiner joined = new StringJoiner(", ", "(", ")");
        for (Class<?> parameter : parameters) joined.add(parameter.getSimpleName());
        return joined.toString();
    }

    private static Class<?> box(Class<?> type) {
        return type.isPrimitive() ? MethodType.methodType(type).wrap().returnType() : type;
    }

    /**
     * {@code owner.name(parameters)}, public — for the one factory a reference cannot name (see the class
     * comment). Throws when it is gone, so a rename fails the plugin's class initialisation.
     */
    static Method member(Class<?> owner, String name, Class<?>... parameters) {
        try {
            Method method = owner.getMethod(name, parameters);
            if (!Modifier.isPublic(method.getModifiers())) throw new NoSuchMethodException(name);
            return method;
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(owner.getName() + "." + name + Arrays.toString(parameters) + " is gone", e);
        }
    }

    private static SerializedLambda serialized(Ref ref) {
        try {
            Method writeReplace = ref.getClass().getDeclaredMethod("writeReplace");
            writeReplace.setAccessible(true);
            if (writeReplace.invoke(ref) instanceof SerializedLambda form) return form;
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new IllegalArgumentException(ref.getClass().getName() + " is not a method reference", e);
        }
        throw new IllegalArgumentException(ref.getClass().getName() + " is not a method reference");
    }
}
