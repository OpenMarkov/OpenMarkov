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
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.PNEditListener;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;
import org.openmarkov.learning.gui.interactive.InteractiveLearningDialog;

import javax.swing.JButton;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.openmarkov.learning.gui.LearningInTheWindow.button;
import static org.openmarkov.learning.gui.LearningInTheWindow.close;
import static org.openmarkov.learning.gui.LearningInTheWindow.describe;
import static org.openmarkov.learning.gui.LearningInTheWindow.field;
import static org.openmarkov.learning.gui.LearningInTheWindow.interactiveDialog;
import static org.openmarkov.learning.gui.LearningInTheWindow.learn;
import static org.openmarkov.learning.gui.LearningInTheWindow.learningListeners;
import static org.openmarkov.learning.gui.LearningInTheWindow.links;
import static org.openmarkov.learning.gui.LearningInTheWindow.startLearning;

/**
 * In the interactive learning with hill climbing, «Finish» goes on learning from the network as it is, also after the
 * table of proposals has been emptied, and «Complete phase» learns the tables too.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The learning window needs a screen")
class InteractiveLearningFinishLearnsTest {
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

    @Test void completePhaseAndFinishLearnTheNetworkOfTheAutomaticLearning() throws Exception {
        String automatic = describe(learn(dataset, true));
        AtomicReference<String> afterCompletePhase = new AtomicReference<>();
        AtomicReference<String> afterFinish = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            NetworkEditorPanel tab = startLearning(dataset, false);
            InteractiveLearningDialog dialog = interactiveDialog();
            button(dialog, "btnNextPhase").doClick();
            afterCompletePhase.set(describe(tab.getProbNet()));
            button(dialog, "btnRun").doClick();
            afterFinish.set(describe(tab.getProbNet()));
            close(tab);
        });
        assertEquals(automatic, afterCompletePhase.get());
        assertEquals(automatic, afterFinish.get());
    }

    @Test void finishAfterUndoGoesOnLearning() throws Exception {
        String automatic = links(learn(dataset, true));
        AtomicReference<String> interactive = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            NetworkEditorPanel tab = startLearning(dataset, false);
            InteractiveLearningDialog dialog = interactiveDialog();
            JTable table = (JTable) field(dialog, "editionsTable");
            JButton apply = button(dialog, "btnEdit");
            while (apply.isEnabled() && table.getRowCount() > 0) {
                table.setRowSelectionInterval(0, 0);
                apply.doClick();
            }
            button(dialog, "btnUndo").doClick();
            assertTrue(table.getRowCount() > 0);
            button(dialog, "btnRun").doClick();
            interactive.set(links(tab.getProbNet()));
            close(tab);
        });
        assertEquals(automatic, interactive.get());
    }

    @Test void finishDoesNotComputeTheProposalsAfterEachLink() throws Exception {
        List<String> followersDuringFinish = new ArrayList<>();
        SwingUtilities.invokeAndWait(() -> {
            NetworkEditorPanel tab = startLearning(dataset, false);
            ProbNet net = tab.getProbNet();
            net.getPNESupport().addListener(new PNEditListener() {
                @Override public void afterEditExecutes(PNEdit edit) {
                    followersDuringFinish.add(learningListeners(net));
                }
            });
            button(interactiveDialog(), "btnRun").doClick();
            close(tab);
        });
        assertFalse(followersDuringFinish.isEmpty());
        assertTrue(followersDuringFinish.stream().noneMatch(followers -> followers.contains("InteractiveLearningDialog")),
                   followersDuringFinish.toString());
    }
}
