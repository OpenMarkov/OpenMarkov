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
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.modelUncertainty.UncertainValue;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * What the dialog of a relation does when uncertainty is assigned to a column, removed again and the dialog is
 * cancelled: the node keeps the table it had, with its numbers, and nothing fails.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class CancellingAfterAssigningAndRemovingUncertaintyTest {

    private static final double[] VALUES = { 0.9, 0.1, 0.7, 0.3, 0.4, 0.6 };

    private Variable b;
    private Node nodeA;
    private PNESupport support;

    @BeforeEach void setUp() {
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        Variable a = new Variable("A", "a0", "a1");
        b = new Variable("B", "b0", "b1", "b2");
        nodeA = net.addNode(a, NodeType.CHANCE);
        net.addLink(net.addNode(b, NodeType.CHANCE), nodeA, true);
        nodeA.setPotentials(List.of(new TablePotential(List.of(a, b), PotentialRole.CONDITIONAL_PROBABILITY,
                VALUES.clone())));
        support = net.getPNESupport();
        support.setWithUndo(true);
    }

    @Test void theNodeKeepsItsTableAndNothingFails() throws Exception {
        Potential table = nodeA.getPotential();
        EvidenceCase column = new EvidenceCase();
        column.addFinding(new Finding(b, 1));

        support.openNewSubEditHistory();
        new UncertainValuesEdit(nodeA, List.of(new UncertainValue(0.25), new UncertainValue(0.75)),
                List.of(0.25, 0.75), 2, 2, true).executeEdit();
        new UncertainValuesRemoveEdit(nodeA, column).executeEdit();

        assertDoesNotThrow(support::cancelLastSubEditHistory);

        assertSame(table, nodeA.getPotential());
        assertArrayEquals(VALUES, ((TablePotential) nodeA.getPotential()).getValues());
        assertFalse(support.getCanUndo());
    }
}
