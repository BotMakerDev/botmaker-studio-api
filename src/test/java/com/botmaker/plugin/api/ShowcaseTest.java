// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api;

import com.botmaker.plugin.api.source.ManagedMethod;
import com.botmaker.plugin.api.source.ManagedValue;
import com.botmaker.plugin.api.source.PluginValues.Member;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShowcaseTest {

    static final ManagedMethod<String> NOTE = ManagedValue.method(DeclaredPluginTest.NoteValue.Id.NOTE)
            .in(DeclaredPluginTest.NoteValue.Holder.NOTES).holds(String.class, "").because("Mine.");

    /** Never asked here: no host builds expressions in this module's tests, and a step asks nothing. */
    static final Showcase.Built<String> UNASKED = services -> {
        throw new AssertionError("a showcase step asked its expression");
    };

    static final class First implements ShowcaseHolder {
        @Override
        public Showcase showcase() {
            return Showcase.of().resources("/showcase/").value(NOTE, UNASKED)
                    .constant(NOTE, Member.of("HOME", "camp"), UNASKED);
        }
    }

    static final class Second implements ShowcaseHolder {
        @Override
        public Showcase showcase() {
            return Showcase.of().group(NOTE, "HOME", UNASKED).sample(String.class, UNASKED);
        }
    }

    static final class Nothing implements ShowcaseHolder {
        @Override
        public Showcase showcase() {
            return null;
        }
    }

    static final class Throws implements ShowcaseHolder {
        @Override
        public Showcase showcase() {
            throw new IllegalStateException("broken");
        }
    }

    @Test
    void theDeclarationReadsBackEachStepInTheOrderTheHoldersNamedThem() {
        StudioPlugin plugin = new DeclaredPlugin(StudioPlugin.declare().showcase(First.class)
                .showcase(Nothing.class, Second.class)) {};

        List<Showcase.Step> steps = plugin.showcase().steps();

        assertEquals(5, steps.size());
        assertEquals("showcase", assertInstanceOf(Showcase.Resources.class, steps.get(0)).folder());
        assertSame(NOTE, assertInstanceOf(Showcase.Value.class, steps.get(1)).value());
        assertEquals(Member.of("HOME", "camp"), assertInstanceOf(Showcase.Constant.class, steps.get(2)).member());
        assertEquals("HOME", assertInstanceOf(Showcase.Group.class, steps.get(3)).name());
        assertEquals(String.class, assertInstanceOf(Showcase.Sample.class, steps.get(4)).type());
    }

    @Test
    void noStepIsAnEmptyShowcaseAndEachStepAnswersACopy() {
        assertTrue(new DeclaredPlugin(StudioPlugin.declare()) {}.showcase().isEmpty());
        Showcase none = Showcase.of();
        Showcase one = none.resources("pictures");
        assertTrue(none.isEmpty());
        assertEquals(1, one.steps().size());
        assertThrows(IllegalArgumentException.class, () -> none.resources(" "));
        assertThrows(IllegalArgumentException.class, () -> none.resources("//"));
        assertThrows(IllegalArgumentException.class, () -> none.group(NOTE, "", UNASKED));
        assertThrows(NullPointerException.class, () -> none.sample(String.class, null));
    }

    @Test
    void aHolderWhoseShowcaseThrowsReachesTheHostWhichLeavesItOut() {
        StudioPlugin plugin = new DeclaredPlugin(StudioPlugin.declare().showcase(Throws.class)) {};

        IllegalStateException refused = assertThrows(IllegalStateException.class, plugin::showcase);

        assertEquals("broken", refused.getMessage());
    }
}
