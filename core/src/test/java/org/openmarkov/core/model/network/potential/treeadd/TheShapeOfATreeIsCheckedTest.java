/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.potential.treeadd;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The tree of C asks for A: «a0» goes on to ask for N, numeric from 0 to 10, with the branches [0, 5) and [5, 10];
 * «a1» ends in a table and has the label «L»; «a2» references «L». Each test breaks one rule of the shape of a tree
 * (errors 670, 677 and 679).
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheShapeOfATreeIsCheckedTest {

    private final Variable a = new Variable("A", "a0", "a1", "a2");
    private final Variable n = new Variable("N", true, 0, 10, true, 0.1);
    private final Variable x = new Variable("X", "x0", "x1");
    private final Variable c = new Variable("C", "c0", "c1");
    private TreeADDPotential tree;

    @BeforeEach void buildTheTree() {
        TreeADDQuestion onN = new TreeADDQuestion(n, new ArrayList<>(List.of(
                new TreeADDBranch(new Threshold(0, false), new Threshold(5, false), table(0.1, 0.9)),
                new TreeADDBranch(new Threshold(5, false), new Threshold(10, true), table(0.2, 0.8)))));
        TreeADDBranch a1 = new TreeADDBranch(states(1), table(0.3, 0.7));
        a1.setLabel("L");
        tree = new TreeADDPotential(new ArrayList<>(List.of(c, a, n)), a, PotentialRole.CONDITIONAL_PROBABILITY,
                                    new ArrayList<>(List.of(new TreeADDBranch(states(0), onN), a1,
                                                            new TreeADDBranch(states(2), "L"))));
    }

    private TablePotential table(double... values) {
        return new TablePotential(List.of(c), PotentialRole.CONDITIONAL_PROBABILITY, values);
    }

    private List<State> states(int... indices) {
        List<State> states = new ArrayList<>();
        for (int index : indices) {
            states.add(a.getStates()[index]);
        }
        return states;
    }

    private TreeADDBranch branch(int index) {
        return tree.getBranches().get(index);
    }

    private List<TreeADDBranch> branchesOnN() {
        return branch(0).getSubtree().getBranches();
    }

    private TreeProblem theOnlyProblem() {
        List<TreeProblem> problems = tree.problems();
        assertEquals(1, problems.size(), problems.toString());
        return problems.getFirst();
    }

    @Test void aSoundTreeHasNoProblems() {
        assertEquals(List.of(), tree.problems());
    }

    @Test void aQuestionForAVariableThatIsNotAParentIsRefused() {
        branchesOnN().getFirst().setSubtree(new TreeADDQuestion(x, new ArrayList<>(List.of(
                new TreeADDBranch(new ArrayList<>(List.of(x.getStates())), table(0.5, 0.5))))));

        TreeProblem problem = theOnlyProblem();

        assertAll(() -> assertInstanceOf(TreeProblem.AsksForAVariableItCannot.class, problem),
                  () -> assertFalse(problem.onlyWarns()),
                  () -> assertEquals("under A = a0, then N in [0.0, 5.0), there is a question for X, which is not"
                                             + " one of the variables the tree can ask for", problem.toString()));
    }

    @Test void aQuestionForTheNodeItselfIsRefused() {
        branchesOnN().getFirst().setSubtree(new TreeADDQuestion(c, new ArrayList<>(List.of(
                new TreeADDBranch(new ArrayList<>(List.of(c.getStates())), table(0.5, 0.5))))));

        assertEquals(new TreeProblem.AsksForAVariableItCannot("under A = a0, then N in [0.0, 5.0), ", "C"),
                     theOnlyProblem());
    }

    @Test void aStateInTwoBranchesIsRefused() {
        branch(1).setStates(states(1, 0));

        assertEquals(new TreeProblem.StateInTwoBranches("", "A", "a0"), theOnlyProblem());
    }

    @Test void aStateWithoutABranchOnlyWarns() {
        tree.getBranches().remove(2);

        TreeProblem problem = theOnlyProblem();

        assertAll(() -> assertEquals(new TreeProblem.StatesWithoutABranch("", "A", "a2"), problem),
                  () -> assertTrue(problem.onlyWarns()));
    }

    @Test void aStateLeftOutAboveNeedsNoBranchBelow() {
        branchesOnN().getFirst().setSubtree(new TreeADDQuestion(a, new ArrayList<>(List.of(
                new TreeADDBranch(states(0), table(0.5, 0.5))))));

        assertEquals(List.of(), tree.problems());
    }

    @Test void intervalsThatShareValuesAreRefused() {
        branchesOnN().getFirst().setUpperBound(new Threshold(6, false));

        assertEquals(new TreeProblem.IntervalsThatShareValues("under A = a0, ", "N", "[0.0, 6.0)", "[5.0, 10.0]"),
                     theOnlyProblem());
    }

    @Test void anIntervalWrittenBackwardsIsRefused() {
        branchesOnN().getFirst().setLowerBound(new Threshold(7, false));

        assertEquals(new TreeProblem.IntervalWithoutValues("A = a0, then N in [7.0, 5.0)"), theOnlyProblem());
    }

    @Test void anIntervalThatEndsWhereItStartsAndLeavesThatValueOutIsRefused() {
        branchesOnN().getFirst().setLowerBound(new Threshold(5, false));

        assertInstanceOf(TreeProblem.IntervalWithoutValues.class, theOnlyProblem());
    }

    @Test void aLimitThatIsNotANumberIsRefused() {
        branchesOnN().getFirst().setUpperBound(new Threshold(Double.NaN, false));

        assertInstanceOf(TreeProblem.LimitThatIsNotANumber.class, tree.problems().getFirst());
    }

    @Test void aLabelThatTwoBranchesHaveIsRefused() {
        branchesOnN().getFirst().setLabel("L");

        assertEquals(new TreeProblem.RepeatedLabel("L"), theOnlyProblem());
    }

    @Test void labelsAreComparedWithoutTheBlanksAtTheirEnds() {
        branchesOnN().getFirst().setLabel(" L ");

        assertAll(() -> assertEquals("L", branchesOnN().getFirst().getLabel()),
                  () -> assertEquals(new TreeProblem.RepeatedLabel("L"), theOnlyProblem()));
    }

    @Test void aReferenceToALabelThatNoBranchHasIsRefused() {
        tree.getBranches().set(2, new TreeADDBranch(states(2), "M"));

        assertEquals(new TreeProblem.ReferenceWithoutLabel("A = a2", "M"), theOnlyProblem());
    }

    @Test void aBranchCannotReferenceItselfNorABranchAboveIt() {
        branch(0).setLabel("K");
        TreeADDBranch below = branchesOnN().getLast();

        assertAll(() -> assertFalse(branch(1).canReference(branch(1))),
                  () -> assertFalse(below.canReference(branch(0))),
                  () -> assertTrue(below.canReference(branch(1))),
                  () -> assertThrows(IllegalArgumentException.class, () -> below.setReferencedBranch(branch(0))));
    }

    @Test void aBranchCannotReferenceABranchThatReferencesItThroughOthers() {
        branchesOnN().getLast().setLabel("M");
        branch(1).setReferencedBranch(branchesOnN().getLast());

        assertAll(() -> assertFalse(branchesOnN().getLast().canReference(branch(1))),
                  () -> assertFalse(branchesOnN().getLast().canReference(branch(2))));
    }

    @Test void aFileWhoseReferenceLeadsBackIsNotLinkedAndIsRefused() {
        TreeADDBranch below = new TreeADDBranch(new Threshold(5, false), new Threshold(10, true), "K");
        TreeADDQuestion onN = new TreeADDQuestion(n, new ArrayList<>(List.of(
                new TreeADDBranch(new Threshold(0, false), new Threshold(5, false), table(0.1, 0.9)), below)));
        TreeADDBranch a0 = new TreeADDBranch(states(0), onN);
        a0.setLabel("K");
        tree = new TreeADDPotential(new ArrayList<>(List.of(c, a, n)), a, PotentialRole.CONDITIONAL_PROBABILITY,
                                    new ArrayList<>(List.of(a0, new TreeADDBranch(states(1, 2), table(0.3, 0.7)))));

        assertAll(() -> assertNull(((BranchEnd.Reference) below.getEnd()).branch()),
                  () -> assertEquals(new TreeProblem.ReferenceThatLeadsBack("A = a0, then N in [5.0, 10.0]", "K"),
                                     theOnlyProblem()));
    }
}
