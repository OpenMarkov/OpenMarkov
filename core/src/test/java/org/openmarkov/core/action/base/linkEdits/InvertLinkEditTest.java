/*
 * Copyright (c) CISIAD, UNED, Spain, 2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.base.linkEdits;

import org.junit.jupiter.api.Test;
import org.openmarkov.core.action.core.AddNodeEdit;
import org.openmarkov.core.action.core.SetPotentialEdit;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.NetworkSnapshot;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.plugin.PotentialUtils;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests for {@link InvertLinkEdit}.
 *
 * @author Manuel Arias
 */
class InvertLinkEditTest {

    /** C (chance) -> D (decision) is inverted and then undone: C keeps its potential. */
    @Test void undoOfInversionIntoDecisionNodeKeepsParentPotential() throws DoEditException {
        ProbNet net = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        net.getPNESupport().setWithUndo(true);
        Variable c = new Variable("C", 2);
        Variable d = new Variable("D", 2);
        new AddNodeEdit(net, c, NodeType.CHANCE, null).executeEdit();
        new SetPotentialEdit(net.getNode(c), PotentialUtils.generateDefaultPotential(net.getNode(c))).executeEdit();

        new AddNodeEdit(net, d, NodeType.DECISION, null).executeEdit();
        new AddLinkEdit(net, c, d, true).executeEdit();

        Node nodeC = net.getNode(c);
        Potential cPotentialBefore = nodeC.getPotential();
        assertThat(nodeC.getPotentials()).hasSize(1);

        InvertLinkEdit edit = new InvertLinkEdit(net, c, d, true);
        edit.getProbNet().getPNESupport().setWithUndo(true);
        edit.executeEdit();
        edit.getProbNet().getPNESupport().undo();

        assertThat(nodeC.getPotentials())
                .as("undoing an inversion whose child is a decision node must not wipe the parent's potentials")
                .hasSize(1);
        assertThat(nodeC.getPotentials().getFirst()).isSameAs(cPotentialBefore);
    }

    /**
     * X (chance) -> U (utility) cannot be inverted, because a utility node cannot be a parent. In a network without
     * history, the refusal leaves the network as it was.
     */
    @Test void aRefusedInversionLeavesTheNetworkAsItWas() {
        ProbNet net = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        Variable x = new Variable("X", "x0", "x1");
        Variable u = new Variable("U");
        Node nodeX = net.addNode(x, NodeType.CHANCE);
        Node nodeU = net.addNode(u, NodeType.UTILITY);
        Criterion criterion = new Criterion("Cost", "euro");
        net.setDecisionCriteria(new ArrayList<>(List.of(criterion)));
        u.setDecisionCriterion(criterion);
        net.addLink(x, u, true);
        nodeX.setPotential(new TablePotential(List.of(x), PotentialRole.CONDITIONAL_PROBABILITY, new double[] { 0.5, 0.5 }));
        nodeU.setPotential(new TablePotential(List.of(u, x), PotentialRole.UNSPECIFIED, new double[] { 1, 2 }));
        NetworkSnapshot before = NetworkSnapshot.of(net);

        assertThatThrownBy(() -> new InvertLinkEdit(net, x, u, true).executeEdit())
                .isInstanceOf(DoEditException.class);

        assertThat(before.takeAgain().changeSince(before).isEmpty()).isTrue();
    }
}
