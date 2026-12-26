// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.ask;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * What a run asks the person running the bot, as it crosses to whoever answers (2026-12-18, spec
 * {@code 2026-12-12-ask-once-choices-design.md}): labels, a type's name and a spelled start, never the bot's own types.
 * {@link Ask} builds it; a host reads it to show the question and answers with an {@link Answer}.
 */
public final class Question {

    /** How a question is answered: a closed set with stable ids, read totally. */
    public enum Kind {
        /** A value of the question's {@link #type()}, answered as {@link Answer.Value}. */
        VALUE("value", "A value"),
        /** One of the labels, answered as one position in {@link Answer.Picks}. */
        ONE("one", "One choice"),
        /** Several of the labels, first first, answered as their positions in {@link Answer.Picks}. */
        ORDERED("ordered", "Choices in order"),
        /** A kind this host does not know, from a newer bot: not answerable here. */
        UNKNOWN("", "Other");

        private final String id;
        private final String displayName;

        Kind(String id, String displayName) {
            this.id = id;
            this.displayName = displayName;
        }

        /** The stable id, what a wire carries. */
        public String id() {
            return id;
        }

        /** The kind's name, as a person reads it. */
        public String displayName() {
            return displayName;
        }

        /** The kind with this id, ignoring case, or {@link #UNKNOWN}; never throws. */
        public static Kind fromId(String id) {
            if (id == null || id.isBlank()) return UNKNOWN;
            String wanted = id.trim().toLowerCase(Locale.ROOT);
            for (Kind kind : values()) {
                if (kind != UNKNOWN && kind.id.equals(wanted)) return kind;
            }
            return UNKNOWN;
        }
    }

    private final Kind kind;
    private final String prompt;
    private final List<String> labels;
    private final String type;
    private final Optional<String> start;

    private Question(Kind kind, String prompt, List<String> labels, String type, Optional<String> start) {
        this.kind = Objects.requireNonNull(kind, "kind");
        this.prompt = prompt == null ? "" : prompt;
        this.labels = labels == null ? List.of() : List.copyOf(labels);
        this.type = type == null ? "" : type;
        this.start = start == null ? Optional.empty() : start.filter(s -> !s.isBlank());
    }

    /** A question asking a value of {@code type} (a binary class name), {@code start} its spelled first value if any. */
    public static Question value(String prompt, String type, Optional<String> start) {
        return new Question(Kind.VALUE, prompt, List.of(), type, start);
    }

    /** A question asking one of {@code labels}. */
    public static Question one(String prompt, List<String> labels) {
        return new Question(Kind.ONE, prompt, labels, "", Optional.empty());
    }

    /** A question asking several of {@code labels}, first first. */
    public static Question ordered(String prompt, List<String> labels) {
        return new Question(Kind.ORDERED, prompt, labels, "", Optional.empty());
    }

    /** The question a host read off a wire, every part as it was sent. */
    public static Question of(Kind kind, String prompt, List<String> labels, String type, Optional<String> start) {
        return new Question(kind, prompt, labels, type, start);
    }

    /** How it is answered. */
    public Kind kind() {
        return kind;
    }

    /** What the person reads, never blank-checked. */
    public String prompt() {
        return prompt;
    }

    /** The choices of a {@link Kind#ONE} or {@link Kind#ORDERED} question, by position; empty for a value. */
    public List<String> labels() {
        return labels;
    }

    /** The binary name of a {@link Kind#VALUE}'s type ({@code java.lang.String}, {@code int}); blank otherwise. */
    public String type() {
        return type;
    }

    /** A value's first value, spelled as Java; empty when none was given. */
    public Optional<String> start() {
        return start;
    }

    /**
     * A {@link #plain()} value's first value as a person types it ({@code abc} for {@code "abc"}), what a field shows
     * before they type; empty when there is none, or the value is not plain.
     */
    public Optional<String> startTyped() {
        if (!plain()) return Optional.empty();
        return start.flatMap(java -> Plain.read(type, java)).map(String::valueOf);
    }

    /** Whether a value's type is one a line of text answers: text, a number, yes or no. */
    public boolean plain() {
        return kind == Kind.VALUE && Plain.is(type);
    }

    /**
     * The answer a line of text gives a {@link #plain()} value ({@code 12}, {@code yes}, any text), or the positions
     * a person typed for a choice, from 1 ({@code 2,1}), else one choice's label, case aside ({@code easy}); empty when
     * the text does not answer this question. A number is a position first: of the choices 3, 5 and 10, {@code 3} is
     * the third one, and {@code 10}, no position here, the one labelled so.
     */
    public Optional<Answer> typed(String text) {
        if (text == null) return Optional.empty();
        return switch (kind) {
            case VALUE -> Plain.literal(type, text).map(Answer::value);
            case ONE, ORDERED -> Answer.typedPicks(text).flatMap(this::checked).or(() -> labelled(text.strip()));
            case UNKNOWN -> Optional.empty();
        };
    }

    private Optional<Answer> labelled(String text) {
        for (int i = 0; i < labels.size(); i++) {
            if (labels.get(i).equalsIgnoreCase(text)) return Optional.of(Answer.picks(List.of(i)));
        }
        return Optional.empty();
    }

    /** {@code answer} when it answers this question: a value for a value, positions offered, one for {@link Kind#ONE}. */
    public Optional<Answer> checked(Answer answer) {
        if (answer == null) return Optional.empty();
        return switch (kind) {
            case VALUE -> answer instanceof Answer.Value ? Optional.of(answer) : Optional.empty();
            case ONE, ORDERED -> answer instanceof Answer.Picks picks && fits(picks.positions())
                    ? Optional.of(answer) : Optional.empty();
            case UNKNOWN -> Optional.empty();
        };
    }

    private boolean fits(List<Integer> positions) {
        if (positions.isEmpty() || (kind == Kind.ONE && positions.size() != 1)) return false;
        if (positions.stream().distinct().count() != positions.size()) return false;
        return positions.stream().allMatch(p -> p >= 0 && p < labels.size());
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Question that && kind == that.kind && prompt.equals(that.prompt)
                && labels.equals(that.labels) && type.equals(that.type) && start.equals(that.start);
    }

    @Override
    public int hashCode() {
        return Objects.hash(kind, prompt, labels, type, start);
    }

    @Override
    public String toString() {
        return kind.id() + " " + prompt + (labels.isEmpty() ? "" : " " + labels) + (type.isEmpty() ? "" : " " + type);
    }
}
