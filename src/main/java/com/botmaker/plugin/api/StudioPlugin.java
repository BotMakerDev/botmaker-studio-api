// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api;

import com.botmaker.plugin.api.assist.AssistantTool;
import com.botmaker.plugin.api.catalog.PaletteCatalog;
import com.botmaker.plugin.api.palette.PaletteSteps;
import com.botmaker.plugin.api.overlay.OverlayPart;
import com.botmaker.plugin.api.run.PluginPool;
import com.botmaker.plugin.api.run.Readiness;
import com.botmaker.plugin.api.run.RunChannel;
import com.botmaker.plugin.api.run.RunCompanion;
import com.botmaker.plugin.api.run.RunView;
import com.botmaker.plugin.api.run.StatusView;
import com.botmaker.plugin.api.run.ReportView;
import com.botmaker.plugin.api.run.RunEntry;
import com.botmaker.plugin.api.run.RunOverlayPart;
import com.botmaker.plugin.api.run.RunStart;
import com.botmaker.plugin.api.slot.SlotEditor;
import com.botmaker.plugin.api.source.ManagedValue;
import com.botmaker.plugin.api.toolbar.ToolbarItem;
import com.botmaker.plugin.api.value.ComponentType;
import com.botmaker.plugin.api.value.PluginType;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;

/**
 * What a BotMaker Studio plugin is, from the host's side: a set of contributions.
 *
 * <p><b>A plugin is its jar, and its pom says which class it is</b> (2026-10-27). The host reads the jar's
 * {@code META-INF/maven/<groupId>/<artifactId>/pom.xml}: exactly one pom there sets the property
 * {@code botmaker.plugin} to the plugin's class, a {@code public final} subclass of {@link DeclaredPlugin} with a
 * public no-argument constructor. That pom's {@code groupId:artifactId} is the plugin's identity and its
 * {@code <name>} what a user reads, so neither is code and both are known before any plugin code runs. A jar
 * whose poms name no class is a library; one naming two is refused. The interface is sealed to
 * {@link DeclaredPlugin}: a plugin is one declaration.
 *
 * <p><b>Every method is {@code default}, and that is the versioning rule of the whole
 * platform.</b> A bot's own source can be rewritten when the SDK changes — Studio holds an AST of it — but a
 * plugin's compiled {@code .class} files cannot be rewritten by anybody. So this contract may only gain
 * members that older plugins can ignore. A method a plugin has not implemented returns "nothing to
 * contribute" rather than throwing {@code AbstractMethodError}, which means a plugin built against an
 * earlier release of this module keeps working across every Studio release until a Studio <em>major</em>
 * bump explicitly refuses it.
 *
 * <h2>The contribution surfaces</h2>
 * <ul>
 *   <li><b>palette</b> — {@link #catalog()}: the types and members worth proposing, their groups and
 *       their order.</li>
 *   <li><b>types</b> — {@link #types()}: the types a project value may hold. One {@link PluginType} per
 *       type says what it is, what a fresh one is and how a person edits one — and, where its Java is a
 *       call, a {@link com.botmaker.plugin.api.value.ComponentType} beside it says what goes in the
 *       brackets.</li>
 *   <li><b>slot editors</b> — {@link #slotEditors()}: the two editors a type cannot choose — one picked by
 *       the call a slot sits in, and an override of an editor for a type another plugin declared.</li>
 *   <li><b>toolbar</b> &mdash; {@link #toolbarItems()}: buttons, contributed as data. The host owns the
 *       plugin's tab, the order, the packing and the overflow menu; a plugin owns what a press does.</li>
 *   <li><b>managed values</b> &mdash; {@link #managedValues()}: the values this plugin maintains through
 *       its own window, which the host shows but does not let its code canvas edit.</li>
 * </ul>
 *
 * <p>{@link #projectOpened(StudioServices)} and {@link #projectClosing()} are not surfaces — they contribute
 * nothing. They are the two things a plugin cannot find out for itself: which project it is now serving, and
 * that the project it opened an operating-system resource for is gone. The first is what lets a plugin read
 * that project's own files at all, since no contribution surface takes a services argument.
 *
 * <p><b>Panels are deliberately not a surface.</b> A plugin contributes to the editor; it does not
 * contribute editors. The Activity Canvas and every other whole view stays the host's.
 *
 * <p><b>Neither are files.</b> There was briefly a sixth surface — {@code scaffold} and {@code seedings},
 * through which a plugin shipped real compiling classes that a host wrote into a user's project and then
 * maintained forever. It is gone, and the rule that replaces it is the one to apply to anything proposed in
 * its place: <b>a project's structure belongs to the user, and a plugin contributes methods a user calls.</b>
 * A file a plugin owns inside somebody's source tree is a file its user cannot freely edit, rename or delete,
 * and the machinery that keeps such a file owned — a key ledger, a reconciler, a rename engine — is all cost
 * paid to work around that one fact. Everything a seed was for has an answer on this side of the line:
 * behaviour is a static method the user calls, and anything that followed from project data was data all
 * along and is read at runtime.
 */
