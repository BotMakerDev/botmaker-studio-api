// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.value.weave.fixture;

/** A sealed interface with a static factory, an abstract link and a default one. */
public sealed interface Step permits Tap, Pause {

    static Step idle() {
        return Pause.of(0);
    }

    Step then(Step next);

    default Step twice() {
        return then(this);
    }
}
