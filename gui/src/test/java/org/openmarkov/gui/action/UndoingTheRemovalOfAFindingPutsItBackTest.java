/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.action;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.gui.graphic.VisualNetwork;
import org.openmarkov.gui.graphic.VisualNode;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The evidence is not part of the network, so the history cannot put it back: undoing the removal of a finding
 * gives the finding back to the evidence and to the node drawn, and redoing takes it away again.
 *
 * @author Manuel Arias
 */
class UndoingTheRemovalOfAFindingPutsItBackTest {

    private ProbNet probNet;
    private VisualNode visualNode;
    private EvidenceCase evidence;
    private Variable variable;
    private Finding finding;

    @BeforeEach
    void setUp() throws Exception {
        probNet = new ProbNet(BayesianNetworkType.getUniqueInstance());
        probNet.addNode(new Variable("A", 2), NodeType.CHANCE);
        probNet.getPNESupport().setWithUndo(true);
        visualNode = new VisualNetwork(probNet, null).getAllNodes().getFirst();
        visualNode.setPreResolutionFinding(true);

        variable = probNet.getVariable("A");
        finding = new Finding(variable, 1);
        evidence = new EvidenceCase();
        evidence.addFinding(finding);
    }

    @Test
    void undoingPutsTheFindingBackAndRedoingTakesItAwayAgain() throws Exception {
        new RemoveFindingEdit(visualNode, evidence, variable).executeEdit();
        assertNull(evidence.getFinding(variable));
        assertFalse(visualNode.isPreResolutionFinding());

        probNet.getPNESupport().undo();
        assertSame(finding, evidence.getFinding(variable));
        assertTrue(visualNode.isPreResolutionFinding());

        probNet.getPNESupport().redo();
        assertNull(evidence.getFinding(variable));
        assertFalse(visualNode.isPreResolutionFinding());
    }
}
