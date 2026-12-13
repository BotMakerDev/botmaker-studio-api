// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.value;

import java.lang.reflect.Executable;
import java.util.List;
import java.util.Optional;

/**
 * A value as the bot wrote it: the calls that build it, a constant or parameter it names, or a plain value — what a
 * plugin's window or tool reads and edits instead of the object the value evaluates to.
 *
 * <p><b>Why not the object.</b> An object forgets how it was written: {@code Pictures.OK} and an equal picture built
 * in place evaluate alike, so do {@code serves(A, B)} and the array it fills, and a parameter's value forgets the
 * parameter. Writing an edited object back meant guessing the Java again. An {@code Expr} keeps every part, and an
 * edit changes only the part it names; what the plugin never touched is written back exactly as it was, comments
 * included.
 *
 * <p><b>Reading.</b> {@link #value()} is the evaluated value, to show; {@link #has} and {@link #args} say what the
 * expression calls:
 *
 * <pre>{@code
 * Expr<Tree> tree = ctx.expression(Tree.class);
 * boolean dragged = tree.has(Tree::dragged);
 * Optional<Expr<Integer>> wheel = tree.arg(Tree::wheel);
 * }</pre>
 *
 * <p><b>Editing.</b> Every edit answers a new {@code Expr}; nothing is written until the editor gives it back
 * ({@code ctx.set(edited)}). Every argument is an {@code Expr}: a plain value is {@link #of Expr.of(5)}, a constant
 * or a parameter is one the host listed ({@code services.constants(Picture.class)}), so the bot keeps naming it:
 *
 * <pre>{@code
 * ctx.set(tree.remove(Tree::dragged).set(Tree::wheel, Expr.of(5)));
 * Expr<Do> press = Expr.call(Do::press, ok).add(Do::first);
 * }</pre>
 *
 * <p><b>Naming a call.</b> Always a method or constructor reference, {@code Tree::wheel}, {@code Tree::new}: javac
 * checks it and the IDE renames it. A lambda is refused, with what to write instead. A method of several forms —
 * varargs ({@code Do::serves}) or overloaded ({@code Do::needs}) — is picked by its arguments when there are some;
 * a query has none, so it takes a typed constant or a cast:
 *
 * <pre>{@code
 * static final Ref.Of2<Do, Goal[], Do> SERVES = Do::serves;
 * boolean serves = press.has(SERVES);
 * }</pre>
 *
 * <p>A varargs call takes its elements as one list, {@code add(Do::serves, List.of(a, b))}, and the host writes
 * them {@code serves(A, B)}: given one by one, javac turns the reference into a lambda, which is refused.
 *
 * <p><b>What a plugin cannot break.</b> A step must be a public method of the value's type answering that type, its
 * arguments of its parameters' types; the host refuses anything else with a sentence, and refuses a write that would
 * not compile. A plugin never sees or writes Java. The host implements this interface; a plugin never does.
 */
public interface Expr<T> {

    /**
     * The value this expression evaluates to, built through the plugin's own methods, to show.
     *
     * @throws Unreadable when it cannot be evaluated here: a part the host keeps as written, or a method that threw
     */
    T value();

    /** The value's type. */
    Class<T> type();

    /** What to show for a part the bot names rather than builds — {@code Pictures.OK}, {@code Farm › name}, {@code base * 2} — else empty. */
    Optional<String> label();

    /** Whether the host keeps this part exactly as written, unread: an editor shows its {@link #label} and leaves it. */
    boolean kept();

    /**
     * The elements of a list the bot wrote, {@code List.of(a, b)}, or one {@link #list} built, in order: what an
     * editor changes one by one and gives back as a new {@link #list}, so the elements it kept stay as written. Empty
     * for any other expression.
     */
    List<Expr<?>> elements();

    // ── the base forms, which the host implements ───────────────────────────────────────────────────────

    /**
     * Whether the expression calls {@code call}. For a {@link Ref} held in a variable; inline, write the typed form,
     * {@code has(Tree::dragged)}.
     */
    boolean has(Ref call);

    /** The arguments of the first such call, in order, a varargs call's elements one by one; empty when absent. */
    List<Expr<?>> args(Ref call);

    /**
     * This expression with {@code call(args)} added after the calls it has.
     *
     * @throws IllegalArgumentException when {@code call} is not a public method of this type answering it, or an
     *                                  argument is not of its parameter's type ({@link Ref#check})
     */
    Expr<T> add(Ref call, List<? extends Expr<?>> args);

    /** This expression with the arguments of {@code call} replaced, the call added when absent; refused as {@link #add} is. */
    Expr<T> set(Ref call, List<? extends Expr<?>> args);

    /** This expression without any call of {@code call}; the same expression when it has none. */
    Expr<T> remove(Ref call);

