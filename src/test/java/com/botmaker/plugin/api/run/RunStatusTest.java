// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.run;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RunStatusTest {

    private static byte[] png(int size) {
        byte[] bytes = new byte[size];
        bytes[0] = (byte) 0x89;
        bytes[1] = 'P';
        bytes[2] = 'N';
        bytes[3] = 'G';
        return bytes;
    }

    private static byte[] jpeg() {
        return new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x10};
    }

    @Test
    void stepsBuildAStatusWithItsParts() {
        RunStatus status = RunStatus.of(" Approve the sign-in on your phone ").progress(3, 7)
                .fact("Account", " gerard ").fact("Screen", null).picture(png(16), "The number").picture(jpeg())
                .waitsOnYou();
        assertEquals("Approve the sign-in on your phone", status.headline());
        assertTrue(status.hasProgress());
        assertEquals(3, status.done());
        assertEquals(7, status.total());
        assertEquals(List.of("Account", "Screen"), status.facts().stream().map(RunStatus.Fact::name).toList());
        assertEquals("gerard", status.facts().getFirst().value());
        assertEquals("", status.facts().get(1).value());
        assertEquals(2, status.pictures().size());
        assertTrue(status.pictures().getFirst().isPng());
        assertFalse(status.pictures().get(1).isPng());
        assertEquals("The number", status.pictures().getFirst().caption());
        assertTrue(status.isWaiting());
        assertEquals("Approve the sign-in on your phone · Account: gerard · Screen", status.words());
        assertFalse(RunStatus.of("Working").isWaiting());
    }

    @Test
    void progressIsClampedAndAZeroTotalClearsIt() {
        RunStatus status = RunStatus.of("Working");
        assertFalse(status.hasProgress());
        assertEquals(5, status.progress(9, 5).done());
        assertEquals(0, status.progress(-2, 5).done());
        assertFalse(status.progress(3, 7).progress(1, 0).hasProgress());
    }

    @Test
    void capsCutTextAndDropWhatIsPastThem() {
        String longText = "x".repeat(2000);
        RunStatus status = RunStatus.of(longText);
        assertEquals(RunStatus.MAX_HEADLINE, status.headline().length());
        assertTrue(status.headline().endsWith("…"));

        RunStatus facts = status.fact(longText, longText);
        assertEquals(RunStatus.MAX_FACT_NAME, facts.facts().getFirst().name().length());
        assertEquals(RunStatus.MAX_FACT_VALUE, facts.facts().getFirst().value().length());
        for (int i = 0; i < 10; i++) facts = facts.fact("f" + i, "v");
        assertEquals(RunStatus.MAX_FACTS, facts.facts().size(), "a 7th fact is dropped");

        RunStatus pictures = status.picture(png(RunStatus.MAX_PICTURE_BYTES + 1));
        assertTrue(pictures.pictures().isEmpty(), "a picture over 512 KB is dropped");
        pictures = pictures.picture(png(RunStatus.MAX_PICTURE_BYTES), longText);
        assertEquals(1, pictures.pictures().size(), "one of exactly 512 KB is kept");
        assertEquals(RunStatus.MAX_CAPTION, pictures.pictures().getFirst().caption().length());
        for (int i = 0; i < 10; i++) pictures = pictures.picture(png(8));
        assertEquals(RunStatus.MAX_PICTURES, pictures.pictures().size(), "a 7th picture is dropped");
    }

    @Test
    void aCutNeverSplitsACharacterNorEndsInASpace() {
        String emoji = "x".repeat(RunStatus.MAX_HEADLINE - 2) + "😀" + "tail";
        String cut = RunStatus.of(emoji).headline();
        assertFalse(Character.isHighSurrogate(cut.charAt(cut.length() - 2)), "no lone half of the emoji");
        assertTrue(cut.endsWith("x…"));
        String spaced = "x".repeat(RunStatus.MAX_HEADLINE - 3) + "   tail";
        assertTrue(RunStatus.of(spaced).headline().endsWith("x…"));
    }

    @Test
    void pictureBytesAreCopiedInAndOut() {
        byte[] given = png(8);
        RunStatus status = RunStatus.of("Look").picture(given);
        given[7] = 42;
        byte[] read = status.pictures().getFirst().bytes();
        assertEquals(0, read[7], "changing what was given changes nothing");
        read[7] = 43;
        assertEquals(0, status.pictures().getFirst().bytes()[7], "changing what was read changes nothing");
        assertArrayEquals(png(8), status.pictures().getFirst().bytes());
    }

    @Test
    void wrongInputIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> RunStatus.of(" "));
        assertThrows(IllegalArgumentException.class, () -> RunStatus.of(null));
        assertThrows(IllegalArgumentException.class, () -> RunStatus.of("a").fact(" ", "v"));
        assertThrows(IllegalArgumentException.class, () -> RunStatus.of("a").picture(new byte[0]));
        assertThrows(IllegalArgumentException.class, () -> RunStatus.of("a").picture(new byte[]{1, 2, 3, 4}));
    }

    @Test
    void noneStaysNoneThroughEveryStep() {
        RunStatus none = RunStatus.none();
        assertTrue(none.isNone());
        assertSame(none, none.progress(1, 2).fact("a", "b").picture(png(8)).waitsOnYou());
        assertEquals("", none.words());
        assertFalse(none.isWaiting());
        assertFalse(RunStatus.of("Working").isNone());
    }

    @Test
    void equalStatusesAreEqualPicturesByTheirBytes() {
        RunStatus one = RunStatus.of("Look").fact("a", "b").picture(png(8), "c").waitsOnYou();
        RunStatus two = RunStatus.of("Look").fact("a", "b").picture(png(8), "c").waitsOnYou();
        assertEquals(one, two);
        assertEquals(one.hashCode(), two.hashCode());
        assertNotEquals(one, RunStatus.of("Look").fact("a", "b").picture(png(8), "c"));
        byte[] other = png(8);
        other[7] = 1;
        assertNotEquals(one, RunStatus.of("Look").fact("a", "b").picture(other, "c").waitsOnYou());
    }

    @Test
    @ResourceLock(Resources.SYSTEM_OUT)
    void theConsolePrintsAWaitOnceWhenItChanges() {
        PrintStream out = System.out;
        ByteArrayOutputStream printed = new ByteArrayOutputStream();
        System.setOut(new PrintStream(printed, true, StandardCharsets.UTF_8));
        try {
            RunChannel console = RunChannel.console();
            console.status(null);
            console.status(RunStatus.of("Working"));
            console.status(RunStatus.of("Tap 64 on your phone").waitsOnYou());
            console.status(RunStatus.of("Tap 64 on your phone").waitsOnYou());
            console.status(RunStatus.none());
            console.status(RunStatus.of("Tap 64 on your phone").waitsOnYou());
        } finally {
            System.setOut(out);
        }
        assertEquals("Tap 64 on your phone\nTap 64 on your phone\n",
                printed.toString(StandardCharsets.UTF_8).replace("\r\n", "\n"));
    }

    @Test
    void anAskWithACardReachesAnOldHostAsItsHeadline() {
        AtomicReference<String> asked = new AtomicReference<>();
        RunChannel old = new RunChannel() {
            @Override
            public Optional<String> ask(AskKind kind, String prompt, List<String> choices) {
                asked.set(kind.id() + " " + prompt + " " + choices);
                return Optional.of("ok");
            }
        };
        RunStatus card = RunStatus.of("Pick every tile with a bus").picture(png(8)).waitsOnYou();
        assertEquals(Optional.of("ok"), old.ask(card, AskKind.CHOICE, List.of("1", "2")));
        assertEquals("choice Pick every tile with a bus [1, 2]", asked.get());
    }
}
