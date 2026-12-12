// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.value.weave.fixture;

/** A class whose one link is its own: {@link Loud}, its subclass, links only through it. */
public class Volume {

    private final int level;

    public Volume(int level) {
        this.level = level;
    }

    public int level() {
        return level;
    }

    public Volume louder() {
        return new Volume(level + 1);
    }

    /** A subclass with no link of its own, built outside its nest by {@link Helpers#loud}. */
    public static final class Loud extends Volume {

        public Loud(int level) {
            super(level);
        }
    }
}
