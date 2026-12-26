/*
 * Copyright (c) CISIAD, UNED, Spain,  2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.window.edition.networkEditorPanel;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.action.base.StateAction;
import org.openmarkov.core.action.base.linkEdits.RemoveLinkEdit;
import org.openmarkov.core.action.core.NodeStateEdit;
import org.openmarkov.core.action.core.RemoveNodeEdit;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.Point2D;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.action.AutoArrangeEdit;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.graphic.FSVariableBox;
import org.openmarkov.gui.graphic.VisualNode;
import org.openmarkov.gui.inputTracing.GlobalInputTracker;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.MainPanel;

import javax.swing.SwingUtilities;
import java.awt.KeyboardFocusManager;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What the editor draws of a node stays while the node is in the network: when the network moves the node it is drawn
 * in the new place, and it is still selected, open, with its numbers and with the colour of its finding.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The editor needs a screen")
class TheDrawingOfANodeLastsAsLongAsTheNodeTest {

    private static boolean ignoreStorage;

    private final Variable a = new Variable("A", "no", "yes");
    private final Variable b = new Variable("B", "no", "yes");
    private final ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
    private final Node nodeA = net.addNode(a, NodeType.CHANCE);
    private final Node nodeB = net.addNode(b, NodeType.CHANCE);
    private final MainPanel mainPanel = MainGUI.INSTANCE.mainPanel;
    private NetworkEditorPanel tab;

    @BeforeAll static void leaveThePreferencesAlone() {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
        GlobalInputTracker.start();
    }

    @AfterAll static void restoreThePreferences() {
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    TheDrawingOfANodeLastsAsLongAsTheNodeTest() {
        net.setName("drawing");
        net.addLink(nodeA, nodeB, true);
        nodeA.setPotential(new TablePotential(List.of(a), PotentialRole.CONDITIONAL_PROBABILITY, new double[]{0.8, 0.2}));
        nodeB.setPotential(new TablePotential(List.of(b, a), PotentialRole.CONDITIONAL_PROBABILITY,
                                              new double[]{0.9, 0.1, 0.3, 0.7}));
        nodeA.setCoordinateX(80);
        nodeA.setCoordinateY(80);
        nodeB.setCoordinateX(300);
        nodeB.setCoordinateY(300);
    }

    @Test void aNodeThatOnlyChangesItsHeightIsDrawnInItsNewPlace() throws Exception {
        inTheEditor(() -> {
            new AutoArrangeEdit(net, Map.of("A", new Point2D.Double(80, 123))).executeEdit();
            assertEquals(new Point2D.Double(80, 123), visual(nodeA).getTemporalPosition());

            net.getPNESupport().undo();
            assertEquals(new Point2D.Double(80, 80), visual(nodeA).getTemporalPosition());
        });
    }

    @Test void undoingAMovementAndAnAutoArrangeDrawsTheNodeWhereItWas() throws Exception {
        inTheEditor(() -> {
            select(nodeA);
            press(KeyEvent.VK_DOWN, 3);
            assertTrue(nodeA.getCoordinateY() > 80);
            tab.autoArrangeNodes();
            assertDrawnWhereTheNetworkHasThem();

            net.getPNESupport().undo();
            net.getPNESupport().undo();

            assertEquals(80, nodeA.getCoordinateY());
            assertDrawnWhereTheNetworkHasThem();
        });
    }

    @Test void theSelectedNodeIsStillSelectedAfterAutoArrangeAndAnArrowMovesIt() throws Exception {
        inTheEditor(() -> {
            select(nodeB);
            tab.autoArrangeNodes();

            assertTrue(visual(nodeB).isSelected());
            assertEquals(List.of(visual(nodeB)), tab.getVisualNetwork().getSelectedNodes());
            double before = nodeB.getCoordinateY();
            press(KeyEvent.VK_DOWN, 1);
            assertTrue(nodeB.getCoordinateY() > before);
            assertDrawnWhereTheNetworkHasThem();
        });
    }

    @Test void aSelectedNodeThatLeavesTheNetworkIsNoLongerSelected() throws Exception {
        inTheEditor(() -> {
            tab.getVisualNetwork().setSelectedAllObjects(true);
            new RemoveLinkEdit(net, a, b, true).executeEdit();
            new RemoveNodeEdit(net, nodeB).executeEdit();

            assertEquals(List.of(visual(nodeA)), tab.getVisualNetwork().getSelectedNodes());
            assertEquals(List.of(), tab.getVisualNetwork().getSelectedLinks());
        });
    }

    @Test void releasingAnArrowWithNothingSelectedMovesNothing() throws Exception {
        inTheEditor(() -> {
            select(nodeA);
            key(KeyEvent.KEY_PRESSED, KeyEvent.VK_DOWN);
            assertTrue(visual(nodeA).getTemporalPosition().getY() > 80);
            tab.getVisualNetwork().setSelectedAllObjects(false);
            key(KeyEvent.KEY_RELEASED, KeyEvent.VK_DOWN);

            assertEquals(80, nodeA.getCoordinateY());
            assertDrawnWhereTheNetworkHasThem();
        });
    }

    @Test void inInferenceModeTheNodesKeepTheirNumbersAndTheColourOfTheirFindings() throws Exception {
        inTheEditor(() -> {
            tab.setWorkingMode(NetworkEditorPanel.WorkingMode.INFERENCE);
            tab.updateIndividualProbabilitiesAndUtilities();
            tab.getVisualNetwork().getAllNodes().forEach(node -> node.setExpanded(true));
            tab.getEvidenceManager().setNewFinding(visual(nodeB), null, new Finding(b, b.getState("yes")), false);
            assertEquals(0.6364, probabilityOfA(), 5e-5);

            tab.autoArrangeNodes();

            assertTrue(visual(nodeA).isExpanded() && visual(nodeB).isExpanded());
            assertEquals(0.6364, probabilityOfA(), 5e-5);
            assertTrue(visual(nodeB).hasAnyFinding());
            assertFalse(visual(nodeA).hasAnyFinding());
        });
    }

    @Test void theStatesDrawnAreAlwaysThoseOfTheVariable() throws Exception {
        inTheEditor(() -> {
            new NodeStateEdit(nodeA, StateAction.ADD, 1, "maybe").executeEdit();
            assertEquals(3, boxOf(nodeA).getNumStates());

            net.getPNESupport().undo();
            assertEquals(2, boxOf(nodeA).getNumStates());

            tab.setWorkingMode(NetworkEditorPanel.WorkingMode.INFERENCE);
            tab.updateIndividualProbabilitiesAndUtilities();
            assertEquals(0.2, probabilityOfA(), 1e-9);
        });
    }

    private void assertDrawnWhereTheNetworkHasThem() {
        for (VisualNode node : tab.getVisualNetwork().getAllNodes()) {
            assertEquals(node.getPosition(), node.getTemporalPosition(), node.getNode().getName());
        }
    }

    private double probabilityOfA() {
        return boxOf(nodeA).getVisualState(1).getStateValue(0);
    }

    private FSVariableBox boxOf(Node node) {
        return (FSVariableBox) visual(node).getInnerBox();
    }

    private VisualNode visual(Node node) {
        return tab.getVisualNetwork().getVisualNodeOf(node);
    }

    private void select(Node node) {
        tab.getVisualNetwork().setSelectedAllObjects(false);
        tab.getVisualNetwork().setSelectedNode(visual(node), true);
    }

    private void press(int keyCode, int times) {
        for (int i = 0; i < times; i++) {
            key(KeyEvent.KEY_PRESSED, keyCode);
        }
        key(KeyEvent.KEY_RELEASED, keyCode);
    }

    /** The key goes through the focus manager, where the program follows the keys, and then to the canvas. */
    private void key(int id, int keyCode) {
        KeyEvent event = new KeyEvent(tab, id, System.currentTimeMillis(), 0, keyCode, KeyEvent.CHAR_UNDEFINED);
        tab.dispatchEvent(event);
        KeyboardFocusManager.getCurrentKeyboardFocusManager().redispatchEvent(tab, event);
    }

    private interface Action {
        void run() throws Exception;
    }

    private void inTheEditor(Action check) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            tab = mainPanel.getMainPanelListenerAssistant().createNewFrame(net);
            try {
                net.getPNESupport().setWithUndo(true);
                check.run();
            } catch (Exception failure) {
                throw new IllegalStateException(failure);
            } finally {
                mainPanel.forceClose(tab);
            }
        });
    }
}
