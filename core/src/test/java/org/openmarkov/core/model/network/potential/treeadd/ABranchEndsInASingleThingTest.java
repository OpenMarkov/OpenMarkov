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
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The tree of C asks for A: «a0» ends in a table and has the label «L», «a1» references it, and «a2» ends in another
 * table. Giving a branch a new end replaces the one it had, so a branch never ends in two things (errors 672 and 673),
 * and a copy of the tree keeps the label of a branch that is a reference (error 671).
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ABranchEndsInASingleThingTest {

    private final Variable a = new Variable("A", "a0", "a1", "a2");
    private final Variable b = new Variable("B", "b0", "b1");
    private final Variable c = new Variable("C", "c0", "c1");
    private TreeADDPotential tree;
    private TablePotential tableOfA0;
    private TablePotential tableOfA2;

    @BeforeEach void buildTheTree() {
        tableOfA0 = table(0.9, 0.1);
        tableOfA2 = table(0.3, 0.7);
        TreeADDBranch a0 = new TreeADDBranch(states(0), tableOfA0);
        a0.setLabel("L");
        tree = new TreeADDPotential(new ArrayList<>(List.of(c, a, b)), a, PotentialRole.CONDITIONAL_PROBABILITY,
                                    new ArrayList<>(List.of(a0, new TreeADDBranch(states(1), "L"),
                                                            new TreeADDBranch(states(2), tableOfA2))));
    }

    private TablePotential table(double... values) {
        return new TablePotential(List.of(c), PotentialRole.CONDITIONAL_PROBABILITY, values);
    }

    private List<State> states(int index) {
        return new ArrayList<>(List.of(a.getStates()[index]));
    }

    private TreeADDBranch branch(int index) {
        return tree.getBranches().get(index);
    }

    @Test void aSubtreeTakesThePlaceOfAReference() {
        TreeADDQuestion subtree = new TreeADDPotential(new ArrayList<>(List.of(c, a, b)), b,
                                                       PotentialRole.CONDITIONAL_PROBABILITY).getRoot();

        branch(1).setSubtree(subtree);

        assertAll(() -> assertFalse(branch(1).isReference()),
                  () -> assertSame(subtree, branch(1).getSubtree()),
                  () -> assertInstanceOf(BranchEnd.Subtree.class, branch(1).getEnd()),
                  () -> assertNull(branch(1).getLeaf()));
    }

    @Test void aLeafTakesThePlaceOfAReference() {
        TablePotential leaf = table(0.5, 0.5);

        branch(1).setLeaf(leaf);

        assertAll(() -> assertFalse(branch(1).isReference()),
                  () -> assertSame(leaf, branch(1).getLeaf()),
                  () -> assertSame(tableOfA0, branch(0).getLeaf()));
    }

    @Test void aReferenceTakesThePlaceOfALeaf() {
        branch(2).setReferencedBranch(branch(0));

        assertAll(() -> assertTrue(branch(2).isReference()),
                  () -> assertSame(tableOfA0, branch(2).getLeaf()),
                  () -> assertSame(branch(0), branch(2).getBranchWithTheEnd()));
    }

    /** «a2» gets the label «M» and «a0», which «a1» references, becomes a reference to «M». */
    @Test void aCopyKeepsTheLabelOfABranchThatIsAReference() {
        branch(2).setLabel("M");
        branch(0).setReferencedBranch(branch(2));

        TreeADDPotential copy = new TreeADDPotential(tree);

        TreeADDBranch a0 = copy.getBranches().get(0);
        assertAll(() -> assertEquals("L", a0.getLabel()),
                  () -> assertTrue(copy.getReferencesWithoutLabel().isEmpty()),
                  () -> assertSame(copy.getBranches().get(2), copy.getBranches().get(1).getBranchWithTheEnd()),
                  () -> assertArrayEquals(tableOfA2.getValues(),
                                          ((TablePotential) copy.getBranches().get(1).getLeaf()).getValues()));
    }
}
