// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.run;

import com.botmaker.plugin.api.StudioServices;

import java.awt.Graphics2D;
import java.util.Optional;

/**
 * What the host's Remote Pilot shows of one live run (2026-11-26): the plugin only names the thing, the host does the
 * capture, the encoding and the input. Given by a {@link com.botmaker.plugin.api.RunViewHolder}, one new instance for
 * each run and one while no run goes (2026-11-27: the pilot then shows what a run would), built only in the process
 * that owns the project. An instance is dropped without a call when its run starts or ends, so it holds nothing that
 * needs closing.
 *
 * <p>A run whose plugin gives no view shows the run's own place instead. The host asks {@link #target()} again each
 * time the callback {@link #start} gave was called, and may ask at any time, from any thread; answer fast and never block.
 */
public interface RunView {

    /** What the run shows now, or empty when there is nothing to show; see {@link #reason()}. */
    Optional<ViewTarget> target();

    /** Why {@link #target()} is empty, a sentence for the phone ("The game window is closed."); none by default. */
    default Optional<String> reason() {
        return Optional.empty();
    }

    /**
     * What the bot would have started in a private display, when its settings keep the game off the real desktop and
     * its target can run there: the host's Remote Pilot offers Background mode for it. Empty by default, and when
     * the settings keep the game on the desktop, there is no launch target, or the target runs off the desktop
     * already (an emulator app). Asked from the view built while no run goes; any thread, answer fast.
     */
    default Optional<BackgroundLaunch> background() {
        return Optional.empty();
    }

    /**
     * One telemetry frame of this run, as the bytes the run's own agent wrote (the same bytes
     * {@link com.botmaker.plugin.api.Runs#onTelemetry} gives), as the message the Remote Pilot's phone draws over the
     * picture (a match box, a click): the host knows no plugin's frame format, so the plugin turns it. Empty when the
     * frame draws nothing or cannot be read. Called on the thread that delivers frames; answer fast.
     */
    default Optional<String> overlay(byte[] frame) {
        return Optional.empty();
    }

    /**
     * One telemetry frame of this view's run, the same bytes {@link #overlay} reads, given to every view of the run
     * whatever it draws (2026-12-15): for a view whose target only the run itself knows, a run of several started at
     * once that picked its own device, so it learns the target from what the run says. A view whose target changed
     * calls the {@code changed} it was started with. Called on the thread that delivers frames; answer fast. Nothing
     * by default.
     */
    default void telemetry(byte[] frame) {
    }

    /**
     * Draws over one picture of this view's run what the run found and did lately, as the plugin's own windows draw it
     * (2026-12-15): a run recorded with its boxes is each picture the host captured, painted by every view of the run
     * before it is written. {@code on} draws on a picture {@code width}×{@code height} pixels of the view's target as
     * the host captured it, which may be smaller than the run's own; what is drawn comes from what {@link #telemetry}
     * told so far. Called on the recording's thread, so a view keeps what it paints safe to read from there; answer
     * fast. Draws nothing by default.
     */
    default void paint(Graphics2D on, int width, int height) {
    }

    /**
     * The project this view belongs to and what to call when {@link #target()} may have changed (the window opened
     * or closed). Called once, before the first {@link #target()}, from a host thread; a view that needs neither may
     * ignore it.
     */
    default void start(StudioServices services, Runnable changed) {
    }

    /**
     * {@link #start(StudioServices, Runnable)} told which run this view is for (2026-11-27): a host that knows the run
     * calls this one, whose default calls the other, so a view that does not care overrides neither. The run's view
     * that is built while none goes gets no run; the host calls the two-argument form for it.
     */
    default void start(StudioServices services, ViewedRun run, Runnable changed) {
        start(services, changed);
    }
}
