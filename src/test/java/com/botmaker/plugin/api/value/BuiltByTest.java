// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.value;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** A call the host builds by the plugin's own method or supplier, its factory being one only a run can call. */
class BuiltByTest {

    /** A test of a fact the factory asks while it is made, which an editor holding a stand-in cannot answer. */
    public record Check(Supplier<?> fact, int limit) {
        public static Check atLeast(Supplier<?> fact, int limit) {
            if (fact.get() == null) throw new IllegalStateException("no such fact");
            return new Check(fact, limit);
        }

        private static Check unasked(Supplier<?> fact, int limit) {
            if (limit < 0) throw new IllegalArgumentException("a negative limit");
            return limit == 0 ? null : new Check(fact, limit);
        }

        static Check ofText(String fact, int limit) {
            return new Check(() -> fact, limit);
        }

        static Check ofFact(Supplier<?> fact) {
            return new Check(fact, 1);
        }

        Check over(int limit) {
            return new Check(fact, limit);
        }
    }

    /** What the host holds for a reference the bot wrote: it throws when asked. */
    private static final Supplier<?> STAND_IN = () -> {
        throw new UnsupportedOperationException("never asked");
    };

    private static final DeclaredCall<Check> CHECK = ComponentType.part(Check.class)
            .<Supplier<?>, Integer, Check>writtenAs(Check::atLeast, Check::fact, Check::limit)
            .builtBy((Ref.Of2<Supplier<?>, Integer, Check>) Check::unasked);

    @Test
    void aCallIsBuiltByThePluginsPrivateMethodAndStillWrittenByItsFactory() {
        Check check = new Check(STAND_IN, 5);

        assertEquals(check, CHECK.build(CHECK.components(check)), "the factory, which asks the fact, never ran");
        assertEquals("atLeast", CHECK.factory().getName());
        assertEquals(List.of(Supplier.class, int.class), CHECK.componentTypes());
    }

    @Test
    void aNullAThrowOrOtherPartsAreNotThisCall() {
        assertNull(CHECK.build(List.of(STAND_IN, 0)), "the builder answers null");
        assertNull(CHECK.build(List.of(STAND_IN, -1)), "the builder throws");
        assertNull(CHECK.build(List.of("Progress::gold", 5)), "a part of another type");
        assertNull(CHECK.build(List.of(STAND_IN)), "too few");
    }

    @Test
    void aBuilderThatDoesNotTakeTheFactorysPartsIsRefusedWhereItIsDeclared() {
        DeclaredCall<Check> call = ComponentType.part(Check.class)
                .<Supplier<?>, Integer, Check>writtenAs(Check::atLeast, Check::fact, Check::limit);

        assertThrows(IllegalArgumentException.class,
                () -> call.builtBy((Ref.Of1<Supplier<?>, Check>) Check::ofFact), "another count");
        assertThrows(IllegalArgumentException.class,
                () -> call.builtBy((Ref.Of2<String, Integer, Check>) Check::ofText), "another type");
        assertThrows(IllegalArgumentException.class,
                () -> call.builtBy((Ref.Of2<Check, Integer, Check>) Check::over), "an instance method");
        assertThrows(IllegalArgumentException.class,
                () -> call.builtBy((Ref.Of2<Supplier<?>, Integer, Check>) (fact, limit) -> null), "a lambda");
        assertThrows(IllegalArgumentException.class, () -> call.builtBy(null));
        assertThrows(IllegalArgumentException.class, () -> call.builtAs(() -> null), "a call with parts");
    }

    /** A call with no parts, built as the value the plugin names rather than by calling the factory. */
    public record Here(String where) {
        public static Here current() {
            throw new IllegalStateException("only a running bot knows");
        }
    }

    @Test
    void aCallWithNoPartsIsBuiltAsItsSupplier() {
        DeclaredCall<Here> here = ComponentType.part(Here.class).writtenAs(Here::current)
                .builtAs(() -> new Here("ambient"));

        assertEquals(new Here("ambient"), here.build(List.of()));
        assertNull(here.build(List.of(1)));
        assertEquals(List.of(), here.components(new Here("ambient")));
    }
}
