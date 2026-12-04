// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.run;

import java.util.List;
import java.util.Objects;

/**
 * What your plugin says of a run about to start, given what it was dealt (2026-12-04, spec
 * {@code 2026-12-04-params-variants-design.md} § Worlds, locks and fact scopes): its {@link Scope}, whose facts it
 * reads and writes, and the {@link Lock}s it holds for its whole life, such as its world's session lock. The host
 * takes every lock before the run starts, or starts it not. Answered by a
 * {@link com.botmaker.plugin.api.StartHolder}. Built by {@link #of}.
 */
public final class RunStart {

    /** No scope and no lock: what a plugin with nothing to say answers. */
    public static final RunStart NONE = new RunStart(Scope.NONE, List.of());

    private final Scope scope;
    private final List<Lock> locks;

    private RunStart(Scope scope, List<Lock> locks) {
        this.scope = scope;
        this.locks = List.copyOf(locks);
    }

    /**
     * A run of {@code scope}, holding {@code locks}.
     *
     * @throws NullPointerException for no scope, no list or a {@code null} lock
     */
    public static RunStart of(Scope scope, List<Lock> locks) {
        Objects.requireNonNull(scope, "scope");
        Objects.requireNonNull(locks, "locks").forEach(lock -> Objects.requireNonNull(lock, "lock"));
        return new RunStart(scope, locks.stream().distinct().toList());
    }

    /** Whose data the run's facts are. */
    public Scope scope() {
        return scope;
    }

    /** What it holds while it goes, each once. */
    public List<Lock> locks() {
        return locks;
    }

    @Override
    public String toString() {
        return "RunStart" + scope + locks;
    }
}
