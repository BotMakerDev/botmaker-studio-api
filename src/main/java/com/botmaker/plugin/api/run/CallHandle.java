// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.run;

import com.botmaker.bot.calls.CallResult;

import java.util.concurrent.CompletionStage;

/** One call {@link BotCalls#start} started, until it ends. The plugin that started it stops it, or the host when it quits. */
public interface CallHandle {

    /** Its id among the live runs, as the Runs window and {@link LiveRuns} know it. */
    String runId();

    /** Its end: done, failed with the called bot's words, or stopped. Completed on a thread of the host's. */
    CompletionStage<CallResult> ended();

    /** Ends it, its process killed when it does not end by itself within a few seconds; nothing once it ended. */
    void stop();
}
