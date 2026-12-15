// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api;

import com.botmaker.plugin.api.run.Pin;
import com.botmaker.plugin.api.run.RunEntry;
import com.botmaker.plugin.api.run.RunProperty;
import com.botmaker.plugin.api.run.RunWatcher;
import com.botmaker.plugin.api.run.ViewedRun;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.function.Consumer;

/**
 * The open project's bot, as a running process — start it, stop it, and hear about it.
 *
 * <p>Every member here passes the host-only test on {@link StudioServices} for the same reason: the host
 * compiled the project, holds its resolved classpath and owns the process it launched. A plugin cannot start
 * a bot, cannot learn that one exited, and cannot discover a pid it never spawned. It is a
 * <b>capability</b> — nothing in this interface names a concept belonging to any plugin's API.
 *
 * <h2>Telemetry crosses as its own wire bytes, and that is the whole reason it can cross at all</h2>
 *
 * <p>{@link #onTelemetry} hands over <em>one encoded frame</em>, and this module has no idea what is in it.
 * The format belongs to whichever runtime the bot is built on, and that runtime decodes its own wire: a
 * decoded shape crossing here would be a vocabulary, which is exactly what the contract refuses to carry. A host
 * that relays a frame it cannot read is doing its job.
 *
 * <p>Bytes rather than text because the wire already <em>is</em> bytes and has exactly one definition. A
 * text rendering would be a second encoding of the same thing, owned by neither end and drifting from
 * both.
 *
 * <h2>Nothing here is guaranteed to do anything</h2>
 *
 * <p>{@link #NONE} is what a host that does not run bots answers, and it is total: no run ever starts, no
 * listener ever fires, and unregistering is a no-op. A plugin therefore never null-checks and never asks
 * whether the host supports running — it registers, and a host with nothing to say says nothing.
 */
public interface Runs {

    /**
     * Requests a run of the open project, exactly as the host's own Run action does — the same compile, the
     * same classpath, the same process.
     *
     * <p>Asynchronous and advisory. It returns before the bot has started, may be refused (a project that
     * does not compile, a run already in flight), and the only honest way to learn what happened is
     * {@link #onStateChanged}.
     */
    void start();

    /**
     * Requests a run of {@code entry}, a run a loaded plugin declares, exactly as its toolbar button would — the same
     * compile, classpath, JVM options, run log and end-of-run dialog, the bot's value holders as its {@code args}.
     * What a plugin's own window calls to start an entry it declared {@link RunEntry#offBar() off the bar}.
     *
     * <p>Asynchronous and advisory like {@link #start()}: refused while a run goes, or when no loaded plugin declares
     * {@code entry}. A host that runs no bots ignores it, which is what this default does.
     */
    default void start(RunEntry entry) {
    }

    /**
     * Requests a run of {@code entry} with {@code arguments}, as the assistant's start with arguments does: a JSON-like
     * object keyed by the names of the entry's {@link RunEntry#takes parameters}, read by its {@code main} with
     * {@link com.botmaker.plugin.api.run.RunArguments#read}. What a plugin's own window calls when it asked its user for
     * them (a goal typed beside the button). No field is a secret: arguments cross on the run's command line.
     *
     * <p>Asynchronous and advisory like {@link #start(RunEntry)}, and refused, said on the status line, when an argument
     * does not fit the entry's parameters. {@code null} or empty is {@link #start(RunEntry)}. A host that runs no bots
     * ignores it; this default starts the entry only when no argument is given, since it cannot hand any on.
     */
    default void start(RunEntry entry, Map<String, ?> arguments) {
        if (arguments == null || arguments.isEmpty()) start(entry);
    }

