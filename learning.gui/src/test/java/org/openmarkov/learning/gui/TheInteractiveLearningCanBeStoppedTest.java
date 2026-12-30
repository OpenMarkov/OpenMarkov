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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.PNEditListener;
import org.openmarkov.core.exception.InferenceStoppedException;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.toolplugin.ToolContext;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;
import org.openmarkov.learning.algorithm.pc.PCAlgorithm;
import org.openmarkov.learning.gui.interactive.InteractiveLearningDialog;

import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The interactive learning can be stopped while it is opened, while it finishes and while it completes a phase, and
 * then everything is as it was before.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The learning window needs a screen")
class TheInteractiveLearningCanBeStoppedTest {

    private static boolean ignoreStorage;
    private static boolean mainWindowShown;
    private static File dataset;

    @BeforeAll static void prepare(@TempDir Path folder) throws Exception {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
        mainWindowShown = MainGUI.INSTANCE.isVisible();
        SwingUtilities.invokeAndWait(() -> MainGUI.INSTANCE.setVisible(true));
        dataset = LearningInTheWindow.aChainOf(20, folder);
    }

    @AfterAll static void restore() throws Exception {
        UserPreference.IGNORE_STORAGE = ignoreStorage;
        SwingUtilities.invokeAndWait(() -> MainGUI.INSTANCE.setVisible(mainWindowShown));
    }

    @Test void stoppingTheOpeningOpensNoNetwork(@TempDir Path folder) throws Exception {
        File manyVariables = LearningInTheWindow.aChainOf(60, folder);
        boolean[] opened = new boolean[1];
        ToolContext context = MainGUI.INSTANCE.mainPanel.toolContext();
        SwingUtilities.invokeAndWait(() -> assertInstanceOf(InferenceStoppedException.class, whileTheUserStops(
                () -> LearningInTheWindow.startLearning(manyVariables, false, PCAlgorithm.class, new ToolContext(
                        context.window(), context.network(), learned -> {
                            opened[0] = true;
                            return context.open(learned);
                        })))));
        assertFalse(opened[0]);
    }

    @ParameterizedTest @ValueSource(strings = {"btnRun", "btnNextPhase"})
    void stoppingAStepLeavesEverythingAsItWas(String step) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            NetworkEditorPanel tab = LearningInTheWindow.startLearning(dataset, false, PCAlgorithm.class,
                                                                       MainGUI.INSTANCE.mainPanel.toolContext());
            try {
                InteractiveLearningDialog dialog = LearningInTheWindow.interactiveDialog();
                ProbNet net = tab.getProbNet();
                String before = LearningInTheWindow.describe(net);
                String proposalsBefore = proposals(dialog);
                Set<PNEditListener> followersBefore = Set.copyOf(net.getPNESupport().getListeners());

                Throwable outcome = whileTheUserStopsAStepOn(
                        net, () -> LearningInTheWindow.button(dialog, step).doClick());

                assertInstanceOf(InferenceStoppedException.class, outcome);
                assertEquals(before, LearningInTheWindow.describe(net));
                assertEquals(proposalsBefore, proposals(dialog));
                assertEquals(followersBefore, Set.copyOf(net.getPNESupport().getListeners()));
                assertFalse(net.getPNESupport().getCanUndo());
                assertFalse(tab.getModified());
                assertTrue(dialog.isVisible());

                LearningInTheWindow.button(dialog, "btnEdit").doClick();
                assertEquals(1, net.getPNESupport().getCurrentEditHistory().getDoneEdits().size());
            } finally {
                LearningInTheWindow.close(tab);
            }
        });
    }

    /** Runs the action while «Stop» is pressed as soon as it appears, and returns its failure. */
    private static Throwable whileTheUserStops(Runnable action) {
        return whileTheUserStops(action, new CountDownLatch(1));
    }

    /**
     * As {@link #whileTheUserStops(Runnable)}; the first edit of the step waits until «Stop» has been pressed, so that
     * the step lasts long enough in any computer.
     */
    private static Throwable whileTheUserStopsAStepOn(ProbNet net, Runnable step) {
        CountDownLatch stopPressed = new CountDownLatch(1);
        PNEditListener waiting = new PNEditListener() {
            @Override public void beforeEditExecutes(PNEdit edit) {
                try {
                    stopPressed.await(1, TimeUnit.MINUTES);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        };
        net.getPNESupport().addListener(waiting);
        try {
            return whileTheUserStops(step, stopPressed);
        } finally {
            net.getPNESupport().removeListener(waiting);
        }
    }

    /** As {@link #whileTheUserStops(Runnable)}; {@code stopPressed} is counted down when «Stop» is pressed. */
    private static Throwable whileTheUserStops(Runnable action, CountDownLatch stopPressed) {
        Timer user = new Timer(20, _ -> {
            if (LearningInTheWindow.pressStop()) {
                stopPressed.countDown();
            }
        });
        user.start();
        try {
            action.run();
            return null;
        } catch (Throwable failure) {
            assertEquals(0, stopPressed.getCount(), "the progress was not shown");
            return failure;
        } finally {
            user.stop();
        }
    }

    private static String proposals(InteractiveLearningDialog dialog) {
        JTable table = (JTable) LearningInTheWindow.field(dialog, "editionsTable");
        StringBuilder rows = new StringBuilder();
        for (int row = 0; row < table.getRowCount(); row++) {
            for (int column = 0; column < table.getColumnCount(); column++) {
                rows.append(table.getValueAt(row, column)).append(' ');
            }
        }
        return rows.toString();
    }
}
