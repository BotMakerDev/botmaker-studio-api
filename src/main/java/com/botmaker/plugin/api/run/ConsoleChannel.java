// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.run;

/**
 * {@link RunChannel#console()}: the channel's defaults, plus the debug switch they cannot hold. Names only this
 * module and the JDK, as it runs inside a bot.
 */
final class ConsoleChannel implements RunChannel {

    private volatile boolean debug;
    private String lastWait = "";

    ConsoleChannel(boolean debug) {
        this.debug = debug;
    }

    @Override
    public boolean debug() {
        return debug;
    }

    @Override
    public void debug(boolean on) {
        debug = on;
    }

    /** Prints a waiting status's words once, when the wait changes; a working status prints nothing. */
    @Override
    public synchronized void status(RunStatus status) {
        String words = status != null && status.isWaiting() ? status.words() : "";
        if (!words.isEmpty() && !words.equals(lastWait)) System.out.println(words);
        lastWait = words;
    }
}
