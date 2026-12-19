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
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.menutoolbar.common.ActionCommands;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.MainPanel;
import org.openmarkov.gui.window.decisiontree.DecisionTreeEditor;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import javax.swing.AbstractButton;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.ActionEvent;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * With the tab of a decision tree in front, what acts on a network is disabled, as with no network open: «Select all»,
 * the analyses, «Auto-arrange network» and the options of the selected node. Reaching «Select all» or the
 * cost-effectiveness analysis does nothing.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The main window needs a screen")
class ADecisionTreeTabDisablesWhatActsOnANetworkTest {

    private static boolean ignoreStorage;

    /** Building the main window must not read or write the preferences of whoever runs the tests. */
    @BeforeAll static void ignoreTheStoredPreferences() {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
    }

    @AfterAll static void restoreTheStoredPreferences() {
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    @Test void costEffectivenessAndSelectAll() throws Exception {
        withTheTreeOf("/networks/id/ID-CEA-minimal.pgmx", ActionCommands.COST_EFFECTIVENESS_DETERMINISTIC, () -> {
            assertFalse(selectAll().isEnabled());
            assertFalse(button(ActionCommands.COST_EFFECTIVENESS_DETERMINISTIC).isEnabled());
            assertDoesNotThrow(() -> act(ActionCommands.SELECT_ALL));
            assertDoesNotThrow(() -> act(ActionCommands.COST_EFFECTIVENESS_DETERMINISTIC));
        });
    }

    @Test void sensitivityAnalysis() throws Exception {
        withTheTreeOf("/networks/id/ID-one-utility-sa.pgmx", ActionCommands.SENSITIVITY_ANALYSIS,
                      () -> assertFalse(button(ActionCommands.SENSITIVITY_ANALYSIS).isEnabled()));
    }

    /**
     * The options of the selected node and «Auto-arrange network» go off with the tab of the decision tree in front,
     * and come back on, with the node still selected, when the tab of the network is in front again.
     */
    @Test void theOptionsOfTheSelectedNodeAndAutoArrange() throws Exception {
        ProbNet net = read("/networks/id/ID-CEA-minimal.pgmx");
        MainPanel mainPanel = MainGUI.INSTANCE.mainPanel;
        NetworkEditorPanel[] tab = new NetworkEditorPanel[1];
        DecisionTreeEditor[] tree = new DecisionTreeEditor[1];
        try {
            SwingUtilities.invokeAndWait(() -> {
                tab[0] = mainPanel.getMainPanelListenerAssistant().createNewFrame(net);
                tab[0].getVisualNetwork().setSelectedNode("Cost", true);
            });
            SwingUtilities.invokeAndWait(() -> assertTheOptionsOfTheNodeAndAutoArrangeAre(true));
            SwingUtilities.invokeAndWait(() -> {
                try {
                    tree[0] = new DecisionTreeEditor(tab[0]);
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
                mainPanel.addCloseableTab("Decision tree", tree[0]);
                mainPanel.getTabPanels().setSelectedComponent(tree[0]);
            });
            SwingUtilities.invokeAndWait(() -> assertTheOptionsOfTheNodeAndAutoArrangeAre(false));
            SwingUtilities.invokeAndWait(() -> mainPanel.getTabPanels().setSelectedComponent(tab[0]));
            SwingUtilities.invokeAndWait(() -> assertTheOptionsOfTheNodeAndAutoArrangeAre(true));
        } finally {
            SwingUtilities.invokeAndWait(() -> {
                if (tree[0] != null) {
                    mainPanel.getTabPanels().remove(tree[0]);
                }
                if (tab[0] != null) {
                    mainPanel.forceClose(tab[0]);
                }
            });
        }
    }

    /** With no network open, as when OpenMarkov starts or its last network is closed, «Auto-arrange network» is off. */
    @Test void autoArrangeWithNoNetworkOpen() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MainPanel mainPanel = MainGUI.INSTANCE.mainPanel;
            mainPanel.getNetworkEditors().forEach(mainPanel::forceClose);
            mainPanel.getMainPanelMenuAssistant().refresh();
            assertFalse(item(ActionCommands.AUTO_ARRANGE).isEnabled());
        });
    }

    private static void assertTheOptionsOfTheNodeAndAutoArrangeAre(boolean enabled) {
        for (ActionCommands command : new ActionCommands[]{ActionCommands.NODE_PROPERTIES, ActionCommands.EDIT_POTENTIAL,
                ActionCommands.AUTO_ARRANGE}) {
            assertEquals(enabled, item(command).isEnabled(), command.getCommandName());
        }
    }

    private static ProbNet read(String resource) throws Exception {
        return new PGMXReader().read(ADecisionTreeTabDisablesWhatActsOnANetworkTest.class.getResource(resource))
                               .probNet();
    }

    /**
     * Opens {@code resource}, checks that {@code enabled} is enabled on its tab, and runs {@code check} with the tab
     * of its decision tree in front.
     */
    private static void withTheTreeOf(String resource, ActionCommands enabled, Runnable check) throws Exception {
        ProbNet net = read(resource);
        MainPanel mainPanel = MainGUI.INSTANCE.mainPanel;
        SwingUtilities.invokeAndWait(() -> {
            NetworkEditorPanel tab = mainPanel.getMainPanelListenerAssistant().createNewFrame(net);
            try {
                assertTrue(selectAll().isEnabled());
                assertTrue(button(enabled).isEnabled());
                DecisionTreeEditor tree = new DecisionTreeEditor(tab);
                mainPanel.addCloseableTab("Decision tree", tree);
                mainPanel.getTabPanels().setSelectedComponent(tree);
                try {
                    check.run();
                } finally {
                    mainPanel.getTabPanels().remove(tree);
                }
            } catch (Exception e) {
                throw new IllegalStateException(e);
            } finally {
                mainPanel.forceClose(tab);
            }
        });
    }

    private static JMenuItem selectAll() {
        return item(ActionCommands.SELECT_ALL);
    }

    /** The item of the Edit menu for {@code command}. */
    private static JMenuItem item(ActionCommands command) {
        JMenu edit = MainGUI.INSTANCE.mainPanel.getMainMenu().getMenu(1);
        for (Component component : edit.getMenuComponents()) {
            if (component instanceof JMenuItem item && command.getCommandName().equals(item.getActionCommand())) {
                return item;
            }
        }
        throw new AssertionError("The Edit menu has no " + command.getCommandName());
    }

    private static AbstractButton button(ActionCommands command) {
        AbstractButton button = button(MainGUI.INSTANCE.mainPanel.getStandardToolBar(), command.getCommandName());
        assertNotNull(button, command.getCommandName());
        return button;
    }

    private static AbstractButton button(Container container, String command) {
        for (Component component : container.getComponents()) {
            if (component instanceof AbstractButton button && command.equals(button.getActionCommand())) {
                return button;
            }
            if (component instanceof Container inner && button(inner, command) != null) {
                return button(inner, command);
            }
        }
        return null;
    }

    private static void act(ActionCommands command) {
        MainGUI.INSTANCE.mainPanel.getMainPanelListenerAssistant()
                                  .actionPerformed(new ActionEvent(selectAll(), ActionEvent.ACTION_PERFORMED,
                                                                   command.getCommandName()));
    }
}