    /**
     * Requests a run of {@code entry} with {@code arguments}, as {@link #start(RunEntry, Map)} does, its row of the
     * bot's pools dealt with {@code pins}: each a value of one of the plugin's pools ({@link Pin#of}), which the host
     * writes as the dealing does, or a pin the plugin's user wrote ({@link Pin#written}). What a plugin's tool calls to
     * run its entry on what its user is looking at (the device a map tool watches), where the dealer's own pick would
     * be another.
     *
     * <p>Every run is dealt a row; a pin only fixes part of it. Asynchronous and advisory like
     * {@link #start(RunEntry)}: refused, said on the status line, when a pin names no free candidate or does not read.
     * {@code null} or empty pins is {@link #start(RunEntry, Map)}, which this default calls on a host that deals none.
     */
    default void start(RunEntry entry, Map<String, ?> arguments, List<Pin> pins) {
        start(entry, arguments);
    }

    /** Requests that a running bot stop. Advisory and asynchronous, exactly like {@link #start()}. */
    void stop();

    /** Whether a bot is running right now. A moment later it may not be. */
    boolean isRunning();

    /**
     * The running bot's process id, or empty when none is running.
     *
     * <p>For the things only a pid can do — a signal, a priority, a process-level probe. A plugin that acts
     * on it owns what that does to somebody's bot: {@code SIGSTOP} freezes it wherever it happens to be, and
     * any wall-clock timing the bot keeps skews across the pause.
     */
    OptionalLong pid();

    /**
     * Registers {@code listener} for run state — {@code true} when a bot starts, {@code false} when one
     * stops — and returns the way to unregister it.
     *
     * <p>Closing the returned handle is required rather than tidy: a plugin outlives every project bound to
     * it, so a listener left registered accumulates one copy per project opened. Close it in
     * {@link StudioPlugin#projectClosing()}, which exists for exactly this kind of thing.
     *
     * <p>The thread is the host's and is not promised. A listener that touches UI must hop to the JavaFX
     * application thread itself.
     */
    AutoCloseable onStateChanged(Consumer<Boolean> listener);

    /**
     * Registers {@code listener} for the running bot's telemetry, one encoded frame at a time, and returns
     * the way to unregister it.
     *
     * <p>The frame is opaque here — see the note above on why it is bytes. A host with no telemetry to relay
     * simply never calls the listener, which is indistinguishable from a bot that writes none, and is meant
     * to be.
     *
     * <p><b>The array is not the listener's to modify.</b> One frame is delivered to every registered
     * listener, so a listener that writes into it corrupts what the next one reads. Read it, decode it, and
     * do not keep it: nothing promises it stays valid after the call returns.
     *
     * <p>Same two rules as {@link #onStateChanged}: close the handle in
     * {@link StudioPlugin#projectClosing()}, and assume nothing about the thread.
     */
    AutoCloseable onTelemetry(Consumer<byte[]> listener);

    /**
     * The open bot's live runs, oldest first: its own run and every run of several started at once, each as the host
     * names it ({@link ViewedRun#id()} is what {@link #watch} takes). For a window that shows any run live and lets
     * its user pick one. Empty when nothing runs, or on a host that runs no bots, which is what this default answers.
     */
    default List<ViewedRun> going() {
        return List.of();
    }

    /**
     * Registers {@code changed}, called whenever {@link #going()} changes (a run started or ended), and returns the
     * way to unregister it. Same two rules as {@link #onStateChanged}: close the handle in
     * {@link StudioPlugin#projectClosing()}, and assume nothing about the thread. A host that runs no bots never
     * calls it.
     */
    default AutoCloseable onGoing(Runnable changed) {
        return () -> {
        };
    }

    /**
     * Watches the live run {@code runId} (one of {@link #going()}): its telemetry and the host's capture of what it
     * shows reach {@code watcher} until the returned handle is closed or the run ends ({@link RunWatcher#ended()}).
     * The host captures a run only while some watch of it is open, so close the handle as soon as the window stops
     * showing it. A host with no screen gives telemetry only; a run id that is not going ends the watch at once. A
     * host that runs no bots never calls the watcher, which is what this default does.
     */
    default AutoCloseable watch(String runId, RunWatcher watcher) {
        return () -> {
        };
    }

