/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.action;

import networks.Networks;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.action.ChangeNodeTypeEdit;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import java.net.URL;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * DAN-3-test-problem-1-0.pgmx has one criterion. Its chance node «Symptom», turned into a utility as the
 * properties dialog does, takes that criterion and the network can be copied, which «Copy» needs; undoing leaves a
 * chance node without criterion.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ANodeTurnedIntoAUtilityLeavesANetworkThatCanBeCopiedTest {

    @Test void symptomOfTheTestProblem() throws Exception {
        URL file = Networks.getNetworks()
                           .filter(network -> network.getPath().endsWith("/dan/1-0/DAN-3-test-problem-1-0.pgmx"))
                           .findFirst().orElseThrow();
        ProbNet network = new PGMXReader().read(file).probNet();
        network.getPNESupport().setWithUndo(true);
        Node symptom = network.getNode("Symptom");
        assertEquals(NodeType.CHANCE, symptom.getNodeType());

        new ChangeNodeTypeEdit(symptom, NodeType.UTILITY).executeEdit();

        assertSame(network.getDecisionCriteria().getFirst(), symptom.getVariable().getDecisionCriterion());
        assertDoesNotThrow(() -> network.deepCopy());

        network.getPNESupport().undo();

        assertEquals(NodeType.CHANCE, symptom.getNodeType());
        assertNull(symptom.getVariable().getDecisionCriterion());
    }
}
