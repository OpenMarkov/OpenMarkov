/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.potential.treeadd;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A new tree, as the relation window creates it when the user chooses «Tree/ADD», asks for the first parent and has a
 * branch for each of its states (error 675).
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ANewTreeOfAUtilityHasALeafOnEachBranchTest {

    private final Variable a = new Variable("A", "a0", "a1", "a2");
    private final Variable u = new Variable("U");
    private final Variable c = new Variable("C", "c0", "c1");

    @Test void eachBranchOfAUtilityEndsInALeafOfZero() throws Exception {
        TreeADDPotential tree = new TreeADDPotential(List.of(u, a), PotentialRole.UNSPECIFIED);

        assertEquals(3, tree.getBranches().size());
        for (TreeADDBranch branch : tree.getBranches()) {
            Potential leaf = branch.getLeaf();
            assertEquals(List.of(u), leaf.getVariables());
            assertArrayEquals(new double[] {0}, leaf.tableProject(new EvidenceCase(), null).getValues());
        }
        TablePotential table = tree.tableProject(new EvidenceCase(), null);
        assertArrayEquals(new double[] {0, 0, 0}, table.getValues());
    }

    @Test void eachBranchOfAProbabilityEndsInAUniformTable() throws Exception {
        TreeADDPotential tree = new TreeADDPotential(List.of(c, a), PotentialRole.CONDITIONAL_PROBABILITY);

        assertEquals(3, tree.getBranches().size());
        assertArrayEquals(new double[] {0.5, 0.5, 0.5, 0.5, 0.5, 0.5},
                          tree.tableProject(new EvidenceCase(), null).getValues());
    }

    @Test void branchesOfTheSameTreeDoNotShareTheirLeaf() {
        TreeADDPotential tree = new TreeADDPotential(List.of(u, a), PotentialRole.UNSPECIFIED);

        assertEquals(3, tree.getBranches().stream().map(TreeADDBranch::getLeaf)
                            .map(System::identityHashCode).distinct().count());
    }
}
