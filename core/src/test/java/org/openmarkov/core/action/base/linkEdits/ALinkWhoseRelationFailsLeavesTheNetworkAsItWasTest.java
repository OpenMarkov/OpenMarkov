/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.action.base.linkEdits;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.UniformPotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * When the relation of the destination cannot take the new parent, adding the link fails and the network keeps no
 * link and its relations, also when the link is one of a group drawn at once.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ALinkWhoseRelationFailsLeavesTheNetworkAsItWasTest {

    /** A relation that refuses any new parent. */
    private static final class RefusingPotential extends UniformPotential {
        private RefusingPotential(List<Variable> variables) {
            super(variables, PotentialRole.CONDITIONAL_PROBABILITY);
        }

        @Override public Potential addVariable(Variable variable) {
            throw new UnsupportedOperationException("this relation takes no new parent");
        }
    }

    private ProbNet net;
    private Variable a;
    private Variable b;
    private Variable c;
    private Node nodeA;
    private Node nodeB;
    private Node nodeC;
    private Potential relationOfB;
    private Potential relationOfC;

    @BeforeEach void setUp() {
        net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        a = new Variable("A", "no", "yes");
        b = new Variable("B", "no", "yes");
        c = new Variable("C", "no", "yes");
        nodeA = net.addNode(a, NodeType.CHANCE);
        nodeB = net.addNode(b, NodeType.CHANCE);
        nodeC = net.addNode(c, NodeType.CHANCE);
        relationOfB = new UniformPotential(List.of(b), PotentialRole.CONDITIONAL_PROBABILITY);
        nodeB.setPotential(relationOfB);
        relationOfC = new RefusingPotential(List.of(c));
        nodeC.setPotential(relationOfC);
        net.getPNESupport().setWithUndo(true);
    }

    @Test void aSingleLinkIsNotAdded() {
        assertThrows(UnsupportedOperationException.class, () -> new AddLinkEdit(net, a, c, true).executeEdit());

        assertNull(net.getLink(nodeA, nodeC, true));
        assertSame(relationOfC, nodeC.getPotential());
        assertFalse(net.getPNESupport().getCurrentEditHistory().canUndo());
    }

    @Test void noLinkOfAGroupIsAdded() {
        assertThrows(UnsupportedOperationException.class,
                () -> new MultiAddLinkEdit(net, List.of(nodeA), List.of(nodeB, nodeC), true).executeEdit());

        assertNull(net.getLink(nodeA, nodeB, true));
        assertNull(net.getLink(nodeA, nodeC, true));
        assertSame(relationOfB, nodeB.getPotential());
        assertSame(relationOfC, nodeC.getPotential());
        assertFalse(net.getPNESupport().getCurrentEditHistory().canUndo());
    }
}
