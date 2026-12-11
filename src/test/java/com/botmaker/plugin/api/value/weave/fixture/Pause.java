// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.value.weave.fixture;

/** A record whose link answers the interface it implements. */
public record Pause(int millis) implements Step {

    public static Pause of(int millis) {
        return new Pause(millis);
    }

    @Override
    public Step then(Step next) {
        return new Pause(millis + 1);
    }
}