    /**
     * This expression made by {@code factory(args)} in place of the factory or constructor it starts with, every step
     * after it kept as written: {@code Setup.named("Home").popup()} with {@code made(Setup::named, Expr.of("Shop"))}
     * is {@code Setup.named("Shop").popup()}. For what only a factory's argument says (a name, a kind), which no step
     * can change.
     *
     * @throws IllegalArgumentException when {@code factory} is no public static factory or constructor answering this
     *                                  type, an argument does not fit ({@link Ref#check}), or the expression starts with
     *                                  no factory: a constant, a parameter, a part kept as written
     */
    Expr<T> made(Ref factory, List<? extends Expr<?>> args);

    // ── typed forms: javac checks the method and each argument's type ───────────────────────────────────

    /** Whether the expression calls {@code call}: {@code has(Tree::dragged)}. */
    default boolean has(Ref.Of1<T, ? extends T> call) {
        return has((Ref) call);
    }

    /** {@link #has(Ref)}, a call of one argument. */
    default <A> boolean has(Ref.Of2<T, A, ? extends T> call) {
        return has((Ref) call);
    }

    /** {@link #has(Ref)}, a call of two arguments. */
    default <A, B> boolean has(Ref.Of3<T, A, B, ? extends T> call) {
        return has((Ref) call);
    }

    /** {@link #has(Ref)}, a call of three arguments. */
    default <A, B, C> boolean has(Ref.Of4<T, A, B, C, ? extends T> call) {
        return has((Ref) call);
    }

    /** {@link #has(Ref)}, a call of four arguments. */
    default <A, B, C, D> boolean has(Ref.Of5<T, A, B, C, D, ? extends T> call) {
        return has((Ref) call);
    }

    /** {@link #has(Ref)}, a call of five arguments. */
    default <A, B, C, D, E> boolean has(Ref.Of6<T, A, B, C, D, E, ? extends T> call) {
        return has((Ref) call);
    }

    /**
     * The one argument of {@code call}, {@code arg(Tree::wheel)}, or empty when the expression does not call it.
     *
     * @throws IllegalArgumentException for a varargs call, whose elements {@link #args(Ref)} gives
     */
    @SuppressWarnings("unchecked")
    default <A> Optional<Expr<A>> arg(Ref.Of2<T, A, ? extends T> call) {
        if (Ref.callable(call).isVarArgs())
            throw new IllegalArgumentException("A varargs call has elements, not one argument: read them with args");
        List<Expr<?>> args = args((Ref) call);
        return args.size() == 1 ? Optional.of((Expr<A>) args.getFirst()) : Optional.empty();
    }

    /** {@link #args(Ref)} of a call of one argument. */
    default <A> List<Expr<?>> args(Ref.Of2<T, A, ? extends T> call) {
        return args((Ref) call);
    }

    /** {@link #args(Ref)} of a call of two arguments. */
    default <A, B> List<Expr<?>> args(Ref.Of3<T, A, B, ? extends T> call) {
        return args((Ref) call);
    }

    /** {@link #args(Ref)} of a call of three arguments. */
    default <A, B, C> List<Expr<?>> args(Ref.Of4<T, A, B, C, ? extends T> call) {
        return args((Ref) call);
    }

    /** {@link #args(Ref)} of a call of four arguments. */
    default <A, B, C, D> List<Expr<?>> args(Ref.Of5<T, A, B, C, D, ? extends T> call) {
        return args((Ref) call);
    }

    /** {@link #args(Ref)} of a call of five arguments. */
    default <A, B, C, D, E> List<Expr<?>> args(Ref.Of6<T, A, B, C, D, E, ? extends T> call) {
        return args((Ref) call);
    }

    /** This expression with {@code .call()} added: {@code add(Do::first)}. */
    default Expr<T> add(Ref.Of1<T, ? extends T> call) {
        return add(call, List.of());
    }

    /** This expression with {@code .call(a)} added: {@code add(Tree::wheel, Expr.of(5))}. */
    default <A> Expr<T> add(Ref.Of2<T, A, ? extends T> call, Expr<? extends A> a) {
        return add(call, List.of(a));
    }

    /** {@link #add(Ref, List)}, two arguments. */
    default <A, B> Expr<T> add(Ref.Of3<T, A, B, ? extends T> call, Expr<? extends A> a, Expr<? extends B> b) {
        return add(call, List.of(a, b));
    }

    /** {@link #add(Ref, List)}, three arguments. */
    default <A, B, C> Expr<T> add(Ref.Of4<T, A, B, C, ? extends T> call, Expr<? extends A> a, Expr<? extends B> b,
                                  Expr<? extends C> c) {
        return add(call, List.of(a, b, c));
    }

