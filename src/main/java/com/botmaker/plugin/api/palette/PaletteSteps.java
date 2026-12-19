// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.palette;

import com.botmaker.plugin.api.catalog.Category;
import com.botmaker.plugin.api.catalog.MemberId;
import com.botmaker.plugin.api.value.Ref;

import java.lang.reflect.Constructor;
import java.lang.reflect.Executable;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

/**
 * A plugin's palette, declared in the plugin, so the library it offers names no BotMaker type: which classes the
 * insert menus list, and what is said of their members — hidden, the lead overload, a menu label, a value the bot
 * fills in, a result read off the screen, a call left out of the trace, an entry point. A
 * {@link com.botmaker.plugin.api.PaletteHolder} gives it:
 *
 * <pre>{@code
 * PaletteSteps.of()
 *         .offer(ImageFinder.class, Category.of("vision", "Vision"), "🔍", "")
 *         .hidden((Ref.Of2<Picture, Double, Match>) ImageFinder::findWithin, "the confidence belongs in settings")
 *         .byDefault((Ref.Void1<Double>) Wait::seconds)
 *         .label((Ref.Of1<String[], TextMatch>) Text::findAny, "Find any of…")
 *         .fills(Vision::lastMatch, "Picture match")
 * }</pre>
 *
 * <p>Members are named by method reference ({@link Ref}), cast to the {@code Ref.OfN} or {@code Ref.VoidN} of their
 * shape, so a rename in the library follows here or fails javac. The unit of {@link #hidden}, {@link #label} and
 * {@link #entryPoint} is the member
 * <em>name</em>: naming one overload settles every overload of it. {@link #byDefault} names the one overload that
 * leads. What the offered classes take and return from their own jar is still catalogued with them, unnamed.
 *
 * <p>A step that names a member another step already settled the other way — a hidden name labelled, two leads of
 * one name, a name given two labels, a class offered twice — throws, so the plugin's own tests catch it. A
 * reference that cannot be read throws as {@link Ref#resolve} says.
 *
 * <p>Immutable: each step answers a copy.
 */
public final class PaletteSteps {

    /** One offered class: its menu group, and the glyph and name of its own entry ({@code null} for none). */
    public record Offer(Class<?> owner, Category category, String icon, String label) {
        public Offer {
            Objects.requireNonNull(owner, "owner");
            Objects.requireNonNull(category, "category");
        }
    }

    /** A value the bot fills in: the no-argument call a fresh one is written as, and what its pill says. */
    public record Fill(Method call, String label) {
        public Fill {
            Objects.requireNonNull(call, "call");
        }
    }

    // Set only on a fresh copy, inside with(…), before any step hands it out.
    private List<Offer> offers = List.of();
    private Map<String, String> hidden = Map.of();
    private Set<MemberId> leads = Set.of();
    private Map<String, String> labels = Map.of();
    private List<Fill> fills = List.of();
    private Set<MemberId> readsScreen = Set.of();
    private Set<MemberId> untraced = Set.of();
    private Set<String> entryPoints = Set.of();

    private PaletteSteps() {
    }

    /** No class offered yet. */
    public static PaletteSteps of() {
        return new PaletteSteps();
    }

    /** Offers {@code owner} in the insert menus, filed under {@code category}, under its simple name. */
    public PaletteSteps offer(Class<?> owner, Category category) {
        return offer(owner, category, "", "");
    }

    /**
     * Offers {@code owner} in the insert menus, filed under {@code category}, with a glyph and a name for its entry
     * (blank for none). Classes sharing a category id land in one menu group; one of them is enough to give the
     * category's label.
     *
     * @throws IllegalStateException when {@code owner} is offered already
     */
    public PaletteSteps offer(Class<?> owner, Category category, String icon, String label) {
        Offer offer = new Offer(owner, category, blankToNull(icon), blankToNull(label));
        if (offers.stream().anyMatch(o -> o.owner().equals(owner)))
            throw new IllegalStateException(owner.getName() + " is offered twice");
        return with(copy -> copy.offers = append(offers, offer));
    }

