// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.run;

import java.util.Objects;

/**
 * What a run holds for its whole life, so no more live runs on this PC hold it than it allows (2026-12-04, spec
 * {@code 2026-12-04-params-variants-design.md} § Worlds, locks and fact scopes): a {@link Scope} and a capacity. Two
 * locks of equal scopes are one; the host counts the live runs holding it, every bot's, and starts no run past the
 * capacity. A lock of another value of the same shape is another lock: {@code (WORLD=w1, ACCOUNT=a7)} taken leaves
 * {@code (WORLD=w1, ACCOUNT=a8)} free.
 *
 * <pre>{@code
 * Lock pointer = Lock.alone(Scope.of(HostAxis.POINTER, pc));               // one run takes the mouse over
 * Lock session = Lock.of(run.project(Set.of(Axis.WORLD, Axis.ACCOUNT)), 2); // two devices on one account
 * }</pre>
 *
 * <p>A pool's candidate brings some ({@link PluginPool.Claiming}), your start step gives the run's
 * ({@link RunStart}), and your run-time half takes one while it goes ({@link RunLocks#take}). Built by {@link #of}.
 */
public final class Lock {

    private final Scope scope;
    private final int capacity;

    private Lock(Scope scope, int capacity) {
        this.scope = scope;
        this.capacity = capacity;
    }

    /**
     * {@code scope}, held by {@code capacity} live runs at most.
     *
     * @throws NullPointerException     for no scope
     * @throws IllegalArgumentException for an empty scope, or a capacity under one
     */
    public static Lock of(Scope scope, int capacity) {
        Objects.requireNonNull(scope, "scope");
        if (scope.isEmpty()) throw new IllegalArgumentException("A lock's scope has a part");
        if (capacity < 1) throw new IllegalArgumentException("A lock's capacity " + capacity + " is under one");
        return new Lock(scope, capacity);
    }

    /** {@code scope}, held by one live run at a time. */
    public static Lock alone(Scope scope) {
        return of(scope, 1);
    }

    /** What it locks. */
    public Scope scope() {
        return scope;
    }

    /** How many live runs may hold it at once. */
    public int capacity() {
        return capacity;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Lock lock && scope.equals(lock.scope) && capacity == lock.capacity;
    }

    @Override
    public int hashCode() {
        return Objects.hash(scope, capacity);
    }

    @Override
    public String toString() {
        return scope + (capacity == 1 ? "" : " x" + capacity);
    }
}
