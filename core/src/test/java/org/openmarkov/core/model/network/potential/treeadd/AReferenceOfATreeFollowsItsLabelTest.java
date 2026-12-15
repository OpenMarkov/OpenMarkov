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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.modelUncertainty.BetaFunction;
import org.openmarkov.core.model.network.modelUncertainty.ComplementFunction;
import org.openmarkov.core.model.network.modelUncertainty.UncertainValue;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UncertainTablePotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In a tree whose branch a0 holds a subtree labeled L and whose branch a1 references L, the methods that change or
 * copy the tree change the subtree once, and the reference goes on seeing what its labeled branch holds.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AReferenceOfATreeFollowsItsLabelTest {

    private final Variable a = new Variable("A", "a0", "a1", "a2");
    private final Variable b = new Variable("B", "b0", "b1");
    private final Variable x = new Variable("X", "x0", "x1");
    private final Variable z = new Variable("Z", "z0", "z1");
    private ProbNet net;
    private TreeADDPotential tree;

    @BeforeEach void buildTheTree() {
        net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        for (Variable variable : List.of(a, b, x)) {
            net.addNode(variable, NodeType.CHANCE);
        }
        tree = new TreeADDPotential(new ArrayList<>(List.of(x, a, b)), a, PotentialRole.CONDITIONAL_PROBABILITY);
        TreeADDPotential subtree = new TreeADDPotential(new ArrayList<>(List.of(x, a, b)), b,
                                                        PotentialRole.CONDITIONAL_PROBABILITY);
        for (TreeADDBranch leaf : subtree.getBranches()) {
            TablePotential table = new UncertainTablePotential(new ArrayList<>(List.of(x)),
                                                               PotentialRole.CONDITIONAL_PROBABILITY);
            table.setValues(new double[] {0.2, 0.8});
            table.setUncertainValues(new UncertainValue[] {new UncertainValue(new BetaFunction(2, 8)),
                    new UncertainValue(new ComplementFunction(1))});
            leaf.setPotential(table);
        }
        TreeADDBranch labeled = branch(tree, "a0");
        labeled.setPotential(subtree);
        labeled.setLabel("L");
        branch(tree, "a1").setReferencedBranch(labeled);
    }

    @Test void aCopyIsScaledOnce() {
        TreeADDPotential copy = (TreeADDPotential) tree.copy();
        copy.scalePotential(0.5);
        assertArrayEquals(new double[] {0.1, 0.4}, firstLeaf(copy).getValues(), 1e-12);
    }

    @ParameterizedTest @ValueSource(ints = {1, 2, 3})
    void aReferenceHasTheSampleOfItsLabel(int seed) {
        assertFollowsItsLabel((TreeADDPotential) tree.sample(new Random(seed)));
    }

    @Test void aDeepCopyKeepsTheReferenceOnItsLabel() {
        assertFollowsItsLabel((TreeADDPotential) tree.deepCopy(net));
    }

    @Test void aReorderedTreeKeepsTheReferenceOnItsLabel() {
        State[] states = b.getStates();
        assertFollowsItsLabel((TreeADDPotential) tree.reorder(b, new State[] {states[1], states[0]}));
    }

    @Test void aNewParentEntersTheSubtreeOnce() {
        TreeADDPotential withZ = (TreeADDPotential) tree.addVariable(z);
        assertEquals(List.of(x, a, b, z), branch(withZ, "a0").getPotential().getVariables());
    }

    private static void assertFollowsItsLabel(TreeADDPotential tree) {
        assertAll(() -> assertTrue(branch(tree, "a1").isReference()),
                  () -> assertSame(branch(tree, "a0").getPotential(), branch(tree, "a1").getPotential()));
    }

    private static TablePotential firstLeaf(TreeADDPotential tree) {
        TreeADDPotential subtree = (TreeADDPotential) branch(tree, "a0").getPotential();
        return (TablePotential) subtree.getBranches().getFirst().getPotential();
    }

    private static TreeADDBranch branch(TreeADDPotential tree, String state) {
        return tree.getBranches().stream().filter(branch -> branch.getBranchStates().getFirst().getName().equals(state))
                   .findFirst().orElseThrow();
    }
}
