// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.run;

import java.util.Objects;

/**
 * One part of a {@link Scope}: an axis and the value your plugin dealt on it, such as {@code ACCOUNT} and the id of the
 * account-book entry. The value is your own id of what was dealt, never what it stands for (an email, a name): the host
 * stores it, and names folders after a keyed hash of it. Built by {@link #of}.
 */
public final class ScopePart {

    private final ScopeAxis axis;
    private final String value;

    private ScopePart(ScopeAxis axis, String value) {
        this.axis = axis;
        this.value = value;
    }

    /**
     * {@code value} on {@code axis}.
     *
     * @throws NullPointerException     for no axis or no value
     * @throws IllegalArgumentException for an axis that is not an enum constant, or a blank value
     */
    public static ScopePart of(ScopeAxis axis, String value) {
        Objects.requireNonNull(axis, "axis");
        Objects.requireNonNull(value, "value");
        if (!(axis instanceof Enum<?>)) {
            throw new IllegalArgumentException("A scope's axis is an enum constant: " + axis.getClass().getName());
        }
        if (value.isBlank()) throw new IllegalArgumentException("The value on " + axis.name() + " is blank");
        return new ScopePart(axis, value);
    }

    /** The axis. */
    public ScopeAxis axis() {
        return axis;
    }

    /** The enum the axis is a constant of: what the host reads its binary name off. */
    public Class<?> axisType() {
        return ((Enum<?>) axis).getDeclaringClass();
    }

    /** The value dealt on it. */
    public String value() {
        return value;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ScopePart part && axis.equals(part.axis) && value.equals(part.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(axis, value);
    }

    @Override
    public String toString() {
        return axis.name() + "=" + value;
    }
}
