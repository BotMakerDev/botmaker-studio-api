// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.run;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Whose data a run's facts are, and what it holds while it goes (2026-12-04, spec
 * {@code 2026-12-04-params-variants-design.md} § Worlds, locks and fact scopes): a tuple of {@link ScopePart}s, each
 * an axis of your plugin's and the value it dealt, every one known when the run starts. {@code (world, account)} is
 * the scope of a run on one account of one world; a {@link Lock} is a scope with a capacity.
 *
 * <pre>{@code
 * Scope run = Scope.of(Axis.WORLD, "w1").and(Axis.ACCOUNT, "a7").and(Axis.SERVER, "eu-3");
 * Scope session = run.project(Set.of(Axis.WORLD, Axis.ACCOUNT));   // (WORLD=w1, ACCOUNT=a7)
 * }</pre>
 *
 * <p>Immutable, its parts in the order given, one per axis. Equal parts in the same order are one scope.
 */
public final class Scope {

    /** No part: a run of no world. */
    public static final Scope NONE = new Scope(List.of());

    private final List<ScopePart> parts;

    private Scope(List<ScopePart> parts) {
        this.parts = List.copyOf(parts);
    }

    /**
     * The scope of one part.
     *
     * @throws NullPointerException     for no axis or no value
     * @throws IllegalArgumentException as {@link ScopePart#of} throws
     */
    public static Scope of(ScopeAxis axis, String value) {
        return NONE.and(axis, value);
    }

    /**
     * The scope of {@code parts}, in their order.
     *
     * @throws NullPointerException     for a {@code null} part
     * @throws IllegalArgumentException for two parts on one axis
     */
    public static Scope of(List<ScopePart> parts) {
        Scope scope = NONE;
        for (ScopePart part : Objects.requireNonNull(parts, "parts")) scope = scope.and(part);
        return scope;
    }

    /**
     * This scope and {@code value} on {@code axis}, after its parts.
     *
     * @throws IllegalArgumentException for an axis it has a part on already, or as {@link ScopePart#of} throws
     */
    public Scope and(ScopeAxis axis, String value) {
        return and(ScopePart.of(axis, value));
    }

    /**
     * This scope and the run's value of the key type {@code typeName}, after its parts: a session lock's
     * {@code (world, account, Server)} names the bot's {@code Server} so. The host fills it from the run.
     *
     * @throws IllegalArgumentException for a key it has a part of already, or as {@link ScopePart#key} throws
     */
    public Scope andKey(String typeName) {
        return and(ScopePart.key(typeName));
    }

    private Scope and(ScopePart part) {
        Objects.requireNonNull(part, "part");
        if (parts.stream().anyMatch(had -> had.slot().equals(part.slot()))) {
            throw new IllegalArgumentException("A scope has one part on " + part);
        }
        List<ScopePart> more = new ArrayList<>(parts);
        more.add(part);
        return new Scope(more);
    }

    /** Its parts, in order. */
    public List<ScopePart> parts() {
        return parts;
    }

    /** The axes of its parts on an axis. */
    public Set<ScopeAxis> axes() {
        return parts.stream().flatMap(part -> part.axis().stream()).collect(Collectors.toUnmodifiableSet());
    }

    /** The key types of its key parts, by binary name. */
    public Set<String> keys() {
        return parts.stream().flatMap(part -> part.key().stream()).collect(Collectors.toUnmodifiableSet());
    }

    /** Whether it has a part on every one of {@code axes}. */
    public boolean contains(Set<? extends ScopeAxis> axes) {
        return axes().containsAll(axes);
    }

    /** Its parts on {@code axes}, in its own order, key parts left out: the scope of a lock of that shape. */
    public Scope project(Set<? extends ScopeAxis> axes) {
        Set<ScopeAxis> kept = new HashSet<>(axes);
        return new Scope(parts.stream().filter(part -> part.axis().filter(kept::contains).isPresent()).toList());
    }

    /** Whether it has no part. */
    public boolean isEmpty() {
        return parts.isEmpty();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Scope scope && parts.equals(scope.parts);
    }

    @Override
    public int hashCode() {
        return parts.hashCode();
    }

    @Override
    public String toString() {
        return parts.stream().map(ScopePart::toString).collect(Collectors.joining(", ", "(", ")"));
    }
}
