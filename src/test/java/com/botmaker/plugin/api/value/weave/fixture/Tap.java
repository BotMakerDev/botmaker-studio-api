// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.value.weave.fixture;

import java.util.List;

/** A record with a factory, links, a link made of another, and a covariant link (so a bridge). */
public record Tap(String target, List<String> serves, boolean isFree, Step next) implements Step {

    public static Tap on(String target) {
        return new Tap(target, List.of(), false, null);
    }

    public Tap serves(String... goals) {
        return new Tap(target, List.of(goals), isFree, next);
    }

    public Tap free() {
        return with(true);
    }

    public Tap with(boolean free) {
        return new Tap(target, serves, free, next);
    }

    public Tap hinted(Hint hint) {
        return this;
    }

    public Tap marked(Mark... marks) {
        return this;
    }

    @Override
    public Tap then(Step step) {
        return new Tap(target, serves, isFree, step);
    }
}
