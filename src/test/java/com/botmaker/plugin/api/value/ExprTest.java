// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.value;

import com.botmaker.plugin.api.value.ExprFixtures.Do;
import com.botmaker.plugin.api.value.ExprFixtures.FakeExpr;
import com.botmaker.plugin.api.value.ExprFixtures.Goal;
import com.botmaker.plugin.api.value.ExprFixtures.Picture;
import com.botmaker.plugin.api.value.ExprFixtures.State;
import com.botmaker.plugin.api.value.ExprFixtures.Step;
import com.botmaker.plugin.api.value.ExprFixtures.Tree;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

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

    @Test
    void removeOfAnAbsentCallIsTheHostsToAnswer() {
        Expr<Tree> tree = Expr.call(Tree::new, Expr.of("menu"));
        assertFalse(tree.has(Tree::dragged));
        assertEquals(List.of("call", "remove"), operations(tree.remove(Tree::dragged)));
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
