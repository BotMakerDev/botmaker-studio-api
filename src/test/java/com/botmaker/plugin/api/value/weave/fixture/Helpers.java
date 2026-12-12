// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.value.weave.fixture;

/** Static factories of another type. */
public final class Helpers {

    private Helpers() {}

    public static Tap tapAt(String target) {
        return Tap.on(target);
    }

    /** A value built by its constructor outside its class, then linked: not a factory, it answers {@code Object}. */
    public static Object built(int level) {
        return new Volume(level).louder();
    }

    /** A record rebuilt whole by its canonical constructor, then linked: a copy, which starts no chain. */
    public static Object copied(String target) {
        return new Tap(target, java.util.List.of(), true, null).serves("g");
    }

    /** A subclass whose links are all its superclass's, built here: answers {@code Object}, so not a factory. */
    public static Object loud(int level) {
        return new Volume.Loud(level);
    }

    /** A constant, not a factory: answers another class's value and takes nothing. */
    public static Tap seed() {
        return Tap.on("seed");
    }
}
