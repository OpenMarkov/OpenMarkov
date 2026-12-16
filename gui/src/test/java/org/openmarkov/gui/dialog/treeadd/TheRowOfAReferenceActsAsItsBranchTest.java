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
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.dialog.node.PotentialEditDialog;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.tree.TreePath;
import java.awt.Component;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.MouseEvent;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The tree of C asks for A: «a0», with the label «L», ends in a table, and «a1» references «L», so the tree shows the
 * row «L» under «a1». A double click and a right click on that row act as on «a1» (error 551).
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The editor needs a screen")
class TheRowOfAReferenceActsAsItsBranchTest {

    private final Variable a = new Variable("A", "a0", "a1");
    private final Variable c = new Variable("C", "c0", "c1");
    private TreeADDEditorPanel editor;

    @BeforeEach void setUp() throws Exception {
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        net.addNode(a, NodeType.CHANCE);
        net.addNode(c, NodeType.CHANCE);
        net.addLink(a, c, true);
        TreeADDBranch a0 = new TreeADDBranch(states(0), new TablePotential(List.of(c),
                                                                           PotentialRole.CONDITIONAL_PROBABILITY,
                                                                           new double[] {0.9, 0.1}));
        a0.setLabel("L");
        TreeADDBranch a1 = new TreeADDBranch(states(1), "L");
        net.getNode(c).setPotential(new TreeADDPotential(List.of(c, a), a, PotentialRole.CONDITIONAL_PROBABILITY,
                                                         List.of(a0, a1)));
        SwingUtilities.invokeAndWait(() -> {
            editor = new TreeADDEditorPanel(new TreeADDCellRenderer(net), net.getNode(c));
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

    private List<State> states(int index) {
        return List.of(a.getStates()[index]);
    }

    private MouseEvent atTheRowOfTheReference(int id, int clickCount, boolean popupTrigger) {
        TreeADDPotential tree = editor.getTreePotential();
        TreeADDBranch a1 = tree.getBranches().get(1);
        Rectangle bounds = editor.jTree.getPathBounds(new TreePath(new Object[] {tree, a1, a1.getReference()}));
        return new MouseEvent(editor.jTree, id, System.currentTimeMillis(), 0, (int) bounds.getCenterX(),
                              (int) bounds.getCenterY(), clickCount, popupTrigger,
                              popupTrigger ? MouseEvent.BUTTON3 : MouseEvent.BUTTON1);
    }

    @Test void aDoubleClickOpensTheWindowOfThePotential() throws Exception {
        SwingUtilities.invokeLater(() -> editor.jTree.dispatchEvent(
                atTheRowOfTheReference(MouseEvent.MOUSE_CLICKED, 2, false)));

        assertNotNull(shownRelationWindow());
    }

    @Test void aRightClickOffersTheEntriesOfItsBranch() throws Exception {
        AtomicReference<List<Component>> entries = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            editor.jTree.dispatchEvent(atTheRowOfTheReference(MouseEvent.MOUSE_PRESSED, 1, true));
            editor.contextualMenu.setVisible(false);
            entries.set(Arrays.asList(editor.contextualMenu.getComponents()));
        });

        assertTrue(entries.get().contains(editor.removeReference));
    }

    private static PotentialEditDialog shownRelationWindow() throws Exception {
        long end = System.currentTimeMillis() + 5_000;
        while (System.currentTimeMillis() < end) {
            AtomicReference<PotentialEditDialog> found = new AtomicReference<>();
            SwingUtilities.invokeAndWait(() -> {
                for (Window window : Window.getWindows()) {
                    if (window.isShowing() && window instanceof PotentialEditDialog dialog) {
                        found.set(dialog);
                    }
                }
            });
            if (found.get() != null) {
                return found.get();
            }
            Thread.sleep(20);
        }
        return null;
    }
}
