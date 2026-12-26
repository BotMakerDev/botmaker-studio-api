// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.ask;

import com.botmaker.bot.Doors;
import com.botmaker.bot.params.ValueSpeller;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.lang.invoke.MethodType;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CancellationException;
import java.util.function.Function;

/**
 * Asks the person running the bot and waits for the answer (2026-12-18, spec
 * {@code 2026-12-12-ask-once-choices-design.md}): a value of any type, one of the bot's own choices, or several of
 * them in order.
 *
 * <pre>{@code
 * int rounds = Ask.value("How many rounds?", int.class);
 * Mode mode = Ask.one("Mode?", List.of(Mode.values()));
 * List<Device> order = Ask.ordered("Which phones, first first?", devices);
 * }</pre>
 *
 * <p>Only labels, positions and spelled values cross to whoever answers ({@link Question}, {@link Answer}): the
 * runtime's {@link AskDoor} (a window, Studio, a tool, the phone), else the console, where choices are numbered
 * ({@code 2,1} for several) and a value only of a plain type is typed. An answer that does not fit is asked again.
 * Cancelling throws {@link CancellationException}, which stops the bot unless it catches it.
 */
public final class Ask {
    private Ask() {}

    /** A value of {@code type}, any type a plugin of the bot edits; text, numbers and yes/no on the console too. */
    public static <T> T value(String prompt, Class<T> type) {
        return Asking.found().value(prompt, type, null);
    }

    /** A value of {@code type}, offered {@code start} first: on the console, what an empty line answers. */
    public static <T> T value(String prompt, Class<T> type, T start) {
        return Asking.found().value(prompt, type, start);
    }

    /** One of {@code choices}, each read by {@link #label}. */
    public static <T> T one(String prompt, List<T> choices) {
        return one(prompt, choices, Ask::label);
    }

    /** One of {@code choices}, each read as {@code label} says. */
    public static <T> T one(String prompt, List<T> choices, Function<? super T, String> label) {
        return Asking.found().picks(Question.Kind.ONE, prompt, choices, label).getFirst();
    }

    /** Several of {@code choices}, first first, each read by {@link #label}. */
    public static <T> List<T> ordered(String prompt, List<T> choices) {
        return ordered(prompt, choices, Ask::label);
    }

    /** Several of {@code choices}, first first, each read as {@code label} says. */
    public static <T> List<T> ordered(String prompt, List<T> choices, Function<? super T, String> label) {
        return Asking.found().picks(Question.Kind.ORDERED, prompt, choices, label);
    }

    /**
     * What the person reads for {@code choice}: its {@link Labelled#label()}, an enum constant's name in words
     * ({@code GOOGLE_PIXEL} reads {@code Google pixel}), else {@link String#valueOf}.
     */
    public static String label(Object choice) {
        if (choice instanceof Labelled labelled) return labelled.label();
        if (choice instanceof Enum<?> constant) {
            String words = constant.name().replace('_', ' ').toLowerCase(Locale.ROOT);
            return words.isEmpty() ? words : Character.toUpperCase(words.charAt(0)) + words.substring(1);
        }
        return String.valueOf(choice);
    }

    /** Asks through a door, the console when it cannot, and reads values back with the runtime's speller. */
    record Asking(AskDoor door, AskDoor console, ValueSpeller speller) {

        /** The runtime's door and speller, the process's console. */
        static Asking found() {
            return new Asking(Found.DOOR, Console.stdin(), Found.SPELLER);
        }

        <T> T value(String prompt, Class<T> type, T start) {
            if (type == null) throw new IllegalArgumentException("no type to ask");
            Optional<String> spelled = start == null ? Optional.empty()
                    : Plain.spelled(start).or(() -> speller.java(start));
            Question question = Question.value(prompt, type.getName(), spelled);
            Class<?> boxed = type.isPrimitive() ? MethodType.methodType(type).wrap().returnType() : type;
            while (true) {
                Answer.Value answer = (Answer.Value) answer(question);
                Optional<Object> read = question.plain() ? Plain.read(question.type(), answer.java())
                        : speller.value(type, answer.java());
                if (read.isPresent() && boxed.isInstance(read.get())) {
                    @SuppressWarnings("unchecked") T value = (T) read.get();
                    return value;
                }
            }
        }

