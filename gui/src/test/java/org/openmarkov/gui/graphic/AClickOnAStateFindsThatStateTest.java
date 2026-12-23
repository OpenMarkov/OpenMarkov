/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.graphic;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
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
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * In inference mode, every point of the row of a state belongs to that state of the node that is drawn there,
 * whatever the zoom, the number of evidence cases and the way the network was last painted.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The editor needs a screen")
class AClickOnAStateFindsThatStateTest {

    private static final double NAME_LINE_HEIGHT = new JPanel().getFontMetrics(VisualNode.TEXT_FONT).getHeight();

    private static boolean ignoreStorage;

    private NetworkEditorPanel panel;

    private VisualNetwork network;

    private Graphics2D graphics;

    @BeforeAll static void leaveThePreferencesAlone() {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
    }

    @AfterAll static void restoreThePreferences() {
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    @AfterEach void closeTheNetwork() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            graphics.dispose();
            MainGUI.INSTANCE.mainPanel.forceClose(panel);
        });
    }

    @ParameterizedTest(name = "zoom {0}, {1} evidence cases, propagation {2}, painted at scale {3}, moved {4}")
    @CsvSource({ "0.5, 1, true, 1, false", "1, 1, true, 1, false", "1.5, 1, true, 1, false", "2, 1, true, 1, false",
                 "0.5, 2, true, 1, false", "1, 3, true, 1, false", "2, 2, true, 1, false", "0.5, 1, false, 1, false",
                 "1, 1, false, 1, false", "2, 1, false, 1, false", "1, 1, true, 1.25, false", "1, 1, true, 2, false",
                 "1.5, 1, true, 1, true", "1.5, 2, true, 2, true" })
    void whateverTheZoom(double zoom, int cases, boolean propagation, double scale, boolean moved) throws Exception {
        List<String> found = new ArrayList<>();
        SwingUtilities.invokeAndWait(() -> {
            ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
            VisualNode x = open(net, add(net, "X", 200, 150, "s0", "s1", "s2", "s3"));
            network.setPropagationActive(propagation);
            x.updateNumCases(cases);
            panel.setZoom(zoom);
            paint(scale, moved ? -150 : 0, moved ? -120 : 0);
            for (int row = 1; row <= 4; row++) {
                found.add(foundInRow(x, row, propagation ? cases : 1));
            }
            found.add(found(lastCornerOfTheBox(x)));
            found.add(found(title(x)));
        });

        assertEquals(List.of("X, its box, s3", "X, its box, s2", "X, its box, s1", "X, its box, s0", "X, its box, s0",
                             "X, no box, no state"), found);
    }

    @Test void aNodeDrawnOverAnotherHidesTheStatesOfTheOneBelow() throws Exception {
        List<String> found = new ArrayList<>();
        SwingUtilities.invokeAndWait(() -> {
            ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
            add(net, "Below", 200, 150, "b0", "b1", "b2", "b3");
            // Its name is drawn over the states of the other node, and its first state inside the box of the other
            VisualNode above = open(net, add(net, "Above", 300, 150 + NAME_LINE_HEIGHT + 10, "a0", "a1"));
            network.setSelectedNode(above, true);
            paint(1, 0, 0);
            found.add(found(title(above)));
            found.add(foundInRow(above, 1, 1));
        });

        assertEquals(List.of("Above, no box, no state", "Above, its box, a1"), found);
    }

    @Test void aClosedNodeHasNoStates() throws Exception {
        Set<String> found = new TreeSet<>();
        SwingUtilities.invokeAndWait(() -> {
            ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
            VisualNode x = open(net, add(net, "X", 200, 150, "s0", "s1", "s2", "s3"));
            paint(1, 0, 0);
            x.setExpanded(false);
            // Where its states were drawn
            x.setTemporalPosition(new Point2D.Double(200, 150 + NAME_LINE_HEIGHT + 10));
            paint(1, 0, 0);
            Rectangle2D shape = x.getShape(graphics).getBounds2D();
            for (double y = shape.getY() + 1; y < shape.getMaxY(); y += 2) {
                found.add(found(new Point2D.Double(shape.getCenterX(), y)));
            }
        });

        assertEquals(Set.of("X, no box, no state"), found);
    }

    private static Node add(ProbNet net, String name, double x, double y, String... states) {
        Node node = net.addNode(new Variable(name, states), NodeType.CHANCE);
        node.setCoordinateX(x);
        node.setCoordinateY(y);
        return node;
    }

    /**
     * Opens the network in a tab, in inference mode and with all its nodes expanded, and returns the drawing of
     * {@code node}.
     */
    private VisualNode open(ProbNet net, Node node) {
        net.setName("states");
        panel = MainGUI.INSTANCE.mainPanel.getMainPanelListenerAssistant().createNewFrame(net);
        panel.setSize(1200, 900);
        network = panel.getVisualNetwork();
        network.setWorkingMode(NetworkEditorPanel.WorkingMode.INFERENCE);
        network.setPropagationActive(true);
        network.getAllNodes().forEach(visualNode -> visualNode.setExpanded(true));
        return network.getVisualNodeOf(node);
    }

    /** Paints the panel as a screen with that scale does, and with the origin moved as when the panel is scrolled. */
    private void paint(double scale, double x, double y) {
        if (graphics != null) {
            graphics.dispose();
        }
        graphics = new BufferedImage(2400, 1800, BufferedImage.TYPE_INT_RGB).createGraphics();
        graphics.scale(scale, scale);
        graphics.translate(x, y);
        panel.paint(graphics);
    }

    /** A point of the name of the node. */
    private Point2D.Double title(VisualNode node) {
        Rectangle2D shape = node.getShape(graphics).getBounds2D();
        return new Point2D.Double(shape.getX() + 20, shape.getY() + 10);
    }

    /** The lower right corner of the border of the box of the node. */
    private Point2D.Double lastCornerOfTheBox(VisualNode node) {
        Rectangle2D shape = node.getShape(graphics).getBounds2D();
        return new Point2D.Double(shape.getX() + InnerBox.INTERNAL_MARGIN + InnerBox.BOX_WIDTH,
                                  shape.getY() + InnerBox.INTERNAL_MARGIN + NAME_LINE_HEIGHT
                                          + node.getInnerBox().getInnerBoxHeight(graphics));
    }

    /**
     * What is found in the row of the node, counted from 1 at the top: at the top and in the middle of the name of
     * the state, in the middle of each of its bars and at the end of its value.
     */
    private String foundInRow(VisualNode node, int row, int bars) {
        Rectangle2D shape = node.getShape(graphics).getBounds2D();
        double left = shape.getX() + InnerBox.INTERNAL_MARGIN;
        double top = shape.getY() + InnerBox.INTERNAL_MARGIN + NAME_LINE_HEIGHT
                + (InnerBox.STATES_VERTICAL_SEPARATION + (bars - 1) * InnerBox.BAR_HEIGHT) * (row - 1);
        double baseline = top + InnerBox.STATES_VERTICAL_SEPARATION + (bars - 1) * InnerBox.BAR_HEIGHT / 2;
        List<Point2D.Double> points = new ArrayList<>(List.of(new Point2D.Double(left + 20, baseline - 8),
                                                              new Point2D.Double(left + 20, baseline - 4),
                                                              new Point2D.Double(left + InnerBox.BOX_WIDTH - 3,
                                                                                 baseline - 4)));
        for (int bar = 0; bar < bars; bar++) {
            points.add(new Point2D.Double(left + node.getInnerBox().getBarX() + 10,
                                          top + InnerBox.STATES_VERTICAL_SEPARATION - InnerBox.BAR_HEIGHT - 1
                                                  + InnerBox.BAR_HEIGHT * (bar + 0.5)));
        }
        Set<String> found = new TreeSet<>();
        points.forEach(point -> found.add(found(point)));
        return String.join(" / ", found);
    }

    /** The node, the box and the state that the network finds at a point. */
    private String found(Point2D.Double point) {
        VisualNode node = network.whatNodeInPosition(point, graphics);
        InnerBox box = network.whatInnerBoxInPosition(point, graphics);
        VisualState state = network.whatStateInPosition(point, graphics);
        return (node == null ? "no node" : node.getNode().getName())
                + (box == null ? ", no box" : node != null && box == node.getInnerBox() ? ", its box" : ", another box")
                + (state == null ? ", no state" : ", " + state.getStateName());
    }
}
