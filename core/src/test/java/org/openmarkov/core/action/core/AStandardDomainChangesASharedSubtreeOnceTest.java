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
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDQuestion;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A and B are parents of X, whose relation is a tree: it asks for B; «b0», with the label «L», goes on to ask for A,
 * and «b1» is a reference to «L», so the two branches share the subtree on A. Replacing the states «no, yes» of A
 * with the same names in the other order, «yes, no», gives each branch on A the new state at the same position, once:
 * the tree keeps its numbers by position, as a table does.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AStandardDomainChangesASharedSubtreeOnceTest {

    private final Variable a = new Variable("A", "no", "yes");
    private final Variable b = new Variable("B", "b0", "b1");
    private final Variable x = new Variable("X", "x0", "x1");
    private ProbNet net;
    private Node nodeA;

    @BeforeEach void aNetwork() {
        net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        nodeA = net.addNode(a, NodeType.CHANCE);
        net.addNode(b, NodeType.CHANCE);
        Node nodeX = net.addNode(x, NodeType.CHANCE);
        net.addLink(a, x, true);
        net.addLink(b, x, true);
        nodeA.setPotential(new TablePotential(List.of(a), PotentialRole.CONDITIONAL_PROBABILITY, new double[] {0.3, 0.7}));
        TreeADDQuestion onA = new TreeADDQuestion(a, new ArrayList<>(List.of(
                new TreeADDBranch(new ArrayList<>(List.of(a.getStates()[0])), table(0.9, 0.1)),
                new TreeADDBranch(new ArrayList<>(List.of(a.getStates()[1])), table(0.2, 0.8)))));
        TreeADDBranch labeled = new TreeADDBranch(new ArrayList<>(List.of(b.getStates()[0])), onA);
        labeled.setLabel("L");
        TreeADDBranch reference = new TreeADDBranch(new ArrayList<>(List.of(b.getStates()[1])), table(0.5, 0.5));
        reference.setReferencedBranch(labeled);
        nodeX.setPotential(new TreeADDPotential(new ArrayList<>(List.of(x, a, b)), b,
                                                PotentialRole.CONDITIONAL_PROBABILITY,
                                                new ArrayList<>(List.of(labeled, reference))));
    }

    private TablePotential table(double... values) {
        return new TablePotential(List.of(x), PotentialRole.CONDITIONAL_PROBABILITY, values);
    }

    private TreeADDPotential treeOfX() {
        return (TreeADDPotential) net.getNode(x).getPotentials().getFirst();
    }

    private List<String> statesOfTheBranchesOnA() {
        return treeOfX().getBranches().getFirst().getSubtree().getBranches().stream()
                        .map(branch -> branch.getStates().getFirst().getName()).toList();
    }

    @Test void theBranchesOfTheSharedSubtreeTakeTheNewStates() throws Exception {
        new NodeReplaceStatesEdit(nodeA, new State[] {new State("yes"), new State("no")}).executeEdit();

        assertEquals(List.of("yes", "no"), statesOfTheBranchesOnA());
    }

    @Test void theTreeKeepsItsNumbers() throws Exception {
        double[] before = treeOfX().getCPT().getValues();

        new NodeReplaceStatesEdit(nodeA, new State[] {new State("yes"), new State("no")}).executeEdit();

        assertArrayEquals(before, treeOfX().getCPT().getValues());
    }
}
