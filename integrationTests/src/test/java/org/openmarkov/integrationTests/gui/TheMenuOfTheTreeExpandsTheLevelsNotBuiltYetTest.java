/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.gui;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.decisiontree.DecisionTreeEditor;
import org.openmarkov.gui.window.decisiontree.TreeContextualMenu;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;
import org.openmarkov.io.probmodel.reader.PGMXReader;
import org.openmarkov.java.swing.ComponentUtilities;

import javax.swing.JMenuItem;
import javax.swing.JTree;
import javax.swing.SwingUtilities;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The tree of «DAN-dating» is deeper than the five levels it opens with. «Expand next level» shows the levels that are
 * hidden and, when there are none, builds one more; «Expand all levels» builds those that are left. Both are off when
 * the whole tree is shown.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The main window needs a screen")
class TheMenuOfTheTreeExpandsTheLevelsNotBuiltYetTest {

    private static final String NEXT_LEVEL = "Expand next level";
    private static final String ALL_LEVELS = "Expand all levels";
    private static final String COLLAPSE_PREVIOUS = "Collapse previous level";

    private static boolean ignoreStorage;

    private NetworkEditorPanel tab;
    private DecisionTreeEditor tree;

    @BeforeAll static void doNotTouchThePreferences() {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
    }

    @AfterAll static void restoreThePreferences() {
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    @BeforeEach void openTheTree() throws Exception {
        ProbNet network = new PGMXReader().read(getClass().getResource("/networks/dan/DAN-dating.pgmx")).probNet();
        SwingUtilities.invokeAndWait(() -> {
            tab = MainGUI.INSTANCE.mainPanel.getMainPanelListenerAssistant().createNewFrame(network);
            try {
                tree = new DecisionTreeEditor(tab);
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
    }

    @AfterEach void closeTheNetwork() throws Exception {
        SwingUtilities.invokeAndWait(() -> MainGUI.INSTANCE.mainPanel.forceClose(tab));
    }

    @Test void levelByLevelAndAllAtOnceGiveTheSameTree() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            int levels = 0;
            for (int before = rows(); entry(NEXT_LEVEL).isEnabled(); before = rows(), levels++) {
                assertTrue(entry(ALL_LEVELS).isEnabled());
                entry(NEXT_LEVEL).doClick();
                assertTrue(rows() > before);
            }
            assertTrue(levels > 1);
            assertFalse(entry(ALL_LEVELS).isEnabled());
        });
        int rowsOfTheWholeTree = rows();
        closeTheNetwork();
        openTheTree();

        SwingUtilities.invokeAndWait(() -> {
            entry(ALL_LEVELS).doClick();
            assertEquals(rowsOfTheWholeTree, rows());
            assertFalse(entry(NEXT_LEVEL).isEnabled());
        });
    }

    @Test void aHiddenLevelIsShownBeforeBuildingAnother() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            int rowsAtFirst = rows();
            entry(COLLAPSE_PREVIOUS).doClick();
            assertTrue(rows() < rowsAtFirst);

            entry(NEXT_LEVEL).doClick();

            assertEquals(rowsAtFirst, rows());
        });
    }

    private int rows() {
        return ComponentUtilities.findComponents(tree, JTree.class, _ -> true).findFirst().orElseThrow().getRowCount();
    }

    /** The entry of the menu of the tree outside its rows, as a right click there builds it. */
    private JMenuItem entry(String text) {
        return Arrays.stream(new TreeContextualMenu(tree, null, null, false).getComponents())
                     .map(JMenuItem.class::cast).filter(item -> item.getText().equals(text)).findFirst().orElseThrow();
    }
}
