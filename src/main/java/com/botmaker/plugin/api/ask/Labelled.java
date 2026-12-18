// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.ask;

/**
 * A choice that names itself to the person a run asks ({@link Ask#one}, {@link Ask#ordered}): a type the author makes
 * implements it so its choices read as they should, {@code "Google Pixel 10"} rather than its {@code toString}.
 */
public interface Labelled {
    /** What the person reads for this choice. */
    String label();
}
