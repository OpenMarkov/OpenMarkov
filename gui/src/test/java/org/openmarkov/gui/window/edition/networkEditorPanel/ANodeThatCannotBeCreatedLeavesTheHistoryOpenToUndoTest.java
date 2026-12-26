/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.window.edition.networkEditorPanel;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.PNEditListener;
import org.openmarkov.core.action.core.AddNodeEdit;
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
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * When something that follows the edits of the network fails while a node is created, the network is left as it was and
 * «Undo» still undoes what was done before. It happens during an interactive learning, whose metric does not know the
 * new node.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The main window needs a screen")
class ANodeThatCannotBeCreatedLeavesTheHistoryOpenToUndoTest {

    private ProbNet network;
    private NetworkEditorPanel tab;

    /** The network has «Before», which can be undone, and refuses the edits that add «A». */
    @BeforeEach void openANetworkFollowedBySomethingThatFails() throws Exception {
        UserPreference.IGNORE_STORAGE = true;
        network = new ProbNet(BayesianNetworkType.getUniqueInstance());
        network.setName("one node");
        SwingUtilities.invokeAndWait(() -> tab = MainGUI.INSTANCE.mainPanel.getMainPanelListenerAssistant()
                                                                           .createNewFrame(network));
        network.getPNESupport().setWithUndo(true);
        new AddNodeEdit(network, new Variable("Before", "no", "yes"), NodeType.CHANCE,
                        new Point2D.Double(400, 400)).executeEdit();
        network.getPNESupport().addListener(new PNEditListener() {
            @Override public void afterEditExecutes(PNEdit edit) {
                if (edit instanceof AddNodeEdit) {
                    throw new IllegalStateException("The metric does not know the node");
                }
            }
        });
    }

    @AfterEach void closeTheTab() throws Exception {
        SwingUtilities.invokeAndWait(() -> MainGUI.INSTANCE.mainPanel.forceClose(tab));
    }

    @Test void withTheMouse() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            tab.setZoom(1);
            tab.setPreferredNodeToCreate(NodeType.CHANCE);
            tab.setBaseTool(NetworkEditorPanel.BaseTool.NODE);
            long now = System.currentTimeMillis();
            tab.dispatchEvent(event(MouseEvent.MOUSE_MOVED, now, 0, MouseEvent.NOBUTTON));
            assertThrows(IllegalStateException.class, () -> tab.dispatchEvent(
                    event(MouseEvent.MOUSE_PRESSED, now + 1, InputEvent.BUTTON1_DOWN_MASK, MouseEvent.BUTTON1)));
            tab.dispatchEvent(event(MouseEvent.MOUSE_RELEASED, now + 2, 0, MouseEvent.BUTTON1));
            tab.setBaseTool(NetworkEditorPanel.BaseTool.SELECTION);
        });
        assertOnlyTheNodeOfBeforeIsThereAndCanBeUndone();
    }

    @Test void fromTheMenu() throws Exception {
        SwingUtilities.invokeAndWait(() -> assertThrows(IllegalStateException.class, () -> EditorInputHandler.createNode(
                network, NodeType.CHANCE, new Point2D.Double(300, 300), tab)));
        assertOnlyTheNodeOfBeforeIsThereAndCanBeUndone();
    }

    private void assertOnlyTheNodeOfBeforeIsThereAndCanBeUndone() throws Exception {
        assertEquals(List.of("Before"), names());
        SwingUtilities.invokeAndWait(() -> network.getPNESupport().undo());
        assertEquals(List.of(), names());
    }

    private List<String> names() {
        return network.getNodes().stream().map(Node::getName).toList();
    }

    private MouseEvent event(int id, long when, int modifiers, int button) {
        int at = (int) Math.round(tab.getZoomManager().panelToScreen(200));
        return new MouseEvent(tab, id, when, modifiers, at, at, id == MouseEvent.MOUSE_MOVED ? 0 : 1, false, button);
    }
}
