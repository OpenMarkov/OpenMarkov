/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.treeadd;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDQuestion;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The tree of C asks for A: «a0» ends in a table and has the label «M»; «a1» has the label «C» and goes on to ask for
 * B, whose «b0» references «M» and whose «b1» ends in a table. «Set reference» offers a branch only the labels that do
 * not lead back to it (error 670).
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class SetReferenceOffersOnlyLabelsThatDoNotLeadBackTest {

    private final Variable a = new Variable("A", "a0", "a1");
    private final Variable b = new Variable("B", "b0", "b1");
    private final Variable c = new Variable("C", "c0", "c1");
    private TreeADDPotential tree;

    @BeforeEach void buildTheTree() {
        TreeADDBranch a0 = new TreeADDBranch(List.of(a.getStates()[0]), table(0.9, 0.1));
        a0.setLabel("M");
        TreeADDQuestion onB = new TreeADDQuestion(b, new ArrayList<>(List.of(
                new TreeADDBranch(List.of(b.getStates()[0]), "M"),
                new TreeADDBranch(List.of(b.getStates()[1]), table(0.2, 0.8)))));
        TreeADDBranch a1 = new TreeADDBranch(List.of(a.getStates()[1]), onB);
        a1.setLabel("C");
        tree = new TreeADDPotential(new ArrayList<>(List.of(c, a, b)), a, PotentialRole.CONDITIONAL_PROBABILITY,
                                    new ArrayList<>(List.of(a0, a1)));
    }

    private TablePotential table(double... values) {
        return new TablePotential(List.of(c), PotentialRole.CONDITIONAL_PROBABILITY, values);
    }

    private List<String> labelsOfferedTo(TreeADDBranch branch) {
        return SetReferenceDialog.labelsThatCanBeReferencedBy(branch, tree.getVariables(), tree);
    }

    @Test void aBranchBelowALabelIsNotOfferedThatLabel() {
        assertEquals(List.of("M"), labelsOfferedTo(tree.getBranches().get(1).getSubtree().getBranches().get(1)));
    }

    @Test void aLabeledBranchIsNotOfferedItsOwnLabelNorOneThatLeadsBackToIt() {
        assertEquals(List.of(), labelsOfferedTo(tree.getBranches().getFirst()));
    }
}
