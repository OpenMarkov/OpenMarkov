/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.io;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.configuration.UserPreferences;

import javax.swing.JDialog;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * The dialog that saves a case database starts in the folder of the last database saved, also when the last one
 * opened is in another folder (error 518 of the pending list).
 *
 * @author Manuel Arias
 */
class TheSaveDialogOfADatabaseStartsWhereTheLastOneWasSavedTest {

    @TempDir Path folder;

    /** A chooser that remembers the folder it starts in and stops before its window is made. */
    private static final class NotShown extends DBWriterOMFileChooser {
        File startFolder;

        NotShown() {
            super(false);
        }

        @Override protected JDialog createDialog(Component parent) {
            this.startFolder = getCurrentDirectory();
            throw new IllegalStateException("not shown");
        }
    }

    /** Asks a chooser for its save dialog on the Swing thread, as the application does; the folder it starts in. */
    private static File startFolderOfTheSaveDialog() {
        NotShown[] chooser = new NotShown[1];
        InvocationTargetException stopped = assertThrows(InvocationTargetException.class,
                                                         () -> SwingUtilities.invokeAndWait(() -> {
                                                             chooser[0] = new NotShown();
                                                             chooser[0].showSaveDialog(null);
                                                         }));
        assertInstanceOf(IllegalStateException.class, stopped.getCause());
        return chooser[0].startFolder;
    }

    @Test void andNotWhereTheLastOneWasOpened() throws Exception {
        boolean ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
        File opened = UserPreferences.LATEST_OPEN_DATASET_DIRECTORY.get();
        File saved = UserPreferences.LATEST_SAVED_DATASET_DIRECTORY.get();
        try {
            Path openedFolder = Files.createDirectory(folder.resolve("opened"));
            Path savedFolder = Files.createDirectory(folder.resolve("saved"));
            UserPreferences.LATEST_OPEN_DATASET_DIRECTORY.set(Files.createFile(openedFolder.resolve("cases.csv")).toFile());
            UserPreferences.LATEST_SAVED_DATASET_DIRECTORY.set(savedFolder.toFile());

            assertEquals(savedFolder.toFile().getCanonicalFile(), startFolderOfTheSaveDialog().getCanonicalFile());
        } finally {
            UserPreferences.LATEST_OPEN_DATASET_DIRECTORY.set(opened);
            UserPreferences.LATEST_SAVED_DATASET_DIRECTORY.set(saved);
            UserPreference.IGNORE_STORAGE = ignoreStorage;
        }
    }
}
