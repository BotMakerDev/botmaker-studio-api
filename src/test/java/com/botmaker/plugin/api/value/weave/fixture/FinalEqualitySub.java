// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.value.weave.fixture;

/** A class that cannot hold a name: its superclass's equality is final. */
public final class FinalEqualitySub extends FinalEquality {

    public static FinalEqualitySub make() {
        return new FinalEqualitySub();
    }
}
