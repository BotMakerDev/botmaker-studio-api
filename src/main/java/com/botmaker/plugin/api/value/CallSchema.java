// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.value;

import java.lang.reflect.Array;
import java.lang.reflect.Executable;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * What a person knows of a type's calls that no signature says, and the edits written from it once. Without it a
 * plugin writes each edit three times: the value it wants, the calls rewritten, the calls appended. With it the edit
 * is one {@link #set} or {@link #unset}: the calls are rewritten by the facts
 * below, and the result is checked against the value the call itself makes of the bot's value.
 *
 * <pre>{@code
 * static final Ref.Of2<Button, Gesture, Button> GESTURE = Button::gesture;   // a fact takes typed constants,
 * static final Ref.Of2<Button, Duration, Button> HOLD = Button::hold;        // since a list of references takes
 * static final Ref.Of2<Button, Drag, Button> DRAG = Button::drag;            // no inline one
 * static final Ref.Of2<Button, Duration, Button> DRAG_TIME = Button::dragTime;
 *
 * static final CallSchema<Button> BUTTONS = CallSchema.of(Button.class)
 *         .exclusive(GESTURE, HOLD, DRAG)
 *         .after(DRAG_TIME, DRAG);
 *
 * BUTTONS.set(button, Button::hold, Expr.of(Duration.ofSeconds(2)));   // .gesture(…), a drag and its time taken off
 * }</pre>
 *
 * <p>The facts:
 * <ul>
 *   <li>{@link #exclusive}: calls of which a value says one; setting one takes the others off.</li>
 *   <li>{@link #after}: a call that means something only after another, written after it and taken off with it.</li>
 *   <li>{@link #implies}: a call that needs another; setting it adds the other when absent.</li>
 *   <li>{@link #converts}: two factories that make the same thing as two kinds, {@code Button.of(p)} and
 *       {@code TextField.of(p)}; {@link #convert} remakes a value by the other.</li>
 *   <li>{@link #clearedOn}: calls that no longer hold once another call or factory is written anew; {@link #set} of
 *       that call takes them off, and {@link #clear} does for a factory.</li>
 * </ul>
 *
 * <p>A fact names its calls by typed constants ({@code Ref.Of2<…> HOLD = Button::hold}), a call of a supertype too
 * ({@code Input::tried} on a {@code Button}); an edit takes an inline reference ({@code set(x, Button::hold, …)}). A
 * fact and an edit naming one method are one call, however many objects the references are.
 * A schema is a constant of the plugin's; each step answers a new schema, the one it was called on unchanged.
 *
 * @param <T> the type whose calls it states
 */
public final class CallSchema<T> {

    private final Class<T> type;
    private final List<List<Ref>> exclusive;
    private final List<List<Ref>> after;
    private final List<List<Ref>> implies;
    private final List<List<Ref>> converts;
    private final List<List<Ref>> clearedOn;

    private CallSchema(Class<T> type, List<List<Ref>> exclusive, List<List<Ref>> after, List<List<Ref>> implies,
                       List<List<Ref>> converts, List<List<Ref>> clearedOn) {
        this.type = type;
        this.exclusive = exclusive;
        this.after = after;
        this.implies = implies;
        this.converts = converts;
        this.clearedOn = clearedOn;
    }

    /** A schema of {@code type}'s calls stating nothing yet: its edits are {@link Expr#set} and {@link Expr#remove}. */
    public static <T> CallSchema<T> of(Class<T> type) {
        return new CallSchema<>(Objects.requireNonNull(type, "type"), List.of(), List.of(), List.of(), List.of(),
                List.of());
    }

    /** The type whose calls it states. */
    public Class<T> type() {
        return type;
    }

    // ── the facts ───────────────────────────────────────────────────────────────────────────────────────

    /** {@code calls} say one thing of a value, one at a time: {@link #set} of one takes the others off. */
    public CallSchema<T> exclusive(Ref... calls) {
        return new CallSchema<>(type, with(exclusive, group(2, calls)), after, implies, converts, clearedOn);
    }

    /**
     * {@code later} means something only after one of {@code earlier}: {@link #set} writes it after them, a set of one
     * of them moves it after it, and {@link #unset} of the last of them takes it off.
     */
    public CallSchema<T> after(Ref later, Ref... earlier) {
        return new CallSchema<>(type, exclusive, with(after, headed(later, earlier)), implies, converts, clearedOn);
    }

    /** {@code call} needs each of {@code implied}, calls of no argument: {@link #set} of it adds them when absent. */
    public CallSchema<T> implies(Ref call, Ref... implied) {
        return new CallSchema<>(type, exclusive, after, with(implies, headed(call, implied)), converts, clearedOn);
    }

    /**
     * {@code one} and {@code other}, factories taking the same arguments, make one thing as two kinds: {@link #convert}
     * remakes a value made by either by the other.
     */
    public CallSchema<T> converts(Ref one, Ref other) {
        return new CallSchema<>(type, exclusive, after, implies, with(converts, group(2, one, other)), clearedOn);
    }

    /**
     * {@code calls} no longer hold once {@code by}, a call or a factory, is written anew: {@link #set} of {@code by}
     * takes them off, and {@link #clear} does when the value is remade by it. Unlike {@link #exclusive}, one way only:
     * {@code .gesture(…)} ends a drag, a drag keeps the gesture.
     */
    public CallSchema<T> clearedOn(Ref by, Ref... calls) {
        return new CallSchema<>(type, exclusive, after, implies, converts, with(clearedOn, headed(by, calls)));
    }

    // ── the edits ───────────────────────────────────────────────────────────────────────────────────────

    /** {@link #set(Expr, Ref, List)} of a call of no argument: {@code set(input, Input::tried)}. */
    public <S extends T> Expr<S> set(Expr<S> x, Ref.Of1<? super S, ?> call) {
        return set(x, call, List.of());
    }

    /** {@link #set(Expr, Ref, List)} of a call of one argument: {@code set(button, Button::hold, Expr.of(d))}. */
    public <S extends T, A> Expr<S> set(Expr<S> x, Ref.Of2<? super S, A, ?> call, Expr<? extends A> a) {
        return set(x, call, List.of(a));
    }

    /** {@link #set(Expr, Ref, List)} of a call of two arguments. */
    public <S extends T, A, B> Expr<S> set(Expr<S> x, Ref.Of3<? super S, A, B, ?> call, Expr<? extends A> a,
                                           Expr<? extends B> b) {
        return set(x, call, List.of(a, b));
    }

    /**
     * {@code x} saying {@code call(args)}: the calls exclusive with it or {@link #clearedOn} it taken off, its argument
     * replaced or the call added, the calls {@link #after} it moved after it, those it {@link #implies} added. That rewrite is kept when it
     * evaluates to what {@code call} itself makes of {@code x}'s value; otherwise {@code call} goes after the bot's own
     * calls, which holds however the bot wrote the rest. A value that cannot be read here (a stand-in, a call the
     * host does not run) takes the rewrite, unchecked. A call of no argument that would change nothing once the calls
     * it takes off are gone is not written: {@code set(setup, Setup::notPopup)} on {@code .popup()} only takes
     * {@code .popup()} off, and on a setup that is no popup changes nothing.
     *
     * @throws IllegalArgumentException as {@link Expr#add} does, for a call that is no step of {@code x}'s type
     */
    public <S extends T> Expr<S> set(Expr<S> x, Ref call, List<? extends Expr<?>> args) {
        Expr<S> rewritten = x;
        List<Ref> removed = new ArrayList<>();
        for (List<Ref> group : exclusive) {
            if (!contains(group, call)) continue;
            for (Ref other : group) {
                if (same(other, call) || !rewritten.has(other)) continue;
                rewritten = rewritten.remove(other);
                removed.add(other);
            }
        }
        for (List<Ref> fact : clearedOn) {
            if (!same(fact.getFirst(), call)) continue;
            for (Ref cleared : fact.subList(1, fact.size())) {
                if (same(cleared, call) || !rewritten.has(cleared)) continue;
                rewritten = rewritten.remove(cleared);
                removed.add(cleared);
            }
        }
        rewritten = dropOrphans(rewritten, removed, call);
        Expr<S> stripped = rewritten;
        rewritten = rewritten.set(call, args);
        rewritten = moveAfter(rewritten, call);
        rewritten = addImplied(rewritten, call);
        Object wanted;
        try {
            wanted = invoke(call, x.value(), args);
            for (Ref implied : implied(call)) wanted = invoke(implied, wanted, List.of());
        } catch (Expr.Unreadable | UnsupportedOperationException unread) {
            // A stand-in throws the latter: the bot's own reference, held as its text, runs nowhere here.
            return rewritten;
        }
        // A flag the calls taken off already say goes unwritten: .notPopup() once .popup() is gone.
        if (args.isEmpty() && evaluatesTo(stripped, wanted)) return stripped;
        if (evaluatesTo(rewritten, wanted)) return rewritten;
        return addImplied(moveAfter(x.add(call, args), call), call);
    }

    /**
     * {@code x} without {@code call}, and without what was {@link #after} it alone; a call the bot wrote after nothing
     * it hangs on, before this edit, stays as written.
     */
    public <S extends T> Expr<S> unset(Expr<S> x, Ref call) {
        return x.has(call) ? dropOrphans(x.remove(call), List.of(call), null) : x;
    }

    /** {@code x} without the calls that no longer hold once {@code by} is written anew ({@link #clearedOn}). */
    public <S extends T> Expr<S> clear(Expr<S> x, Ref by) {
        Expr<S> now = x;
        List<Ref> removed = new ArrayList<>();
        for (List<Ref> fact : clearedOn) {
            if (!same(fact.getFirst(), by)) continue;
            for (Ref cleared : fact.subList(1, fact.size())) {
                if (!now.has(cleared)) continue;
                now = now.remove(cleared);
                removed.add(cleared);
            }
        }
        return dropOrphans(now, removed, null);
    }

    /**
     * {@code x} made by the factory {@link #converts} pairs with the one it starts with, its arguments and its
     * other calls kept: {@code Button.of(p).place(q)} is {@code TextField.of(p).place(q)}. A call the other kind lacks
     * is the plugin's to take off first.
     *
     * @throws Expr.Refused             when {@code x} starts with no factory of a pair
     * @throws IllegalArgumentException when {@code x} keeps a call the other kind has no step for, as {@link Expr#made}
     */
    public <S extends T> Expr<S> convert(Expr<S> x) {
        for (List<Ref> pair : converts) {
            for (int i = 0; i < 2; i++) {
                if (x.has(pair.get(i))) return x.made(pair.get(1 - i), x.args(pair.get(i)));
            }
        }
        throw new Expr.Refused("it is made in a way only one kind is: change it in the Java.");
    }

    // ── how ─────────────────────────────────────────────────────────────────────────────────────────────

    /**
     * {@code x} without each {@link #after} call this edit left with no anchor: one of its anchors among {@code
     * removed}, none left, {@code coming} counted as one.
     */
    private <S> Expr<S> dropOrphans(Expr<S> x, List<Ref> removed, Ref coming) {
        Expr<S> now = x;
        for (List<Ref> fact : after) {
            Ref later = fact.getFirst();
            List<Ref> anchors = fact.subList(1, fact.size());
            if (!now.has(later) || coming != null && contains(anchors, coming)) continue;
            if (removed.stream().noneMatch(gone -> contains(anchors, gone))) continue;
            Expr<S> held = now;
            if (anchors.stream().noneMatch(held::has)) now = now.remove(later);
        }
        return now;
    }

    /** The calls {@code call} {@link #implies}. */
    private List<Ref> implied(Ref call) {
        List<Ref> all = new ArrayList<>();
        for (List<Ref> fact : implies) if (same(fact.getFirst(), call)) all.addAll(fact.subList(1, fact.size()));
        return all;
    }

    /** {@code x} with each {@link #after} call anchored on {@code call} taken off and written again after it. */
    private <S> Expr<S> moveAfter(Expr<S> x, Ref call) {
        Expr<S> now = x;
        for (List<Ref> fact : after) {
            Ref later = fact.getFirst();
            if (same(later, call) || !contains(fact.subList(1, fact.size()), call) || !now.has(later)) continue;
            List<Expr<?>> args = now.args(later);
            now = now.remove(later).add(later, args);
        }
        return now;
    }

    /** {@code x} with each call {@code call} {@link #implies} added when absent. */
    private <S> Expr<S> addImplied(Expr<S> x, Ref call) {
        Expr<S> now = x;
        for (Ref implied : implied(call)) if (!now.has(implied)) now = now.add(implied, List.of());
        return now;
    }

    /**
     * What {@code call} makes of {@code value} with {@code args}' values, any number of them. What the call throws is
     * thrown as it is; one that cannot be run here is {@link Expr.Unreadable}.
     */
    private static Object invoke(Ref call, Object value, List<? extends Expr<?>> args) {
        if (!(Ref.resolve(call) instanceof Method method) || Modifier.isStatic(method.getModifiers())) {
            throw new Expr.Unreadable("a call that is no step of a value", null);
        }
        try {
            method.trySetAccessible();
            return method.invoke(value, values(method, args));
        } catch (InvocationTargetException thrown) {
            if (thrown.getCause() instanceof RuntimeException own) throw own;
            if (thrown.getCause() instanceof Error own) throw own;
            throw new Expr.Unreadable(method.getName() + " threw " + thrown.getCause(), thrown.getCause());
        } catch (IllegalAccessException | IllegalArgumentException failed) {
            throw new Expr.Unreadable(method.getName() + " could not run: " + failed, failed);
        }
    }

    /** {@code args}' values as {@code method} takes them: a varargs method's elements gathered into one array. */
    private static Object[] values(Method method, List<? extends Expr<?>> args) {
        Object[] values = args.stream().map(Expr::value).toArray();
        if (!method.isVarArgs()) return values;
        Class<?>[] parameters = method.getParameterTypes();
        int fixed = parameters.length - 1;
        // The array itself, as Ref.check takes one.
        if (values.length == parameters.length && parameters[fixed].isAssignableFrom(args.get(fixed).type())) return values;
        Object tail = Array.newInstance(parameters[fixed].getComponentType(), values.length - fixed);
        for (int i = fixed; i < values.length; i++) Array.set(tail, i - fixed, values[i]);
        Object[] gathered = Arrays.copyOf(values, parameters.length);
        gathered[fixed] = tail;
        return gathered;
    }

    private static <T> boolean evaluatesTo(Expr<T> expr, Object wanted) {
        try {
            return Objects.equals(wanted, expr.value());
        } catch (Expr.Unreadable unread) {
            return false;
        }
    }

    /**
     * Whether {@code a} and {@code b} name one method: a method reference is a new object wherever it is written, so a
     * fact's {@code Button::hold} and an edit's are two objects naming one call.
     */
    private static boolean same(Ref a, Ref b) {
        if (a == b) return true;
        Executable one = Ref.resolve(a);
        Executable two = Ref.resolve(b);
        // A step is one call whichever class names it, Input::tried on a Button as the host reads it; a factory or a
        // constructor is its class's own, Pad.of no Slot.of.
        if (!(one instanceof Method first && two instanceof Method second) || Modifier.isStatic(first.getModifiers())
                || Modifier.isStatic(second.getModifiers())) {
            return one.equals(two);
        }
        return first.getName().equals(second.getName())
                && Arrays.equals(first.getParameterTypes(), second.getParameterTypes());
    }

    private static boolean contains(List<Ref> calls, Ref call) {
        for (Ref each : calls) if (same(each, call)) return true;
        return false;
    }

    private static List<Ref> group(int least, Ref... calls) {
        if (calls.length < least) throw new IllegalArgumentException("a fact of " + least + " calls or more");
        for (Ref call : calls) named(call);
        return List.of(calls);
    }

    private static List<Ref> headed(Ref head, Ref... rest) {
        if (rest.length == 0) throw new IllegalArgumentException("a fact names at least one other call");
        List<Ref> all = new ArrayList<>();
        all.add(named(head));
        for (Ref call : rest) all.add(named(call));
        return List.copyOf(all);
    }

    /** {@code call}, checked where the schema is built: a lambda fails the plugin's class initialisation, not an edit. */
    private static Ref named(Ref call) {
        Ref.resolve(Objects.requireNonNull(call, "call"));
        return call;
    }

    private static List<List<Ref>> with(List<List<Ref>> facts, List<Ref> fact) {
        List<List<Ref>> all = new ArrayList<>(facts);
        all.add(fact);
        return List.copyOf(all);
    }
}
