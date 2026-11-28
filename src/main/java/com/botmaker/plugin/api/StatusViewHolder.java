// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api;

import com.botmaker.plugin.api.run.StatusView;

/**
 * A class giving the plugin's own view of how one of its runs is going, named by
 * {@link PluginDeclaration#statusViews(Class[])}. A view links JavaFX: a host without it never asks. See
 * {@link TypeHolder} for how a holder is built and asked.
 */
public interface StatusViewHolder {

    /** A new view, asked each time the host shows a run of the plugin — {@link StudioPlugin#statusViews()}. */
    StatusView view();
}
