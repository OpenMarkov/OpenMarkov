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
import org.junit.jupiter.api.condition.DisabledIf;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.window.MainGUI;

import javax.swing.SwingUtilities;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.event.MouseEvent;
import java.awt.geom.Rectangle2D;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The pop-up help with the comment of a node comes out just below the node and centred with it, wherever the node is
 * and with any zoom.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The editor needs a screen")
class TheCommentOfANodeIsShownNextToItTest {

    private static boolean ignoreStorage;

    @BeforeAll static void leaveThePreferencesAlone() {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
    }

    @AfterAll static void restoreThePreferences() {
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    @ParameterizedTest @ValueSource(doubles = {1, 0.5, 2}) void itComesOutBelowTheNode(double zoom) throws Exception {
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        net.setName("comments");
        for (int i = 0; i < 3; i++) {
            Node node = net.addNode(new Variable("Node " + i, "no", "yes"), NodeType.CHANCE);
            node.setCoordinateX(100 + 200 * i);
            node.setCoordinateY(80 + 150 * i);
            node.setComment("What the node number " + i + " means");
        }
        SwingUtilities.invokeAndWait(() -> {
            NetworkEditorPanel tab = MainGUI.INSTANCE.mainPanel.getMainPanelListenerAssistant().createNewFrame(net);
            try {
                tab.setZoom(zoom);
                for (Node node : net.getNodes()) {
                    Rectangle2D drawn = tab.getVisualNetwork().getVisualNodeOf(node)
                                           .getShape((Graphics2D) tab.getGraphics()).getBounds2D();
                    MouseEvent overTheNode = new MouseEvent(tab, MouseEvent.MOUSE_MOVED, System.currentTimeMillis(), 0,
                                                            (int) (drawn.getCenterX() * zoom),
                                                            (int) (drawn.getCenterY() * zoom), 0, false);
                    tab.dispatchEvent(overTheNode);
                    assertEquals(node.getComment(), tab.getToolTipText(overTheNode));

                    Point corner = tab.getToolTipLocation(overTheNode);

                    var help = tab.createToolTip();
                    help.setTipText(node.getComment());
                    assertEquals(drawn.getCenterX() * zoom, corner.x + help.getPreferredSize().width / 2.0, 1);
                    assertEquals(drawn.getMaxY() * zoom, corner.y, 1);
                }
            } finally {
                MainGUI.INSTANCE.mainPanel.forceClose(tab);
            }
        });
    }
}
