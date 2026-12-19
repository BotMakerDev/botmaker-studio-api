// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api;

/**
 * A class giving what the plugin's showcase bot holds, named by {@link PluginDeclaration#showcase(Class[])}.
 * See {@link TypeHolder} for how a holder is built and asked.
 */
public interface ShowcaseHolder {

    /** What the showcase holds beyond what binding writes into a new bot — {@link StudioPlugin#showcase()}. */
    Showcase showcase();
}
