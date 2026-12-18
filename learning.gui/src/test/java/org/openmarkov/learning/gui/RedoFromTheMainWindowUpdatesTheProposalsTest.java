/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.gui;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.junit.jupiter.api.io.TempDir;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.menutoolbar.common.ActionCommands;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;
import org.openmarkov.learning.gui.interactive.InteractiveLearningDialog;

import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.awt.event.ActionEvent;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.openmarkov.learning.gui.LearningInTheWindow.button;
import static org.openmarkov.learning.gui.LearningInTheWindow.close;
import static org.openmarkov.learning.gui.LearningInTheWindow.field;
import static org.openmarkov.learning.gui.LearningInTheWindow.interactiveDialog;
import static org.openmarkov.learning.gui.LearningInTheWindow.startLearning;

/**
 * In the interactive learning, «Edit → Redo» of the main window leaves the proposals and the undo and redo buttons of
 * the dialog as its own «Redo».
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The learning window needs a screen")
class RedoFromTheMainWindowUpdatesTheProposalsTest {
    private static boolean ignoreStorage;
    private static boolean mainWindowShown;
    private static File dataset;

    @BeforeAll static void prepare(@TempDir Path folder) throws Exception {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
        mainWindowShown = MainGUI.INSTANCE.isVisible();
        dataset = LearningInTheWindow.prepare(folder);
    }

    @AfterAll static void restore() throws Exception {
        UserPreference.IGNORE_STORAGE = ignoreStorage;
        SwingUtilities.invokeAndWait(() -> MainGUI.INSTANCE.setVisible(mainWindowShown));
    }

    /** The rows of the table of proposals and the state of the undo and redo buttons. */
    private static List<String> state(InteractiveLearningDialog dialog) {
        JTable table = (JTable) field(dialog, "editionsTable");
        List<String> state = new ArrayList<>();
        for (int row = 0; row < table.getRowCount(); row++) {
            state.add(table.getValueAt(row, 0) + " " + table.getValueAt(row, 1));
        }
        state.add("undo " + button(dialog, "btnUndo").isEnabled() + ", redo " + button(dialog, "btnRedo").isEnabled());
        return state;
    }

    @Test void itLeavesTheDialogAsItsOwnRedo() throws Exception {
        AtomicReference<List<String>> withTheDialog = new AtomicReference<>();
        AtomicReference<List<String>> withTheMenu = new AtomicReference<>();
        for (AtomicReference<List<String>> result : List.of(withTheDialog, withTheMenu)) {
            SwingUtilities.invokeAndWait(() -> {
                NetworkEditorPanel tab = startLearning(dataset, false);
                InteractiveLearningDialog dialog = interactiveDialog();
                button(dialog, "btnEdit").doClick();
                button(dialog, "btnUndo").doClick();
                if (result == withTheDialog) {
                    button(dialog, "btnRedo").doClick();
                } else {
                    MainGUI.INSTANCE.mainPanel.getMainPanelListenerAssistant().actionPerformed(
                            new ActionEvent(MainGUI.INSTANCE, ActionEvent.ACTION_PERFORMED,
                                            ActionCommands.REDO.getCommandName()));
                }
                result.set(state(dialog));
                close(tab);
            });
        }
        assertEquals(withTheDialog.get(), withTheMenu.get());
    }
}
