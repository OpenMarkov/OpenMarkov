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
import org.openmarkov.core.model.network.potential.treeadd.TreeADDQuestion;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.dialog.node.PotentialEditDialog;

import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.tree.TreePath;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The tree of C asks for A: «a0», with the label «L», goes on to ask for B, and «a1» ends in a table. Unfolded, the tree
 * has nine rows, and after each action on «a0» they are all still shown (errors 676 and 684).
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The editor needs a screen")
class TheRowsOfTheTreeStayUnfoldedAfterEachActionTest {

    private static final int ROWS = 9;

    private ProbNet net;
    private Variable c;
    private TreeADDEditorPanel editor;

    @BeforeEach void setUp() throws Exception {
        Variable a = new Variable("A", "a0", "a1");
        Variable b = new Variable("B", "b0", "b1");
        c = new Variable("C", "c0", "c1");
        net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        for (Variable variable : List.of(a, b, c)) {
            net.addNode(variable, NodeType.CHANCE);
        }
        net.addLink(a, c, true);
        net.addLink(b, c, true);
        TreeADDQuestion onB = new TreeADDQuestion(b, List.of(new TreeADDBranch(states(b, 0), table(0.9, 0.1)),
                                                             new TreeADDBranch(states(b, 1), table(0.6, 0.4))));
        TreeADDBranch a0 = new TreeADDBranch(states(a, 0), onB);
        a0.setLabel("L");
        net.getNode(c).setPotential(new TreeADDPotential(List.of(c, a, b), a, PotentialRole.CONDITIONAL_PROBABILITY,
                                                         List.of(a0, new TreeADDBranch(states(a, 1), table(0.2, 0.8)))));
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

    private TablePotential table(double... values) {
        return new TablePotential(List.of(c), PotentialRole.CONDITIONAL_PROBABILITY, values);
    }

    private static List<State> states(Variable variable, int index) {
        return List.of(variable.getStates()[index]);
    }

    private Rectangle boundsOfA0() throws Exception {
        AtomicReference<Rectangle> bounds = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            TreeADDPotential root = editor.getTreePotential();
            bounds.set(editor.jTree.getPathBounds(new TreePath(new Object[] {root, root.getBranches().getFirst()})));
        });
        return bounds.get();
    }

    private MouseEvent click(int id, Rectangle bounds, int clickCount, boolean popupTrigger) {
        return new MouseEvent(editor.jTree, id, System.currentTimeMillis(), 0, (int) bounds.getCenterX(),
                              (int) bounds.getCenterY(), clickCount, popupTrigger,
                              popupTrigger ? MouseEvent.BUTTON3 : MouseEvent.BUTTON1);
    }

    /** Opens the context menu of «a0» and chooses {@code entry} in it, without waiting for what it opens. */
    private void chooseOnA0(JMenuItem entry) throws Exception {
        Rectangle a0 = boundsOfA0();
        SwingUtilities.invokeAndWait(() -> {
            editor.jTree.dispatchEvent(click(MouseEvent.MOUSE_PRESSED, a0, 1, true));
            editor.contextualMenu.setVisible(false);
        });
        SwingUtilities.invokeLater(entry::doClick);
    }

    private static <W extends Window> W shown(Class<W> type, Predicate<W> which) throws Exception {
        long end = System.currentTimeMillis() + 10_000;
        while (System.currentTimeMillis() < end) {
            AtomicReference<W> found = new AtomicReference<>();
            SwingUtilities.invokeAndWait(() -> {
                for (Window window : Window.getWindows()) {
                    if (window.isShowing() && type.isInstance(window) && which.test(type.cast(window))) {
                        found.set(type.cast(window));
                    }
                }
            });
            if (found.get() != null) {
                return found.get();
            }
            Thread.sleep(20);
        }
        throw new AssertionError("No window was shown");
    }

    private int rowsShown() throws Exception {
        AtomicReference<Integer> rows = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> rows.set(editor.jTree.getRowCount()));
        return rows.get();
    }

    @Test void setLabel() throws Exception {
        chooseOnA0(editor.setLabel);
        JDialog input = shown(JDialog.class, dialog -> dialog.getContentPane().getComponentCount() > 0
                                                          && dialog.getContentPane().getComponent(0) instanceof JOptionPane);
        SwingUtilities.invokeAndWait(() -> {
            JOptionPane pane = (JOptionPane) input.getContentPane().getComponent(0);
            pane.setInputValue("M");
            pane.setValue(JOptionPane.OK_OPTION);
        });
        SwingUtilities.invokeAndWait(() -> { });

        assertEquals(ROWS, rowsShown());
    }

    @Test void removeLabel() throws Exception {
        chooseOnA0(editor.removeLabel);
        SwingUtilities.invokeAndWait(() -> { });

        assertEquals(ROWS, rowsShown());
    }

    @Test void okInTheWindowOfTheSubtree() throws Exception {
        Rectangle a0 = boundsOfA0();
        SwingUtilities.invokeLater(() -> editor.jTree.dispatchEvent(click(MouseEvent.MOUSE_CLICKED, a0, 2, false)));
        PotentialEditDialog window = shown(PotentialEditDialog.class, dialog -> true);
        SwingUtilities.invokeAndWait(() -> window.getOKButton().doClick());
        SwingUtilities.invokeAndWait(() -> { });

        assertEquals(ROWS, rowsShown());
    }
}
