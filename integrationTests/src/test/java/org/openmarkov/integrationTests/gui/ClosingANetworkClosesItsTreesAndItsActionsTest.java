/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.gui;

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
import org.openmarkov.gui.window.MainPanel;
import org.openmarkov.gui.window.decisiontree.DecisionTreeEditor;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import javax.swing.SwingUtilities;
import java.awt.event.ActionEvent;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * File > Close, opening again a network that is already open, and File > Save and reopen close the network as the
 * close button of its tab does: its decision trees are closed, the actions added for its closing are run, and it
 * leaves the list of open networks (error 558 of the pending list).
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The main window needs a screen")
class ClosingANetworkClosesItsTreesAndItsActionsTest {

    private static boolean ignoreStorage;

    /** Building the main window must not read or write the preferences of whoever runs the tests. */
    @BeforeAll static void ignoreTheStoredPreferences() {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
    }

    @AfterAll static void restoreTheStoredPreferences() {
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    @TempDir Path folder;

    @Test void fileClose() throws Exception {
        NetworkEditorPanel network = open();
        withATreeAndAnAction(network, ActionCommands.CLOSE_TAB);
        assertFalse(MainGUI.INSTANCE.mainPanel.getMainPanelListenerAssistant().getNetworkEditorPanels().contains(network));
    }

    @Test void openingTheSameFileAgain() throws Exception {
        NetworkEditorPanel network = open();
        NetworkEditorPanel again = withATreeAndAnAction(network, null);
        var open = MainGUI.INSTANCE.mainPanel.getMainPanelListenerAssistant().getNetworkEditorPanels();
        assertFalse(open.contains(network));
        assertTrue(open.contains(again));
        act(ActionCommands.CLOSE_TAB);
        assertFalse(open.contains(again));
    }

    @Test void saveAndReopen() throws Exception {
        NetworkEditorPanel network = open();
        NetworkEditorPanel reopened = withATreeAndAnAction(network, ActionCommands.SAVE_OPEN_NETWORK);
        assertFalse(MainGUI.INSTANCE.mainPanel.getMainPanelListenerAssistant().getNetworkEditorPanels().contains(network));
        SwingUtilities.invokeAndWait(() -> MainGUI.INSTANCE.mainPanel.forceClose(reopened));
    }

    /** Opens a copy of a small influence diagram as File > Open does, and returns its editor. */
    private NetworkEditorPanel open() throws Exception {
        Path file = folder.resolve("ID-CEA-minimal.pgmx");
        Files.copy(Path.of(getClass().getResource("/networks/id/ID-CEA-minimal.pgmx").toURI()), file);
        return openAgain(file.toFile());
    }

    private static NetworkEditorPanel openAgain(File file) throws Exception {
        MainPanel mainPanel = MainGUI.INSTANCE.mainPanel;
        SwingUtilities.invokeAndWait(() -> {
            try {
                mainPanel.getMainPanelListenerAssistant().getNetworkFileHandler().openNetworkSource(
                        new NetworkEditorPanel.NetworkSource.SourceFile(file));
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
        return mainPanel.getMainPanelMenuAssistant().getCurrentNetworkEditorPanel();
    }

    /**
     * Opens a decision tree of {@code network} and adds an action for its closing, selects the tab of the network and
     * runs {@code command}, or opens its file again if {@code command} is {@code null}. Checks that the tab of the
     * tree is gone and that the action has run once, and returns the editor selected at the end.
     */
    private static NetworkEditorPanel withATreeAndAnAction(NetworkEditorPanel network, ActionCommands command) throws Exception {
        MainPanel mainPanel = MainGUI.INSTANCE.mainPanel;
        AtomicInteger closings = new AtomicInteger();
        DecisionTreeEditor[] tree = new DecisionTreeEditor[1];
        SwingUtilities.invokeAndWait(() -> {
            network.onNetworkClose(closed -> closings.incrementAndGet());
            try {
                tree[0] = new DecisionTreeEditor(network);
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
            mainPanel.addCloseableTab("Decision tree", tree[0]);
            mainPanel.getTabPanels().setSelectedComponent(network);
        });
        assertFalse(network.getModified());
        if (command == null) {
            openAgain(((NetworkEditorPanel.NetworkSource.SourceFile) network.source()).file());
        } else {
            act(command);
        }
        SwingUtilities.invokeAndWait(() -> assertEquals(-1, mainPanel.getTabPanels().indexOfComponent(tree[0])));
        assertEquals(1, closings.get());
        return mainPanel.getMainPanelMenuAssistant().getCurrentNetworkEditorPanel();
    }

    private static void act(ActionCommands command) throws Exception {
        SwingUtilities.invokeAndWait(() -> MainGUI.INSTANCE.mainPanel.getMainPanelListenerAssistant().actionPerformed(
                new ActionEvent(MainGUI.INSTANCE, ActionEvent.ACTION_PERFORMED, command.getCommandName())));
    }
}
