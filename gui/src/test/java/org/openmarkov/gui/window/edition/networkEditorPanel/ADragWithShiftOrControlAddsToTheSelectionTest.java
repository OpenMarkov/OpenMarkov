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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.graphic.VisualLink;
import org.openmarkov.gui.graphic.VisualNode;
import org.openmarkov.gui.inputTracing.GlobalInputTracker;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.edition.ZoomManager;

import javax.swing.SwingUtilities;
import java.awt.KeyboardFocusManager;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * In the network editor, a drag from the empty canvas with Shift or Control draws the selection rectangle and adds what
 * is inside to what was selected. What counts is the key held when the button is pressed. Without keys, the rectangle
 * starts a new selection.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The main window needs a screen")
class ADragWithShiftOrControlAddsToTheSelectionTest {

    private static boolean ignoreStorage;

    private NetworkEditorPanel tab;
    private int keysHeld;
    private int buttonHeld;

    /** Building the main window must not read or write the preferences of whoever runs the tests. */
    @BeforeAll static void ignoreTheStoredPreferences() {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
        GlobalInputTracker.start();
    }

    @AfterAll static void restoreTheStoredPreferences() {
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    /** A Bayesian network with A at (100, 100) and its children B at (600, 100) and C at (100, 500), at 100 %. */
    @BeforeEach void openThreeNodes() throws Exception {
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        net.setName("three nodes");
        addNode(net, "A", 100, 100);
        addNode(net, "B", 600, 100);
        addNode(net, "C", 100, 500);
        net.addLink(net.getNode("A"), net.getNode("B"), true);
        net.addLink(net.getNode("A"), net.getNode("C"), true);
        SwingUtilities.invokeAndWait(() -> {
            tab = MainGUI.INSTANCE.mainPanel.getMainPanelListenerAssistant().createNewFrame(net);
            tab.setZoom(1);
        });
    }

    private static void addNode(ProbNet net, String name, double x, double y) {
        net.addNode(new Variable(name, "absent", "present"), NodeType.CHANCE);
        net.getNode(name).setCoordinateX(x);
        net.getNode(name).setCoordinateY(y);
    }

    @AfterEach void closeTheTab() throws Exception {
        SwingUtilities.invokeAndWait(() -> MainGUI.INSTANCE.mainPanel.forceClose(tab));
    }

    private void mouse(int id, double x, double y, int button) {
        ZoomManager zoom = tab.getZoomManager();
        tab.dispatchEvent(new MouseEvent(tab, id, System.currentTimeMillis(), keysHeld | buttonHeld,
                                         (int) Math.round(zoom.panelToScreen(x)),
                                         (int) Math.round(zoom.panelToScreen(y)),
                                         id == MouseEvent.MOUSE_PRESSED ? 1 : 0, false, button));
    }

    private void press(double x, double y) {
        mouse(MouseEvent.MOUSE_MOVED, x, y, MouseEvent.NOBUTTON);
        buttonHeld = InputEvent.BUTTON1_DOWN_MASK;
        mouse(MouseEvent.MOUSE_PRESSED, x, y, MouseEvent.BUTTON1);
    }

    /** Moves the mouse from one point to another in ten steps, with the button held. */
    private void drag(double fromX, double fromY, double toX, double toY) {
        for (int step = 1; step <= 10; step++) {
            mouse(MouseEvent.MOUSE_DRAGGED, fromX + (toX - fromX) * step / 10, fromY + (toY - fromY) * step / 10,
                  MouseEvent.NOBUTTON);
        }
    }

    private void release(double x, double y) {
        buttonHeld = 0;
        mouse(MouseEvent.MOUSE_RELEASED, x, y, MouseEvent.BUTTON1);
    }

    /** The key goes through the focus manager, where the program follows the keys, and then to the canvas. */
    private void key(int id, int keyCode) {
        int mask = switch (keyCode) {
            case KeyEvent.VK_SHIFT -> InputEvent.SHIFT_DOWN_MASK;
            case KeyEvent.VK_CONTROL -> InputEvent.CTRL_DOWN_MASK;
            default -> 0;
        };
        keysHeld = id == KeyEvent.KEY_PRESSED ? keysHeld | mask : keysHeld & ~mask;
        KeyEvent key = new KeyEvent(tab, id, System.currentTimeMillis(), keysHeld | buttonHeld, keyCode,
                                    KeyEvent.CHAR_UNDEFINED);
        tab.dispatchEvent(key);
        KeyboardFocusManager.getCurrentKeyboardFocusManager().redispatchEvent(tab, key);
    }

    private void hold(int keyCode) {
        key(KeyEvent.KEY_PRESSED, keyCode);
    }

    private void letGo(int keyCode) {
        key(KeyEvent.KEY_RELEASED, keyCode);
    }

    private void select(String... names) {
        for (String name : names) {
            tab.getVisualNetwork().setSelectedNode(name, true);
        }
    }

    /** The names of the selected nodes, and those of the ends of the selected links. */
    private Set<String> selected() throws Exception {
        Set<String> selected = new TreeSet<>();
        SwingUtilities.invokeAndWait(() -> {
            for (VisualNode node : tab.getVisualNetwork().getSelectedNodes()) {
                selected.add(node.getNode().getName());
            }
            for (VisualLink link : tab.getVisualNetwork().getVisualLinks()) {
                if (link.isSelected()) {
                    selected.add(link.getSourceNode().getNode().getName() + link.getDestinationNode().getNode().getName());
                }
            }
        });
        return selected;
    }

    @ParameterizedTest
    @ValueSource(ints = { KeyEvent.VK_SHIFT, KeyEvent.VK_CONTROL })
    void whatIsInsideIsAddedWithItsLinksToWhatWasSelected(int keyCode) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            select("A");
            hold(keyCode);
            press(450, 30);
            drag(450, 30, 800, 250);
            release(800, 250);
            letGo(keyCode);
        });

        assertEquals(Set.of("A", "B", "AB"), selected());
    }

    @ParameterizedTest
    @ValueSource(ints = { KeyEvent.VK_SHIFT, KeyEvent.VK_CONTROL })
    void whatWasSelectedAndIsInsideStaysSelected(int keyCode) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            select("B");
            hold(keyCode);
            press(450, 30);
            drag(450, 30, 800, 250);
            release(800, 250);
            letGo(keyCode);
        });

        assertEquals(Set.of("B"), selected());
    }

    @ParameterizedTest
    @ValueSource(ints = { KeyEvent.VK_SHIFT, KeyEvent.VK_CONTROL })
    void theKeyCanBeLetGoBeforeTheButton(int keyCode) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            select("A");
            hold(keyCode);
            press(450, 30);
            drag(450, 30, 500, 50);
            letGo(keyCode);
            drag(500, 50, 800, 250);
            release(800, 250);
        });

        assertEquals(Set.of("A", "B", "AB"), selected());
    }

    /** While both keys are held the rectangle waits, and then it reaches the mouse again. */
    @Test void anotherKeyInTheMiddleDoesNotEndTheRectangle() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            select("A");
            hold(KeyEvent.VK_SHIFT);
            press(450, 30);
            drag(450, 30, 500, 50);
            hold(KeyEvent.VK_CONTROL);
            drag(500, 50, 790, 240);
            letGo(KeyEvent.VK_CONTROL);
            drag(790, 240, 800, 250);
            release(800, 250);
            letGo(KeyEvent.VK_SHIFT);
        });

        assertEquals(Set.of("A", "B", "AB"), selected());
    }

    @ParameterizedTest
    @ValueSource(ints = { KeyEvent.VK_SHIFT, KeyEvent.VK_CONTROL })
    void whatTheRectangleLeavesIsNoLongerSelected(int keyCode) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            select("A");
            hold(keyCode);
            press(450, 30);
            drag(450, 30, 800, 250);
            drag(800, 250, 470, 50);
            release(470, 50);
            letGo(keyCode);
        });

        assertEquals(Set.of("A"), selected());
    }

    @ParameterizedTest
    @ValueSource(ints = { KeyEvent.VK_SHIFT, KeyEvent.VK_CONTROL })
    void escapeLeavesWhatWasSelected(int keyCode) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            select("A");
            hold(keyCode);
            press(450, 30);
            drag(450, 30, 800, 250);
            hold(KeyEvent.VK_ESCAPE);
            letGo(KeyEvent.VK_ESCAPE);
            drag(800, 250, 810, 260);
            release(810, 260);
            letGo(keyCode);
        });

        assertEquals(Set.of("A"), selected());
    }

    /** A and B were selected without their link, which stays so; the one from A to C, which is added, is selected. */
    @Test void aLinkBetweenTwoNodesThatWereSelectedStaysAsItWas() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            select("A", "B");
            hold(KeyEvent.VK_SHIFT);
            press(20, 400);
            drag(20, 400, 350, 650);
            release(350, 650);
            letGo(KeyEvent.VK_SHIFT);
        });

        assertEquals(Set.of("A", "AC", "B", "C"), selected());
    }

    @Test void withoutKeysTheRectangleStartsANewSelection() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            select("A");
            press(450, 30);
            drag(450, 30, 800, 250);
            release(800, 250);
        });

        assertEquals(Set.of("B"), selected());
    }

    /** As without keys, whatever is held afterwards: the rectangle ends at the key and starts again without it. */
    @Test void aKeyHeldAfterTheButtonDoesNotAdd() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            select("A");
            press(450, 30);
            drag(450, 30, 500, 50);
            hold(KeyEvent.VK_SHIFT);
            drag(500, 50, 790, 240);
            letGo(KeyEvent.VK_SHIFT);
            drag(790, 240, 800, 250);
            release(800, 250);
        });

        assertEquals(Set.of("B"), selected());
    }
}