    /** {@link #add(Ref, List)}, four arguments. */
    default <A, B, C, D> Expr<T> add(Ref.Of5<T, A, B, C, D, ? extends T> call, Expr<? extends A> a,
                                     Expr<? extends B> b, Expr<? extends C> c, Expr<? extends D> d) {
        return add(call, List.of(a, b, c, d));
    }

    /** {@link #add(Ref, List)}, five arguments. */
    default <A, B, C, D, E> Expr<T> add(Ref.Of6<T, A, B, C, D, E, ? extends T> call, Expr<? extends A> a,
                                        Expr<? extends B> b, Expr<? extends C> c, Expr<? extends D> d,
                                        Expr<? extends E> e) {
        return add(call, List.of(a, b, c, d, e));
    }

    /**
     * This expression with the varargs call {@code .call(elements…)} added: {@code add(Do::serves, List.of(a, b))},
     * written {@code serves(A, B)}. The elements come as one list because javac turns {@code Do::serves} given them
     * one by one into a lambda, which the host cannot name; the list also picks an overload by its elements' type.
     */
    default <A> Expr<T> add(Ref.Of2<T, A[], ? extends T> call, List<? extends Expr<? extends A>> elements) {
        return add((Ref) call, List.copyOf(elements));
    }

    /** {@link #set(Ref, List)} of a varargs call, its elements as one list, as {@link #add(Ref.Of2, List)} takes them. */
    default <A> Expr<T> set(Ref.Of2<T, A[], ? extends T> call, List<? extends Expr<? extends A>> elements) {
        return set((Ref) call, List.copyOf(elements));
    }

    /** This expression with the argument of {@code call} replaced, the call added when absent: {@code set(Tree::wheel, Expr.of(5))}. */
    default <A> Expr<T> set(Ref.Of2<T, A, ? extends T> call, Expr<? extends A> a) {
        return set(call, List.of(a));
    }

    /** {@link #set(Ref, List)}, two arguments. */
    default <A, B> Expr<T> set(Ref.Of3<T, A, B, ? extends T> call, Expr<? extends A> a, Expr<? extends B> b) {
        return set(call, List.of(a, b));
    }

    /** {@link #set(Ref, List)}, three arguments. */
    default <A, B, C> Expr<T> set(Ref.Of4<T, A, B, C, ? extends T> call, Expr<? extends A> a, Expr<? extends B> b,
                                  Expr<? extends C> c) {
        return set(call, List.of(a, b, c));
    }

    /** {@link #set(Ref, List)}, four arguments. */
    default <A, B, C, D> Expr<T> set(Ref.Of5<T, A, B, C, D, ? extends T> call, Expr<? extends A> a,
                                     Expr<? extends B> b, Expr<? extends C> c, Expr<? extends D> d) {
        return set(call, List.of(a, b, c, d));
    }

    /** {@link #set(Ref, List)}, five arguments. */
    default <A, B, C, D, E> Expr<T> set(Ref.Of6<T, A, B, C, D, E, ? extends T> call, Expr<? extends A> a,
                                        Expr<? extends B> b, Expr<? extends C> c, Expr<? extends D> d,
                                        Expr<? extends E> e) {
        return set(call, List.of(a, b, c, d, e));
    }

    /** This expression without {@code .call()}: {@code remove(Tree::dragged)}. */
    default Expr<T> remove(Ref.Of1<T, ? extends T> call) {
        return remove((Ref) call);
    }

    /** {@link #remove(Ref)}, a call of one argument. */
    default <A> Expr<T> remove(Ref.Of2<T, A, ? extends T> call) {
        return remove((Ref) call);
    }

    /** {@link #remove(Ref)}, a call of two arguments. */
    default <A, B> Expr<T> remove(Ref.Of3<T, A, B, ? extends T> call) {
        return remove((Ref) call);
    }

    /** {@link #remove(Ref)}, a call of three arguments. */
    default <A, B, C> Expr<T> remove(Ref.Of4<T, A, B, C, ? extends T> call) {
        return remove((Ref) call);
    }

    /** {@link #remove(Ref)}, a call of four arguments. */
    default <A, B, C, D> Expr<T> remove(Ref.Of5<T, A, B, C, D, ? extends T> call) {
        return remove((Ref) call);
    }

    /** {@link #remove(Ref)}, a call of five arguments. */
    default <A, B, C, D, E> Expr<T> remove(Ref.Of6<T, A, B, C, D, E, ? extends T> call) {
        return remove((Ref) call);
    }

    /** {@link #made(Ref, List)}, a factory of no argument: {@code made(Pick::first)}. */
    default Expr<T> made(Ref.Of0<? extends T> factory) {
        return made(factory, List.of());
    }

    /** {@link #made(Ref, List)}, one argument: {@code made(Setup::named, Expr.of("Shop"))}. */
    default <A> Expr<T> made(Ref.Of1<A, ? extends T> factory, Expr<? extends A> a) {
        return made(factory, List.of(a));
    }

