/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.gui.interactive;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.action.base.linkEdits.AddLinkEdit;
import org.openmarkov.core.action.base.linkEdits.RemoveLinkEdit;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.learning.core.util.LearningEditProposal;
import org.openmarkov.learning.core.util.StringEditMotivation;

import javax.swing.JLabel;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The column of the motivations of the proposed edits shows a score with two decimals, and any other motivation, such
 * as the rule that orients a link in the PC, as its text.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class EveryMotivationIsShownTest {

    @Test void scoresAndTextsAreShown() {
        ProbNet net = new ProbNet();
        Variable a = new Variable("A", "no", "yes");
        Variable b = new Variable("B", "no", "yes");
        net.addNode(a, NodeType.CHANCE);
        net.addNode(b, NodeType.CHANCE);
        EditProposalTable table = new EditProposalTable(null);
        table.fill(List.of(LearningEditProposal.scored(new AddLinkEdit(net, a, b, true), 1.23456),
                           new LearningEditProposal(new RemoveLinkEdit(net, a, b, false),
                                                    new StringEditMotivation("Meek's rule 1"))));

        Set<String> shown = new TreeSet<>();
        for (int row = 0; row < table.getRowCount(); row++) {
            shown.add(((JLabel) table.prepareRenderer(table.getCellRenderer(row, 1), row, 1)).getText());
        }
        
        assertEquals(Set.of("1.23", "Meek's rule 1"), shown);
    }
}
