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

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A and B are parents of X, whose relation is a tree: it asks for B, and «b0» goes on to ask for A. Replacing the states
 * «no, yes» of A with a standard domain of two states, «absent, present», gives the branches on A the new state at the
 * same position, as a table keeps its numbers by position (error 669).
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AStandardDomainOfTheSameSizeKeepsTheTreesOfTheChildrenTest {

    private final Variable a = new Variable("A", "no", "yes");
    private final Variable b = new Variable("B", "b0", "b1");
    private final Variable x = new Variable("X", "x0", "x1");
    private ProbNet net;
    private Node nodeA;
    private TreeADDPotential tree;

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
        tree = new TreeADDPotential(new ArrayList<>(List.of(x, a, b)), b, PotentialRole.CONDITIONAL_PROBABILITY,
                                    new ArrayList<>(List.of(
                                            new TreeADDBranch(new ArrayList<>(List.of(b.getStates()[0])), onA),
                                            new TreeADDBranch(new ArrayList<>(List.of(b.getStates()[1])),
                                                              table(0.5, 0.5)))));
        nodeX.setPotential(tree);
    }

    private TablePotential table(double... values) {
        return new TablePotential(List.of(x), PotentialRole.CONDITIONAL_PROBABILITY, values);
    }

    private List<String> statesOfTheBranchesOnA() {
        TreeADDPotential treeOfX = (TreeADDPotential) net.getNode(x).getPotentials().getFirst();
        return treeOfX.getBranches().getFirst().getSubtree().getBranches().stream()
                      .map(branch -> branch.getStates().getFirst().getName()).toList();
    }

    private double[] tableOfX() throws Exception {
        return ((TreeADDPotential) net.getNode(x).getPotentials().getFirst()).getCPT().getValues();
    }

    @Test void theBranchesOnTheParentTakeTheNewStatesAndTheTreeKeepsItsNumbers() throws Exception {
        double[] before = tableOfX();

        new NodeReplaceStatesEdit(nodeA, new State[] {new State("absent"), new State("present")}).executeEdit();

        assertAll(() -> assertEquals(List.of("absent", "present"), statesOfTheBranchesOnA()),
                  () -> assertArrayEquals(before, tableOfX()));
    }

    @Test void undoingGivesBackTheOldStates() throws Exception {
        net.getPNESupport().setWithUndo(true);
        double[] before = tableOfX();
        new NodeReplaceStatesEdit(nodeA, new State[] {new State("absent"), new State("present")}).executeEdit();

        net.getPNESupport().undo();

        assertAll(() -> assertEquals(List.of("no", "yes"), statesOfTheBranchesOnA()),
                  () -> assertArrayEquals(before, tableOfX()));
    }
}
