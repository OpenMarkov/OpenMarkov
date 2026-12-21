/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.window.edition.networkEditorPanel;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.condition.DisabledIf;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.Point2D;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.window.MainGUI;

import javax.swing.SwingUtilities;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A node can be created, with the mouse and from the «Add» submenu, in a network with a node whose name has a
 * bracket; the new name only avoids the names in use without their time slice.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The main window needs a screen")
class ANodeIsCreatedNextToOneWithABracketInItsNameTest {

    private static boolean ignoreStorage;

    private NetworkEditorPanel tab;

    /** Building the main window must not read or write the preferences of whoever runs the tests. */
    @BeforeAll static void ignoreTheStoredPreferences() {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
    }

    @AfterAll static void restoreTheStoredPreferences() {
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    @AfterEach void closeTheTab() throws Exception {
        SwingUtilities.invokeAndWait(() -> MainGUI.INSTANCE.mainPanel.forceClose(tab));
    }

    @ParameterizedTest(name = "{0}: {1}, {2}")
    @CsvSource({"Dose[mg], A, B", "Dose [mg], A, B", "A [1], B, C"})
    void theNodeIsCreated(String name, String withTheMouse, String fromTheMenu) throws Exception {
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        net.setName("one node");
        net.addNode(new Variable(name, "no", "yes"), NodeType.CHANCE);

        SwingUtilities.invokeAndWait(() -> {
            tab = MainGUI.INSTANCE.mainPanel.getMainPanelListenerAssistant().createNewFrame(net);
            tab.setZoom(1);
            tab.setPreferredNodeToCreate(NodeType.CHANCE);
            tab.setBaseTool(NetworkEditorPanel.BaseTool.NODE);
            long now = System.currentTimeMillis();
            tab.dispatchEvent(event(MouseEvent.MOUSE_MOVED, now, 0, MouseEvent.NOBUTTON));
            tab.dispatchEvent(event(MouseEvent.MOUSE_PRESSED, ++now, InputEvent.BUTTON1_DOWN_MASK, MouseEvent.BUTTON1));
            tab.dispatchEvent(event(MouseEvent.MOUSE_RELEASED, ++now, 0, MouseEvent.BUTTON1));
            tab.setBaseTool(NetworkEditorPanel.BaseTool.SELECTION);
            EditorInputHandler.createNode(net, NodeType.CHANCE, new Point2D.Double(300, 300), tab);
        });

        assertEquals(List.of(name, withTheMouse, fromTheMenu), net.getNodes().stream().map(Node::getName).toList());
    }

    private MouseEvent event(int id, long when, int modifiers, int button) {
        int at = (int) Math.round(tab.getZoomManager().panelToScreen(200));
        return new MouseEvent(tab, id, when, modifiers, at, at, id == MouseEvent.MOUSE_MOVED ? 0 : 1, false, button);
    }
}
