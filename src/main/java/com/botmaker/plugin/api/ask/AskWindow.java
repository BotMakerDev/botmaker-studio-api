// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.ask;

import java.util.Optional;
import java.util.function.Consumer;

/**
 * A window a plugin's run shows for a question on the PC it runs on (2026-12-18, spec
 * {@code 2026-12-12-ask-once-choices-design.md}), while the host asks the same question everywhere else: Studio, a
 * tool, the phone. The plugin draws it; the host runs the race. Given to
 * {@link com.botmaker.plugin.api.run.RunChannel#ask(com.botmaker.plugin.api.run.RunStatus, Question, AskWindow)}, which
 * shows it once the question is asked, takes the first answer from it or from elsewhere, and closes it either way.
 */
public interface AskWindow {

    /**
     * Shows {@code question}. Called once, on the run's asking thread; the window calls {@code answered} once, with the
     * person's answer, or with empty when they cancelled. An answer that does not fit {@link Question#checked} is
     * taken as no answer and the window stays.
     */
    void show(Question question, Consumer<Optional<Answer>> answered);

    /**
     * Closes the window: it was answered here or elsewhere, or the run stopped. Called once after {@link #show}, from
     * any thread, and safe to call after the window closed itself.
     */
    void close();
}
