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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A palette declared by steps catalogues exactly what the annotations on the same classes did, until every plugin
 * declares its palette so (plugin engine plan, phase 4) and the annotations go.
 */
class PaletteStepsTest {

    /** What {@link PaletteCatalogTest}'s annotations on Widget, Pointer and Launcher say, as steps. */
    static PaletteSteps demo() {
        return PaletteSteps.of()
                .offer(Widget.class, Category.of("demo", "Demo"), "🧪", "")
                .offer(Pointer.class, Category.of("demo"))
                .offer(Launcher.class, Category.of("demo", "Demo"))
                .byDefault((Ref.Void2<Integer, Integer>) Widget::click)
                .hidden((Ref.Void0) Widget::reset, "plumbing")
                .label((Ref.Void1<String[]>) Widget::findAny, "Find any of…")
                .hidden((Ref.Void1<Secret>) Pointer::secret, "plumbing")
                .entryPoint((Ref.Void1<String>) Launcher::start);
    }

    @Test
    void aDeclaredPaletteGivesTheAnnotatedCatalog() {
        PaletteCatalog annotated = PaletteCatalog.of(Widget.class, Pointer.class, Launcher.class);
        PaletteCatalog declared = PaletteCatalog.of(demo());
        assertEquals(List.of(), annotated.problems());
        assertEquals(List.of(), declared.problems());
        assertEquals(annotated.facades(), declared.facades());
        assertTrue(declared.facade(Launcher.class).orElseThrow().entryPoint("start"));
        assertEquals("Find any of…", declared.facade(Widget.class).orElseThrow().member("findAny").orElseThrow()
                .displayLabel());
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