    /** Keeps the member's name out of the palette, every overload of it: public, supported, never proposed. */
    public PaletteSteps hidden(Ref member) {
        return hidden(member, "");
    }

    /**
     * {@link #hidden(Ref)}, with why in the author's words — never shown, the only record of the judgement.
     *
     * @throws IllegalStateException when the name is labelled
     */
    public PaletteSteps hidden(Ref member, String why) {
        String name = name(Ref.resolve(member));
        if (labels.containsKey(name)) throw new IllegalStateException(name + " is labelled, so it cannot be hidden");
        return with(copy -> copy.hidden = put(hidden, name, why == null ? "" : why.strip()));
    }

    /**
     * Of the overloads sharing this member's name, this one leads: picking the name inserts it. Needed only when
     * the fewest parameters do not decide.
     *
     * @throws IllegalStateException when another overload of the name leads already
     */
    public PaletteSteps byDefault(Ref overload) {
        Executable target = Ref.resolve(overload);
        MemberId id = id(target);
        String name = name(target);
        if (leads.stream().anyMatch(l -> !l.equals(id) && name(l).equals(name)))
            throw new IllegalStateException(name + " has two leading overloads");
        return with(copy -> copy.leads = add(leads, id));
    }

    /**
     * What the member's name reads as in the palette, every overload of it, when its own is not the clearest.
     *
     * @throws IllegalStateException when the name is hidden, or labelled otherwise already
     */
    public PaletteSteps label(Ref member, String label) {
        String name = name(Ref.resolve(member));
        String said = Objects.requireNonNull(label, "label").strip();
        if (hidden.containsKey(name)) throw new IllegalStateException(name + " is hidden, so it cannot be labelled");
        String before = labels.get(name);
        if (before != null && !before.equals(said))
            throw new IllegalStateException(name + " is labelled '" + before + "' already");
        return with(copy -> copy.labels = put(labels, name, said));
    }

    /**
     * Declares the factory's return type as a value the bot fills in: one a bot may hold but nobody edits, whose fresh
     * value is a call to {@code factory} ({@code Vision::lastMatch}). The host declares the type itself and draws a
     * value of it as a pill saying {@code label}, naming the type rather than the call; blank says the class's simple
     * name. The host checks the factory's shape and never calls it.
     */
    public PaletteSteps fills(Ref.Of0<?> factory, String label) {
        Executable target = Ref.resolve(factory);
        if (!(target instanceof Method call))
            throw new IllegalArgumentException(target + " is a constructor; a filled value is a call of a method");
        String said = label == null || label.isBlank() ? call.getReturnType().getSimpleName() : label.strip();
        return with(copy -> copy.fills = append(fills, new Fill(call, said)));
    }

    /**
     * What these members give back was read off the game's screen, so a host that traces calls hides it in anything
     * that leaves the machine.
     */
    public PaletteSteps readsScreen(Ref... members) {
        Set<MemberId> found = new LinkedHashSet<>(readsScreen);
        for (Ref member : members) found.add(id(Ref.resolve(member)));
        Set<MemberId> all = Set.copyOf(found);
        return with(copy -> copy.readsScreen = all);
    }

    /**
     * Leaves calls to these members out of a run's trace. A host may trace every call a bot makes into a catalogued
     * class, with no line written by the plugin; two kinds of member read badly that way: one a bot polls in a tight
     * loop, whose lines bury the rest, and one that holds the whole run, whose only line arrives when the bot stops.
     * Everything else needs nothing, and a user can still hide any class or method from the trace themselves.
     */
    public PaletteSteps untraced(Ref... members) {
        Set<MemberId> found = new LinkedHashSet<>(untraced);
        for (Ref member : members) found.add(id(Ref.resolve(member)));
        Set<MemberId> all = Set.copyOf(found);
        return with(copy -> copy.untraced = all);
    }