        <T> List<T> picks(Question.Kind kind, String prompt, List<T> choices, Function<? super T, String> label) {
            if (choices == null || choices.isEmpty()) throw new IllegalArgumentException("nothing to choose from");
            List<T> offered = List.copyOf(choices);
            List<String> labels = offered.stream().map(label).map(String::valueOf).toList();
            Question question = kind == Question.Kind.ONE ? Question.one(prompt, labels)
                    : Question.ordered(prompt, labels);
            Answer.Picks picks = (Answer.Picks) answer(question);
            List<T> picked = new ArrayList<>();
            for (int position : picks.positions()) picked.add(offered.get(position));
            return List.copyOf(picked);
        }

        /** An answer that fits {@code question}: the door's, else the console's; asked again until one fits. */
        private Answer answer(Question question) {
            Question asked = question;
            while (true) {
                Optional<Answer> given = door == null ? Optional.empty() : door.ask(asked);
                Optional<Answer> fits = given.isPresent() ? question.checked(given.get())
                        : console.ask(asked).flatMap(question::checked);
                if (fits.isPresent()) return fits.get();
                asked = Question.of(question.kind(), question.prompt() + " (that answer does not fit, again)",
                        question.labels(), question.type(), question.start());
            }
        }
    }

    /** The console as a door: the prompt printed, a line read; choices numbered from 1. */
    record Console(PrintStream out, BufferedReader in) implements AskDoor {

        /** One reader for the whole run: a second one over {@code System.in} would lose what the first buffered. */
        private static BufferedReader stdin;

        static synchronized Console stdin() {
            if (stdin == null) stdin = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
            return new Console(System.out, stdin);
        }

        /**
         * Asks until the line typed answers {@code question}; a blank one takes the value's start, when it has one.
         *
         * @throws UnsupportedOperationException for a value no line of text answers
         * @throws CancellationException at the end of the input: nobody is there to answer
         */
        @Override
        public Optional<Answer> ask(Question question) {
            if (question.kind() == Question.Kind.VALUE && !question.plain()) {
                throw new UnsupportedOperationException("a " + question.type() + " cannot be asked on the console: "
                        + question.prompt());
            }
            if (question.kind() == Question.Kind.UNKNOWN) {
                throw new UnsupportedOperationException("this console cannot ask: " + question.prompt());
            }
            String hint = hint(question);
            while (true) {
                out.print(question.prompt() + hint);
                List<String> labels = question.labels();
                for (int i = 0; i < labels.size(); i++) out.print(System.lineSeparator() + "  " + (i + 1) + ") " + labels.get(i));
                out.print(System.lineSeparator() + "> ");
                out.flush();
                String line;
                try {
                    line = in.readLine();
                } catch (IOException unreadable) {
                    line = null;
                }
                if (line == null) throw new CancellationException("cancelled: " + question.prompt());
                if (line.isBlank() && question.startTyped().isPresent()) return question.start().map(Answer::value);
                Optional<Answer> typed = question.typed(line);
                if (typed.isPresent()) return typed;
            }
        }

        private static String hint(Question question) {
            return switch (question.kind()) {
                case ONE -> " (its number)";
                case ORDERED -> " (numbers, first first: 2,1)";
                case VALUE -> valueHint(question);
                case UNKNOWN -> "";
            };
        }

        /** What a value's line may hold, and what a blank one takes: {@code (a number; Enter for 5)}. */
        private static String valueHint(Question question) {
            String kind = switch (question.type()) {
                case "boolean", "java.lang.Boolean" -> "yes/no";
                case "java.lang.String" -> "";
                default -> "a number";
            };
            // A text as its literal: an empty one, spaces and a new line are seen, on one line.
            String start = question.startTyped().map(typed -> "Enter for " + switch (question.type()) {
                case "boolean", "java.lang.Boolean" -> typed.equals("true") ? "yes" : "no";
                case "java.lang.String" -> question.start().orElse(typed);
                default -> typed;
            }).orElse("");
            String hint = kind + (kind.isEmpty() || start.isEmpty() ? "" : "; ") + start;
            return hint.isEmpty() ? "" : " (" + hint + ")";
        }
    }

    /** The runtime's doors, looked up once, on the first question. */
    private static final class Found {
        static final AskDoor DOOR = Doors.find(AskDoor.class, null);
        static final ValueSpeller SPELLER = Doors.find(ValueSpeller.class, value -> Optional.empty());
    }
}
