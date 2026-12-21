/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.graphic;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

/**
 * Without propagation, an open node with a finding is drawn in any of the evidence cases, also after its box has been
 * made again for all of them, as accepting the properties of the node does.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AFindingIsDrawnInEveryEvidenceCaseTest {

    @Test void theBoxMadeAgainForTwoCasesIsDrawnInBoth() throws Exception {
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        net.addNode(new Variable("Smoker", "yes", "no"), NodeType.CHANCE);
        VisualNetwork visualNetwork = new VisualNetwork(net, null);
        visualNetwork.setWorkingMode(NetworkEditorPanel.WorkingMode.INFERENCE);
        visualNetwork.setPropagationActive(false);
        VisualNode smoker = visualNetwork.getAllNodes().getFirst();
        smoker.setExpanded(true);
        smoker.updateNumCases(2);
        smoker.setPostResolutionFinding(true);
        FSVariableBox box = (FSVariableBox) smoker.getInnerBox();

        for (int evidenceCase = 0; evidenceCase < 2; evidenceCase++) {
            for (int state = 0; state < box.getNumStates(); state++) {
                box.getVisualState(state).setCurrentStateValue(evidenceCase);
            }
            assertDoesNotThrow(() -> paint(smoker), "case " + evidenceCase);
        }
    }

    private static void paint(VisualNode node) {
        Graphics2D graphics = new BufferedImage(400, 300, BufferedImage.TYPE_INT_RGB).createGraphics();
        try {
            node.paint(graphics);
        } finally {
            graphics.dispose();
        }
    }
}
