// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.run;

/**
 * One axis of a run's {@link Scope}, a constant of an enum of your plugin's own (2026-12-04, spec
 * {@code 2026-12-04-params-variants-design.md} § Worlds, locks and fact scopes): what a part of the scope says, such as
 * the world a run plays, its account, its server, or the desktop pointer it takes over. The host never names one: it
 * compares, stores and locks by the constant, read as its enum's binary name and its own name.
 *
 * <pre>{@code
 * public enum Axis implements ScopeAxis {
 *     WORLD, SERVER, ACCOUNT {
 *         @Override public boolean identity() { return true; }
 *     }
 * }
 * }</pre>
 *
 * <p>Implement it by an enum only: a {@link ScopePart} of any other class is refused.
 */
public interface ScopeAxis {

    /** The constant's name, as its enum gives it. */
    String name();

    /**
     * Whether a value of this axis is whose the run is, the account: the host keeps a parameter's values per such a
     * value (spec § Values per account). One axis of your enum at most says so; none does by default.
     */
    default boolean identity() {
        return false;
    }
}
