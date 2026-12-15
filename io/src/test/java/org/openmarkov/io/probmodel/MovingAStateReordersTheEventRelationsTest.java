/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.io.probmodel;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.action.base.StateAction;
import org.openmarkov.core.action.core.NodeStateEdit;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.DistributionTablePotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.TransitionTablePotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeWithEventsPotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeWithExcludedEventsPotential;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Moving a state of a node of DES-illness.pgmx with the buttons of the Domain tab puts the numbers of the event
 * relations of the node and of its children in the new order too, so each number stays with its state (error 503).
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class MovingAStateReordersTheEventRelationsTest {

    private ProbNet network;

    @BeforeEach void setUp() throws Exception {
        network = new PGMXReader().read(getClass().getClassLoader().getResource("DES-illness.pgmx")).probNet();
    }

    /** Swaps the two states of a node of two states, as the button «Down» on the first row of the Domain tab. */
    private void swapTheStatesOf(Node node) throws Exception {
        new NodeStateEdit(node, StateAction.DOWN, 0, "").executeEdit();
    }

    private static List<String> statesOf(Node node) {
        return Arrays.stream(node.getVariable().getStates()).map(State::getName).toList();
    }

    @Test void theTransitionTableOfIllAndTheTableOfTheEventDeathFollowTheStatesOfIll() throws Exception {
        Node ill = network.getNode("Ill");

        swapTheStatesOf(ill);

        assertEquals(List.of("yes", "no"), statesOf(ill));
        assertArrayEquals(new double[] {1, 0},
                          ((TransitionTablePotential) ill.getPotential()).getTablePotential().getValues());
        assertArrayEquals(new double[] {3, 8},
                          ((DistributionTablePotential) network.getNode("Death").getPotential()).getTablePotential()
                                                                                                .getValues());
    }

    @Test void theTableOfTheEventOnsetFollowsTheStatesOfSex() throws Exception {
        Node sex = network.getNode("Sex");

        swapTheStatesOf(sex);

        assertEquals(List.of("female", "male"), statesOf(sex));
        assertArrayEquals(new double[] {3, 6, 2, 5},
                          ((DistributionTablePotential) network.getNode("Onset").getPotential()).getTablePotential()
                                                                                                .getValues());
    }

    @Test void theFunctionsOfATableOfDistributionsFollowTheStates() throws Exception {
        Node age = network.addNode(new Variable("Age"), NodeType.CHANCE);
        Node death = network.getNode("Death");
        network.addLink(age, death, true);
        DistributionTablePotential withFunctions = new DistributionTablePotential(
                new ArrayList<>(List.of(death.getVariable(), network.getVariable("Onset"), network.getVariable("Ill"),
                                        age.getVariable())), PotentialRole.CONDITIONAL_PROBABILITY);
        withFunctions.getTableWithEvents().getTableWithFunctions().setFunctionValues(new String[] {"Age/10", "Age/20"});
        death.setPotential(withFunctions);

        swapTheStatesOf(network.getNode("Ill"));

        assertArrayEquals(new String[] {"Age/20", "Age/10"},
                          ((DistributionTablePotential) death.getPotential()).getTableWithEvents()
                                                                             .getTableWithFunctions()
                                                                             .getFunctionValues());
    }

    /** A chance node X with three states, child of Onset and of Sex. */
    private Node threeStatesChildOfOnsetAndSex() {
        Node x = network.addNode(new Variable("X", "x0", "x1", "x2"), NodeType.CHANCE);
        network.addLink(network.getNode("Onset"), x, true);
        network.addLink(network.getNode("Sex"), x, true);
        return x;
    }

    /** Puts on every branch of {@code tree} the leaf (0.7, 0.2, 0.1) over {@code x}. */
    private static void setTheLeavesOf(TreeADDPotential tree, Variable x) {
        for (TreeADDBranch branch : tree.getRoot().getBranches()) {
            branch.setLeaf(new TablePotential(new ArrayList<>(List.of(x)), PotentialRole.CONDITIONAL_PROBABILITY,
                                              new double[] {0.7, 0.2, 0.1}));
        }
    }

    private static List<double[]> leavesOf(TreeADDPotential tree) {
        return tree.getRoot().getBranches().stream().map(branch -> ((TablePotential) branch.getLeaf()).getValues())
                   .toList();
    }

    /** Moves x1 to the end, as the button «Down» on the first row of the Domain tab, which shows the last state. */
    private void moveX1ToTheEnd(Node x) throws Exception {
        new NodeStateEdit(x, StateAction.DOWN, 0, "").executeEdit();
        assertEquals(List.of("x0", "x2", "x1"), statesOf(x));
    }

    @Test void theLeavesOfATreeWithEventsFollowTheStates() throws Exception {
        Node x = threeStatesChildOfOnsetAndSex();
        Variable onset = network.getVariable("Onset");
        TreeWithEventsPotential trees = new TreeWithEventsPotential(
                new ArrayList<>(List.of(x.getVariable(), onset, network.getVariable("Sex"))),
                PotentialRole.CONDITIONAL_PROBABILITY);
        setTheLeavesOf(trees.getTree(onset), x.getVariable());
        x.setPotential(trees);

        moveX1ToTheEnd(x);

        for (double[] leaf : leavesOf(((TreeWithEventsPotential) x.getPotential()).getTree(onset))) {
            assertArrayEquals(new double[] {0.7, 0.1, 0.2}, leaf);
        }
    }

    @Test void theLeavesOfATreeWithExcludedEventsFollowTheStates() throws Exception {
        Node x = threeStatesChildOfOnsetAndSex();
        TreeWithExcludedEventsPotential tree = new TreeWithExcludedEventsPotential(
                new ArrayList<>(List.of(x.getVariable(), network.getVariable("Onset"), network.getVariable("Sex"))),
                PotentialRole.CONDITIONAL_PROBABILITY);
        setTheLeavesOf(tree.getNoEventTree(), x.getVariable());
        x.setPotential(tree);

        moveX1ToTheEnd(x);

        for (double[] leaf : leavesOf(((TreeWithExcludedEventsPotential) x.getPotential()).getNoEventTree())) {
            assertArrayEquals(new double[] {0.7, 0.1, 0.2}, leaf);
        }
    }
}
