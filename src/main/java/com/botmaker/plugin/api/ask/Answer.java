// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.ask;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * How the person answered a {@link Question}, as it crosses back to the run (2026-12-18): a value spelled as Java, or
 * the positions of the labels picked. The run maps it back to its own types.
 */
public sealed interface Answer {

    /** The answer as a wire carries it: the Java of a value, the positions of picks joined by commas ({@code 2,0}). */
    String wire();

    /** A value, spelled as Java by the host's grammar ({@code "abc"}, {@code 12}, {@code Duration.ofSeconds(5)}). */
    static Answer value(String java) {
        return new Value(java);
    }

    /** The positions picked, from 0, first first. */
    static Answer picks(List<Integer> positions) {
        return new Picks(positions);
    }

    /** The answer a wire carried for a question of {@code kind}; empty when it does not read as one. */
    static Optional<Answer> fromWire(Question.Kind kind, String wire) {
        if (wire == null) return Optional.empty();
        return switch (kind) {
            case VALUE -> wire.isBlank() ? Optional.empty() : Optional.of(value(wire));
            case ONE, ORDERED -> positions(wire, 0);
            case UNKNOWN -> Optional.empty();
        };
    }

    /** Positions a person typed from 1 ({@code 2,1}), as picks from 0. */
    static Optional<Answer> typedPicks(String text) {
        return positions(text, 1);
    }

    private static Optional<Answer> positions(String text, int first) {
        List<Integer> positions = new ArrayList<>();
        for (String part : text.split("[,\\s]+")) {
            if (part.isEmpty()) continue;
            try {
                positions.add(Integer.parseInt(part) - first);
            } catch (NumberFormatException notAPosition) {
                return Optional.empty();
            }
        }
        return positions.isEmpty() ? Optional.empty() : Optional.of(picks(positions));
    }

    /** A value spelled as Java. */
    final class Value implements Answer {
        private final String java;

        private Value(String java) {
            this.java = Objects.requireNonNull(java, "java");
        }

        /** The value's Java expression. */
        public String java() {
            return java;
        }

        @Override
        public String wire() {
            return java;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Value that && java.equals(that.java);
        }

        @Override
        public int hashCode() {
            return java.hashCode();
        }

        @Override
        public String toString() {
            return java;
        }
    }

    /** The positions of the labels picked, from 0, first first. */
    final class Picks implements Answer {
        private final List<Integer> positions;

        private Picks(List<Integer> positions) {
            this.positions = List.copyOf(positions);
        }

        /** The positions, first first. */
        public List<Integer> positions() {
            return positions;
        }

        @Override
        public String wire() {
            return positions.stream().map(String::valueOf).collect(Collectors.joining(","));
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Picks that && positions.equals(that.positions);
        }

        @Override
        public int hashCode() {
            return positions.hashCode();
        }

        @Override
        public String toString() {
            return positions.toString();
        }
    }
}