    /** A host that runs no bots: nothing starts, nothing fires, and unregistering does nothing. */
    Runs NONE = new Runs() {

        @Override
        public void start() {
        }

        @Override
        public void stop() {
        }

        @Override
        public boolean isRunning() {
            return false;
        }

        @Override
        public OptionalLong pid() {
            return OptionalLong.empty();
        }

        @Override
        public AutoCloseable onStateChanged(Consumer<Boolean> listener) {
            return () -> {
            };
        }

        @Override
        public AutoCloseable onTelemetry(Consumer<byte[]> listener) {
            return () -> {
            };
        }
    };

    /**
     * What the system property {@code property} names holds for every run of this bot <b>on this machine</b>,
     * read as its type; empty when it is unset or its text does not read.
     *
     * <p>For a fact about running the bot here rather than about the bot — what this computer launched last, say
     * — so it must never be committed with the project, never be published with it, and still reach the bot's
     * process. The host keeps it beside the project in its own git-excluded state and passes it to every run and
     * debug session as {@code -D<name>=<text>}; a bot run any other way passes its own {@code -D}. Host-only
     * because the host owns both halves: the checkout's local state and the process it launches. A fact about the
     * bot is Java in the bot ({@code @Param}), never a run property.
     *
     * <p>A plugin names only its own properties. A host that runs no bots keeps nothing and answers empty.
     */
    default <T> Optional<T> get(RunProperty<T> property) {
        return Optional.empty();
    }

    /**
     * Sets {@code property} for every later run on this machine; {@code null} clears it. A run already in flight
     * keeps what it started with. A host that runs no bots ignores it.
     */
    default <T> void set(RunProperty<T> property, T value) {
    }

    /**
     * The run property that turns a bot's debug output on: every run on this machine is started with
     * {@code -Dbotmaker.debug=true} while the host's own toggle is on, and {@code false} while it is off.
     * Unset means the bot decides for itself.
     *
     * <p>The one property the host names rather than a plugin, because the toggle is the host's: showing a run's
     * log is what hosting a run is. A plugin reads and sets it through {@link #get}/{@link #set} like any other;
     * a runtime that has no debug output ignores it.
     */
    RunProperty<Boolean> DEBUG = RunProperty.of("botmaker.debug",
            text -> switch (text.trim().toLowerCase(java.util.Locale.ROOT)) {
                case "true" -> Boolean.TRUE;
                case "false" -> Boolean.FALSE;
                default -> null;
            }, String::valueOf);

    /**
     * Registers {@code listener} for the running bot's trace, one {@link TraceLine} at a time, and returns the
     * way to unregister it.
     *
     * <p>The host reads each line off the bot's own output channel and hands over what it read; a line this
     * host could not read is not delivered. Unlike {@link #onTelemetry}, the value is a shape — see
     * {@link TraceLine} on why a log line is a capability rather than a vocabulary. A host that shows no trace
     * never calls the listener, which is what this default does.
     *
     * <p>Same two rules as {@link #onStateChanged}: close the handle in {@link StudioPlugin#projectClosing()},
     * and assume nothing about the thread.
     */
    default AutoCloseable onTrace(Consumer<TraceLine> listener) {
        return () -> {
        };
    }

    /**
     * Whether this host can freeze the running bot ({@link #pause()}) here.
     *
     * <p>Pausing a process is a capability of whoever launched it, not of what the bot is built on, so it is
     * the host's. A host that cannot — no running bot, a platform with no way to suspend a process — answers
     * {@code false}, and {@link #pause()} and {@link #resume()} do nothing.
     */
    default boolean canPause() {
        return false;
    }

    /**
     * Freezes the running bot where it is, until {@link #resume()} or {@link #stop()}.
     *
     * <p>The whole process stops, mid-action if that is where it was: a key held down stays down for whatever
     * receives it, and any wall-clock timing the bot keeps skews across the pause. Advisory, like
     * {@link #start()}; nothing happens when {@link #canPause()} is false or nothing runs.
     */
    default void pause() {
    }

    /** Lets a {@link #pause() paused} bot carry on. Nothing happens when it is not paused. */
    default void resume() {
    }

    /** Whether the running bot is paused right now. {@code false} when nothing runs. */
    default boolean isPaused() {
        return false;
    }
}