public sealed interface StudioPlugin permits DeclaredPlugin {

    /**
     * <b>The way to declare a plugin</b>: an empty {@link PluginDeclaration}, handed to {@link DeclaredPlugin}'s
     * constructor — {@code StudioPlugin.declare().types(MyTypes.class).toolbar(MyToolbar.class)…}, each list named
     * by the class holding it. It names no id and no name: those are the pom's.
     */
    static PluginDeclaration declare() {
        return PluginDeclaration.empty();
    }

    /**
     * The catalog of this plugin's {@link #palette()}: the classes it offers, read with every type of their jar
     * those offered members reach ({@link PaletteCatalog#of(com.botmaker.plugin.api.palette.PaletteSteps)}).
     * {@link PaletteCatalog#empty()} when the plugin declares no palette.
     */
    default PaletteCatalog catalog() {
        return PaletteCatalog.empty();
    }

    /**
     * The palette this plugin declares by steps ({@link PluginDeclaration#palette(Class)}), whose catalog
     * {@link #catalog()} answers; what it says beyond the catalog — the values the bot fills in, the results read off
     * the screen, the calls left out of a run's trace — a host reads here. Empty when the plugin declares none.
     */
    default PaletteSteps palette() {
        return PaletteSteps.of();
    }

    /**
     * The types this plugin declares — one {@link PluginType} each, in the order a picker should offer
     * them.
     *
     * <p>This is the surface that makes the vocabulary <b>open</b>. A closed enum is right for one plugin and
     * wrong for two: a plugin wanting a {@code Channel} value would need a constant granted in somebody else's
     * enum.
     *
     * <p><b>The type is the identity, and it is the Java type the user's file writes.</b> The host indexes
     * every plugin's declarations by {@link PluginType#type()}'s canonical name and refuses two plugins
     * <em>owning</em> one type, because a project that opens differently depending on which plugin loaded
     * first is not a project. Offering an editor for somebody else's type is not owning it — that is
     * {@link SlotEditor#forType}, and the host asks the user which to use.
     *
     * <p>A type whose plugin is absent is not an error: the value keeps the expression the author wrote,
     * renders read-only and is never rewritten, so uninstalling a plugin costs the user nothing but the
     * ability to edit.
     *
     * <p>One declaration says all of a type — what it is and what a fresh one is — so the compiler asks for
     * all of it at once, and nothing about a type is a string the compiler never looks at.
     */
    default List<PluginType<?>> types() {
        return List.of();
    }

    /**
     * The composites this plugin takes apart and puts back that are <em>not</em> among {@link #types()} —
     * the parts of a value, never picked on their own.
     *
     * <p>The SDK's {@code Flow} is the case: its {@code Activity}, {@code Edge}, {@code Preset} and
     * {@code Limits} are written as calls inside the one call that writes a flow, so the host has to read
     * each of them back, and none of them is a type anybody declares a parameter of. A
     * {@link ComponentType} that is also a {@link PluginType} need not be listed here — the host finds it
     * among {@link #types()} — though listing it twice is harmless. A {@link ComponentType} that is not also a
     * {@link PluginType} has no other way to reach the host: unlisted, a value built of it could never be
     * decoded.
     */
    default List<ComponentType<?>> componentTypes() {
        return List.of();
    }

