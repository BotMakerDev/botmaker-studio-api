// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.value;

import com.botmaker.bot.params.Params;
import com.botmaker.plugin.api.value.ExprFixtures.Condition;
import com.botmaker.plugin.api.value.ExprFixtures.Do;
import com.botmaker.plugin.api.value.ExprFixtures.FakeExpr;
import com.botmaker.plugin.api.value.ExprFixtures.Goal;
import com.botmaker.plugin.api.value.ExprFixtures.Need;
import com.botmaker.plugin.api.value.ExprFixtures.Picture;
import com.botmaker.plugin.api.value.ExprFixtures.State;
import com.botmaker.plugin.api.value.ExprFixtures.Step;
import com.botmaker.plugin.api.value.ExprFixtures.Tree;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The typed forms as a plugin writes them: each compiles and reaches the base form with the right method and arguments. */
class ExprTest {

    private static final Ref.Of2<Do, Goal[], Do> SERVES = Do::serves;

    private static List<String> operations(Expr<?> expr) {
        return ((FakeExpr<?>) expr).steps().stream().map(Step::operation).toList();
    }

    @Test
    void typedFormsReachTheBaseForms() {
        Expr<Integer> five = Expr.of(5);
        Expr<Tree> tree = Expr.call(Tree::new, Expr.of("menu"))
                .add(Tree::dragged)
                .set(Tree::wheel, five);

        assertEquals(List.of("call", "add", "set"), operations(tree));
        Step set = ((FakeExpr<Tree>) tree).steps().get(2);
        assertEquals("wheel", set.method().getName());
        assertEquals(List.of(five), set.args());
        assertTrue(tree.has(Tree::dragged));
        assertEquals(Optional.of(five), tree.arg(Tree::wheel));
    }

    @Test
    void varargsAndOverloadsPickedByTheirArguments() {
        Expr<Goal> a = Expr.of(new Goal());
        Expr<Do> press = Expr.call(Do::press, Expr.of(new Picture()))
                .add(Do::serves, List.of(a, a))
                .add(Do::needs, List.of(a))
                .add(Do::between, Expr.of(1), Expr.of(2), Expr.of(State.ON));

        assertTrue(press.has(SERVES));
        assertEquals(List.of(a, a), press.args(SERVES));
        assertArrayEquals(new Class<?>[]{Goal[].class},
                ((FakeExpr<Do>) press).steps().get(2).method().getParameterTypes());
    }

    @Test
    void aListGoesThroughTheHost() {
        Expr<Goal> a = Expr.of(new Goal());
        Expr<List<Goal>> goals = Expr.list(List.of(a, a));
        assertEquals(List.class, goals.type());
        assertEquals(List.of(a, a), goals.elements());
        assertEquals(List.of(), a.elements());
    }

    @Test
    void typedConstantTakesTheListForm() {
        Expr<Goal> a = Expr.of(new Goal());
        Expr<Do> press = Expr.call(Do::press, Expr.of(new Picture())).add(SERVES, List.of(a, a)).set(SERVES, List.of(a));
        assertEquals(List.of("call", "add", "set"), operations(press));
    }

    @Test
    void argOfAVarargsCallRefused() {
        Expr<Do> press = Expr.call(Do::press, Expr.of(new Picture()));
        var refused = assertThrows(IllegalArgumentException.class, () -> press.arg(SERVES));
        assertTrue(refused.getMessage().contains("args"), refused.getMessage());
    }

    @Test
    void varargsGivenOneByOneIsALambdaRefusedWithAdvice() {
        Expr<Goal> a = Expr.of(new Goal());
        Expr<Do> press = Expr.call(Do::press, Expr.of(new Picture()));
        var refused = assertThrows(IllegalArgumentException.class, () -> press.add(Do::serves, a, a));
        assertTrue(refused.getMessage().contains("give them as one List"), refused.getMessage());
    }

    /** A parameter is written as its reference, so it fits a Params.Of argument as well as its value's type. */
    @Test
    void aParameterFitsAParamsOfArgument() {
        Ref.Of2<Params.Of<Object, Integer>, Integer, Condition> atLeast = Need::atLeast;

        Expr<Condition> need = Expr.call(atLeast, List.of(ExprFixtures.parameter(), Expr.of(100)));

        assertEquals(List.of("call"), operations(need));
        var refused = assertThrows(IllegalArgumentException.class,
                () -> Expr.call(atLeast, List.of(Expr.of(5), Expr.of(100))));
        assertTrue(refused.getMessage().contains("argument 1 is a Integer"), refused.getMessage());
    }

