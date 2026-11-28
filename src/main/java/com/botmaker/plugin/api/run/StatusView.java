// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.run;

import com.botmaker.plugin.api.StudioServices;
import javafx.scene.Node;

import java.util.List;
import java.util.Optional;

/**
 * A plugin's own view, in the host's window, of how one of its runs is going: built from the {@link RunStatus} the
 * run told, and free to show more (the SDK shows the game live with the readout framed, beside its plan). The host
 * shows it in the run's pane and in the Runs window's full view; elsewhere it draws the status itself. Given by a
 * {@link com.botmaker.plugin.api.StatusViewHolder}, a new view for each run shown.
 *
 * <p>A status crosses processes as data; a node never does. The view lives only while shown: the host calls
 * {@link #close()} once it hides it, so a live capture runs only while someone looks. Every method is called on the
 * JavaFX application thread.
 */
public interface StatusView {

    /**
     * The view's node, built once, when the host first shows it.
     *
     * @param context the run it shows, its latest status, and the way to answer an ask
     */
    Node node(Context context);

    /** The run told a new status, or an ask opened or closed; {@link Context#status()} already says it. */
    default void update(RunStatus status) {
    }

    /** The host hid the view: stop what it runs (a capture, a timer). Not shown again; a new view is asked. */
    default void close() {
    }

    /** What the host hands a {@link StatusView}. Implemented by the host only. */
    interface Context {

        /** The run's id, as the host names it. */
        String runId();

        /** The plugin's latest status of the run; {@link RunStatus#none()} before it told one. */
        RunStatus status();

        /** What the open ask of the run takes as its answer; empty while none is open. */
        Optional<AskKind> asked();

        /** The open ask's choices, in order; empty while none is open or it has none. */
        List<String> choices();

        /**
         * Answers the run's open ask, as typed or picked in the view.
         *
         * @return whether an ask was open and took it; false when none was, or another place answered it first
         */
        boolean answer(String answer);

        /** The project the run belongs to. */
        StudioServices services();
    }
}
