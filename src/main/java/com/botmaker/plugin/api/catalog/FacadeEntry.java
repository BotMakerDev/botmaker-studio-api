// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.catalog;

import com.botmaker.plugin.api.palette.EntryPoint;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * One type a plugin catalogues, its category, and the members of it worth proposing — in the order the plugin
 * declared them, which is the order the menu shows.
 *
 * <p>The type is a real {@link Class} rather than a name, and that is load-bearing: it is what lets the editor
 * answer "does this plugin own this simple name?" — the deduction that decides whether {@code Point} in a
 * bot's source means the SDK's or {@code java.awt}'s — without a hand-mirrored list of fully-qualified names.
 *
 * <p><b>Present means curated.</b> A type in the catalog offers exactly the members it lists and nothing
 * else; a type absent from the catalog is not catalogued at all. An entry with an empty member list is
 * therefore a verdict rather than an omission — it is how an enum whose constants are the whole point, or a
 * type reached only as a variable, is catalogued for its identity without proposing any of its methods.
 *
 * <p><b>Catalogued and offered are two bits, not one.</b> Every entry here is catalogued; {@link #offered()}
 * says whether the insert menus also list it — true for a {@code @Palette} class, false for a type one of
 * them reaches.
 *
 * @param type     the class
 * @param category the group it is filed under
 * @param offered  whether the insert menus list it, or whether it is only recognised
 * @param icon     a menu glyph, or {@code null} for the editor's own fallback
 * @param label    what to show, or {@code null} for the class's simple name
 * @param members  the offered members, in declaration order
 * @param entryPoints the member names offered only as a statement of {@code main}
 */
public record FacadeEntry(Class<?> type, Category category, boolean offered, String icon, String label,
                          List<MemberEntry> members, Set<String> entryPoints) {

    public FacadeEntry {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(category, "category");
        members = List.copyOf(members);
        entryPoints = entryPoints == null ? Set.of() : Set.copyOf(entryPoints);
    }

    /** An entry with no entry point. */
    public FacadeEntry(Class<?> type, Category category, boolean offered, String icon, String label,
                       List<MemberEntry> members) {
        this(type, category, offered, icon, label, members, Set.of());
    }

    public String simpleName() {
        return type.getSimpleName();
    }

    public String qualifiedName() {
        return type.getName();
    }

    /** The label if one was given, the class's simple name otherwise. Never {@code null}. */
    public String displayLabel() {
        return label != null && !label.isBlank() ? label : simpleName();
    }

    /**
     * The <b>lead</b> shape of this member name — what picking the name out of a menu inserts.
     *
     * <p>A palette entry is a name, not an overload, so a name with four shapes is one entry: this is the
     * one it offers first and {@link #overloads(String)} is the submenu behind it. The lead is first in
     * {@link #members()} by construction rather than by a flag, which is why nothing here has to be
     * declared twice.
     */
    public Optional<MemberEntry> member(String name) {
        return overloads(name).stream().findFirst();
    }

    /**
     * Every offered member of this facade with the given name — one per overload, the lead first and the
     * rest in the order the menu should list them behind it.
     */
    public List<MemberEntry> overloads(String name) {
        return members.stream().filter(m -> m.id().name().equals(name)).toList();
    }

    public boolean offers(String memberName) {
        return !overloads(memberName).isEmpty();
    }

    /**
     * Whether the member name is offered only as a statement inside {@code main}: {@link EntryPoint} on an
     * overload of it, or {@link com.botmaker.plugin.api.palette.PaletteSteps#entryPoint} naming it.
     */
    public boolean entryPoint(String memberName) {
        return entryPoints.contains(memberName);
    }
}