    /** {@code Need.when(fact).isUnset()}: a call answering another type, after the expression. */
    @Test
    void thenAddsACallAnsweringAnotherType() {
        Expr<ExprFixtures.When> when = Expr.of(new ExprFixtures.When());

        Expr<Condition> unset = when.then(ExprFixtures.When::isUnset);
        Expr<Condition> above = when.then(ExprFixtures.When::above, Expr.of(5));

        assertEquals(Condition.class, unset.type());
        assertEquals("then", ((FakeExpr<?>) unset).steps().getLast().operation());
        assertEquals(List.of(Expr.of(5)), ((FakeExpr<?>) above).steps().getLast().args());
        assertThrows(IllegalArgumentException.class,
                () -> when.then((Ref) (Ref.Of1<Object, String>) Object::toString, List.of(Expr.of(1))));
    }

    /** {@code () -> body}, a supplier written around an expression, goes through the host. */
    @Test
    void aSupplierWrapsItsBody() {
        Expr<Goal> goal = Expr.of(new Goal());

        Expr<Supplier<Goal>> supplied = Expr.supplier(goal);

        assertEquals(Supplier.class, supplied.type());
        assertEquals(List.of(goal), ((FakeExpr<?>) supplied).steps().getFirst().args());
        assertThrows(IllegalArgumentException.class, () -> Expr.supplier(null));
    }

    @Test
    void removeOfAnAbsentCallIsTheHostsToAnswer() {
        Expr<Tree> tree = Expr.call(Tree::new, Expr.of("menu"));
        assertFalse(tree.has(Tree::dragged));
        assertEquals(List.of("call", "remove"), operations(tree.remove(Tree::dragged)));
    }

    @Test
    void editsMadeOfTheBaseForms() {
        Ref.Of1<Tree, Tree> dragged = Tree::dragged;
        Ref.Of2<Tree, Integer, Tree> wheel = Tree::wheel;
        Expr<Tree> tree = Expr.call(Tree::new, Expr.of("menu"));

        assertEquals(List.of("call", "remove", "remove"), operations(tree.removeAll(List.of(dragged, wheel))));
        assertEquals(List.of("call", "add"), operations(tree.ensure(Tree::dragged)));
        Expr<Tree> had = tree.add(Tree::dragged);
        assertEquals(had, had.ensure(Tree::dragged));
        assertEquals(List.of("call", "remove"), operations(tree.setOrRemove(Tree::wheel, null)));
        assertEquals(List.of("call", "set"), operations(tree.setOrRemove(Tree::wheel, Expr.of(3))));
    }

    @Test
    void removeWhenReadsTheArgument() {
        Expr<Tree> wheeled = Expr.call(Tree::new, Expr.of("menu")).add(Tree::wheel, Expr.of(5));

        assertEquals(List.of("call", "add", "remove"), operations(wheeled.removeWhen(Tree::wheel, n -> n > 3)));
        assertEquals(wheeled, wheeled.removeWhen(Tree::wheel, n -> n < 3));
        Expr<Tree> bare = Expr.call(Tree::new, Expr.of("menu"));
        assertEquals(bare, bare.removeWhen(Tree::wheel, n -> true));
    }

    @Test
    void editedKeepsTheTidyFormOnlyWhenItGivesTheValue() {
        Expr<String> was = new FakeExpr<>(String.class, "a", List.of());
        Expr<String> tidy = new FakeExpr<>(String.class, "b", List.of());
        Expr<String> wrong = new FakeExpr<>(String.class, "c", List.of());
        Expr<String> appended = new FakeExpr<>(String.class, "b", List.of(new Step("add", null, List.of())));

        assertEquals(tidy, was.edited(s -> "b", x -> tidy, x -> appended));
        assertEquals(appended, was.edited(s -> "b", x -> wrong, x -> appended));
        var refused = assertThrows(Expr.Refused.class, () -> was.edited(s -> "b", x -> wrong, null));
        assertTrue(refused.getMessage().contains("change it in the Java"));
    }

    @Test
    void asChecksTheKind() {
        Expr<Object> text = new FakeExpr<>(Object.class, "ok", List.of());

        assertEquals(String.class, text.as(String.class).type());
        assertThrows(IllegalArgumentException.class, () -> text.as(Integer.class));
    }

    @Test
    void ofNullRefused() {
        var refused = assertThrows(IllegalArgumentException.class, () -> Expr.of(null));
        assertTrue(refused.getMessage().contains("a value is needed"));
    }

    @Test
    void callChecksItsArguments() {
        Ref.Of1<Picture, Do> press = Do::press;
        var refused = assertThrows(IllegalArgumentException.class, () -> Expr.call(press, List.of(Expr.of("ok"))));
        assertEquals("Do.press takes (Picture); argument 1 is a String", refused.getMessage());
    }
}
