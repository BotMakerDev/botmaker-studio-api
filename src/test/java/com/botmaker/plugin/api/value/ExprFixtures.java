// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.value;

import com.botmaker.bot.params.Params;

import java.lang.reflect.Executable;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/** Plugin-like types and a host that records what the typed forms hand it, for {@link RefTest} and {@link ExprTest}. */
public final class ExprFixtures {

    private ExprFixtures() {
    }

    public static final class Picture {
    }

    public enum State { ON, OFF }

    public static final class Look {
        public static Look of(Picture picture, State state) {
            return new Look();
        }
    }

    public static final class Goal {
    }

    public static final class Condition {
    }

    /** A need on a fact, which a bot names by its reference, {@code Progress::gold}. */
    public static final class Need {
        public static Condition atLeast(Params.Of<Object, Integer> fact, Integer limit) {
            return new Condition();
        }

        public static When when(Params.Of<Object, Integer> fact) {
            return new When();
        }
    }

    /** What {@code Need.when} answers, a builder whose calls answer a {@link Condition}. */
    public static final class When {
        public Condition isUnset() {
            return new Condition();
        }

        public Condition above(Integer limit) {
            return new Condition();
        }
    }

    /** The parameter a host lists, {@code Progress › gold}: an int, written as its reference. */
    public static Expr<Integer> parameter() {
        return new FakeExpr<>(Integer.class, null, List.of(new Step("parameter", null, List.of())));
    }

    /** A supertype whose step a subtype overrides answering itself, as the SDK's {@code Input.tried()}. */
    public interface Input {
        Input tried();
    }

    public static final class Button implements Input {
        @Override
        public Button tried() {
            return this;
        }
    }

    public static final class Tree {
        public Tree(String name) {
        }

        public Tree dragged() {
            return this;
        }

        public Tree wheel(int notches) {
            return this;
        }

        @Override
        public String toString() {
            return "tree";
        }

        Tree hidden() {
            return this;
        }
    }

    public static final class Do {
        public static Do press(Picture picture) {
            return new Do();
        }

        public Do first() {
            return this;
        }

        public Do serves(Goal... goals) {
            return this;
        }

        public Do needs(Goal... goals) {
            return this;
        }

        public Do needs(Condition... conditions) {
            return this;
        }

        public Do between(int from, int to, State state) {
            return this;
        }
    }

    /** One step a fake expression was given: its operation, the method, the arguments. */
    public record Step(String operation, Executable method, List<Expr<?>> args) {
    }

    /** An expression that records each base call; {@code of} and {@code call} build one through {@link FakeHost}. */
    public record FakeExpr<T>(Class<T> type, T plain, List<Step> steps) implements Expr<T> {

        @Override
        public T value() {
            return plain;
        }

        @Override
        public Optional<String> label() {
            return Optional.empty();
        }

        @Override
        public boolean kept() {
            return false;
        }

        @Override
        public boolean parameter() {
            return steps.stream().anyMatch(s -> s.operation().equals("parameter"));
        }

        @Override
        public List<Expr<?>> elements() {
            return steps.stream().filter(s -> s.operation().equals("list")).findFirst().map(Step::args)
                    .orElse(List.of());
        }

        @Override
        public boolean has(Ref call) {
            Executable target = Ref.step(call, type);
            return steps.stream().anyMatch(s -> s.method().equals(target));
        }

        @Override
        public List<Expr<?>> args(Ref call) {
            Executable target = Ref.step(call, type);
            return steps.stream().filter(s -> s.method().equals(target)).findFirst().map(Step::args).orElse(List.of());
        }

        @Override
        public Expr<T> add(Ref call, List<? extends Expr<?>> args) {
            return with(new Step("add", Ref.step(call, type), List.copyOf(args)));
        }

        @Override
        public Expr<T> set(Ref call, List<? extends Expr<?>> args) {
            return with(new Step("set", Ref.step(call, type), List.copyOf(args)));
        }

        @Override
        public Expr<T> remove(Ref call) {
            List<Step> more = new ArrayList<>(steps);
            more.add(new Step("remove", Ref.step(call, type), List.of()));
            return new FakeExpr<>(type, plain, List.copyOf(more));
        }

        @Override
        public Expr<T> made(Ref factory, List<? extends Expr<?>> args) {
            return with(new Step("made", Ref.callable(factory), List.copyOf(args)));
        }

        @Override
        @SuppressWarnings("unchecked")
        public <R> Expr<R> then(Ref call, List<? extends Expr<?>> args) {
            Method target = Ref.then(call, type);
            Ref.check(target, args);
            List<Step> more = new ArrayList<>(steps);
            more.add(new Step("then", target, List.copyOf(args)));
            return new FakeExpr<>((Class<R>) target.getReturnType(), null, List.copyOf(more));
        }

        @Override
        @SuppressWarnings("unchecked")
        public <S> Expr<S> as(Class<S> kind) {
            if (!kind.isAssignableFrom(type) && !kind.isInstance(plain)) {
                throw new IllegalArgumentException("no " + kind.getSimpleName());
            }
            return new FakeExpr<>(kind, (S) plain, steps);
        }

        private Expr<T> with(Step step) {
            Ref.check(step.method(), step.args());
            List<Step> more = new ArrayList<>(steps);
            more.add(step);
            return new FakeExpr<>(type, plain, List.copyOf(more));
        }
    }

    /** Registered in the test resources' {@code META-INF/services}. */
    public static final class FakeHost implements Expr.Host {

        @Override
        @SuppressWarnings("unchecked")
        public <T> Expr<T> of(T plain) {
            return new FakeExpr<>((Class<T>) plain.getClass(), plain, List.of());
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T> Expr<T> call(Executable factory, List<Expr<?>> args) {
            Class<T> type = (Class<T>) (factory instanceof Method m ? m.getReturnType()
                    : factory.getDeclaringClass());
            return new FakeExpr<>(type, null, List.of(new Step("call", factory, args)));
        }

        @Override
        @SuppressWarnings({"unchecked", "rawtypes"})
        public <E> Expr<List<E>> list(List<Expr<?>> elements) {
            return new FakeExpr<>((Class<List<E>>) (Class) List.class, null,
                    List.of(new Step("list", null, List.copyOf(elements))));
        }

        @Override
        @SuppressWarnings({"unchecked", "rawtypes"})
        public <T> Expr<Supplier<T>> supplier(Expr<? extends T> body) {
            return new FakeExpr<>((Class<Supplier<T>>) (Class) Supplier.class, null,
                    List.of(new Step("supplier", null, List.of(body))));
        }
    }
}
