// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.ask;

import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CancellationException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AskTest {

    enum Phone { GOOGLE_PIXEL_10, EMULATOR }

    record Device(String name) implements Labelled {
        @Override
        public String label() {
            return "the " + name;
        }
    }

    /** A door answering what it is given, one answer per question, keeping each question it was asked. */
    private static final class Answers implements AskDoor {
        final Deque<Answer> left;
        final List<Question> asked = new ArrayList<>();

        Answers(Answer... answers) {
            left = new ArrayDeque<>(List.of(answers));
        }

        @Override
        public Optional<Answer> ask(Question question) {
            asked.add(question);
            return Optional.ofNullable(left.poll());
        }
    }

    private static final AskDoor NO_CONSOLE = question -> {
        throw new AssertionError("the console was asked: " + question);
    };

    private static Ask.Asking door(AskDoor door) {
        return new Ask.Asking(door, NO_CONSOLE, value -> Optional.empty());
    }

    private static Ask.Asking console(String typed, ByteArrayOutputStream shown) {
        Ask.Console console = new Ask.Console(new PrintStream(shown, true, StandardCharsets.UTF_8),
                new BufferedReader(new StringReader(typed)));
        return new Ask.Asking(null, console, value -> Optional.empty());
    }

    @Test
    void oneMapsThePickBackToTheBotsOwnChoice() {
        Answers door = new Answers(Answer.picks(List.of(1)));
        Phone picked = door(door).picks(Question.Kind.ONE, "Which?", List.of(Phone.values()), Ask::label).getFirst();
        assertEquals(Phone.EMULATOR, picked);
        assertEquals(List.of("Google pixel 10", "Emulator"), door.asked.getFirst().labels());
    }

    @Test
    void orderedKeepsTheOrderPicked() {
        List<Device> devices = List.of(new Device("emulator"), new Device("pixel"), new Device("tablet"));
        Answers door = new Answers(Answer.picks(List.of(2, 0)));
        List<Device> order = door(door).picks(Question.Kind.ORDERED, "Order?", devices, Ask::label);
        assertEquals(List.of(new Device("tablet"), new Device("emulator")), order);
        assertEquals(List.of("the emulator", "the pixel", "the tablet"), door.asked.getFirst().labels());
    }

    @Test
    void aPositionNotOfferedIsAskedAgain() {
        Answers door = new Answers(Answer.picks(List.of(5)), Answer.picks(List.of(0, 0)), Answer.picks(List.of(1)));
        Phone picked = door(door).picks(Question.Kind.ONE, "Which?", List.of(Phone.values()), Ask::label).getFirst();
        assertEquals(Phone.EMULATOR, picked);
        assertEquals(3, door.asked.size());
    }

    @Test
    void aPlainValueReadsBackTyped() {
        assertEquals(12, door(new Answers(Answer.value("12"))).value("Rounds?", int.class, null));
        assertEquals("a \"b\"", door(new Answers(Answer.value("\"a \\\"b\\\"\""))).value("Name?", String.class, null));
        assertEquals(Boolean.TRUE, door(new Answers(Answer.value("true"))).value("Sell?", boolean.class, null));
    }

    @Test
    void aValueOfAnyTypeIsReadByTheSpellerAndItsStartSpelled() {
        Answers door = new Answers(Answer.value("java.time.Duration.ofSeconds(5)"));
        Ask.Asking asking = new Ask.Asking(door, NO_CONSOLE, new com.botmaker.bot.params.ValueSpeller() {
            @Override
            public Optional<String> java(Object value) {
                return Optional.of("java.time.Duration.ofSeconds(" + ((Duration) value).toSeconds() + ")");
            }

            @Override
            public Optional<Object> value(java.lang.reflect.Type type, String java) {
                return Optional.of(Duration.ofSeconds(5));
            }
        });
        assertEquals(Duration.ofSeconds(5), asking.value("Wait?", Duration.class, Duration.ofSeconds(2)));
        Question asked = door.asked.getFirst();
        assertEquals("java.time.Duration", asked.type());
        assertEquals(Optional.of("java.time.Duration.ofSeconds(2)"), asked.start());
    }

    @Test
    void theConsoleTakesPositionsFromOne() {
        ByteArrayOutputStream shown = new ByteArrayOutputStream();
        List<Phone> order = console("3\n2,1\n", shown).picks(Question.Kind.ORDERED, "Order?", List.of(Phone.values()),
                Ask::label);
        assertEquals(List.of(Phone.EMULATOR, Phone.GOOGLE_PIXEL_10), order);
        String printed = shown.toString(StandardCharsets.UTF_8);
        assertTrue(printed.contains("1) Google pixel 10"), printed);
        assertTrue(printed.contains("2) Emulator"), printed);
    }

    @Test
    void theConsoleAsksAPlainValueAgainUntilItReads() {
        ByteArrayOutputStream shown = new ByteArrayOutputStream();
        assertEquals(Boolean.FALSE, console("maybe\nno\n", shown).value("Sell?", Boolean.class, null));
        assertEquals(2.5, console("2,5\n", new ByteArrayOutputStream()).value("Rate?", double.class, null));
    }

    @Test
    void theConsoleRefusesAValueNoLineAnswers() {
        assertThrows(UnsupportedOperationException.class,
                () -> console("", new ByteArrayOutputStream()).value("Wait?", Duration.class, null));
    }

    @Test
    void theEndOfTheInputCancels() {
        assertThrows(CancellationException.class,
                () -> console("", new ByteArrayOutputStream()).value("Rounds?", int.class, null));
    }

    @Test
    void anAnswerCrossesAsItsWire() {
        assertEquals(Optional.of(Answer.picks(List.of(2, 0))), Answer.fromWire(Question.Kind.ORDERED, "2,0"));
        assertEquals(Optional.of(Answer.value("12")), Answer.fromWire(Question.Kind.VALUE, "12"));
        assertEquals(Optional.empty(), Answer.fromWire(Question.Kind.ONE, "x"));
        assertEquals("2,0", Answer.picks(List.of(2, 0)).wire());
        assertEquals(Question.Kind.ORDERED, Question.Kind.fromId("Ordered"));
        assertEquals(Question.Kind.UNKNOWN, Question.Kind.fromId("text"));
    }

    @Test
    void aLineTypedAnswersAPlainQuestion() {
        Question name = Question.value("Name?", "java.lang.String", Optional.empty());
        assertEquals(Optional.of(Answer.value("\"Bo\"")), name.typed("Bo"));
        assertTrue(name.plain());
        assertEquals(Optional.empty(), Question.value("x", "int", Optional.empty()).typed("twelve"));
        assertEquals(Optional.empty(), Question.one("x", List.of("a", "b")).typed("1,2"));
    }

    @Test
    void aChoiceTypedByItsLabelIsTakenAsTheSDKsOldAskTookIt() {
        Question level = Question.one("Level?", List.of("Easy", "Hard"));
        assertEquals(Optional.of(Answer.picks(List.of(1))), level.typed(" hard "));
        assertEquals(Optional.of(Answer.picks(List.of(0))), level.typed("1"));
        assertEquals(Optional.empty(), level.typed("Medium"));
    }

    /** The console shows numbers beside the choices, so a number is one of those before it is a label. */
    @Test
    void aNumberTypedIsAPositionBeforeItIsALabel() {
        Question rounds = Question.one("Rounds?", List.of("3", "5", "10"));
        assertEquals(Optional.of(Answer.picks(List.of(2))), rounds.typed("3"));
        assertEquals(Optional.of(Answer.picks(List.of(2))), rounds.typed("10"), "no tenth choice: its label");
        assertEquals(Optional.empty(), rounds.typed("4"));
        assertEquals(10, console("3\n", new ByteArrayOutputStream())
                .picks(Question.Kind.ONE, "Rounds?", List.of(3, 5, 10), Ask::label).getFirst());
    }

    @Test
    void theConsoleShowsAValuesStartAndABlankLineTakesIt() {
        ByteArrayOutputStream shown = new ByteArrayOutputStream();
        assertEquals(5, console("\n", shown).value("Rounds?", int.class, 5));
        String printed = shown.toString(StandardCharsets.UTF_8);
        assertTrue(printed.contains("Rounds? (a number; Enter for 5)"), printed);
        assertEquals(7, console("7\n", new ByteArrayOutputStream()).value("Rounds?", int.class, 5));
        assertEquals("a \"b\"", console(" \n", new ByteArrayOutputStream()).value("Name?", String.class, "a \"b\""));
        assertEquals("", console("\n", new ByteArrayOutputStream()).value("Name?", String.class, ""));
    }

    @Test
    void aStartIsShownAsAPersonSeesIt() {
        ByteArrayOutputStream shown = new ByteArrayOutputStream();
        assertEquals(true, console("\n", shown).value("Sell?", boolean.class, true));
        assertEquals("a\nb", console("\n", shown).value("Text?", String.class, "a\nb"));
        assertEquals("", console("\n", shown).value("Name?", String.class, ""));
        String printed = shown.toString(StandardCharsets.UTF_8);
        assertTrue(printed.contains("Sell? (yes/no; Enter for yes)"), printed);
        assertTrue(printed.contains("Text? (Enter for \"a\\nb\")"), printed);
        assertTrue(printed.contains("Name? (Enter for \"\")"), printed);
    }

    @Test
    void aBlankLineAnswersNothingWithoutAStart() {
        assertEquals(7, console("\n7\n", new ByteArrayOutputStream()).value("Rounds?", int.class, null));
    }
}
