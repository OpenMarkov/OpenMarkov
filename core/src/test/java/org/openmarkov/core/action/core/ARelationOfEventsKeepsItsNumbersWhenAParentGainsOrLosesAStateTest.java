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
import org.openmarkov.core.action.base.StateAction;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.DistributionTablePotential;
import org.openmarkov.core.model.network.potential.IndicatorPotential;
import org.openmarkov.core.model.network.potential.PiecewiseExponentialPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.TransitionTablePotential;
import org.openmarkov.core.model.network.potential.UniformPotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDQuestion;
import org.openmarkov.core.model.network.potential.treeadd.TreeWithEventsPotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeWithExcludedEventsPotential;
import org.openmarkov.core.model.network.type.DESNetworkType;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeMap;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/**
 * Adding or removing a state of «Sex», a parent of events, as the buttons of the tab «Domain» do: the relations of
 * events keep their numbers, a new state repeating those of the first one and a removed state taking its own with it
 * (error 661 of the pending list).
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ARelationOfEventsKeepsItsNumbersWhenAParentGainsOrLosesAStateTest {

    private static final PotentialRole ROLE = PotentialRole.CONDITIONAL_PROBABILITY;

    private ProbNet probNet;
    private Variable sex;
    private Variable onset;
    private Variable ill;
    private Node sexNode;

    @BeforeEach void aNetworkOfEvents() {
        probNet = new ProbNet(DESNetworkType.getUniqueInstance());
        sex = new Variable("Sex", "male", "female");
        onset = new Variable("Onset", "no", "yes");
        onset.setVariableType(VariableType.EVENT);
        ill = new Variable("Ill", "no", "yes");
        sexNode = probNet.addNode(sex, NodeType.CHANCE);
        sexNode.setPotential(new TablePotential(List.of(sex), ROLE, new double[]{ 0.5, 0.5 }));
        Node onsetNode = probNet.addNode(onset, NodeType.EVENT);
        Node illNode = probNet.addNode(ill, NodeType.CHANCE);
        probNet.addLink(sexNode, onsetNode, true);
        probNet.addLink(sexNode, illNode, true);
        probNet.addLink(onsetNode, illNode, true);
    }

    /** Adds the state «other» to «Sex» in {@code position}, as the button «Add» does. */
    private void addOther(int position) throws Exception {
        new NodeStateEdit(sexNode, StateAction.ADD, position, "other").executeEdit();
    }

    /** Removes the state of «Sex» in {@code position}, as the button «Remove» does, which counts from the last state. */
    private void removeState(int position) throws Exception {
        new NodeStateEdit(sexNode, StateAction.REMOVE, sex.getNumStates() - 1 - position, "").executeEdit();
    }

    /** Years to the onset: 3 for men and 6 for women; at the onset men become ill and women do not. */
    private void tablesOfEvents() {
        DistributionTablePotential timeToOnset = new DistributionTablePotential(new ArrayList<>(List.of(onset, sex)),
                                                                                ROLE, "Exact", "Nu");
        timeToOnset.getTableWithEvents().setValues(new double[]{ 3, 6 });
        probNet.getNode(onset).setPotential(timeToOnset);
        TransitionTablePotential illIfMale = new TransitionTablePotential(new ArrayList<>(List.of(ill, onset, sex)), ROLE);
        illIfMale.setValues(new double[]{ 0, 1, 1, 0 });
        probNet.getNode(ill).setPotential(illIfMale);
    }

    private double[] yearsToTheOnset() {
        return assertInstanceOf(DistributionTablePotential.class, probNet.getNode(onset).getPotential())
                .getTableWithEvents().getValues();
    }

    private double[] illAtTheOnset() {
        return assertInstanceOf(TransitionTablePotential.class, probNet.getNode(ill).getPotential()).getValues();
    }

    @Test void aNewStateRepeatsTheNumbersOfTheFirstState() throws Exception {
        tablesOfEvents();

        addOther(0);

        assertEquals("other male female", namesOf(sex.getStates()));
        assertArrayEquals(new double[]{ 3, 3, 6 }, yearsToTheOnset());
        assertArrayEquals(new double[]{ 0, 1, 0, 1, 1, 0 }, illAtTheOnset());
        assertInstanceOf(UniformPotential.class, sexNode.getPotential());
    }

    @Test void aRemovedStateTakesItsNumbersWithIt() throws Exception {
        tablesOfEvents();
        addOther(2);

        removeState(1);

        assertEquals("male other", namesOf(sex.getStates()));
        assertArrayEquals(new double[]{ 3, 3 }, yearsToTheOnset());
        assertArrayEquals(new double[]{ 0, 1, 0, 1 }, illAtTheOnset());
    }

    @Test void undoingGivesBackTheStatesAndTheNumbers() throws Exception {
        tablesOfEvents();
        probNet.getPNESupport().setWithUndo(true);
        addOther(0);

        probNet.getPNESupport().undo();

        assertEquals("male female", namesOf(sex.getStates()));
        assertArrayEquals(new double[]{ 3, 6 }, yearsToTheOnset());
        assertArrayEquals(new double[]{ 0, 1, 1, 0 }, illAtTheOnset());
    }

    /** «Ill» is certainly in {@code state}. */
    private TablePotential illIs(int state) {
        double[] values = new double[2];
        values[state] = 1;
        return new TablePotential(List.of(ill), ROLE, values);
    }

    /** A question for «Sex» with «female» first, as the window orders the branches: «Ill» is «yes» for men only. */
    private TreeADDQuestion illIfMale() {
        TreeADDQuestion question = new TreeADDQuestion(sex);
        question.addBranch(new TreeADDBranch(new ArrayList<>(List.of(sex.getStates()[1])), illIs(0)));
        question.addBranch(new TreeADDBranch(new ArrayList<>(List.of(sex.getStates()[0])), illIs(1)));
        return question;
    }

    private static String namesOf(State[] states) {
        return Arrays.stream(states).map(State::getName).collect(Collectors.joining(" "));
    }

    /** The states of each branch of {@code question}, and the state of «Ill» its table is certain of. */
    private static List<String> branchesOf(TreeADDQuestion question) {
        return question.getBranches().stream()
                       .map(branch -> namesOf(branch.getStates().toArray(State[]::new)) + " -> "
                               + (((TablePotential) branch.getLeaf()).getValues()[1] == 1 ? "yes" : "no"))
                       .toList();
    }

    @Test void inATreeWithEventsANewStateJoinsTheBranchOfTheFirstStateAndARemovedOneLeavesItsBranch() throws Exception {
        TreeWithEventsPotential trees = new TreeWithEventsPotential(new ArrayList<>(List.of(ill, onset, sex)), ROLE);
        for (TreeADDBranch branch : trees.getTree(onset).getBranches()) {
            branch.setSubtree(illIfMale());
        }
        probNet.getNode(ill).setPotential(trees);

        addOther(2);

        TreeWithEventsPotential kept = assertInstanceOf(TreeWithEventsPotential.class, probNet.getNode(ill).getPotential());
        for (TreeADDBranch branch : kept.getTree(onset).getBranches()) {
            assertEquals(List.of("female -> no", "male other -> yes"), branchesOf(branch.getSubtree()));
        }

        removeState(1);

        kept = assertInstanceOf(TreeWithEventsPotential.class, probNet.getNode(ill).getPotential());
        for (TreeADDBranch branch : kept.getTree(onset).getBranches()) {
            assertEquals(List.of("male other -> yes"), branchesOf(branch.getSubtree()));
        }
    }

    @Test void inATreeWithExcludedEventsANewStateJoinsTheBranchOfTheFirstState() throws Exception {
        TreeWithExcludedEventsPotential tree = new TreeWithExcludedEventsPotential(
                new ArrayList<>(List.of(ill, onset, sex)), ROLE);
        tree.setNoEventTree(new TreeADDPotential(List.of(ill, sex), sex, ROLE, illIfMale().getBranches()));
        probNet.getNode(ill).setPotential(tree);

        addOther(0);

        TreeWithExcludedEventsPotential kept = assertInstanceOf(TreeWithExcludedEventsPotential.class,
                                                                probNet.getNode(ill).getPotential());
        assertEquals(List.of("female -> no", "male other -> yes"), branchesOf(kept.getNoEventTree().getRoot()));
    }

    @Test void anIndicatorAndAPiecewiseExponentialDoNotChange() throws Exception {
        probNet.getNode(onset).setPotential(new IndicatorPotential(new ArrayList<>(List.of(onset, sex)), ROLE, 3, 1));

        addOther(2);

        assertEquals(3, assertInstanceOf(IndicatorPotential.class, probNet.getNode(onset).getPotential()).getTte());

        PiecewiseExponentialPotential piecewise = new PiecewiseExponentialPotential(ROLE, onset, sex);
        TreeMap<Double, Double> table = new TreeMap<>(piecewise.getPiecewiseTable());
        probNet.getNode(onset).setPotential(piecewise);

        removeState(1);

        assertEquals(table, assertInstanceOf(PiecewiseExponentialPotential.class, probNet.getNode(onset).getPotential())
                .getPiecewiseTable());
    }
}
