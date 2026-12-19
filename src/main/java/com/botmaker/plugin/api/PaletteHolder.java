// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api;

import com.botmaker.plugin.api.palette.PaletteSteps;

/**
 * The class giving a plugin's palette, named by {@link PluginDeclaration#palette(Class)}: the library's classes the
 * insert menus offer and what is said about their members. See {@link TypeHolder} for how a holder is built and
 * asked.
 */
public interface PaletteHolder {

    /** The palette's steps — {@link StudioPlugin#palette()}. */
    PaletteSteps palette();
}
