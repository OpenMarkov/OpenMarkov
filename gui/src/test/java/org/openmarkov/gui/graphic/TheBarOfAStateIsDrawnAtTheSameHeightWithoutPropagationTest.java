/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.graphic;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * In an open node with one evidence case, the bar of each state is drawn in the same rows of the screen with the
 * propagation on and off.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheBarOfAStateIsDrawnAtTheSameHeightWithoutPropagationTest {

    @Test void theBordersOfTheBarsAreInTheSameRows() {
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        Node node = net.addNode(new Variable("Smoker", "yes", "no"), NodeType.CHANCE);
        node.setCoordinateX(20);
        node.setCoordinateY(20);
        VisualNetwork network = new VisualNetwork(net, null);
        network.setWorkingMode(NetworkEditorPanel.WorkingMode.INFERENCE);
        VisualNode smoker = network.getAllNodes().getFirst();
        smoker.setExpanded(true);

        List<Integer> withPropagation = rowsOfTheBorders(network, smoker, true);
        List<Integer> withoutPropagation = rowsOfTheBorders(network, smoker, false);

        assertFalse(withPropagation.isEmpty());
        assertEquals(withPropagation, withoutPropagation);
    }

    /** The rows of the image, inside the box of the node, in which the left border of its bars is drawn. */
    private static List<Integer> rowsOfTheBorders(VisualNetwork network, VisualNode node, boolean propagation) {
        network.setPropagationActive(propagation);
        BufferedImage image = new BufferedImage(400, 300, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try {
            node.paint(graphics);
            Rectangle2D shape = node.getShape(graphics).getBounds2D();
            InnerBox box = node.getInnerBox();
            int border = (int) (shape.getX() + InnerBox.INTERNAL_MARGIN + box.getBarX() - 1);
            int top = (int) (shape.getY() + InnerBox.INTERNAL_MARGIN
                    + new JPanel().getFontMetrics(VisualNode.TEXT_FONT).getHeight());
            List<Integer> rows = new ArrayList<>();
            for (int row = top + 1; row < top + (int) box.getInnerBoxHeight(graphics); row++) {
                if (image.getRGB(border, row) == Color.BLACK.getRGB()) {
                    rows.add(row);
                }
            }
            return rows;
        } finally {
            graphics.dispose();
        }
    }
}
