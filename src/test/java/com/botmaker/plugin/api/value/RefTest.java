// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.value;

import com.botmaker.plugin.api.value.ExprFixtures.Button;
import com.botmaker.plugin.api.value.ExprFixtures.Condition;
import com.botmaker.plugin.api.value.ExprFixtures.Input;
import com.botmaker.plugin.api.value.ExprFixtures.Do;
import com.botmaker.plugin.api.value.ExprFixtures.Goal;
import com.botmaker.plugin.api.value.ExprFixtures.Look;
import com.botmaker.plugin.api.value.ExprFixtures.Picture;
import com.botmaker.plugin.api.value.ExprFixtures.State;
import com.botmaker.plugin.api.value.ExprFixtures.Tree;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Executable;
import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RefTest {

    @Test
    void stepNamesTheMethod() throws NoSuchMethodException {
        Ref.Of1<Tree, Tree> dragged = Tree::dragged;
        assertEquals(Tree.class.getMethod("dragged"), Ref.step(dragged, Tree.class));
    }

    @Test
    void constructorIsCallable() {
        Ref.Of1<String, Tree> create = Tree::new;
        assertInstanceOf(Constructor.class, Ref.callable(create));
    }

    @Test
    void lambdaRefusedWithAdvice() {
        Ref.Of1<Tree, Tree> lambda = t -> t.dragged();
        var refused = assertThrows(IllegalArgumentException.class, () -> Ref.step(lambda, Tree.class));
        assertTrue(refused.getMessage().contains("method reference (Owner::method)"), refused.getMessage());
    }

    @Test
    void notPublicRefused() {
        Ref.Of1<Tree, Tree> hidden = Tree::hidden;
        var refused = assertThrows(IllegalArgumentException.class, () -> Ref.callable(hidden));
        assertTrue(refused.getMessage().startsWith("Tree.hidden is not public"), refused.getMessage());
    }

    /** A supertype's step, overridden answering the subtype: the bot's {@code .tried()} on a Button. */
    @Test
    void supertypeStepOverriddenIsTheSubtypesStep() throws NoSuchMethodException {
        Ref.Of1<Input, Input> tried = Input::tried;
        assertEquals(Button.class.getMethod("tried"), Ref.step(tried, Button.class));
        assertEquals(Input.class.getMethod("tried"), Ref.step(tried, Input.class));
    }

    @Test
    void methodNotAnsweringTheTypeIsNoStep() {
        Ref.Of1<Tree, String> text = Tree::toString;
        var refused = assertThrows(IllegalArgumentException.class, () -> Ref.step(text, Tree.class));
        assertTrue(refused.getMessage().startsWith("Tree.toString is no step of a Tree"), refused.getMessage());
    }

    /** Review focus 4: javac picks the overload from the typed constant; the descriptor carries it. */
    @Test
    void overload() throws NoSuchMethodException {
        Ref.Of2<Do, Goal[], Do> goals = Do::needs;
        Ref.Of2<Do, Condition[], Do> conditions = Do::needs;
        assertEquals(Do.class.getMethod("needs", Goal[].class), Ref.step(goals, Do.class));
        assertEquals(Do.class.getMethod("needs", Condition[].class), Ref.step(conditions, Do.class));
    }

    @Test
    void checkNamesTheWrongArgument() {
        Ref.Of2<Picture, State, Look> of = Look::of;
        Executable target = Ref.callable(of);
        var refused = assertThrows(IllegalArgumentException.class,
                () -> Ref.check(target, List.of(Expr.of(new Picture()), Expr.of("x"))));
        assertEquals("Look.of takes (Picture, State); argument 2 is a String", refused.getMessage());
    }

    @Test
    void checkCountsArguments() {
        Ref.Of2<Picture, State, Look> of = Look::of;
        var refused = assertThrows(IllegalArgumentException.class,
                () -> Ref.check(Ref.callable(of), List.of(Expr.of(new Picture()))));
        assertEquals("Look.of takes (Picture, State); 1 argument given", refused.getMessage());
    }

    @Test
    void varargsTakesElementsOrOneArray() {
        Ref.Of2<Do, Goal[], Do> serves = Do::serves;
        Method target = Ref.step(serves, Do.class);
        assertDoesNotThrow(() -> Ref.check(target, List.of(Expr.of(new Goal()), Expr.of(new Goal()))));
        assertDoesNotThrow(() -> Ref.check(target, List.of(Expr.of(new Goal[]{new Goal()}))));
        assertDoesNotThrow(() -> Ref.check(target, List.of()));
        var refused = assertThrows(IllegalArgumentException.class,
                () -> Ref.check(target, List.of(Expr.of(new Goal()), Expr.of(new Condition()))));
        assertEquals("Do.serves takes (Goal[]); argument 2 is a Condition", refused.getMessage());
    }

    /** As the typed forms' {@code Expr<? extends Double>}: an {@code Expr<Integer>} does not fill a {@code double}. */
    @Test
    void noPrimitiveWidening() throws NoSuchMethodException {
        Method abs = Math.class.getMethod("abs", double.class);
        var refused = assertThrows(IllegalArgumentException.class, () -> Ref.check(abs, List.of(Expr.of(5))));
        assertEquals("Math.abs takes (double); argument 1 is a Integer", refused.getMessage());
    }

    @Test
    void publicNestedInAHiddenClassRefused() {
        Ref.Of0<Hidden.Inner> create = Hidden.Inner::new;
        var refused = assertThrows(IllegalArgumentException.class, () -> Ref.callable(create));
        assertTrue(refused.getMessage().contains("is not public"), refused.getMessage());
    }

    static final class Hidden {
        public static final class Inner {
            public Inner() {
            }
        }
    }

    @Test
    void primitiveTakesItsBox() {
        Ref.Of2<Tree, Integer, Tree> wheel = Tree::wheel;
        assertDoesNotThrow(() -> Ref.check(Ref.step(wheel, Tree.class), List.of(Expr.of(5))));
    }
}
