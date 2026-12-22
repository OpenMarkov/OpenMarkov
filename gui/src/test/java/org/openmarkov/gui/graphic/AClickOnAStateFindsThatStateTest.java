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

import javax.swing.SwingUtilities;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * In inference mode, the point where the name of a state is written belongs to that state, whatever the zoom and the
 * number of evidence cases.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The editor needs a screen")
class AClickOnAStateFindsThatStateTest {

    private static boolean ignoreStorage;

    private NetworkEditorPanel panel;

    @BeforeAll static void leaveThePreferencesAlone() {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
    }

    @AfterAll static void restoreThePreferences() {
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    @AfterEach void closeTheNetwork() throws Exception {
        SwingUtilities.invokeAndWait(() -> MainGUI.INSTANCE.mainPanel.forceClose(panel));
    }

    @ParameterizedTest(name = "zoom {0}, {1} evidence cases, propagation {2}")
    @CsvSource({ "0.5, 1, true", "1, 1, true", "1.5, 1, true", "2, 1, true", "0.5, 2, true", "1, 2, true", "2, 2, true",
                 "0.5, 1, false", "1, 1, false", "2, 1, false" })
    void whateverTheZoom(double zoom, int cases, boolean propagation) throws Exception {
        List<String> found = new ArrayList<>();
        SwingUtilities.invokeAndWait(() -> {
            ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
            net.setName("one node");
            Node node = net.addNode(new Variable("X", "s0", "s1", "s2", "s3"), NodeType.CHANCE);
            node.setCoordinateX(200);
            node.setCoordinateY(150);
            panel = MainGUI.INSTANCE.mainPanel.getMainPanelListenerAssistant().createNewFrame(net);
            VisualNetwork network = panel.getVisualNetwork();
            network.setWorkingMode(NetworkEditorPanel.WorkingMode.INFERENCE);
            network.setPropagationActive(propagation);
            VisualNode visualNode = network.getAllNodes().getFirst();
            visualNode.setExpanded(true);
            visualNode.updateNumCases(cases);
            panel.setZoom(zoom);
            panel.setSize(1200, 900);
            Graphics2D graphics = new BufferedImage(1200, 900, BufferedImage.TYPE_INT_RGB).createGraphics();
            try {
                panel.paint(graphics);
                Rectangle2D box = visualNode.getInnerBox().drawnBounds;
                double barsOfTheOtherCases = propagation ? (cases - 1) * InnerBox.BAR_HEIGHT : 0;
                for (int row = 1; row <= 4; row++) {
                    double middleOfTheName = box.getY() / zoom + InnerBox.STATES_VERTICAL_SEPARATION * row
                            + barsOfTheOtherCases * (row - 0.5) - 4;
                    VisualState state = network.whatStateInPosition(
                            new Point2D.Double(box.getX() / zoom + 20, middleOfTheName), graphics);
                    found.add(state == null ? "none" : state.getStateName());
                }
            } finally {
                graphics.dispose();
            }
        });

        assertEquals(List.of("s3", "s2", "s1", "s0"), found);
    }
}
