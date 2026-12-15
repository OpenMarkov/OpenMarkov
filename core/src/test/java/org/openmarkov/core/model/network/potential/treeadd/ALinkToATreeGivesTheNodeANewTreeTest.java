/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.potential.treeadd;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.action.base.linkEdits.AddLinkEdit;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Drawing a link to a node whose relation is a tree gives the node a new tree, with the new parent once in each
 * subtree and the reference on the labeled branch of the new tree, and leaves the old tree as it was.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ALinkToATreeGivesTheNodeANewTreeTest {

    @Test void theOldTreeIsLeftAsItWas() throws Exception {
        Variable a = new Variable("A", "a0", "a1", "a2");
        Variable b = new Variable("B", "b0", "b1");
        Variable x = new Variable("X", "x0", "x1");
        Variable z = new Variable("Z", "z0", "z1");
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        for (Variable parent : List.of(a, b, z)) {
            net.addNode(parent, NodeType.CHANCE)
               .setPotential(new TablePotential(new ArrayList<>(List.of(parent)), PotentialRole.CONDITIONAL_PROBABILITY));
        }
        Node nodeX = net.addNode(x, NodeType.CHANCE);
        net.addLink(a, x, true);
        net.addLink(b, x, true);
        TreeADDPotential tree = new TreeADDPotential(new ArrayList<>(List.of(x, a, b)), a,
                                                     PotentialRole.CONDITIONAL_PROBABILITY);
        TreeADDPotential subtree = new TreeADDPotential(new ArrayList<>(List.of(x, a, b)), b,
                                                        PotentialRole.CONDITIONAL_PROBABILITY);
        TreeADDBranch labeled = branch(tree, "a0");
        labeled.setPotential(subtree);
        labeled.setLabel("L");
        branch(tree, "a1").setReferencedBranch(labeled);
        nodeX.setPotential(tree);

        new AddLinkEdit(net, z, x, true).executeEdit();

        TreeADDPotential newTree = (TreeADDPotential) nodeX.getPotential();
        TreeADDPotential newSubtree = (TreeADDPotential) branch(newTree, "a0").getPotential();
        assertAll(() -> assertNotSame(tree, newTree),
                  () -> assertEquals(List.of(x, a, b), tree.getVariables()),
                  () -> assertEquals(List.of(x, a, b), subtree.getVariables()),
                  () -> assertEquals(List.of(x, a, b, z), newTree.getVariables()),
                  () -> assertEquals(List.of(x, a, b, z), newSubtree.getVariables()),
                  () -> assertSame(newSubtree, branch(newTree, "a1").getPotential()));
    }

    private static TreeADDBranch branch(TreeADDPotential tree, String state) {
        return tree.getBranches().stream().filter(branch -> branch.getBranchStates().getFirst().getName().equals(state))
                   .findFirst().orElseThrow();
    }
}
