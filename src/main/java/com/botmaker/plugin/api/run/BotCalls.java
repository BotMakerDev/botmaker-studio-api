// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.run;

import com.botmaker.bot.calls.CalledBot;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * A plugin's call of a bot (spec {@code 2026-11-29-bot-contract-design.md} §5.6): the bot runs as its own process, the
 * way a bot's own {@code Calls.bot(…).run()} runs it, and the plugin gets its {@link com.botmaker.bot.calls.CallResult}.
 * Not named {@code Calls}, which is the bot's own door ({@code com.botmaker.bot.calls.Calls}).
 *
 * <p><b>Only a bot the plugin links.</b> A plugin's pom names each bot it calls as a dependency of
 * {@code <type>bmk</type>}, which the host reads off the pom in the plugin's jar; any other bot is refused.
 *
 * <p>Host-only for the reason {@link SideRuns} is: the host finds the bot, compiles it, deals its values and claims,
 * and keeps it among the live runs, as it does for a bot's call.
 */
public interface BotCalls {

    /**
     * Starts {@code bot} and answers at once, before it ends.
     *
     * @param values each of the called bot's own parameters ({@code params/bot/}) the call sets, by its method name, or
     *               {@code Group.method} where two groups have one; its value a {@code String}, a boxed primitive, a
     *               {@code Duration}, a JDK or bot-api enum constant or a {@code Secret} (which crosses as its keyring
     *               name). One left out keeps the called bot's starting value
     * @param claims the keys the run holds alone from its start ({@code Claims}' keys), refused when another run holds
     *               one
     * @return the run, already started
     * @throws IOException when the plugin does not link {@code bot}, the host has none to run, it does not compile, a
     *                     value names no parameter of it or is not of its type, or a claim is taken; the message says
     *                     which, in the user's words
     */
    CallHandle start(CalledBot bot, Map<String, Object> values, List<String> claims) throws IOException;

    /** A host that runs no call: every start refuses. */
    BotCalls NONE = (bot, values, claims) -> {
        throw new IOException("This BotMaker runs no call of a bot.");
    };
}