    /**
     * Offers the member's name only where a program starts, as a statement of {@code main}: the call that is a bot.
     * A hidden name stays hidden.
     */
    public PaletteSteps entryPoint(Ref member) {
        String name = name(Ref.resolve(member));
        return with(copy -> copy.entryPoints = add(entryPoints, name));
    }

    // ---------------------------------------------------------------- what the host reads

    /** The offered classes, in the order they were offered. */
    public List<Offer> offers() {
        return offers;
    }

    /** Whether {@code owner}'s member {@code name} is hidden. */
    public boolean hidden(Class<?> owner, String name) {
        return hidden.containsKey(owner.getName() + "#" + name);
    }

    /** Whether this overload leads its name. */
    public boolean leads(MemberId overload) {
        return leads.contains(overload);
    }

    /** The menu label of {@code owner}'s member {@code name}, or {@code null} for its own name. */
    public String label(Class<?> owner, String name) {
        return labels.get(owner.getName() + "#" + name);
    }

    /** The values the bot fills in, in the order they were declared. */
    public List<Fill> fills() {
        return fills;
    }

    /** Whether what this member gives back was read off the screen. */
    public boolean readsScreen(MemberId member) {
        return readsScreen.contains(member);
    }

    /** Every member whose result was read off the screen, for a host that marks them in a run's trace. */
    public Set<MemberId> readsScreen() {
        return readsScreen;
    }

    /** Whether calls to this member are left out of a run's trace. */
    public boolean untraced(MemberId member) {
        return untraced.contains(member);
    }

    /** Every member whose calls are left out of a run's trace, for a host that traces calls. */
    public Set<MemberId> untraced() {
        return untraced;
    }

    /** Whether {@code owner}'s member {@code name} is offered only in {@code main}. */
    public boolean entryPoint(Class<?> owner, String name) {
        return entryPoints.contains(owner.getName() + "#" + name);
    }

    /** Whether nothing was declared. */
    public boolean isEmpty() {
        return offers.isEmpty() && hidden.isEmpty() && leads.isEmpty() && labels.isEmpty() && fills.isEmpty()
                && readsScreen.isEmpty() && untraced.isEmpty() && entryPoints.isEmpty();
    }

    // ---------------------------------------------------------------- helpers

    private PaletteSteps with(Consumer<PaletteSteps> set) {
        PaletteSteps copy = new PaletteSteps();
        copy.offers = offers;
        copy.hidden = hidden;
        copy.leads = leads;
        copy.labels = labels;
        copy.fills = fills;
        copy.readsScreen = readsScreen;
        copy.untraced = untraced;
        copy.entryPoints = entryPoints;
        set.accept(copy);
        return copy;
    }

    private static MemberId id(Executable target) {
        return target instanceof Method method ? MemberId.of(method) : MemberId.of((Constructor<?>) target);
    }

    private static String name(Executable target) {
        String member = target instanceof Constructor<?> ? MemberId.CONSTRUCTOR : target.getName();
        return target.getDeclaringClass().getName() + "#" + member;
    }

    private static String name(MemberId id) {
        return id.declaringClass().getName() + "#" + id.name();
    }

    private static <E> List<E> append(List<E> list, E element) {
        List<E> grown = new ArrayList<>(list);
        grown.add(element);
        return List.copyOf(grown);
    }

    private static <E> Set<E> add(Set<E> set, E element) {
        Set<E> grown = new LinkedHashSet<>(set);
        grown.add(element);
        return Set.copyOf(grown);
    }

    private static Map<String, String> put(Map<String, String> map, String key, String value) {
        Map<String, String> grown = new LinkedHashMap<>(map);
        grown.put(key, value);
        return Map.copyOf(grown);
    }

    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text;
    }
}