    /**
     * The editors this plugin offers that a type cannot choose for itself, in the order it wants them
     * consulted.
     *
     * <p>{@link SlotEditor#onParameter} claims an argument by an annotation on the parameter it is passed to,
     * for values the type cannot tell apart — a Steam app id and a window title are both {@code String}.
     * {@link SlotEditor#forType} <em>overrides</em> the editor for a type <b>another</b> plugin declared,
     * which is how the SDK offers a colour picker that samples the capture target for the
     * {@code java.awt.Color} plugin-basics declares. {@link SlotEditor#when} is for a claim neither states.
     *
     * <p>An editor for this plugin's <em>own</em> type does not belong here: it is
     * {@link com.botmaker.plugin.api.value.EditableType#editor}, declared beside the type, so the type is named
     * once.
     *
     * <p>Order matters only within one plugin: the host consults its own editors before any plugin's, so a
     * slot holding a project variable stays a variable no matter what a plugin claims about its type.
     */
    default List<SlotEditor> slotEditors() {
        return List.of();
    }

    /**
     * The values this plugin maintains through its own window, which the host shows but does not let its
     * code canvas edit — see {@link ManagedValue}.
     *
     * <p>Each one names an id a marked method or type in the bot's Java carries, and the sentence
     * to show when the canvas refuses an edit to it. These are also the ids {@link com.botmaker.plugin.api.source.PluginValues#open} will
     * answer for: what the plugin declares here is what it may read and write.
     *
     * <p>Read once per project bind, like the toolbar. A plugin that throws here costs only its own entries.
     * {@code default} for the reason every method here is: an older plugin manages nothing,
     * and every value stays exactly as editable as it was.
     */
    default List<ManagedValue<?>> managedValues() {
        return List.of();
    }

    /**
     * What this plugin's showcase bot holds beyond what binding writes into a new bot: the bot the plugin window's
     * <i>Looks like</i> tab draws each type against, which the host makes on this computer only. A plugin declares
     * it by {@link PluginDeclaration#showcase}; {@link DeclaredPlugin} makes this method final.
     *
     * <p>Asked when the host writes the showcase, never while a bot opens. A plugin that throws here gets binding's
     * bot alone. {@code default}: an older plugin's showcase holds what binding writes.
     */
    default Showcase showcase() {
        return Showcase.of();
    }

    /**
     * The toolbar buttons this plugin contributes.
     *
     * <p>Data, not nodes — see {@link ToolbarItem} for why, and for the rule that the label is a supplier so
     * a button may say what the project currently holds. The host gives the plugin a tab of its own on the
     * bar, orders, packs, overflows and themes its buttons; this decides only what is offered and what a
     * press does. Studio's own row is not a place a plugin can name.
     *
     * <p>Called once when a project's plugins are bound, not on every layout. A plugin whose set of items
     * depends on state should return them all and let a supplier or an {@link com.botmaker.plugin.api.toolbar.EnabledWhen} say which apply.
     */
    default List<ToolbarItem> toolbarItems() {
        return List.of();
    }

    /**
     * What this plugin shows in the host's run overlay while the project's bot runs — see
     * {@link RunOverlayPart} for the two places a part draws and the coordinates it draws in.
     *
     * <p>Called once when a project's plugins are bound; each part's factories are called each time an
     * overlay opens. A part's id is unique within the plugin.
     */
    default List<RunOverlayPart> runOverlayParts() {
        return List.of();
    }

    /**
     * The charts this plugin offers in the host's reports of the bot's runs, each grouping by values its own lines
     * carry ({@link ReportView}). Called each time the reports are shown; no JavaFX is needed.
     */
    default List<ReportView> reportViews() {
        return List.of();
    }

    /**
     * The runs this plugin offers beside the bot's {@code main} ({@link RunEntry}), each with a title unique within
     * the plugin, case and spacing aside. The host lists them in the plugin's toolbar tab and the assistant runs one
     * by its title. Called each time the host lists them, so keep the entries in {@code static final} fields; no
     * JavaFX is needed.
     */
    default List<RunEntry> runEntries() {
        return List.of();
    }

