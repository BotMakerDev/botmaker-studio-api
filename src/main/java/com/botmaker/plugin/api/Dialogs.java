// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api;

import javafx.stage.Window;

import java.nio.file.Path;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Native file choosers, and the window a plugin's own dialog should be owned by.
 *
 * <p>Native rather than JavaFX's own on purpose: choosing an executable is a thing the user's desktop
 * already knows how to do well, and its dialog knows about places JavaFX's does not (recent items, mounted
 * volumes, the application folder). Where a platform has no native dialog to show, the host falls back to
 * JavaFX's — hence {@link Choice#nativeDialogShown()}, which an editor reads only to decide whether to
 * apologise for how the chooser looked, never to change what it does with the path.
 */
public interface Dialogs {

    /**
     * The choosers of a host with no user interface ({@link StudioServices#hasUi()} false): no owner window, and
     * every chooser cancelled with no dialog shown, which is the cancel case a plugin already handles. Its
     * {@link Choice#nativeDialogShown()} is false because no dialog of any kind appeared, not because a JavaFX fallback
     * did: a plugin that would open a chooser of its own on false checks {@link StudioServices#hasUi()} first. Added
     * after 0.14.0, compatibly.
     */
    Dialogs NONE = new Dialogs() {
        @Override
        public Optional<Window> ownerWindow() {
            return Optional.empty();
        }

        @Override
        public Choice chooseProgram(Path initialDir) {
            return Choice.cancelled(false);
        }

        @Override
        public Choice chooseFile(String title, Path initialDir, String... extensions) {
            return Choice.cancelled(false);
        }

        @Override
        public Choice chooseDirectory(String title, Path initialDir) {
            return Choice.cancelled(false);
        }
    };

    /**
     * What a chooser returned.
     *
     * @param nativeDialogShown whether the platform's own dialog was used, rather than the JavaFX fallback
     * @param path              the chosen path, or empty if the user cancelled
     */
    record Choice(boolean nativeDialogShown, Optional<Path> path) {

        public static Choice cancelled(boolean nativeDialogShown) {
            return new Choice(nativeDialogShown, Optional.empty());
        }
    }

    /**
     * The window a plugin's dialog should be owned by — the editor's own window, so a modal dialog blocks
     * the right thing and appears over it rather than behind it.
     *
     * <p>Empty while the editor is not yet attached to a scene, which is the ordinary state during
     * construction: an editor that builds its dialog eagerly asks too early. A dialog with no owner still
     * shows, so {@code ownerWindow().orElse(null)} is a correct thing to pass on.
     */
    Optional<Window> ownerWindow();

    /** Lets the user choose an executable, starting in {@code initialDir} when it exists. */
    Choice chooseProgram(Path initialDir);

    /** Lets the user choose any file, filtered to the given extensions ({@code "png"}, {@code "jpg"}). */
    Choice chooseFile(String title, Path initialDir, String... extensions);

    /** Lets the user choose a directory. */
    Choice chooseDirectory(String title, Path initialDir);

    /**
     * Lets the user name a file to write, proposing {@code fileName} in {@code initialDir}, filtered to the given
     * extensions as {@link #chooseFile} is. The host asks before replacing a file that exists.
     *
     * <p>Added after 0.13.0, as a default so the contract stays compatible; the default answers cancelled, and
     * Studio overrides it. A plugin that calls it needs a Studio that has it: an older one refuses the plugin at
     * load, naming this method.
     */
    default Choice saveFile(String title, Path initialDir, String fileName, String... extensions) {
        return Choice.cancelled(false);
    }

    /**
     * Hands the host a window the plugin opened, so a rebind never leaves it open over classes that are gone: before
     * the host replaces the plugin's loader (a dev Reload, a rebuilt jar, the project's libraries changed, a project
     * switch) it asks {@code key} what the window shows and closes it, and once the same project is bound again hands
     * that key to the new copy's {@link PluginDeclaration#reopen reopen holders}. A {@code null} supplier, or one
     * answering {@code null} or blank, closes the window for good. {@code key} is asked on the UI thread, while the old
     * classes still load. The toolkit's windows call it themselves.
     *
     * <p>A default that keeps nothing, so the contract stays compatible; Studio overrides it.
     */
    default void keep(Window window, Supplier<String> key) {
    }
}
