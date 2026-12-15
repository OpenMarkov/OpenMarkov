/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.action;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.action.base.linkEdits.RemoveLinkEdit;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.LinearCombinationPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.window.edition.SelectedContent;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEEvaluation;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/**
 * A node that loses its parent A, by removing the link from A or by being pasted without A, is left with the same
 * relation, and the network can be evaluated. In the influence diagrams P(A) = (0.3, 0.7).
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class RemovingALinkAndPastingWithoutTheParentLeaveTheSameRelationTest {

    private static ProbNet influenceDiagramWithA() {
        ProbNet net = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        net.addNode(new Variable("Therapy", "no", "yes"), NodeType.DECISION);
        Variable a = new Variable("A", "a0", "a1");
        net.addNode(a, NodeType.CHANCE).setPotential(
                new TablePotential(List.of(a), PotentialRole.CONDITIONAL_PROBABILITY, new double[] { 0.3, 0.7 }));
        return net;
    }

    private static Node utility(ProbNet net, String name) {
        Variable u = new Variable(name);
        u.setDecisionCriterion(net.getDecisionCriteria().getFirst());
        return net.addNode(u, NodeType.UTILITY);
    }

    /** A → N → U, with N = 3·A and U = N. */
    private static ProbNet regression() {
        ProbNet net = influenceDiagramWithA();
        Variable a = net.getVariable("A");
        Variable n = new Variable("N");
        Node nNode = net.addNode(n, NodeType.CHANCE);
        net.addLink(net.getNode(a), nNode, true);
        nNode.setPotential(new LinearCombinationPotential(List.of(n, a), PotentialRole.CONDITIONAL_PROBABILITY,
                new VariableExpression[] { VariableExpression.Common.CONSTANT, new VariableExpression(List.of(a), "{A}") },
                new double[] { 0, 3 }));
        Node uNode = utility(net, "U");
        net.addLink(nNode, uNode, true);
        uNode.setPotential(new LinearCombinationPotential(List.of(uNode.getVariable(), n), PotentialRole.UNSPECIFIED,
                new VariableExpression[] { VariableExpression.Common.CONSTANT,
                        new VariableExpression(List.of(n), "{N}") }, new double[] { 0, 1 }));
        return net;
    }

    /** A → U, with U a tree on A: 10 for a0 and 20 for a1. */
    private static ProbNet utilityTree() {
        ProbNet net = influenceDiagramWithA();
        Variable a = net.getVariable("A");
        Node uNode = utility(net, "U");
        Variable u = uNode.getVariable();
        net.addLink(net.getNode(a), uNode, true);
        State[] states = a.getStates();
        uNode.setPotential(new TreeADDPotential(List.of(u, a), a, PotentialRole.UNSPECIFIED, List.of(
                new TreeADDBranch(List.of(states[0]),
                                  new ExactDistrPotential(List.of(u), PotentialRole.UNSPECIFIED, new double[] { 10 })),
                new TreeADDBranch(List.of(states[1]),
                                  new ExactDistrPotential(List.of(u), PotentialRole.UNSPECIFIED, new double[] { 20 })))));
        return net;
    }

    private static void removeTheLinkFromA(ProbNet net, String child) throws Exception {
        new RemoveLinkEdit(net, net.getVariable("A"), net.getVariable(child), true).executeEdit();
    }

    private static void pasteAlone(ProbNet net, String name) throws Exception {
        new PasteEdit(net, new SelectedContent(List.of(net.getNode(name)), List.of()), null).executeEdit();
    }

    private static double expectedUtility(ProbNet net) throws Exception {
        VEEvaluation evaluation = new VEEvaluation(net);
        evaluation.setPreResolutionEvidence(new EvidenceCase());
        return evaluation.getUtility().getValues()[0];
    }

    @Test void aRegressionThatIsZeroWithoutTheParentStaysARegression() throws Exception {
        assertEquals(2.1, expectedUtility(regression()), 1e-9);
        ProbNet removed = regression();
        removeTheLinkFromA(removed, "N");
        ProbNet pasted = regression();
        pasteAlone(pasted, "N");

        LinearCombinationPotential afterRemoving =
                assertInstanceOf(LinearCombinationPotential.class, removed.getNode("N").getPotential());
        LinearCombinationPotential afterPasting =
                assertInstanceOf(LinearCombinationPotential.class, pasted.getNode("N'").getPotential());
        assertEquals(afterPasting.getCovariates().length, afterRemoving.getCovariates().length);
        assertEquals(0, expectedUtility(removed), 1e-9);
    }

    @Test void aUtilityTreeWithoutItsParentBecomesThatOfANewUtility() throws Exception {
        assertEquals(17, expectedUtility(utilityTree()), 1e-9);
        ProbNet removed = utilityTree();
        removeTheLinkFromA(removed, "U");
        ProbNet pasted = utilityTree();
        pasteAlone(pasted, "U");

        ExactDistrPotential afterRemoving =
                assertInstanceOf(ExactDistrPotential.class, removed.getNode("U").getPotential());
        ExactDistrPotential afterPasting =
                assertInstanceOf(ExactDistrPotential.class, pasted.getNode("U'").getPotential());
        assertArrayEquals(new double[] { 0 }, afterRemoving.getCPT().getValues());
        assertArrayEquals(new double[] { 0 }, afterPasting.getCPT().getValues());
        assertEquals(0, expectedUtility(removed), 1e-9);
        assertEquals(17, expectedUtility(pasted), 1e-9);
    }
}
