// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.value.weave.fixture;

/** Holds a nested record. */
public final class Outer {

    private Outer() {}

    public record Inner(int n) {

        public static Inner of(int n) {
            return new Inner(n);
        }

        public Inner plus(int more) {
            return new Inner(n + more);
        }
    }
}
