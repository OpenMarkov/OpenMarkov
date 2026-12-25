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
import org.openmarkov.core.exception.InferenceStoppedException;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.toolplugin.ToolContext;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;
import org.openmarkov.learning.algorithm.hillclimbing.HillClimbingAlgorithm;
import org.openmarkov.learning.algorithm.pc.PCAlgorithm;

import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * «Learn» opens the network once it is learned, with unsaved changes that can be undone; while it learns, the window
 * answers, and «Stop» stops the learning without opening any network.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The learning window needs a screen")
class TheLearnedNetworkOpensWhenTheLearningEndsTest {

    private static boolean ignoreStorage;

    private final List<String> linksWhenOpened = new ArrayList<>();

    @BeforeAll static void doNotTouchThePreferences() {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
    }

    @AfterAll static void restoreThePreferences() {
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    @Test void theNetworkIsOpenedLearned(@TempDir Path folder) throws Exception {
        File dataset = LearningInTheWindow.prepare(folder);
        SwingUtilities.invokeAndWait(() -> {
            NetworkEditorPanel tab = LearningInTheWindow.startLearning(dataset, true, HillClimbingAlgorithm.class,
                                                                       notingTheLinks());
            try {
                ProbNet learned = tab.getProbNet();
                assertEquals(2, learned.getLinks().size());
                assertEquals(List.of(LearningInTheWindow.links(learned)), linksWhenOpened);
                assertTrue(learned.getNodes().stream().allMatch(node -> node.getNumPotentials() == 1));
                assertTrue(tab.getModified());

                while (learned.getPNESupport().getCanUndo()) {
                    learned.getPNESupport().undo();
                }
                assertEquals("[]", LearningInTheWindow.links(learned));
                assertEquals("dataset_learned", learned.getName());
            } finally {
                LearningInTheWindow.close(tab);
            }
        });
    }

    @Test void stopOpensNoNetwork(@TempDir Path folder) throws Exception {
        File dataset = LearningInTheWindow.aChainOf(30, folder);
        boolean[] progressSeen = new boolean[1];
        Throwable[] outcome = new Throwable[1];
        SwingUtilities.invokeAndWait(() -> {
            Timer user = new Timer(20, _ -> progressSeen[0] |= LearningInTheWindow.pressStop());
            user.start();
            try {
                LearningInTheWindow.startLearning(dataset, true, PCAlgorithm.class, notingTheLinks());
            } catch (Throwable failure) {
                outcome[0] = failure;
            } finally {
                user.stop();
            }
        });

        assertTrue(progressSeen[0], "the progress was not shown");
        assertInstanceOf(InferenceStoppedException.class, outcome[0]);
        assertEquals(List.of(), linksWhenOpened);
    }

    /** What the main window gives to the learning, noting the links that each network has when it is opened. */
    private ToolContext notingTheLinks() {
        ToolContext context = MainGUI.INSTANCE.mainPanel.toolContext();
        return new ToolContext(context.window(), context.network(), learned -> {
            linksWhenOpened.add(LearningInTheWindow.links(learned));
            return context.open(learned);
        });
    }
}
