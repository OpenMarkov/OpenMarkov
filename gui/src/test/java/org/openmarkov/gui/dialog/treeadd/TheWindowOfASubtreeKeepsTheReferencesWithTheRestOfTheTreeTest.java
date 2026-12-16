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
import org.junit.jupiter.api.io.TempDir;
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
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEPropagation;
import org.openmarkov.io.probmodel.reader.PGMXReader;
import org.openmarkov.io.probmodel.writer.PGMXWriter_1_0;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.tree.TreePath;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.MouseEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The tree of C asks for A: under «a0» it asks for B, whose «b0» has the label «inner» and whose «b1» references
 * «outer»; «a1» has the label «outer», and «a2» references «inner». A double click on «a0» opens its subtree in a
 * window of its own, and OK there puts the edited subtree back in the tree (error 674).
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The editor needs a screen")
class TheWindowOfASubtreeKeepsTheReferencesWithTheRestOfTheTreeTest {

    @TempDir Path folder;

    private ProbNet net;
    private Variable a;
    private Variable c;
    private JFrame frame;
    private TreeADDEditorPanel editor;

    @BeforeEach void setUp() {
        a = new Variable("A", "a0", "a1", "a2");
        Variable b = new Variable("B", "b0", "b1");
        c = new Variable("C", "c0", "c1");
        net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        for (Variable variable : List.of(a, b, c)) {
            net.addNode(variable, NodeType.CHANCE);
        }
        net.addLink(a, c, true);
        net.addLink(b, c, true);
        net.getNode(a).setPotential(table(a, 0.2, 0.3, 0.5));
        net.getNode(b).setPotential(table(b, 0.4, 0.6));
        List<Variable> variables = List.of(c, a, b);
        TreeADDBranch b0 = new TreeADDBranch(states(b, 0), table(c, 0.9, 0.1));
        b0.setLabel("inner");
        TreeADDQuestion onB = new TreeADDQuestion(b, List.of(b0, new TreeADDBranch(states(b, 1), "outer")));
        TreeADDBranch a1 = new TreeADDBranch(states(a, 1), table(c, 0.2, 0.8));
        a1.setLabel("outer");
        net.getNode(c).setPotential(new TreeADDPotential(variables, a, PotentialRole.CONDITIONAL_PROBABILITY, List.of(
                new TreeADDBranch(states(a, 0), onB), a1, new TreeADDBranch(states(a, 2), "inner"))));
    }

