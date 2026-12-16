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
import org.openmarkov.core.model.network.Node;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The tree of C asks for A: under «a0» it asks for B, whose branch «b0» has the label «shared», and «a1» references
 * it. In the editor, the menu of «a1» does not offer to add a subtree that the reference would hide (error 672), and
 * a double click on «a1» and OK leave it a reference (error 673). A labeled branch that becomes a reference keeps its
 * label, so the saved network opens (error 671).
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AReferenceStaysAReferenceInTheTreeEditorTest {

    @TempDir Path folder;

    private ProbNet net;
    private Variable a;
    private Variable b;
    private Variable c;
    private JFrame frame;
    private TreeADDEditorPanel editor;

    @BeforeEach void setUp() {
        a = new Variable("A", "a0", "a1");
        b = new Variable("B", "b0", "b1");
        c = new Variable("C", "c0", "c1");
        net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        for (Variable variable : List.of(a, b, c)) {
            net.addNode(variable, NodeType.CHANCE);
        }
        net.addLink(a, c, true);
        net.addLink(b, c, true);
        net.getNode(a).setPotential(table(a, 0.5, 0.5));
        net.getNode(b).setPotential(table(b, 0.3, 0.7));
        List<Variable> variables = List.of(c, a, b);
        TreeADDBranch b0 = new TreeADDBranch(states(b, 0), table(c, 0.9, 0.1));
        b0.setLabel("shared");
        TreeADDBranch b1 = new TreeADDBranch(states(b, 1), table(c, 0.2, 0.8));
        TreeADDPotential treeOfB = new TreeADDPotential(variables, b, PotentialRole.CONDITIONAL_PROBABILITY,
                                                        List.of(b0, b1));
        TreeADDBranch a0 = new TreeADDBranch(states(a, 0), treeOfB.getRoot());
        TreeADDBranch a1 = new TreeADDBranch(states(a, 1), "shared");
        net.getNode(c).setPotential(new TreeADDPotential(variables, a, PotentialRole.CONDITIONAL_PROBABILITY,
                                                         List.of(a0, a1)));
    }

    @AfterEach void closeTheEditor() throws Exception {
        if (frame != null) {
            SwingUtilities.invokeAndWait(frame::dispose);
        }
    }

    private static TablePotential table(Variable variable, double... values) {
        return new TablePotential(List.of(variable), PotentialRole.CONDITIONAL_PROBABILITY, values);
    }

    private static List<State> states(Variable variable, int index) {
        return List.of(variable.getStates()[index]);
    }

    private TreeADDPotential treeOfC(ProbNet network) {
        return (TreeADDPotential) network.getNode(network.getVariable("C")).getPotentials().getFirst();
    }

    private static double[] probabilitiesOfC(ProbNet network) throws Exception {
        Variable c = network.getVariable("C");
        VEPropagation propagation = new VEPropagation(network);
        propagation.setVariablesOfInterest(List.of(c));
        return propagation.getPosteriorValues().get(c).getValues();
    }

    private Path saved() throws Exception {
        Path file = folder.resolve("saved.pgmx");
        new PGMXWriter_1_0().write(file.toString(), net, List.of());
        return file;
    }

    private static ProbNet opened(Path file) throws Exception {
        return new PGMXReader().read(file.toUri().toURL()).probNet();
    }

    /** Opens the editor of the tree of C and returns the bounds of the row of «a1». */
    private Rectangle openTheEditorAtA1() throws Exception {
        AtomicReference<Rectangle> bounds = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            editor = new TreeADDEditorPanel(new TreeADDCellRenderer(net), net.getNode(c));
            frame = new JFrame();
            frame.add(editor);
            frame.setSize(600, 400);
            frame.setVisible(true);
            TreeADDPotential root = editor.getTreePotential();
            bounds.set(editor.jTree.getPathBounds(new TreePath(new Object[] { root, root.getBranches().get(1) })));
        });
        return bounds.get();
    }

    private MouseEvent click(int id, Rectangle bounds, int clickCount, boolean popupTrigger, int button) {
        return new MouseEvent(editor.jTree, id, System.currentTimeMillis(), 0, (int) bounds.getCenterX(),
                              (int) bounds.getCenterY(), clickCount, popupTrigger, button);
    }

    @Test
    @DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The editor needs a screen")
    void theMenuOfAReferenceDoesNotOfferToAddASubtree() throws Exception {
        Rectangle a1 = openTheEditorAtA1();
        AtomicReference<List<Object>> entries = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            editor.jTree.dispatchEvent(click(MouseEvent.MOUSE_PRESSED, a1, 1, true, MouseEvent.BUTTON3));
            entries.set(Arrays.asList(editor.contextualMenu.getComponents()));
            editor.contextualMenu.setVisible(false);
        });

        assertAll(() -> assertFalse(entries.get().contains(editor.addSubtree)),
                  () -> assertTrue(entries.get().contains(editor.removeReference)));
    }

    @Test
    @DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The editor needs a screen")
    void doubleClickingAReferenceAndPressingOkKeepsTheReference() throws Exception {
        double[] before = probabilitiesOfC(net);
        Rectangle a1 = openTheEditorAtA1();

        SwingUtilities.invokeLater(
                () -> editor.jTree.dispatchEvent(click(MouseEvent.MOUSE_CLICKED, a1, 2, false, MouseEvent.BUTTON1)));
        PotentialEditDialog leafWindow = shownLeafWindow();
        SwingUtilities.invokeAndWait(() -> leafWindow.getOKButton().doClick());
        // The relation is a copy of the edited tree, as when the editor is opened again
        SwingUtilities.invokeAndWait(() -> net.getNode(c).setPotential(new TreeADDPotential(editor.getTreePotential())));

        Path file = saved();
        assertAll(() -> assertTrue(treeOfC(net).getBranches().get(1).isReference()),
                  () -> assertTrue(Files.readString(file).contains("<Reference>shared</Reference>")),
                  () -> assertArrayEquals(before, probabilitiesOfC(opened(file)), 1E-12));
    }

    private static PotentialEditDialog shownLeafWindow() throws Exception {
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
        throw new AssertionError("The double click did not open the window of the leaf");
    }

    /**
     * «b1» gets the label «Z», and «b0», which «a1» references, becomes a reference to «Z», with the calls that «Set
     * label» and «Set reference» make; the relation is then a copy of the tree, as when the editor is opened again.
     */
    @Test
    void aLabeledBranchThatBecomesAReferenceKeepsItsLabel() throws Exception {
        TreeADDQuestion treeOfB = treeOfC(net).getBranches().getFirst().getSubtree();
        TreeADDBranch b1 = treeOfB.getBranches().get(1);
        b1.setLabel("Z");
        treeOfB.getBranches().getFirst().setReferencedBranch(b1);
        net.getNode(c).setPotential(new TreeADDPotential(treeOfC(net)));
        double[] beforeSaving = probabilitiesOfC(net);

        ProbNet opened = opened(saved());

        TreeADDBranch b0 = treeOfC(opened).getBranches().getFirst().getSubtree().getBranches().getFirst();
        assertAll(() -> assertEquals("shared", b0.getLabel()),
                  () -> assertNotNull(treeOfC(opened).getBranches().get(1).getLeaf()),
                  () -> assertArrayEquals(beforeSaving, probabilitiesOfC(opened), 1E-12),
                  // every branch now ends in the table of «b1»
                  () -> assertArrayEquals(new double[] { 0.2, 0.8 }, beforeSaving, 1E-12));
    }
}
