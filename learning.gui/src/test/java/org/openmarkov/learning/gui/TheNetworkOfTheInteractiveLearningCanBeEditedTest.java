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
import org.openmarkov.core.action.base.linkEdits.AddLinkEdit;
import org.openmarkov.core.action.core.AddNodeEdit;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;
import org.openmarkov.learning.gui.interactive.InteractiveLearningDialog;

import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.awt.event.WindowEvent;
import java.io.File;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.openmarkov.learning.gui.LearningInTheWindow.button;
import static org.openmarkov.learning.gui.LearningInTheWindow.close;
import static org.openmarkov.learning.gui.LearningInTheWindow.field;
import static org.openmarkov.learning.gui.LearningInTheWindow.interactiveDialog;
import static org.openmarkov.learning.gui.LearningInTheWindow.learningListeners;
import static org.openmarkov.learning.gui.LearningInTheWindow.startLearning;

/**
 * Once the dialog of the interactive learning is closed, with «Finish» or with the close button of the window, nothing
 * of the learning follows the edits of the learned network, which can then be edited as any other.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The learning window needs a screen")
class TheNetworkOfTheInteractiveLearningCanBeEditedTest {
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

    @Test void afterFinish() throws Exception {
        assertEquals("[]", learnAndEdit(dialog -> button(dialog, "btnRun").doClick()));
    }

    @Test void afterClosingTheDialog() throws Exception {
        assertEquals("[]", learnAndEdit(dialog -> {
            JTable table = (JTable) field(dialog, "editionsTable");
            table.setRowSelectionInterval(0, 0);
            button(dialog, "btnEdit").doClick();
            dialog.dispatchEvent(new WindowEvent(dialog, WindowEvent.WINDOW_CLOSING));
        }));
    }

    /**
     * Starts the interactive learning, closes its dialog with {@code closing}, adds a node and links it, and returns
     * the listeners of the learning that the network had before the edits.
     */
    private static String learnAndEdit(java.util.function.Consumer<InteractiveLearningDialog> closing) throws Exception {
        AtomicReference<String> listeners = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            NetworkEditorPanel tab = startLearning(dataset, false);
            closing.accept(interactiveDialog());
            ProbNet net = tab.getProbNet();
            listeners.set(learningListeners(net));
            try {
                Variable n = new Variable("N", "no", "yes");
                new AddNodeEdit(net, n, NodeType.CHANCE, null).executeEdit();
                new AddLinkEdit(net, n, net.getVariable("D"), true).executeEdit();
            } catch (Exception e) {
                throw new RuntimeException(e);
            } finally {
                close(tab);
            }
        });
        return listeners.get();
    }
}
