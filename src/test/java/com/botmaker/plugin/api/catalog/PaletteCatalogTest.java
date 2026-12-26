// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.catalog;

import com.botmaker.plugin.api.palette.PaletteSteps;
import com.botmaker.plugin.api.value.Ref;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The claims {@link PaletteCatalog#of(PaletteSteps)} rests on. Two matter more than the rest and are the reason
 * this file exists at all:
 *
 * <ul>
 *   <li><b>member order is source order</b>, which the reflective API does not report and
 *       {@link SourceOrder} recovers from the class file;
 *   <li><b>a malformed catalog degrades</b>. Every check reports into {@link PaletteCatalog#problems()} and
 *       builds the rest, because this runs while a project is opening.
 * </ul>
 */
class PaletteCatalogTest {

    @SuppressWarnings("unused")
    static final class Widget {

        // Deliberately not alphabetical: zoom, apply, click — the order the menu must show.
        public static void zoom() {
        }

        public static void apply(int times) {
        }

        public static void click(int x, int y) {
        }

        public static void click(String target) {
        }

        public static void reset() {
        }

        public static void findAny(String... names) {
        }

        @Override
        public String toString() {
            return "Widget";
        }
    }

    /** Offered; what it takes and returns is catalogued with it, except through a hidden member. */
    @SuppressWarnings("unused")
    static final class Pointer {

        public static void move(Coordinate to) {
        }

        public static List<Step> path() {
            return List.of();
        }

        public static void secret(Secret s) {
        }
    }

    /** Reached from {@code Pointer.move}. */
    public record Coordinate(int x, int y) {
    }

    /** Reached from {@code Pointer.path}'s type argument; reaches {@link Coordinate} again. */
    public record Step(Coordinate at) {
    }

    /** Reached only through a hidden member, so never catalogued. */
    public static final class Secret {
    }

    static final class Disagrees {
    }

    @SuppressWarnings("unused")
    static final class Launcher {

        public static void start(String name) {
        }

        public static void start() {
        }

        public static void stop() {
        }
    }

    /** Widget and Pointer offered, with a lead, a hidden name each and a label. */
    static PaletteSteps demoSteps() {
        return PaletteSteps.of()
                .offer(Widget.class, Category.of("demo", "Demo"), "🧪", "")
                .offer(Pointer.class, Category.of("demo"))
                .byDefault((Ref.Void2<Integer, Integer>) Widget::click)
                .hidden((Ref.Void0) Widget::reset, "plumbing")
                .label((Ref.Void1<String[]>) Widget::findAny, "Find any of…")
                .hidden((Ref.Void1<Secret>) Pointer::secret, "plumbing");
    }

    private static PaletteCatalog demo() {
        return PaletteCatalog.of(demoSteps());
    }

    private static List<String> names(List<FacadeEntry> entries) {
        return entries.stream().map(FacadeEntry::simpleName).toList();
    }

    @Test
    void anEntryPointIsOfferedAndKnownByItsName() {
        FacadeEntry launcher = PaletteCatalog.of(PaletteSteps.of()
                        .offer(Launcher.class, Category.of("demo", "Demo"))
                        .entryPoint((Ref.Void1<String>) Launcher::start))
                .facade(Launcher.class).orElseThrow();
        assertTrue(launcher.offers("start"), "an entry point is offered, in main");
        assertTrue(launcher.entryPoint("start"), "one named overload marks the name");
        assertFalse(launcher.entryPoint("stop"));
        assertFalse(launcher.entryPoint("nothing"));
    }

    /** Alphabetical, reached types included — an {@code order} element ranked them until 2026-09-30. */
    @Test
    void catalogsAlphabeticallyAndReadsTheSteps() {
        PaletteCatalog catalog = demo();
        assertEquals(List.of(), catalog.problems());
        assertEquals(List.of("Coordinate", "Pointer", "Step", "Widget"), names(catalog.facades()));

        FacadeEntry widget = catalog.facade(Widget.class).orElseThrow();
        assertEquals("Demo", widget.category().label());
        assertEquals("🧪", widget.icon());
        assertTrue(widget.offered());
        assertEquals("Demo", catalog.facade(Pointer.class).orElseThrow().category().label(),
                "a category given without a label takes another offer's");
    }

    /** What an offered call takes or returns is catalogued, never offered — no step says so. */
    @Test
    void aReachedTypeIsCataloguedButNotOffered() {
        PaletteCatalog catalog = demo();
        assertEquals(List.of("Pointer", "Widget"), names(catalog.offeredFacades()));
        FacadeEntry coordinate = catalog.facade(Coordinate.class).orElseThrow();
        assertFalse(coordinate.offered());
        assertEquals("demo", coordinate.category().id(), "filed where the class that reached it is");
        assertTrue(coordinate.offers("x"), "a reached type keeps its members for a variable's submenu");
        assertTrue(catalog.offers(Step.class), "a type argument reaches");
    }

    @Test
    void reachStopsAtTheJarAndAtAHiddenMember() {
        PaletteCatalog catalog = demo();
        assertFalse(catalog.offers(Secret.class), "only a hidden member names it");
        assertFalse(catalog.offers(List.class), "the JDK is no plugin's");
        assertFalse(catalog.offers(String.class));
    }

    /**
     * The claim {@link SourceOrder} exists for. Alphabetically this would be
     * {@code apply, click, findAny, zoom}.
     */
    @Test
    void memberOrderIsSourceOrderNotAlphabetical() {
        List<String> names = demo().facade(Widget.class).orElseThrow().members().stream()
                .map(m -> m.id().name()).distinct().toList();
        assertEquals(List.of("zoom", "apply", "click", "findAny"), names);
    }

    @Test
    void hiddenDropsTheWholeNameAndObjectOverridesNeedNoStep() {
        FacadeEntry widget = demo().facade(Widget.class).orElseThrow();
        assertFalse(widget.offers("reset"));
        assertFalse(widget.offers("toString"));
    }

    /** A palette entry is a name: the lead is what the menu inserts, the rest are the submenu behind it. */
    @Test
    void byDefaultDecidesTheLeadOverParameterCount() {
        FacadeEntry widget = demo().facade(Widget.class).orElseThrow();
        assertEquals(List.of("(int,int)", "(java.lang.String)"), widget.overloads("click").stream()
                .map(m -> "(" + String.join(",", m.id().parameterTypeNames()) + ")").toList());
    }

    @Test
    void aLabelNamesTheWholeFamily() {
        assertEquals("Find any of…",
                demo().facade(Widget.class).orElseThrow().member("findAny").orElseThrow().displayLabel());
    }

    @Test
    void twoLabelsForOneCategoryAreReportedAndTheFirstWins() {
        PaletteCatalog catalog = PaletteCatalog.of(PaletteSteps.of()
                .offer(Widget.class, Category.of("demo", "Demo"))
                .offer(Disagrees.class, Category.of("demo", "Demonstration")));
        assertEquals("Demo", catalog.facade(Disagrees.class).orElseThrow().category().label());
        assertEquals(1, catalog.problems().size());
    }

    @Test
    void mergingIsAdditiveAndTheLaterCatalogWinsTheEntry() {
        PaletteCatalog merged = PaletteCatalog.of(PaletteSteps.of().offer(Widget.class, Category.of("demo")))
                .mergedWith(PaletteCatalog.of(PaletteSteps.of().offer(Pointer.class, Category.of("demo"))));
        assertEquals(List.of("Coordinate", "Pointer", "Secret", "Step", "Widget"), names(merged.facades()));
        assertEquals(merged, merged.mergedWith(PaletteCatalog.empty()));
    }

    /** A class one catalog offers and another only reaches is still offered, as its own catalog says. */
    @Test
    void mergingNeverUnoffersAClass() {
        PaletteCatalog offered = PaletteCatalog.of(PaletteSteps.of().offer(Pointer.class, Category.of("demo")));
        PaletteCatalog reachedOnly = new PaletteCatalog(List.of(new FacadeEntry(Pointer.class,
                Category.of("other"), false, null, null, List.of())), List.of());
        FacadeEntry pointer = offered.mergedWith(reachedOnly).facade(Pointer.class).orElseThrow();
        assertTrue(pointer.offered());
        assertEquals("demo", pointer.category().id());
    }

    /** A palette that could not be built holds its problem and no class: merging it is how a host learns of it. */
    @Test
    void mergingKeepsTheProblemsOfACatalogThatOffersNothing() {
        PaletteCatalog failed = new PaletteCatalog(List.of(), List.of("declares no palette"));
        PaletteCatalog offered = new PaletteCatalog(
                PaletteCatalog.of(PaletteSteps.of().offer(Pointer.class, Category.of("demo"))).facades(),
                List.of("two labels"));

        assertEquals(List.of("declares no palette"), PaletteCatalog.empty().mergedWith(failed).problems());
        assertEquals(List.of("two labels", "declares no palette"), offered.mergedWith(failed).problems());
        assertEquals(List.of("declares no palette", "two labels"), failed.mergedWith(offered).problems());
        assertEquals(offered.facades(), failed.mergedWith(offered).facades());
        assertEquals(offered.facades(), offered.mergedWith(failed).facades());
    }
}
