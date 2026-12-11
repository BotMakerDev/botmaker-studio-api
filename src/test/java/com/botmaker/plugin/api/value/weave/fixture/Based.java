// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.value.weave.fixture;

/** A class that cannot hold a name: its superclass has no no-argument constructor. */
public final class Based extends Base {

    private Based() {
        super(1);
    }

    public static Based make() {
        return new Based();
    }
}
