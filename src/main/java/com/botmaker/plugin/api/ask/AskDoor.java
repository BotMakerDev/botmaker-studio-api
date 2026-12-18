// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.ask;

import java.util.Optional;
import java.util.concurrent.CancellationException;

/**
 * Where the bot's runtime asks the person running it (2026-12-18): the host's window, Studio, a tool, the phone.
 * Implemented by the runtime only, found by {@link java.util.ServiceLoader}; with none, {@link Ask} asks on the console.
 */
public interface AskDoor {
    /**
     * Asks {@code question} and waits for the answer.
     *
     * @return the answer, or empty when this host cannot ask (the console asks instead)
     * @throws CancellationException when the person cancelled, or the run stopped while asking
     */
    Optional<Answer> ask(Question question);
}
