// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api;

/**
 * A class opening again a window of the plugin's that the host closed to rebind it, named by
 * {@link PluginDeclaration#reopen(Class[])}. See {@link TypeHolder} for how a holder is built and asked.
 */
public interface ReopenHolder {

    /**
     * Opens again the window the plugin {@link Dialogs#keep kept} under {@code key}, on the copy of the plugin the host
     * has just bound — {@link StudioPlugin#reopen(String, StudioServices)}. Asked on the UI thread.
     *
     * @param key      what the window answered as it closed
     * @param services the project bound again, the same one the window was of
     * @return whether this holder opened it; false for a key it does not know, which the next holder is asked
     */
    boolean reopen(String key, StudioServices services);
}
