/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.treeadd;

import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;

import javax.swing.tree.TreePath;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The variables the editor offers as the root of a subtree under a branch are those of the tree the branch hangs
 * from.
 *
 * @author Manuel Arias
 */
class ABranchIsOfferedTheVariablesOfItsTreeTest {

    private final Variable x = new Variable("X", "no", "yes");
    private final Variable a = new Variable("A", "a1", "a2");
    private final Variable b = new Variable("B", "b1", "b2");
    private final Variable c = new Variable("C", "c1", "c2");

    /** A branch of {@code variable} with all its states and a table of X. */
    private TreeADDBranch branch(Variable variable) {
        return new TreeADDBranch(List.of(variable.getStates()), variable,
                                 new TablePotential(List.of(x), PotentialRole.CONDITIONAL_PROBABILITY), List.of());
    }

    @Test void underABranchOfTheTree() {
        TreeADDPotential root = new TreeADDPotential(List.of(x, a, b, c), a, PotentialRole.CONDITIONAL_PROBABILITY);
        TreeADDBranch ofA = branch(a);

        TreePath path = new TreePath(new Object[] { root, ofA });
        assertEquals(List.of(b, c), TreeADDEditorPanel.possibleRootVariables(ofA, path, root));
    }

    @Test void underABranchOfASubtreeWithFewerVariables() {
        TreeADDPotential root = new TreeADDPotential(List.of(x, a, b, c), a, PotentialRole.CONDITIONAL_PROBABILITY);
        TreeADDPotential subtree = new TreeADDPotential(List.of(x, b, c), b, PotentialRole.CONDITIONAL_PROBABILITY);
        TreeADDBranch ofB = branch(b);

        TreePath path = new TreePath(new Object[] { root, branch(a), subtree, ofB });
        assertEquals(List.of(c), TreeADDEditorPanel.possibleRootVariables(ofB, path, root));
    }
}
