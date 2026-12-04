// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.run;

import java.util.Objects;
import java.util.Optional;

/**
 * One part of a {@link Scope}: an axis and the value your plugin dealt on it, such as {@code WORLD} and the id of a
 * world of your own; or a key type of the bot's ({@code com.botmaker.bot.keys.Key}), whose value is the run's
 * parameter of that type, which the host fills in (2026-12-04, spec {@code 2026-12-04-params-variants-design.md}
 * § Worlds, locks and fact scopes). A dealt value is your own id of what was dealt, never what it stands for (an email,
 * a name): the host stores it, and names folders after a keyed hash of it. Built by {@link #of} and {@link #key}.
 */
public final class ScopePart {

    private final ScopeAxis axis;
    private final String key;
    private final String value;

    private ScopePart(ScopeAxis axis, String key, String value) {
        this.axis = axis;
        this.key = key;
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
        return new ScopePart(axis, null, value);
    }

    /**
     * The run's value of the key type {@code typeName}, by its binary name ({@code com.game.Shapes$Server}): the host
     * reads it off the run's parameter of that type. A run with none has no such part, and a {@link Lock} naming it is
     * not taken.
     *
     * @throws NullPointerException     for no name
     * @throws IllegalArgumentException for a blank name, or one with a space
     */
    public static ScopePart key(String typeName) {
        Objects.requireNonNull(typeName, "typeName");
        if (typeName.isBlank() || typeName.chars().anyMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException("A key's type is a binary name: \"" + typeName + "\"");
        }
        return new ScopePart(null, typeName, "");
    }

    /** The axis; empty for a key part. */
    public Optional<ScopeAxis> axis() {
        return Optional.ofNullable(axis);
    }

    /** The enum the axis is a constant of, what the host reads its binary name off; empty for a key part. */
    public Optional<Class<?>> axisType() {
        return axis().map(constant -> ((Enum<?>) constant).getDeclaringClass());
    }

    /** The key type's binary name; empty for a part on an axis. */
    public Optional<String> key() {
        return Optional.ofNullable(key);
    }

    /** The value dealt on the axis; {@code ""} for a key part, whose value is the run's. */
    public String value() {
        return value;
    }

    /** What a scope holds one part on: the axis, or the key type. */
    Object slot() {
        return axis != null ? axis : key;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ScopePart part && Objects.equals(axis, part.axis) && Objects.equals(key, part.key)
                && value.equals(part.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(axis, key, value);
    }

    @Override
    public String toString() {
        return axis != null ? axis.name() + "=" + value : key.substring(key.lastIndexOf('.') + 1).replace('$', '.');
    }
}
