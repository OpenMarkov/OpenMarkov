/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.common;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.action.core.UncertainValuesEdit;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.modelUncertainty.UncertainValue;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.menutoolbar.common.ActionCommands;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * In the table of a utility whose relation is "Exact", the contextual menu offers to assign uncertainty on a column
 * that has none, and to edit or remove it on a column that has it.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheUncertaintyMenuOfAnExactRelationFollowsItsColumnTest {

    private TablePotentialPanel panel;

    /** Columns 1 and 2 are those of a0 and a1; only the second has uncertainty. */
    @BeforeEach void aUtilityWithUncertaintyInItsSecondColumn() throws Exception {
        ProbNet net = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        Variable a = new Variable("A", "a0", "a1");
        Variable u = new Variable("U");
        Node parent = net.addNode(a, NodeType.CHANCE);
        parent.setPotential(new TablePotential(List.of(a), PotentialRole.CONDITIONAL_PROBABILITY, new double[] {0.4, 0.6}));
        Node utility = net.addNode(u, NodeType.UTILITY);
        net.addLink(parent, utility, true);
        utility.setPotential(new ExactDistrPotential(List.of(u, a), PotentialRole.CONDITIONAL_PROBABILITY, new double[] {10, 3}));
        new UncertainValuesEdit(utility, List.of(new UncertainValue(3.0)), List.of(3.0), 1, 2, false).executeEdit();
        panel = new TablePotentialPanel(utility, null);
    }

    @Test void aColumnWithoutUncertaintyOffersOnlyToAssignIt() throws Exception {
        panel.selectedColumn = 1;

        panel.updateContextualMenuOptions();

        assertEquals(List.of(true, false, false), enabledOptions());
    }

    @Test void aColumnWithUncertaintyOffersToEditAndRemoveIt() throws Exception {
        panel.selectedColumn = 2;

        panel.updateContextualMenuOptions();

        assertEquals(List.of(false, true, true), enabledOptions());
    }

    /** Whether "Assign", "Edit" and "Remove uncertainty" are enabled, in that order. */
    private List<Boolean> enabledOptions() {
        return Stream.of(ActionCommands.UNCERTAINTY_ASSIGN, ActionCommands.UNCERTAINTY_EDIT, ActionCommands.UNCERTAINTY_REMOVE)
                     .map(command -> panel.getUncertaintyContextualMenu().getJComponentActionCommand(command.getCommandName())
                                          .isEnabled())
                     .toList();
    }
}
