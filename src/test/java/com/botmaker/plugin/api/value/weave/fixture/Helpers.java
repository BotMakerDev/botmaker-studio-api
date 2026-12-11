// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.value.weave.fixture;

/** Static factories of another type. */
public final class Helpers {

    private Helpers() {}

    public static Tap tapAt(String target) {
        return Tap.on(target);
    }

    /** A constant, not a factory: answers another class's value and takes nothing. */
    public static Tap seed() {
        return Tap.on("seed");
    }
}
