// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api;

import com.botmaker.plugin.api.run.PluginPool;
import com.botmaker.plugin.api.run.RunStart;

/**
 * A class saying what a run is about to be, once it was dealt its row (2026-12-04): its scope and the locks it holds,
 * named by {@link PluginDeclaration#starts(Class[])}. See {@link TypeHolder} for how a holder is built and asked.
 *
 * <p>Asked before every run a pool's dealing starts, while the host holds this PC's runs still, with or without a bot
 * open and with no JavaFX: read only your data of this PC, never a device, and answer fast. A start that throws starts
 * no run, your plugin named.
 */
public interface StartHolder {

    /**
     * The run's scope and locks; {@code null} reads as {@link RunStart#NONE}.
     *
     * @param picks    what the run was dealt, every plugin's pools and yours
     * @param services the host's services; {@link StudioServices#hostValues()} is your data of this PC
     */
    RunStart start(PluginPool.Picks picks, StudioServices services);
}
