/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.common;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.dialog.node.UncertainValuesDialog;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * After writing a number in a column of the table of a relation, the dialog that assigns uncertainty to that column
 * starts from the number written.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The dialog needs a screen")
class TheUncertaintyDialogStartsFromTheNumberJustWrittenTest {

    private static final int COLUMN = 2;

    private final Variable parent = new Variable("P", "p0", "p1");

    private Node child(Variable variable, NodeType type, Potential potential) {
        ProbNet net = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        Node node = net.addNode(variable, type);
        net.addLink(net.addNode(parent, NodeType.CHANCE), node, true);
        node.setPotential(potential);
        return node;
    }

    @Test void inATableOfValues() throws Exception {
        Variable u = new Variable("U");
        Node node = child(u, NodeType.UTILITY,
                          new ExactDistrPotential(List.of(u, parent), PotentialRole.UNSPECIFIED, new double[] { 100, 101 }));

        assertEquals(List.of("-7.5"), parametersAfterWriting("-7.5", node, true));
    }

    @Test void inATableOfProbabilities() throws Exception {
        Variable x = new Variable("X", "low", "high");
        Node node = child(x, NodeType.CHANCE, new TablePotential(List.of(x, parent), PotentialRole.CONDITIONAL_PROBABILITY,
                                                                 new double[] { 0.5, 0.5, 0.5, 0.5 }));

        assertEquals(List.of("0.75", "0.25"), parametersAfterWriting("0.25", node, true));
    }

    @Test void withTheCellStillBeingEdited() throws Exception {
        Variable u = new Variable("U");
        Node node = child(u, NodeType.UTILITY,
                          new ExactDistrPotential(List.of(u, parent), PotentialRole.UNSPECIFIED, new double[] { 100, 101 }));

        assertEquals(List.of("-7.5"), parametersAfterWriting("-7.5", node, false));
    }

    /**
     * Writes {@code number} in the last row of the second column of the table of {@code node} and returns the parameters
     * that the dialog of the uncertainty of that column shows when it opens; the dialog is then cancelled.
     *
     * @param enter whether the user presses «Enter» after the number, which ends the edition of the cell
     */
    private static List<String> parametersAfterWriting(String number, Node node, boolean enter) throws Exception {
        List<String> parameters = new ArrayList<>();
        AtomicReference<Exception> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            JFrame frame = new JFrame();
            Timer reader = new Timer(100, e -> readAndClose(parameters));
            try {
                TablePotentialPanel panel = new TablePotentialPanel(node, null);
                panel.setReadOnly(false);
                frame.add(panel);
                frame.pack();
                JTable numbers = all(panel.getValuesTable(), JTable.class).stream()
                        .filter(table -> table.getColumnCount() == 2).findFirst().orElseThrow();
                numbers.editCellAt(numbers.getRowCount() - 1, 1);
                ((JTextField) numbers.getEditorComponent()).setText(number);
                if (enter) {
                    numbers.getCellEditor().stopCellEditing();
                }
                panel.selectedColumn = 2;
                reader.start();
                panel.showUncertaintyDialog();
            } catch (Exception e) {
                failure.set(e);
            } finally {
                reader.stop();
                frame.dispose();
            }
        });
        assertNull(failure.get());
        return parameters;
    }

    private static void readAndClose(List<String> parameters) {
        for (Window window : Window.getWindows()) {
            if (window.isShowing() && window instanceof UncertainValuesDialog dialog) {
                JTable distributions = all(dialog, JTable.class).getFirst();
                for (int row = 0; row < distributions.getRowCount(); row++) {
                    parameters.add((String) distributions.getValueAt(row, 2));
                }
                all(dialog, JButton.class).stream().filter(button -> "jButtonCancel".equals(button.getName())).findFirst()
                        .orElseThrow().doClick();
            }
        }
    }

    private static <T extends Component> List<T> all(Container container, Class<T> type) {
        List<T> found = new ArrayList<>();
        for (Component component : container.getComponents()) {
            if (type.isInstance(component)) {
                found.add(type.cast(component));
            }
            if (component instanceof Container inner) {
                found.addAll(all(inner, type));
            }
        }
        return found;
    }
}
