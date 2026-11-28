// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.run;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * How one of a plugin's runs is going, told by {@link RunChannel#status(RunStatus)}: a headline ("Signing in
 * gerard"), an optional progress (3 of 7), a few facts in order ("Screen", "Password"), a few stills the plugin
 * chooses (the number Google shows on the phone), and whether the run <b>waits on its user</b>, the card's amber
 * state. Every surface draws it as sent (the Runs window, the editor bar, the status bar, the desktop notice, the
 * phone); in the host's window the plugin may also draw it itself ({@link StatusView}). An ask carries the same card
 * ({@link RunChannel#ask(RunStatus, AskKind, List)}). Spec {@code
 * docs/superpowers/specs/2026-11-29-run-waits-on-you-design.md}.
 *
 * <p>Built by steps, each answering a copy: {@code RunStatus.of("Approve the sign-in on your phone")
 * .fact("Account", "gerard").picture(png, "The number on screen").waitsOnYou()}; {@link #none()} when the plugin
 * has nothing to tell. Names no screen, instance or goal: the words and pictures are the plugin's own.
 *
 * <p><b>Capped, never refused for size</b>: a headline over {@value #MAX_HEADLINE} characters, a fact's name over
 * {@value #MAX_FACT_NAME} or value over {@value #MAX_FACT_VALUE}, a caption over {@value #MAX_CAPTION} are cut; a
 * fact past the {@value #MAX_FACTS}th, a picture past the {@value #MAX_PICTURES}th or over {@value #MAX_PICTURE_BYTES}
 * bytes is dropped. A status never blocks the run and carries no secret: a picture of what the screen shows, never a
 * typed value.
 */
public final class RunStatus {

    /** The most characters a headline keeps. */
    public static final int MAX_HEADLINE = 500;
    /** The most facts a status keeps. */
    public static final int MAX_FACTS = 6;
    /** The most characters a fact's name keeps. */
    public static final int MAX_FACT_NAME = 40;
    /** The most characters a fact's value keeps. */
    public static final int MAX_FACT_VALUE = 200;
    /** The most pictures a status keeps. */
    public static final int MAX_PICTURES = 6;
    /** The most bytes one picture may have; a bigger one is dropped. */
    public static final int MAX_PICTURE_BYTES = 512 * 1024;
    /** The most characters a picture's caption keeps. */
    public static final int MAX_CAPTION = 200;

    private static final RunStatus NONE = new RunStatus("", 0, 0, List.of(), List.of(), false);

    private final String headline;
    private final int done;
    private final int total;
    private final List<Fact> facts;
    private final List<Picture> pictures;
    private final boolean waiting;

    private RunStatus(String headline, int done, int total, List<Fact> facts, List<Picture> pictures,
                      boolean waiting) {
        this.headline = headline;
        this.done = done;
        this.total = total;
        this.facts = facts;
        this.pictures = pictures;
        this.waiting = waiting;
    }

    /**
     * A status with this headline, no progress, facts or pictures, not waiting.
     *
     * @throws IllegalArgumentException when the headline is {@code null} or blank
     */
    public static RunStatus of(String headline) {
        if (headline == null || headline.isBlank()) {
            throw new IllegalArgumentException("A run status needs a headline");
        }
        return new RunStatus(cut(headline.strip(), MAX_HEADLINE), 0, 0, List.of(), List.of(), false);
    }

    /** Nothing to tell: told to {@link RunChannel#status} it clears the plugin's last status for the run. */
    public static RunStatus none() {
        return NONE;
    }

    /**
     * A copy with this progress, {@code done} of {@code total}; a total of zero or less clears it, and {@code done} is
     * kept between zero and the total. On {@link #none()}, none.
     */
    public RunStatus progress(int done, int total) {
        if (this == NONE) return NONE;
        if (total <= 0) return new RunStatus(headline, 0, 0, facts, pictures, waiting);
        return new RunStatus(headline, Math.clamp(done, 0, total), total, facts, pictures, waiting);
    }

    /**
     * A copy with one more fact after the others ("Screen", "Password"); a fact past the {@value #MAX_FACTS}th is
     * dropped, a long name or value cut. On {@link #none()}, none.
     *
     * @param value what the fact says; {@code null} reads as empty
     * @throws IllegalArgumentException when the name is {@code null} or blank
     */
    public RunStatus fact(String name, String value) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("A run status fact needs a name");
        if (this == NONE || facts.size() >= MAX_FACTS) return this;
        Fact fact = new Fact(cut(name.strip(), MAX_FACT_NAME), cut(value == null ? "" : value.strip(),
                MAX_FACT_VALUE));
        return new RunStatus(headline, done, total, added(facts, fact), pictures, waiting);
    }

    /** A copy with one more picture, uncaptioned: {@link #picture(byte[], String)}. */
    public RunStatus picture(byte[] image) {
        return picture(image, "");
    }

    /**
     * A copy with one more still after the others, PNG or JPEG bytes, copied in; a picture past the
     * {@value #MAX_PICTURES}th or over {@value #MAX_PICTURE_BYTES} bytes is dropped, a long caption cut. On
     * {@link #none()}, none.
     *
     * @param caption what the picture shows, for a surface that reads it out; {@code null} reads as empty
     * @throws IllegalArgumentException when the bytes are {@code null}, empty, or neither PNG nor JPEG
     */
    public RunStatus picture(byte[] image, String caption) {
        if (image == null || image.length == 0) throw new IllegalArgumentException("A run status picture is empty");
        if (!png(image) && !jpeg(image)) {
            throw new IllegalArgumentException("A run status picture is PNG or JPEG bytes");
        }
        if (this == NONE || pictures.size() >= MAX_PICTURES || image.length > MAX_PICTURE_BYTES) return this;
        Picture picture = new Picture(image.clone(), cut(caption == null ? "" : caption.strip(), MAX_CAPTION));
        return new RunStatus(headline, done, total, facts, added(pictures, picture), waiting);
    }

    /** A copy that waits on its user: the card's amber state. On {@link #none()}, none. */
    public RunStatus waitsOnYou() {
        if (this == NONE) return NONE;
        return new RunStatus(headline, done, total, facts, pictures, true);
    }

    /** The headline; empty on {@link #none()}. */
    public String headline() {
        return headline;
    }

    /** Whether a progress was given. */
    public boolean hasProgress() {
        return total > 0;
    }

    /** How much of the progress is done; zero when none was given. */
    public int done() {
        return done;
    }

    /** What the progress counts to; zero when none was given. */
    public int total() {
        return total;
    }

    /** The facts, in the order given. */
    public List<Fact> facts() {
        return facts;
    }

    /** The pictures, in the order given. */
    public List<Picture> pictures() {
        return pictures;
    }

    /** Whether the run waits on its user. */
    public boolean isWaiting() {
        return waiting;
    }

    /** Whether this is {@link #none()}. */
    public boolean isNone() {
        return this == NONE;
    }

    /**
     * The status as one line for a surface that shows text only: the headline, then each fact as {@code name: value},
     * joined by {@code " · "}; empty on {@link #none()}.
     */
    public String words() {
        if (this == NONE) return "";
        StringBuilder line = new StringBuilder(headline);
        for (Fact fact : facts) {
            line.append(" · ").append(fact.name());
            if (!fact.value().isEmpty()) line.append(": ").append(fact.value());
        }
        return line.toString();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof RunStatus that && done == that.done && total == that.total
                && waiting == that.waiting && headline.equals(that.headline) && facts.equals(that.facts)
                && pictures.equals(that.pictures);
    }

    @Override
    public int hashCode() {
        return Objects.hash(headline, done, total, facts, pictures, waiting);
    }

    @Override
    public String toString() {
        if (this == NONE) return "RunStatus.none()";
        return "RunStatus[" + words() + (hasProgress() ? ", " + done + "/" + total : "")
                + (pictures.isEmpty() ? "" : ", " + pictures.size() + " picture(s)") + (waiting ? ", waits" : "")
                + "]";
    }

    /** One fact of a status: a name and what it says. */
    public static final class Fact {
        private final String name;
        private final String value;

        private Fact(String name, String value) {
            this.name = name;
            this.value = value;
        }

        /** The fact's name ("Screen"). */
        public String name() {
            return name;
        }

        /** What it says; possibly empty. */
        public String value() {
            return value;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Fact that && name.equals(that.name) && value.equals(that.value);
        }

        @Override
        public int hashCode() {
            return Objects.hash(name, value);
        }

        @Override
        public String toString() {
            return name + ": " + value;
        }
    }

    /** One still of a status: PNG or JPEG bytes and a caption. */
    public static final class Picture {
        private final byte[] bytes;
        private final String caption;
        private final int hash;

        private Picture(byte[] bytes, String caption) {
            this.bytes = bytes;
            this.caption = caption;
            this.hash = 31 * Arrays.hashCode(bytes) + caption.hashCode();
        }

        /** The image's bytes, a copy each call. */
        public byte[] bytes() {
            return bytes.clone();
        }

        /** How many bytes the image has. */
        public int size() {
            return bytes.length;
        }

        /** Whether the bytes are PNG; otherwise JPEG. */
        public boolean isPng() {
            return png(bytes);
        }

        /** What the picture shows; possibly empty. */
        public String caption() {
            return caption;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Picture that && hash == that.hash && Arrays.equals(bytes, that.bytes)
                    && caption.equals(that.caption);
        }

        @Override
        public int hashCode() {
            return hash;
        }

        @Override
        public String toString() {
            return "Picture[" + bytes.length + " bytes" + (caption.isEmpty() ? "" : ", " + caption) + "]";
        }
    }

    private static boolean png(byte[] b) {
        return b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G';
    }

    private static boolean jpeg(byte[] b) {
        return b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF;
    }

    private static String cut(String text, int max) {
        if (text.length() <= max) return text;
        int end = max - 1;
        if (Character.isHighSurrogate(text.charAt(end - 1))) end--;
        return text.substring(0, end).stripTrailing() + "…";
    }

    private static <T> List<T> added(List<T> list, T item) {
        List<T> copy = new ArrayList<>(list);
        copy.add(item);
        return List.copyOf(copy);
    }
}