    /**
     * New companions of this plugin's runs ({@link RunCompanion}), one from each holder, asked each time one of its
     * {@link #runEntries() entries} starts in the process that owns the project; the host starts those that serve it
     * and stops them when the run ends. A host that shows windows only never asks. No JavaFX is needed.
     */
    default List<RunCompanion> runCompanions() {
        return List.of();
    }

    /**
     * New views of this plugin's runs ({@link RunView}), one from each holder, asked in the process that owns the
     * project each time a run of it starts, and when the host needs to show it while no run goes; the host's Remote
     * Pilot shows what each names. A host that shows windows only never asks. No JavaFX is needed.
     */
    default List<RunView> runViews() {
        return List.of();
    }

    /**
     * The pools several runs at once are dealt from, each for one of this plugin's own parameters or one of its types
     * ({@link PluginPool}), in the order a row is dealt them; a parameter or type has one pool. Called each time the
     * host
     * deals, with or without a bot open, so keep the pools in {@code static final} fields; no JavaFX is needed.
     */
    default List<PluginPool<?>> pools() {
        return List.of();
    }

    /**
     * What this plugin says of a run about to start, given what it was dealt ({@link RunStart}: its scope and the
     * locks it holds), one from each {@link StartHolder}. Asked before every run a dealing starts, with or without a
     * bot open; no JavaFX is needed.
     */
    default List<RunStart> runStarts(PluginPool.Picks picks, StudioServices services) {
        return List.of();
    }

    /**
     * This plugin's part of the overlay editor — where blocks go, which screen the bot watches, the tool
     * panes, and the probes that say what a call would answer now. See {@link OverlayPart}.
     *
     * <p>Called once when a project's plugins are bound. Links JavaFX (a tool pane is a {@code Node}), so a
     * host without JavaFX must not call it. Empty: the overlay shows the open file's methods and asks which
     * window to open over.
     */
    default Optional<OverlayPart> overlayPart() {
        return Optional.empty();
    }

    /**
     * The tools this plugin offers the AI assistant that drives Studio — see {@link AssistantTool}. The host
     * serves each under a name prefixed with the plugin's. Called once when a project's plugins are bound; links
     * no JavaFX.
     */
    default List<AssistantTool<?>> assistantTools() {
        return List.of();
    }

    /**
     * How a bot built on this plugin is laid out, said to the AI assistant that drives Studio: where each kind
     * of work goes, what to name and how, what to read before an image. The host gives it to the assistant
     * beside this plugin's tools, under the plugin's name. Empty: the plugin expects no layout of its own.
     */
    default String assistantGuide() {
        return "";
    }

    /**
     * The static method Studio's ▶ Try runs one statement through, {@code (Runnable body, Class<?>... values)}
     * — see {@link com.botmaker.plugin.api.assist.TrialEntry}. Empty: this plugin's bots cannot try a
     * statement on its own, only run whole.
     */
    default Optional<Method> trialEntry() {
        return Optional.empty();
    }

    /**
     * Whether the open project's bot can start now, as this plugin sees it — see {@link Readiness}. Asked off the
     * JavaFX application thread, every few seconds while the bot's run window is open; links no JavaFX. Empty:
     * nothing to say.
     */
    default Optional<Readiness> readiness() {
        return Optional.empty();
    }

    /**
     * A project has been bound to this plugin — this is which one. A plugin declares what to do with
     * {@link PluginDeclaration#onProjectOpened}; {@link DeclaredPlugin} makes this method final.
     *
     * <p><b>The mirror of {@link #projectClosing()}, and a capability for the same reason.</b> Which project
     * is open is the one fact a plugin cannot establish for itself: a plugin is constructed once by
     * the host and then serves whatever the host binds to it, so without being told it is
     * holding a project it cannot name. Nothing else can supply it — a plugin polling for the answer would
     * be guessing at a moment the host knows precisely, which is the argument {@code projectClosing()}
     * already makes from the other end.
     *
     * <p>No contribution surface takes a services argument, deliberately: a surface that had to be handed the
     * host on each call would make every future one take it too. So the host says <em>here is the project</em>
     * once per bind, and the plugin reads its own values ({@link StudioServices#pluginValues()}) and files
     * ({@link StudioServices#resourcesDir()}) whenever it is asked.
     *
     * <p>Called once per bind, <b>after</b> the outgoing project's plugins have been told it is closing, and
     * again whenever a change to the project's libraries rebinds the set. A plugin that keeps the services
     * should replace what it held rather than accumulate, since the instance is reused across projects.
     *
     * <p><b>Do nothing expensive here.</b> This runs while a project is opening, on the path the user is
     * waiting on. Read the file when a surface is asked for, not now — the same rule that keeps
     * {@link DeclaredPlugin}'s surfaces in holder classes built only when asked, and for the same reason: a plugin that parses a
     * project on bind is a plugin every project open pays for whether or not anything reads the result.
     *
     * <p>Throwing is contained and reported, and the project still opens: a plugin must not be able to
     * prevent one from being bound.
     *
     * @param services the open project's paths, theme, dialogs and run channel; never {@code null}
     */
    default void projectOpened(StudioServices services) {
    }