    @AfterEach void closeTheWindows() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            for (Window window : Window.getWindows()) {
                window.dispose();
            }
        });
    }

    private static TablePotential table(Variable variable, double... values) {
        return new TablePotential(List.of(variable), PotentialRole.CONDITIONAL_PROBABILITY, values);
    }

    private static List<State> states(Variable variable, int index) {
        return List.of(variable.getStates()[index]);
    }

    private static double[] probabilitiesOfC(ProbNet network) throws Exception {
        Variable c = network.getVariable("C");
        VEPropagation propagation = new VEPropagation(network);
        propagation.setVariablesOfInterest(List.of(c));
        return propagation.getPosteriorValues().get(c).getValues();
    }

    /** Opens the editor of the tree of C, double clicks «a0» and returns the editor of the window of its subtree. */
    private TreeADDEditorPanel subtreeWindowOfA0() throws Exception {
        AtomicReference<Rectangle> a0 = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            editor = new TreeADDEditorPanel(new TreeADDCellRenderer(net), net.getNode(c));
            frame = new JFrame();
            frame.add(editor);
            frame.setSize(600, 400);
            frame.setVisible(true);
            TreeADDPotential root = editor.getTreePotential();
            a0.set(editor.jTree.getPathBounds(new TreePath(new Object[] {root, root.getBranches().getFirst()})));
        });
        SwingUtilities.invokeLater(
                () -> editor.jTree.dispatchEvent(click(editor, MouseEvent.MOUSE_CLICKED, a0.get(), 2, false)));
        return TreeADDEditorPanel.treeEditorIn(shownWindow()).getFirst();
    }

    private static MouseEvent click(TreeADDEditorPanel panel, int id, Rectangle bounds, int clickCount,
                                    boolean popupTrigger) {
        return new MouseEvent(panel.jTree, id, System.currentTimeMillis(), 0, (int) bounds.getCenterX(),
                              (int) bounds.getCenterY(), clickCount, popupTrigger,
                              popupTrigger ? MouseEvent.BUTTON3 : MouseEvent.BUTTON1);
    }

    /** The context menu that a right click on «b0» shows in {@code inner}, the editor of the window of the subtree. */
    private static List<Object> menuOfB0(TreeADDEditorPanel inner) throws Exception {
        AtomicReference<List<Object>> entries = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            TreeADDPotential root = inner.getTreePotential();
            Rectangle b0 = inner.jTree.getPathBounds(new TreePath(new Object[] {root, root.getBranches().getFirst()}));
            inner.jTree.dispatchEvent(click(inner, MouseEvent.MOUSE_PRESSED, b0, 1, true));
            entries.set(Arrays.asList(inner.contextualMenu.getComponents()));
        });
        return entries.get();
    }

    private static PotentialEditDialog shownWindow() throws Exception {
        long end = System.currentTimeMillis() + 10_000;
        while (System.currentTimeMillis() < end) {
            AtomicReference<PotentialEditDialog> shown = new AtomicReference<>();
            SwingUtilities.invokeAndWait(() -> {
                for (Window window : Window.getWindows()) {
                    if (window.isShowing() && window instanceof PotentialEditDialog dialog) {
                        shown.set(dialog);
                    }
                }
            });
            if (shown.get() != null) {
                return shown.get();
            }
            Thread.sleep(20);
        }
        throw new AssertionError("The double click did not open the window of the subtree");
    }

    /** Presses OK in the window of the subtree and waits until the editor has put the subtree in the tree. */
    private static void pressOk() throws Exception {
        PotentialEditDialog window = shownWindow();
        SwingUtilities.invokeAndWait(() -> window.getOKButton().doClick());
        SwingUtilities.invokeAndWait(() -> { });
    }

    @Test void aReferenceToALabelOutsideTheSubtreeStaysAReference() throws Exception {
        TreeADDEditorPanel inner = subtreeWindowOfA0();
        menuOfB0(inner);
        SwingUtilities.invokeAndWait(() -> {
            inner.contextualMenu.setVisible(false);
            inner.removeLabel.doClick();
        });
        pressOk();
        net.getNode(c).setPotential(new TreeADDPotential(editor.getTreePotential()));

        Path file = folder.resolve("saved.pgmx");
        new PGMXWriter_1_0().write(file.toString(), net, List.of());
        TreeADDPotential tree = (TreeADDPotential) net.getNode(c).getPotentials().getFirst();
        TreeADDBranch b1 = tree.getBranches().getFirst().getSubtree().getBranches().get(1);
        assertAll(() -> assertEquals("outer", b1.getReference()),
                  () -> assertTrue(Files.readString(file).contains("<Reference>outer</Reference>")),
                  () -> assertArrayEquals(probabilitiesOfC(net),
                                          probabilitiesOfC(new PGMXReader().read(file.toUri().toURL()).probNet()),
                                          1E-12));
    }

    @Test void aBranchOutsideReferencesTheLabeledBranchOfTheEditedSubtree() throws Exception {
        subtreeWindowOfA0();
        pressOk();

        TreeADDPotential tree = editor.getTreePotential();
        TreeADDQuestion onB = tree.getBranches().getFirst().getSubtree();
        assertAll(() -> assertSame(onB.getBranches().getFirst(), tree.getBranches().get(2).getBranchWithTheEnd()),
                  () -> assertSame(tree.getBranches().get(1), onB.getBranches().get(1).getBranchWithTheEnd()));
    }

    @Test void theWindowOfTheSubtreeDoesNotOfferToAskAgainForTheVariableAnsweredAbove() throws Exception {
        TreeADDEditorPanel inner = subtreeWindowOfA0();

        List<Object> entries = menuOfB0(inner);

        assertFalse(entries.contains(inner.addSubtree)
                    && Arrays.stream(inner.addSubtree.getMenuComponents())
                             .anyMatch(item -> a.getName().equals(((javax.swing.JMenuItem) item).getText())),
                    "«Add subtree» offers A, which the branch «a0» above already answers");
    }
}
