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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.modelUncertainty.ComplementFunction;
import org.openmarkov.core.model.network.modelUncertainty.ExactFunction;
import org.openmarkov.core.model.network.modelUncertainty.UncertainValue;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UncertainTablePotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;

import javax.swing.JComponent;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.border.LineBorder;
import javax.swing.text.JTextComponent;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.event.FocusEvent;
import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In the table of a relation, a value that is not valid is refused once, with a message, and its cell stays open and
 * marked, with and without parents. The cells that cannot be edited do not open an editor, and those of a column can be
 * edited again as soon as its uncertainty is removed.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The tables need a screen")
class TheTableOfARelationSaysOnceWhatIsWrongTest {

    private final Variable smoker = new Variable("Smoker", "no", "yes");
    private final Variable cough = new Variable("Cough", "no", "yes");
    private final ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
    private final Node smokerNode = net.addNode(smoker, NodeType.CHANCE);
    private final Node coughNode = net.addNode(cough, NodeType.CHANCE);
    private final TablePotential ofCough = new TablePotential(List.of(cough, smoker), PotentialRole.CONDITIONAL_PROBABILITY,
                                                              new double[]{0.9, 0.1, 0.6, 0.4});
    private TablePotentialPanel panel;
    private JTable values;

    TheTableOfARelationSaysOnceWhatIsWrongTest() {
        net.addLink(smokerNode, coughNode, true);
        smokerNode.setPotential(new TablePotential(List.of(smoker), PotentialRole.CONDITIONAL_PROBABILITY,
                                                   new double[]{0.7, 0.3}));
        coughNode.setPotential(ofCough);
    }

    @ParameterizedTest
    @CsvSource({"abc,It was expecting a number", "NaN,It was expecting a number", "Infinity,It was expecting a number",
            "-1,It was expecting a positive number"})
    void whatIsNotValidIsToldOnceAndTheCellStaysOpen(String written, String message) throws Exception {
        for (Node node : List.of(smokerNode, coughNode)) {
            open(node);
            int row = values.getRowCount() - 1;
            Object before = values.getValueAt(row, 0);
            double[] numbers = ((TablePotential) node.getPotential()).getValues().clone();

            Color colorOfTheEditor = onTheScreen(() -> {
                values.editCellAt(row, 0);
                return colorOfTheBorder();
            });
            String refusal = onTheScreen(() -> refusalOf(() -> write(written)));

            assertTrue(refusal.startsWith(message), refusal);
            assertTrue(values.isEditing());
            assertEquals(Color.RED, onTheScreen(this::colorOfTheBorder));
            assertNull(onTheScreen(() -> refusalOf(this::loseTheFocus)), "the message takes the focus from the cell");
            assertTrue(values.isEditing());
            assertEquals(before, values.getValueAt(row, 0));
            assertArrayEquals(numbers, ((TablePotential) node.getPotential()).getValues());

            assertNull(onTheScreen(() -> refusalOf(() -> write("0.25"))));
            assertFalse(values.isEditing());
            assertEquals(0.25, values.getValueAt(row, 0));
            assertEquals(colorOfTheEditor, onTheScreen(() -> {
                values.editCellAt(row, 0);
                return colorOfTheBorder();
            }));
            onTheScreen(() -> {
                values.removeEditor();
                return null;
            });
        }
    }

    @Test void anotherWrongValueIsToldWhenTheCellLosesTheFocus() throws Exception {
        open(coughNode);
        onTheScreen(() -> values.editCellAt(1, 0));
        onTheScreen(() -> refusalOf(() -> write("abc")));

        String refusal = onTheScreen(() -> refusalOf(() -> {
            ((JTextComponent) values.getEditorComponent()).setText("abcd");
            loseTheFocus();
        }));

        assertTrue(refusal.contains("abcd"), refusal);
    }

    @Test void theCellsOfAColumnCanBeEditedWhenItsUncertaintyIsRemoved() throws Exception {
        UncertainTablePotential uncertain = new UncertainTablePotential(ofCough.getVariables(),
                PotentialRole.CONDITIONAL_PROBABILITY, ofCough.getValues());
        uncertain.setUncertainValues(new UncertainValue[]{null, null, new UncertainValue(new ComplementFunction(1)),
                new UncertainValue(new ExactFunction(0.4))});
        coughNode.setPotential(uncertain);
        open(coughNode);
        assertEquals(List.of(true, true, false, false), cellsThatOpenAnEditor());

        onTheScreen(() -> {
            panel.selectedColumn = 2;
            try {
                panel.removeUncertainty();
            } catch (Exception failure) {
                throw new IllegalStateException(failure);
            }
            return null;
        });

        assertEquals(List.of(true, true, true, true), cellsThatOpenAnEditor());
    }

    @Test void nothingIsShownAboveTheTable() throws Exception {
        open(coughNode);

        assertNull(((BorderLayout) panel.getLayout()).getLayoutComponent(BorderLayout.NORTH));
    }

    private void open(Node node) throws Exception {
        onTheScreen(() -> {
            try {
                panel = new TablePotentialPanel(node, null);
            } catch (Exception failure) {
                throw new IllegalStateException(failure);
            }
            panel.setReadOnly(false);
            panel.getValuesTable().onScrollableTable(table -> values = table);
            return null;
        });
    }

    /** Whether each cell of the numbers opens an editor, column by column. */
    private List<Boolean> cellsThatOpenAnEditor() throws Exception {
        return onTheScreen(() -> List.of(opensAnEditor(1, 0), opensAnEditor(2, 0), opensAnEditor(1, 1), opensAnEditor(2, 1)));
    }

    private boolean opensAnEditor(int row, int column) {
        boolean isOpen = values.editCellAt(row, column);
        values.removeEditor();
        return isOpen;
    }

    private Color colorOfTheBorder() {
        return ((LineBorder) ((JComponent) values.getEditorComponent()).getBorder()).getLineColor();
    }

    private void write(String text) {
        ((JTextComponent) values.getEditorComponent()).setText(text);
        values.getCellEditor().stopCellEditing();
    }

    private void loseTheFocus() {
        FocusEvent lost = new FocusEvent(values.getEditorComponent(), FocusEvent.FOCUS_LOST);
        for (var listener : values.getEditorComponent().getFocusListeners()) {
            listener.focusLost(lost);
        }
    }

    /** Returns the message of the exception that the action throws, or null if it throws none. */
    private static String refusalOf(Runnable action) {
        try {
            action.run();
            return null;
        } catch (RuntimeException refusal) {
            return ((OpenMarkovException) refusal.getCause()).getExceptionMessage();
        }
    }

    private static <T> T onTheScreen(Supplier<T> action) throws Exception {
        Object[] result = new Object[1];
        SwingUtilities.invokeAndWait(() -> result[0] = action.get());
        @SuppressWarnings("unchecked") T value = (T) result[0];
        return value;
    }
}
