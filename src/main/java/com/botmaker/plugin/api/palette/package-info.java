// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

/**
 * A plugin's palette, declared in the plugin: {@link com.botmaker.plugin.api.palette.PaletteSteps}, given by a
 * {@link com.botmaker.plugin.api.PaletteHolder} the declaration names
 * ({@link com.botmaker.plugin.api.PluginDeclaration#palette}).
 *
 * <pre>{@code
 * public final class MyPalette implements PaletteHolder {
 *     public PaletteSteps palette() {
 *         return PaletteSteps.of()
 *                 .offer(ImageFinder.class, Category.of("vision", "Vision"), "🔍", "")
 *                 .hidden((Ref.Of2<ImageTemplate, Double, MatchResult>) ImageFinder::find, "the confidence override")
 *                 .label((Ref.Of1<ImageTemplate[], MatchResult>) ImageFinder::findAny, "Find any of…");
 *     }
 * }
 * }</pre>
 *
 * <p><b>The library names no BotMaker type.</b> What the palette says of a library's classes is said here, beside
 * the plugin's other declarations, so a library is a plain jar any Java program can use, and the plugin is its one
 * reader. Members are named by method reference, so a rename in the library follows here or fails javac.
 *
 * <p><b>Opt-out, not opt-in.</b> Every public method an offered class declares is offered the moment it is written;
 * declining one is a deliberate {@code hidden} step carrying a reason.
 *
 * <h2>Offered is declared; catalogued is derived</h2>
 *
 * <p>An {@code offer} means <b>offered</b>: the class has its own entry in the insert menus. Every type of the same
 * jar an offered call takes or returns, transitively, is <b>catalogued</b> with it — recognised as this plugin's, its
 * members listed on a variable of it — with no step at all.
 *
 * <p>{@code fills} declares a method's return type as a value the bot fills in, and the host declares that type
 * itself. {@code readsScreen} and {@code untraced} are read by a host that traces a run's calls.
 */
package com.botmaker.plugin.api.palette;
