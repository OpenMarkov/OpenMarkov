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

import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.SwingUtilities;
import javax.swing.tree.TreePath;
import java.awt.Component;
import java.awt.Container;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * The tree of C asks for A, and each branch ends in a table. In the read-only window, as the inference mode opens it,
 * the entries of «Add subtree» and «Change variable» do not change the tree, and a double click shows a leaf in a window
 * that does not let it change (error 550).
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The editor needs a screen")
class TheReadOnlyWindowOfATreeChangesNothingTest {

    private final Variable a = new Variable("A", "a0", "a1");
    private final Variable b = new Variable("B", "b0", "b1");
    private final Variable c = new Variable("C", "c0", "c1");
    private TreeADDEditorPanel editor;

    @BeforeEach void setUp() throws Exception {
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        for (Variable variable : List.of(a, b, c)) {
            net.addNode(variable, NodeType.CHANCE);
        }
        net.addLink(a, c, true);
        net.addLink(b, c, true);
        net.getNode(c).setPotential(new TreeADDPotential(List.of(c, a, b), a, PotentialRole.CONDITIONAL_PROBABILITY,
                                                         List.of(new TreeADDBranch(states(a, 0), table(0.9, 0.1)),
                                                                 new TreeADDBranch(states(a, 1), table(0.2, 0.8)))));
        SwingUtilities.invokeAndWait(() -> {
            editor = new TreeADDEditorPanel(new TreeADDCellRenderer(net), net.getNode(c), true);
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

    private TablePotential table(double... values) {
        return new TablePotential(List.of(c), PotentialRole.CONDITIONAL_PROBABILITY, values);
    }

    private static List<State> states(Variable variable, int index) {
        return List.of(variable.getStates()[index]);
    }

    private MouseEvent at(TreePath path, int id, int clickCount, boolean popupTrigger) {
        Rectangle bounds = editor.jTree.getPathBounds(path);
        return new MouseEvent(editor.jTree, id, System.currentTimeMillis(), 0, (int) bounds.getCenterX(),
                              (int) bounds.getCenterY(), clickCount, popupTrigger,
                              popupTrigger ? MouseEvent.BUTTON3 : MouseEvent.BUTTON1);
    }

    private void rightClick(Object... path) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            editor.jTree.dispatchEvent(at(new TreePath(path), MouseEvent.MOUSE_PRESSED, 1, true));
            editor.contextualMenu.setVisible(false);
        });
    }

    private static void choose(JMenu menu, String entry) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            for (int i = 0; i < menu.getItemCount(); i++) {
                JMenuItem item = menu.getItem(i);
                if (item.getText().equals(entry)) {
                    item.doClick();
                }
            }
        });
    }

    private TreeADDPotential tree() throws Exception {
        AtomicReference<TreeADDPotential> tree = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> tree.set(editor.getTreePotential()));
        return tree.get();
    }

    @Test void addSubtreeChangesNothing() throws Exception {
        TreeADDPotential tree = tree();
        rightClick(tree, tree.getBranches().getFirst());
        choose(editor.addSubtree, "B");

        assertNotNull(tree().getBranches().getFirst().getLeaf());
    }

    @Test void changeVariableChangesNothing() throws Exception {
        rightClick(tree());
        choose(editor.changeRootVariable, "B");

        assertEquals(a, tree().getRootVariable());
    }

    @Test void aDoubleClickShowsTheLeafWithoutLettingItChange() throws Exception {
        TreeADDPotential tree = tree();
        TreeADDBranch a0 = tree.getBranches().getFirst();
        TreePath leaf = new TreePath(new Object[] {tree, a0, a0.getLeaf()});
        SwingUtilities.invokeLater(() -> editor.jTree.dispatchEvent(at(leaf, MouseEvent.MOUSE_CLICKED, 2, false)));
        PotentialEditDialog window = shownRelationWindow();
        AtomicReference<Boolean> typeCanChange = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> typeCanChange.set(relationTypeBox(window).isEnabled()));

        assertFalse(typeCanChange.get());
    }

    private static PotentialEditDialog shownRelationWindow() throws Exception {
        long end = System.currentTimeMillis() + 10_000;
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
        throw new AssertionError("No relation window was shown");
    }

    private static JComboBox<?> relationTypeBox(Container container) {
        for (Component component : container.getComponents()) {
            if (component instanceof JComboBox<?> box && "jComboBoxRelationType".equals(box.getName())) {
                return box;
            }
            if (component instanceof Container inner) {
                JComboBox<?> box = relationTypeBox(inner);
                if (box != null) {
                    return box;
                }
            }
        }
        return null;
    }
}
