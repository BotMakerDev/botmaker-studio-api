// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.source;

import java.util.Objects;

/**
 * Who the bot is set to play as ({@link PluginValues#identity}), built by the host (2026-12-27).
 *
 * @param code  the code a run of this identity reads from bot-api's {@code RunIdentity}: what a plugin's records are
 *              filed by. It says nothing of whose it is
 * @param shown the identity in words, for the plugin's own window only: it may be an email address, so it goes in no
 *              file, no log and no answer of an assistant's tool
 */
public record BotIdentity(String code, String shown) {

    public BotIdentity {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(shown, "shown");
    }

    /** The code alone: what a log prints of an identity says nothing of whose it is. */
    @Override
    public String toString() {
        return "BotIdentity[" + code + "]";
    }
}
