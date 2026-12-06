// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.run;

import com.botmaker.plugin.api.source.ManagedValue;

import java.util.Objects;
import java.util.Optional;

/**
 * One fixed pick of a run's row, handed to {@link com.botmaker.plugin.api.Runs#start(RunEntry, java.util.Map,
 * java.util.List)} (2026-12-06): a value of one of the plugin's own pools, which the host writes as the dealing does,
 * or a pin its user wrote ({@code pool=value}, as a dry run writes it), handed on unread. A plugin never writes a
 * value as text: it hands the value.
 */
public final class Pin {

    private final String pool;
    private final Object value;
    private final String written;

    private Pin(String pool, Object value, String written) {
        this.pool = pool;
        this.value = value;
        this.written = written;
    }

    /** {@code pool}, the plugin's parameter a pool fills, fixed to {@code value}: what its tool's user looks at. */
    public static <T> Pin of(ManagedValue<T> pool, T value) {
        Objects.requireNonNull(pool, "pool");
        Objects.requireNonNull(value, "value");
        return new Pin(pool.id(), value, null);
    }

    /** A pin as its user wrote it, {@code pool=value} as a dry run writes them; the host reads it, not the plugin. */
    public static Pin written(String pin) {
        Objects.requireNonNull(pin, "pin");
        return new Pin(null, null, pin.strip());
    }

    /** The pin as its user wrote it; empty for a value the host writes. */
    public Optional<String> written() {
        return Optional.ofNullable(written);
    }

    /** The pool's id, {@link ManagedValue#id()}; null for a written pin. */
    public String pool() {
        return pool;
    }

    /** The value the pool is fixed to; null for a written pin. */
    public Object value() {
        return value;
    }

    @Override
    public String toString() {
        return written != null ? written : pool + "=" + value;
    }
}
