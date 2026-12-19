// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.catalog;

import com.botmaker.plugin.api.DeclaredPlugin;
import com.botmaker.plugin.api.PaletteHolder;
import com.botmaker.plugin.api.StudioPlugin;
import com.botmaker.plugin.api.catalog.PaletteCatalogTest.Launcher;
import com.botmaker.plugin.api.catalog.PaletteCatalogTest.Pointer;
import com.botmaker.plugin.api.catalog.PaletteCatalogTest.Secret;
import com.botmaker.plugin.api.catalog.PaletteCatalogTest.Widget;
import com.botmaker.plugin.api.palette.PaletteSteps;
import com.botmaker.plugin.api.value.Ref;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The steps themselves: what they keep for the host, and what they refuse. */
class PaletteStepsTest {

    /** {@link PaletteCatalogTest}'s demo, with Launcher offered and its entry point. */
    static PaletteSteps demo() {
        return PaletteCatalogTest.demoSteps()
                .offer(Launcher.class, Category.of("demo", "Demo"))
                .entryPoint((Ref.Void1<String>) Launcher::start);
    }

    @Test
    void aTracedHostReadsTheScreenAndUntracedMarks() throws Exception {
        PaletteSteps steps = PaletteSteps.of()
                .readsScreen((Ref.Void1<Secret>) Pointer::secret)
                .untraced((Ref.Void0) Widget::zoom, (Ref.Void1<Integer>) Widget::apply);
        MemberId secret = MemberId.of(Pointer.class.getMethod("secret", Secret.class));
        MemberId zoom = MemberId.of(Widget.class.getMethod("zoom"));
        assertEquals(Set.of(secret), steps.readsScreen());
        assertTrue(steps.readsScreen(secret));
        assertEquals(2, steps.untraced().size());
        assertTrue(steps.untraced(zoom));
        assertFalse(steps.untraced(secret));
        assertFalse(steps.isEmpty());
    }

    @Test
    void aStepContradictingAnotherThrows() {
        PaletteSteps hidden = PaletteSteps.of().hidden((Ref.Void0) Widget::reset);
        assertThrows(IllegalStateException.class, () -> hidden.label((Ref.Void0) Widget::reset, "Reset"));
        assertThrows(IllegalStateException.class,
                () -> PaletteSteps.of().label((Ref.Void0) Widget::reset, "Reset").hidden((Ref.Void0) Widget::reset));
        assertThrows(IllegalStateException.class, () -> PaletteSteps.of()
                .label((Ref.Void0) Widget::reset, "Reset").label((Ref.Void0) Widget::reset, "Start over"));
        assertThrows(IllegalStateException.class, () -> PaletteSteps.of()
                .byDefault((Ref.Void2<Integer, Integer>) Widget::click)
                .byDefault((Ref.Void1<String>) Widget::click));
        assertThrows(IllegalStateException.class, () -> PaletteSteps.of()
                .offer(Widget.class, Category.of("demo")).offer(Widget.class, Category.of("other")));
    }

    @Test
    void aFillIsTheFactoryAndItsLabel() {
        PaletteSteps steps = PaletteSteps.of().fills(PaletteStepsTest::made, "").fills(PaletteStepsTest::other, "Other");
        assertEquals(List.of("made: Made", "other: Other"), steps.fills().stream()
                .map(f -> f.call().getName() + ": " + f.label()).toList());
    }

    public record Made() {
    }

    public static Made made() {
        return new Made();
    }

    public static String other() {
        return "";
    }

    public static final class Holder implements PaletteHolder {
        @Override
        public PaletteSteps palette() {
            return demo();
        }
    }

    @Test
    void aPluginsPaletteStepIsItsCatalog() {
        StudioPlugin plugin = new DeclaredPlugin(StudioPlugin.declare().palette(Holder.class)) {};
        assertEquals(PaletteCatalog.of(demo()).facades(), plugin.catalog().facades());
        assertEquals(List.of(), plugin.catalog().problems());
        assertTrue(plugin.catalog().facade(Launcher.class).orElseThrow().entryPoint("start"));
        assertEquals(3, plugin.palette().offers().size());
        assertTrue(new DeclaredPlugin(StudioPlugin.declare()) {}.palette().isEmpty());
        assertThrows(IllegalStateException.class, () -> StudioPlugin.declare().palette(Holder.class)
                .palette(Holder.class));
    }

    public static final class Contradicting implements PaletteHolder {
        @Override
        public PaletteSteps palette() {
            return PaletteSteps.of().hidden((Ref.Void0) Widget::reset).label((Ref.Void0) Widget::reset, "Reset");
        }
    }

    @Test
    void aPaletteThatThrowsIsTheCatalogsProblem() {
        PaletteCatalog catalog = new DeclaredPlugin(StudioPlugin.declare().palette(Contradicting.class)) {}.catalog();
        assertEquals(List.of(), catalog.facades());
        assertEquals(1, catalog.problems().size());
        assertTrue(catalog.problems().getFirst().contains(Contradicting.class.getName()), catalog.problems().getFirst());
    }
}
