/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.action;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * In a network with criteria, a chance node that becomes a utility takes the first criterion of the network, so the
 * network can still be copied. A network without criteria gives it none.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ANodeTurnedIntoAUtilityTakesACriterionOfTheNetworkTest {

    private ProbNet probNet;
    private Node symptom;
    private Criterion cost;
    private Criterion effectiveness;

    @BeforeEach void aChanceNodeInANetworkWithTwoCriteria() {
        probNet = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        cost = new Criterion("Cost");
        effectiveness = new Criterion("Effectiveness");
        probNet.setDecisionCriteria(new ArrayList<>(List.of(cost, effectiveness)));
        symptom = probNet.addNode(new Variable("Symptom", "absent", "present"), NodeType.CHANCE);
        probNet.getPNESupport().setWithUndo(true);
    }

    @Test void itTakesTheFirstCriterionAndTheNetworkCanBeCopied() throws Exception {
        new ChangeNodeTypeEdit(symptom, NodeType.UTILITY).executeEdit();

        assertEquals(NodeType.UTILITY, symptom.getNodeType());
        assertSame(cost, symptom.getVariable().getDecisionCriterion());
        ProbNet copy = assertDoesNotThrow(() -> probNet.deepCopy());
        assertEquals("Cost", copy.getNode("Symptom").getVariable().getDecisionCriterion().getCriterionName());
    }

    @Test void undoingLeavesAChanceNodeWithoutCriterion() throws Exception {
        new ChangeNodeTypeEdit(symptom, NodeType.UTILITY).executeEdit();

        probNet.getPNESupport().undo();

        assertEquals(NodeType.CHANCE, symptom.getNodeType());
        assertNull(symptom.getVariable().getDecisionCriterion());
    }

    @Test void itKeepsTheCriterionItAlreadyHad() throws Exception {
        symptom.getVariable().setDecisionCriterion(effectiveness);

        new ChangeNodeTypeEdit(symptom, NodeType.UTILITY).executeEdit();

        assertSame(effectiveness, symptom.getVariable().getDecisionCriterion());
    }

    @Test void aNetworkWithoutCriteriaGivesItNone() throws Exception {
        probNet.setDecisionCriteria(new ArrayList<>());

        new ChangeNodeTypeEdit(symptom, NodeType.UTILITY).executeEdit();

        assertEquals(NodeType.UTILITY, symptom.getNodeType());
        assertNull(symptom.getVariable().getDecisionCriterion());
    }
}
