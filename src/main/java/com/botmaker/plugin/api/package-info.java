// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

/**
 * The contract a BotMaker Studio plugin compiles against.
 *
 * <h2>What is here, and what is deliberately not</h2>
 * Interfaces and records. No implementation, no Studio types, and no syntax tree: a plugin describes what it
 * offers ({@link com.botmaker.plugin.api.catalog.PaletteCatalog}) and how it edits a value
 * ({@link com.botmaker.plugin.api.slot.SlotEditor}), and hands values back as values — the host writes every
 * character of Java. The host's parser, its project model and its UI internals are all on the other side of
 * this line.
 *
 * <h2>This package, and the ones under it</h2>
 * Here: {@link com.botmaker.plugin.api.StudioPlugin}, which every plugin implements, and
 * {@link com.botmaker.plugin.api.StudioServices} with the facilities it hands back —
 * {@link com.botmaker.plugin.api.Dialogs}, {@link com.botmaker.plugin.api.Theme},
 * {@link com.botmaker.plugin.api.Runs} (with the {@link com.botmaker.plugin.api.TraceLine} it relays),
 * {@link com.botmaker.plugin.api.StyleClasses}. A plugin reads those as one facility, which is why they are not
 * several packages. A plugin's names are managed constants, renamed by binding through
 * {@link com.botmaker.plugin.api.source.PluginValues}, never found by text.
 *
 * <p>One package per contribution surface below: {@code catalog} (the palette),
 * {@code slot} (editing one value), {@code toolbar} (a button), {@code source} (a plugin's values in the
 * bot's Java), {@code value} (the value vocabulary), {@code palette} (the steps that say what the palette offers),
 * {@code managed} (the mark on the bot's declarations a plugin owns), {@code overlay} (what a plugin draws over the
 * watched screen), {@code run} (a plugin's part in a run), {@code ask} (asking the bot's user), {@code assist} (the
 * tools an assistant calls) and {@code meta} ({@code @Migrate}, {@code @Refactor}). A new type goes in the package of
 * its surface, not at this root. A bot's own {@code @Param} is not here: it is {@code botmaker-bot-api}'s, which every
 * bot has whatever its plugins.
 *
 * <h2>The one dependency</h2>
 * JavaFX, because a slot editor returns a {@code javafx.scene.Node}. That pins the platform to JavaFX
 * permanently and was chosen over a UI-factory abstraction: the editors worth writing are bespoke, and a
 * factory able to express them would be larger than JavaFX. It is {@code provided}-scoped, so it never
 * reaches a generated bot's classpath.
 *
 * <h2>Compatibility</h2>
 * A bot's source can be rewritten when the SDK changes; a plugin's bytecode cannot be rewritten by anyone.
 * So this module changes far more slowly than the plugins that implement it: new members arrive as
 * {@code default} methods, and a plugin built against an older release keeps working until a Studio
 * <em>major</em> release explicitly refuses it.
 */
package com.botmaker.plugin.api;
