/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.action.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.action.base.PNESupport;
import org.openmarkov.core.action.base.StateAction;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * «Standard criteria», in the properties of a network, replaces the criteria with edits and gives the first new
 * one to every utility variable without an edit. Cancelling the properties, or accepting them and undoing, gives
 * the network its criteria back and each utility the criterion it had.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class UndoingStandardCriteriaGivesTheUtilitiesTheirCriterionBackTest {

    private ProbNet net;
    private PNESupport support;
    private Criterion cost;
    private Criterion effectiveness;
    private Variable utility;

    @BeforeEach void setUp() {
        net = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        cost = new Criterion("coste");
        effectiveness = new Criterion("efectividad");
        net.setDecisionCriteria(new ArrayList<>(List.of(cost, effectiveness)));
        utility = new Variable("U");
        net.addNode(utility, NodeType.UTILITY);
        utility.setDecisionCriterion(effectiveness);
        support = net.getPNESupport();
        support.setWithUndo(true);
    }

    /** What the dialog of the standard criteria does when it is accepted. */
    private void standardCriteria() throws DoEditException {
        support.openNewSubEditHistory();
        while (!net.getDecisionCriteria().isEmpty()) {
            new DecisionCriteriaEdit(net, StateAction.REMOVE, net.getDecisionCriteria().get(0), null).executeEdit();
        }
        for (Criterion criterion : List.of(new Criterion("Cost"), new Criterion("Effectiveness"))) {
            new DecisionCriteriaEdit(net, StateAction.ADD, criterion, null).executeEdit();
        }
        for (Variable variable : net.getVariables(NodeType.UTILITY)) {
            variable.setDecisionCriterion(net.getDecisionCriteria().get(0));
        }
        support.closeSubEditHistory();
    }

    private void assertAsAtTheStart() {
        assertEquals(2, net.getDecisionCriteria().size());
        assertSame(cost, net.getDecisionCriteria().get(0));
        assertSame(effectiveness, net.getDecisionCriteria().get(1));
        assertSame(effectiveness, utility.getDecisionCriterion());
    }

    @Test void cancellingThePropertiesOfTheNetwork() throws DoEditException {
        support.openNewSubEditHistory();
        standardCriteria();
        assertEquals("Cost", utility.getDecisionCriterion().getCriterionName());

        support.cancelLastSubEditHistory();

        assertAsAtTheStart();
    }

    @Test void acceptingThePropertiesOfTheNetworkAndUndoing() throws DoEditException {
        support.openNewSubEditHistory();
        standardCriteria();
        support.closeSubEditHistory();

        support.undo();
        assertAsAtTheStart();

        support.redo();
        assertEquals("Cost", utility.getDecisionCriterion().getCriterionName());
        assertSame(net.getDecisionCriteria().get(0), utility.getDecisionCriterion());
    }
}
