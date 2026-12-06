/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.treeadd;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;

import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * A folded branch shows the text of its leaf cut to 20 visible characters: a short leaf, such as «A = no», is shown
 * whole and the editor of its tree opens (error 553).
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AFoldedBranchShowsAShortLeafWholeTest {

    @Test void aShortTextIsKeptWhole() {
        assertEquals("<html>A = no</html>", TreeADDCellRenderer.shortened("<html>A = no</html>"));
        assertEquals("<html>A = yes</html>", TreeADDCellRenderer.shortened("<html>A = yes</html>"));
    }

    @Test void aLongTextIsCutWithoutCuttingItsMarks() {
        assertEquals("<html>12345678901234567890...</html>",
                     TreeADDCellRenderer.shortened("<html>123456789012345678901</html>"));
        assertEquals("12345678901234567890...", TreeADDCellRenderer.shortened("123456789012345678901"));
    }

    @Test void theEditorOfATreeWithTheLeafAEqualsNoOpensAndShowsIt() throws Exception {
        Variable a = new Variable("A", "no", "yes");
        Variable b = new Variable("B", "b0", "b1");
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        net.addNode(b, NodeType.CHANCE);
        Node nodeA = net.addNode(a, NodeType.CHANCE);
        net.addLink(b, a, true);
        List<Variable> variables = List.of(a, b);
        List<TreeADDBranch> branches = new ArrayList<>();
        for (int i = 0; i < b.getNumStates(); i++) {
            TablePotential leaf = new TablePotential(List.of(a), PotentialRole.CONDITIONAL_PROBABILITY,
                                                     new double[]{1, 0});
            branches.add(new TreeADDBranch(List.of(b.getStates()[i]), b, leaf, variables));
        }
        nodeA.setPotential(new TreeADDPotential(variables, b, PotentialRole.CONDITIONAL_PROBABILITY, branches));

        List<String> texts = new ArrayList<>();
        SwingUtilities.invokeAndWait(() -> {
            TreeADDCellRenderer renderer = new TreeADDCellRenderer(net);
            TreeADDEditorPanel editor = new TreeADDEditorPanel(renderer, nodeA);
            TreeADDPotential tree = editor.getTreePotential();
            Component shown = renderer.getTreeCellRendererComponent(editor.jTree, tree.getBranches().getFirst(),
                                                                    false, false, false, 1, false);
            collectTexts(shown, texts);
        });

        assertTrue(texts.contains("<html>A = no</html>"), texts.toString());
    }

    private static void collectTexts(Component component, List<String> texts) {
        if (component instanceof JLabel label && label.getText() != null) {
            texts.add(label.getText());
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                collectTexts(child, texts);
            }
        }
    }
}
