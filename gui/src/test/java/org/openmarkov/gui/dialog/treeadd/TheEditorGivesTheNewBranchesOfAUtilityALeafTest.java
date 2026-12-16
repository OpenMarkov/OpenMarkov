/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.treeadd;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDQuestion;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.testTags.TestSpeed;

import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.SwingUtilities;
import javax.swing.tree.TreePath;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The tree of the utility U asks for A: «a0» goes on to ask for B, with utilities 5 and 7, and «a1» has utility 3. The
 * branches that «Remove subtree», «Add subtree» and «Change variable» create end in a utility of 0, and the tree can
 * still be read as a table (error 675).
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The editor needs a screen")
class TheEditorGivesTheNewBranchesOfAUtilityALeafTest {

    private final Variable a = new Variable("A", "a0", "a1");
    private final Variable b = new Variable("B", "b0", "b1");
    private final Variable u = new Variable("U");
    private TreeADDEditorPanel editor;

    @BeforeEach void setUp() throws Exception {
        ProbNet net = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        net.addNode(a, NodeType.CHANCE);
        net.addNode(b, NodeType.CHANCE);
        net.addNode(u, NodeType.UTILITY);
        net.addLink(a, u, true);
        net.addLink(b, u, true);
        TreeADDQuestion onB = new TreeADDQuestion(b, List.of(new TreeADDBranch(states(b, 0), utility(5)),
                                                             new TreeADDBranch(states(b, 1), utility(7))));
        net.getNode(u).setPotential(new TreeADDPotential(List.of(u, a, b), a, PotentialRole.UNSPECIFIED,
                                                         List.of(new TreeADDBranch(states(a, 0), onB),
                                                                 new TreeADDBranch(states(a, 1), utility(3)))));
        SwingUtilities.invokeAndWait(() -> {
            editor = new TreeADDEditorPanel(new TreeADDCellRenderer(net), net.getNode(u));
            JFrame frame = new JFrame();
            frame.add(editor);
            frame.setSize(600, 400);
            frame.setVisible(true);
        });
    }

    @AfterEach void closeTheWindows() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            for (Window window : Window.getWindows()) {
                window.dispose();
            }
        });
    }

    private ExactDistrPotential utility(double value) {
        return new ExactDistrPotential(List.of(u), PotentialRole.UNSPECIFIED, new double[] {value});
    }

    private static List<State> states(Variable variable, int index) {
        return List.of(variable.getStates()[index]);
    }

    /** Opens the context menu of the row of {@code path}, from the root, as a right click does. */
    private void rightClick(Object... path) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Rectangle bounds = editor.jTree.getPathBounds(new TreePath(path));
            editor.jTree.dispatchEvent(new MouseEvent(editor.jTree, MouseEvent.MOUSE_PRESSED,
                                                      System.currentTimeMillis(), 0, (int) bounds.getCenterX(),
                                                      (int) bounds.getCenterY(), 1, true, MouseEvent.BUTTON3));
            editor.contextualMenu.setVisible(false);
        });
    }

    private static void choose(JMenu menu, String entry) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            for (int i = 0; i < menu.getItemCount(); i++) {
                JMenuItem item = menu.getItem(i);
                if (item.getText().equals(entry)) {
                    item.doClick();
                    return;
                }
            }
            throw new AssertionError("No entry " + entry);
        });
    }

    private TreeADDPotential tree() throws Exception {
        AtomicReference<TreeADDPotential> tree = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> tree.set(editor.getTreePotential()));
        return tree.get();
    }

    private TreeADDBranch branch(int index) throws Exception {
        return tree().getBranches().get(index);
    }

    private double utilityAt(int stateOfA, int stateOfB) throws Exception {
        EvidenceCase evidence = new EvidenceCase();
        evidence.addFinding(new Finding(a, stateOfA));
        evidence.addFinding(new Finding(b, stateOfB));
        return tree().tableProject(evidence, null).getValues()[0];
    }

    @Test void removeSubtree() throws Exception {
        TreeADDPotential tree = tree();
        rightClick(tree, branch(0));
        SwingUtilities.invokeAndWait(editor.removeSubtree::doClick);

        assertEquals(0, utilityAt(0, 1));
        assertEquals(3, utilityAt(1, 1));
    }

    @Test void addSubtree() throws Exception {
        TreeADDPotential tree = tree();
        rightClick(tree, branch(1));
        choose(editor.addSubtree, "B");

        assertEquals(2, branch(1).getSubtree().getBranches().size());
        assertEquals(0, utilityAt(1, 0));
        assertEquals(7, utilityAt(0, 1));
    }

    @Test void changeVariable() throws Exception {
        TreeADDPotential tree = tree();
        rightClick(tree);
        choose(editor.changeRootVariable, "B");

        assertEquals(2, tree().getBranches().size());
        assertEquals(0, utilityAt(0, 0));
        assertEquals(0, utilityAt(1, 1));
    }
}