    /** {@link #made(Ref, List)}, two arguments. */
    default <A, B> Expr<T> made(Ref.Of2<A, B, ? extends T> factory, Expr<? extends A> a, Expr<? extends B> b) {
        return made(factory, List.of(a, b));
    }

    /** {@link #made(Ref, List)}, three arguments. */
    default <A, B, C> Expr<T> made(Ref.Of3<A, B, C, ? extends T> factory, Expr<? extends A> a, Expr<? extends B> b,
                                   Expr<? extends C> c) {
        return made(factory, List.of(a, b, c));
    }

    // ── building one ────────────────────────────────────────────────────────────────────────────────────

    /** A plain value — a number, a text, an enum constant, a record of plain parts — which the host writes as a literal. */
    static <T> Expr<T> of(T plain) {
        if (plain == null) throw new IllegalArgumentException("Expr.of(null): a value is needed");
        return ExprDoor.host().of(plain);
    }

    /**
     * A list of {@code elements}, written {@code List.of(a, b)}: the argument of a call taking a {@code List}, such as
     * {@code button.set(Button::looks, Expr.list(looks))}. An element read off the bot ({@link #elements}) is written
     * back as it was.
     */
    static <E> Expr<List<E>> list(List<? extends Expr<? extends E>> elements) {
        return ExprDoor.host().list(List.copyOf(elements));
    }

    /** A call of a factory or constructor of no argument: {@code Expr.call(CaptureSource::desktop)}. */
    static <T> Expr<T> call(Ref.Of0<T> factory) {
        return call(factory, List.of());
    }

    /** A call of one argument: {@code Expr.call(Do::press, ok)}, {@code Expr.call(Tree::new, Expr.of("menu"))}. */
    static <A, T> Expr<T> call(Ref.Of1<A, T> factory, Expr<? extends A> a) {
        return call(factory, List.of(a));
    }

    /** A call of a varargs factory, its elements as one list: {@code Expr.call(Look::any, List.of(ok, okay))}. */
    static <A, T> Expr<T> call(Ref.Of1<A[], T> factory, List<? extends Expr<? extends A>> elements) {
        return call((Ref) factory, List.copyOf(elements));
    }

    /** {@link #call(Ref, List)}, two arguments. */
    static <A, B, T> Expr<T> call(Ref.Of2<A, B, T> factory, Expr<? extends A> a, Expr<? extends B> b) {
        return call(factory, List.of(a, b));
    }

    /** {@link #call(Ref, List)}, three arguments. */
    static <A, B, C, T> Expr<T> call(Ref.Of3<A, B, C, T> factory, Expr<? extends A> a, Expr<? extends B> b,
                                     Expr<? extends C> c) {
        return call(factory, List.of(a, b, c));
    }

    /** {@link #call(Ref, List)}, four arguments. */
    static <A, B, C, D, T> Expr<T> call(Ref.Of4<A, B, C, D, T> factory, Expr<? extends A> a, Expr<? extends B> b,
                                        Expr<? extends C> c, Expr<? extends D> d) {
        return call(factory, List.of(a, b, c, d));
    }

    /** {@link #call(Ref, List)}, five arguments. */
    static <A, B, C, D, E, T> Expr<T> call(Ref.Of5<A, B, C, D, E, T> factory, Expr<? extends A> a,
                                           Expr<? extends B> b, Expr<? extends C> c, Expr<? extends D> d,
                                           Expr<? extends E> e) {
        return call(factory, List.of(a, b, c, d, e));
    }

    /**
     * A call of a public static factory or a constructor, any number of arguments — for a {@link Ref} held in a
     * variable, a plugin's own {@code OfN} past five.
     *
     * @throws IllegalArgumentException when {@code factory} is a lambda, not public, or an argument does not fit
     */
    static <T> Expr<T> call(Ref factory, List<? extends Expr<?>> args) {
        Executable target = Ref.callable(factory);
        Ref.check(target, args);
        return ExprDoor.host().call(target, List.copyOf(args));
    }

    /**
     * What the host fills so {@link #of} and {@link #call} build an expression it can write: found by
     * {@link java.util.ServiceLoader} in the contract's class loader, then the thread's context loader. A plugin
     * never implements it; its tests get one from plugin-host's {@code Exprs}.
     */
    interface Host {

        /** An expression of the plain value {@code plain}. */
        <T> Expr<T> of(T plain);

        /** An expression calling {@code factory} with {@code args}, already checked by {@link Ref#check}. */
        <T> Expr<T> call(Executable factory, List<Expr<?>> args);

        /** An expression of the list of {@code elements}. */
        <E> Expr<List<E>> list(List<Expr<?>> elements);
    }

    /** {@link #value()} could not evaluate the expression here; the message says why, for an editor to show. */
    final class Unreadable extends RuntimeException {

        public Unreadable(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
