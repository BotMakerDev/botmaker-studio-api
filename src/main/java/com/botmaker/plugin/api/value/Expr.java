// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.value;

import java.lang.reflect.Executable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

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
     * Whether this is one of the bot's parameters or facts, as {@link
     * com.botmaker.plugin.api.StudioServices#parameters} lists them: written as its reference ({@code Progress::gold}),
     * so it fits an argument taking a {@code Params.Of} as well as one taking its value. Its type is the value's, so
     * javac takes it there only through the list form: {@code Expr.call(AT_LEAST, List.of(gold, Expr.of(100)))}, with
     * {@code Ref.Of2<Params.Of<?, Integer>, Integer, Condition> AT_LEAST = Need::atLeast}.
     */
    default boolean parameter() {
        return false;
    }

    /**
     * The elements of a list the bot wrote, {@code List.of(a, b)}, or one {@link #list} built, in order: what an
     * editor changes one by one and gives back as a new {@link #list}, so the elements it kept stay as written. Empty
     * for any other expression.
     */
    List<Expr<?>> elements();

    /**
     * Every part of this expression that is a {@code kind}, in the order written: this expression itself when it is
     * one, else each argument of each call, each element and a supplier's body, looked through the same way. A part
     * that is one is not looked into. What an editor asks of a value it cannot evaluate, a field holding a method
     * reference: {@code all(ImageTemplate.class)} of {@code TextField.of(Pictures.SEARCH).typesParameter(Login::email)}
     * is {@code Pictures.SEARCH}, which has a value of its own. A part kept as written is not looked into, but for what a {@code () -> body} answers. Each part
     * found is given {@linkplain #as as} a {@code kind}. The host's expressions look through calls; this default,
     * for one that is no host's, looks only through {@link #elements}.
     */
    default <A> List<Expr<A>> all(Class<A> kind) {
        if (is(kind)) return List.of(as(kind));
        List<Expr<A>> found = new ArrayList<>();
        for (Expr<?> element : elements()) found.addAll(element.all(kind));
        return List.copyOf(found);
    }

    /**
     * Whether this expression is a {@code kind}, whatever type the place it is written in takes: {@code
     * TextField.of(…)} read off an {@code Input} field is a {@code TextField}. Told by the calls as written where they
     * say it, else by the value; false when neither can tell. What {@link #as} takes.
     */
    default boolean is(Class<?> kind) {
        if (kind.isAssignableFrom(type())) return true;
        try {
            return kind.isInstance(value());
        } catch (Unreadable unread) {
            return false;
        }
    }

    // ── the base forms, which the host implements ───────────────────────────────────────────────────────

    /**
     * Whether the expression calls {@code call}. For a {@link Ref} held in a variable; inline, write the typed form,
     * {@code has(Tree::dragged)}. A static factory or a constructor asks whether the expression starts with it, that
     * very class's: held in a typed constant, {@code Ref.Of1<ImageTemplate, Button> OF = Button::of}, since an inline
     * reference would be taken for a step. A step on a type the chain passes through, written by {@link #then}, is
     * read too: {@code has(HAS)} of {@code Need.when(fact).has(a, b)}, a {@code Condition}, with {@code Ref.Of3<…> HAS
     * = Need.When::has}; {@link #args(Ref)} likewise gives its arguments.
     */
    boolean has(Ref call);

    /**
     * The arguments of the first such call, in order, a varargs call's elements one by one; empty when absent. A
     * factory, as {@link #has(Ref)} takes one, gives the arguments the expression starts with: what {@link #made}
     * needs to build it by another.
     */
    List<Expr<?>> args(Ref call);

    /**
     * The arguments of every such call, the calls in the order written, where {@link #args(Ref)} reads the first
     * alone: for a call a bot may write several times, each adding to the last, {@code .over(a).over(b)}. Empty when
     * absent. The host's expressions read every call; this default, for one that is no host's, reads the first.
     */
    default List<Expr<?>> allArgs(Ref call) {
        return args(call);
    }

    /**
     * The one of {@code calls} written last, for calls that undo each other: {@code .marking().absent()} is absent.
     * Empty when the expression has none of them. The host's expressions read the order written; this default, for one
     * that is no host's, answers the last of {@code calls} it has.
     */
    default Optional<Ref> last(List<? extends Ref> calls) {
        return calls.stream().filter(this::has).<Ref>map(call -> call).reduce((before, after) -> after);
    }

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
     * can change. A factory of another kind of this type ({@code Button.of} to {@code TextField.of}, both an
     * {@code Input}) makes an expression of that kind, its {@link #type()}, each step the kind's own method of that
     * name and parameters.
     *
     * @throws IllegalArgumentException when {@code factory} is no public static factory or constructor answering this
     *                                  type, an argument does not fit ({@link Ref#check}), the expression starts with
     *                                  no factory (a constant, a parameter, a part kept as written), or another kind has
     *                                  no step of a name it calls
     */
    Expr<T> made(Ref factory, List<? extends Expr<?>> args);

    /**
     * This expression with {@code .call(args)} added where the call answers another type: what a builder's last call
     * makes of it, {@code when.then(When::isUnset)} for {@code Need.when(Progress::boundGameId).isUnset()}, a
     * {@code Condition}. The answer is an expression of that type, its steps this one's and the call; {@link #add}
     * stays for a step answering this type.
     *
     * @throws IllegalArgumentException when {@code call} is no public instance method of this type, answers nothing,
     *                                  or an argument is not of its parameter's type ({@link Ref#check})
     */
    <R> Expr<R> then(Ref call, List<? extends Expr<?>> args);

    /** This expression with {@code .call()} added, answering another type: {@code then(When::isUnset)}. */
    default <R> Expr<R> then(Ref.Of1<? super T, R> call) {
        return then(call, List.of());
    }

    /** This expression with {@code .call(a)} added, answering another type: {@code then(When::sameAs, other)}. */
    default <A, R> Expr<R> then(Ref.Of2<? super T, A, R> call, Expr<? extends A> a) {
        return then(call, List.of(a));
    }

    /**
     * This expression as another type of the same value, every part as it is: a kind of it ({@code Expr<Input>} read
     * off a field, edited as the {@code Button} it is by {@code Button}'s own steps) or what it is a kind of ({@code
     * Expr<Button>} edited by {@code Input}'s steps, which match the button's own methods of the same name). Steps are
     * checked against {@link #type()}, so a step of the kind needs the expression as that kind first.
     *
     * @throws IllegalArgumentException when the expression is no {@code kind}: its factory answers another type, or
     *                                  its value is of another type or cannot be read here
     */
    <S> Expr<S> as(Class<S> kind);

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

    /**
     * The first argument of {@code call}, as {@link #args(Ref)} gives them: what a factory held in a typed constant
     * was given, {@code arg(WAY_OF)} of {@code Way.of(HOME.market)} with {@code Ref.Of1<Input, Way> WAY_OF = Way::of};
     * empty when the expression neither starts with nor calls it. Unchecked, as {@link #args(Ref)} is: the typed
     * {@code arg(Ref.Of2)} is the one to use for a call of this expression's own type.
     */
    default Optional<Expr<?>> arg(Ref call) {
        return args(call).stream().findFirst();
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

    /**
     * {@link #set(Ref.Of2, Expr) set(call, a)} when {@code a} holds an argument, this expression as it is when empty:
     * one call's argument carried to another, {@code way.set(Way::pick, setup.arg(Setup::fromPick))}.
     */
    default <A> Expr<T> set(Ref.Of2<T, A, ? extends T> call, Optional<? extends Expr<? extends A>> a) {
        return a.isPresent() ? set(call, a.get()) : this;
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

    // ── edits made of the forms above ───────────────────────────────────────────────────────────────────

    /**
     * This expression without any call of each of {@code calls}: {@code removeAll(List.of(TRIED, LEAVING))}, a list of
     * typed constants, since a list takes no inline reference.
     */
    default Expr<T> removeAll(List<? extends Ref> calls) {
        Expr<T> now = this;
        for (Ref call : calls) now = now.remove(call);
        return now;
    }

    /**
     * This expression with every {@code call} taken off when the first one's argument evaluates to a value {@code
     * drop} accepts, {@code removeWhen(Input::verdict, v -> v instanceof Verdict.Never)}; kept as it is when that
     * argument cannot be read here.
     */
    default <A> Expr<T> removeWhen(Ref.Of2<T, A, ? extends T> call, Predicate<? super A> drop) {
        Optional<Expr<A>> arg = arg(call);
        if (arg.isEmpty()) return this;
        try {
            return drop.test(arg.get().value()) ? remove(call) : this;
        } catch (Unreadable unread) {
            return this;
        }
    }

    /** This expression with {@code .call()} unless it has one: what an editor's switch turns on. */
    default Expr<T> ensure(Ref.Of1<T, ? extends T> call) {
        return has(call) ? this : add(call);
    }

    /**
     * This expression with {@code call(value)} in place of the first it has, or added; {@code value} null takes every
     * one off: what an editor's field that may be emptied sets.
     */
    default <A> Expr<T> setOrRemove(Ref.Of2<T, A, ? extends T> call, Expr<? extends A> value) {
        return value == null ? remove(call) : set(call, value);
    }

    /**
     * This expression edited so it evaluates to what {@code change} makes of its value, the form checked by the value:
     * {@code tidy}'s form when it evaluates to the same, else {@code appended}'s, the edit's own calls after the bot's.
     * The tidy form rewrites the calls the edit is about ({@code setOrRemove}, {@code removeAll}); the appended one
     * adds calls only, so it holds however the bot wrote the rest. With no appended form (no call can say the change),
     * a tidy form that makes another value is refused. A value that cannot be read here takes the appended form, else
     * the tidy one, unchecked.
     *
     * <pre>{@code
     * button.edited(b -> b.gesture(LONG),
     *         x -> x.removeAll(PRESSES).add(Button::gesture, Expr.of(LONG)),
     *         x -> x.add(Button::gesture, Expr.of(LONG)));
     * }</pre>
     *
     * @throws Refused when neither form makes the change
     */
    default Expr<T> edited(UnaryOperator<T> change, UnaryOperator<Expr<T>> tidy, UnaryOperator<Expr<T>> appended) {
        T wanted;
        try {
            wanted = change.apply(value());
        } catch (Unreadable unread) {
            return appended != null ? appended.apply(this) : tidy.apply(this);
        }
        Expr<T> tidied = tidy.apply(this);
        if (evaluatesTo(tidied, wanted)) return tidied;
        if (appended != null) return appended.apply(this);
        throw new Refused("it is written in a way this edit cannot change alone: change it in the Java.");
    }

    private static <T> boolean evaluatesTo(Expr<T> expr, T wanted) {
        try {
            return Objects.equals(wanted, expr.value());
        } catch (Unreadable unread) {
            return false;
        }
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

    /**
     * A supplier of {@code body}, written {@code () -> body}: the argument of a call taking a {@code Supplier}, such as
     * {@code Do.over(() -> Screens.ARENA.fight)}, its body one of {@code services.constants(Do.class)}. The bot writes
     * such a reference behind a supplier where it names a field declared after it; a plugin names it so too.
     */
    static <T> Expr<Supplier<T>> supplier(Expr<? extends T> body) {
        if (body == null) throw new IllegalArgumentException("Expr.supplier(null): a body is needed");
        return ExprDoor.host().supplier(body);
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

        /** An expression of {@code () -> body}. */
        <T> Expr<Supplier<T>> supplier(Expr<? extends T> body);
    }

    /** {@link #value()} could not evaluate the expression here; the message says why, for an editor to show. */
    final class Unreadable extends RuntimeException {

        public Unreadable(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /**
     * An edit the expression's form cannot make, such as {@link #edited} with no form that gives the value asked for.
     * A plugin throws it from its own edits too; the message says why and what to do instead, for its window or tool
     * to show as is.
     */
    final class Refused extends RuntimeException {

        public Refused(String message) {
            super(message);
        }
    }
}
