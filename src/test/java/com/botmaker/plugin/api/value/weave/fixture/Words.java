// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.value.weave.fixture;

import java.util.Objects;

/** A final class whose constructor checks its argument. */
public final class Words {

    private final String text;

    private Words(String text) {
        if (text.isBlank()) throw new IllegalArgumentException("no words");
        this.text = text;
    }

    public static Words of(String text) {
        return new Words(text);
    }

    public Words and(String more) {
        return new Words(text + " " + more);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Words words && words.text.equals(text);
    }

    @Override
    public int hashCode() {
        return Objects.hash(text);
    }
}
