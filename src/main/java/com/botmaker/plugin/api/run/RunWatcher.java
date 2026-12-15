// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.run;

import java.awt.image.BufferedImage;

/**
 * What a plugin hears of one live run it watches ({@link com.botmaker.plugin.api.Runs#watch}): the run's own telemetry
 * and the host's capture of what the run shows, so a window can draw any run of the open bot live, several runs at
 * once included, not only the one run {@link com.botmaker.plugin.api.Runs#onTelemetry} hears.
 *
 * <p>Every method is called on a host thread and must answer fast: hop to the UI thread to draw, and drop work rather
 * than queue it. The host captures only while some watcher of the run is open, so a closed watch costs nothing.
 */
public interface RunWatcher {

    /**
     * One encoded telemetry frame of the watched run, opaque here exactly as {@link
     * com.botmaker.plugin.api.Runs#onTelemetry} gives it. The array is not the watcher's to modify or keep.
     */
    default void telemetry(byte[] frame) {
    }

    /**
     * The host's latest capture of what the watched run shows, the target its plugin's {@link RunView} names (its
     * window or emulator). A host with no screen captures nothing and never calls it. The image is the watcher's.
     */
    default void frame(BufferedImage image) {
    }

    /**
     * No picture of the run now, and why, in the user's words (its window is closed, its emulator is gone). Frames
     * may come again once it is back.
     */
    default void unavailable(String reason) {
    }

    /** The watched run ended; nothing more comes and the watch is closed. */
    default void ended() {
    }
}