    /**
     * The open project is closing — release anything held on its behalf. A plugin declares what to release with
     * {@link PluginDeclaration#onProjectClosing}; {@link DeclaredPlugin} makes this method final.
     *
     * <p>Called once per bind, on the plugins that were serving the project being left, and <b>before</b>
     * their classloader is closed, so a plugin may still run its own code here. It is called on the way to
     * another project, on the way to no project at all, and whenever a change to the project's libraries
     * rebinds the set.
     *
     * <p><b>This is a capability, not a courtesy.</b> A contribution surface returns data and needs no
     * lifecycle; but a plugin that opens something the operating system counts — a bound port, a nested
     * display, a child process, a watch on a directory — has no way to learn that the project it opened them
     * for is gone. Nothing else can tell it: which project is open is exactly the question
     * {@link StudioServices} exists for, and a plugin polling for the answer would be guessing at a moment
     * the host already knows precisely. Everything that can be released by garbage collection should be, and
     * needs no implementation here.
     *
     * <p><b>The instance is reused.</b> A plugin is constructed once by the host and serves
     * every project bound to it afterwards, so this says *this project is over*, never *you are being
     * discarded*. Leave the object usable: whatever is released here has to be reacquired on demand.
     *
     * <p><b>Throwing is contained but not free.</b> The host catches and reports, then carries on binding the
     * next project — a plugin must not be able to prevent one from opening. What it cannot do is finish
     * releasing on the plugin's behalf, so an exception thrown halfway through leaks whatever was left.
     */
    default void projectClosing() {
    }

    /**
     * Opens again a window this plugin {@link Dialogs#keep kept} under {@code key}, which the host closed to rebind the
     * plugin over its jars (a dev Reload, a rebuilt jar, the project's libraries changed): a window left open would run
     * classes of a loader the host has closed. Asked on this new copy, on the UI thread, once the same project is bound
     * again; never after a project switch. A plugin declares it by {@link PluginDeclaration#reopen};
     * {@link DeclaredPlugin} makes this method final.
     *
     * @return whether the plugin opened it; the default, false, leaves the window closed
     */
    default boolean reopen(String key, StudioServices services) {
        return false;
    }

    /**
     * New views of how one of this plugin's runs is going ({@link StatusView}), one from each holder, asked in the
     * host's window each time it shows a run of the plugin in its pane or the Runs window's full view; empty, and the
     * host draws the run's {@link com.botmaker.plugin.api.run.RunStatus} itself. Links JavaFX: a host without it never
     * asks. A plugin declares them by {@link PluginDeclaration#statusViews}; {@link DeclaredPlugin} makes this method
     * final.
     */
    default List<StatusView> statusViews() {
        return List.of();
    }

    /**
     * A bot is starting in this process, and this is the plugin's channel for the run: its lines, run facts,
     * telemetry frames and questions go there ({@link RunChannel}). A plugin declares what to do with it by
     * {@link PluginDeclaration#onBotRun}; {@link DeclaredPlugin} makes this method final.
     *
     * <p>Called by the host that runs in the <b>bot's</b> process, once, before the bot's {@code main}; never by the
     * host's window. A run no host started is never told, and the plugin keeps
     * {@link RunChannel#console()}.
     *
     * @param channel this plugin's own channel for the run; never {@code null}
     */
    default void botRun(RunChannel channel) {
    }

}
