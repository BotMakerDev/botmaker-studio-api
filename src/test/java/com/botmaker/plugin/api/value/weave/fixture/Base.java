// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.value.weave.fixture;

/** A superclass with no no-argument constructor. */
public class Base {

    public Base(int size) {
        if (size < 0) throw new IllegalArgumentException("size");
    }
}
