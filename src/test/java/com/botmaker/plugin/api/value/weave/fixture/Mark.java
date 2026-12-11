// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.value.weave.fixture;

/** A sealed interface whose one permitted record can hold a name. */
public sealed interface Mark permits Mark.One {

    record One(String text) implements Mark {}
}
