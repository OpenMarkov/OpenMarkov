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
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.DistributionTablePotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.TransitionTablePotential;
import org.openmarkov.core.model.network.type.DESNetworkType;
import org.openmarkov.core.testTags.TestSpeed;

import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In the tables of an event and of a node that changes with an event, the number written goes to the relation and is
 * shown, what is not a finite number is refused, and the rows of the states of the parents cannot be edited.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The tables need a screen")
class TheTablesOfARelationOfEventsShowWhatIsWrittenTest {

    private final Variable sex = new Variable("Sex", "male", "female");
    private final Variable onset = new Variable("Onset", "no", "yes");
    private final Variable ill = new Variable("Ill", "no", "yes");
    private final TransitionTablePotential becomingIll;
    private final DistributionTablePotential timeToOnset;
    private final ProbNet net = new ProbNet(DESNetworkType.getUniqueInstance());

    TheTablesOfARelationOfEventsShowWhatIsWrittenTest() {
        onset.setVariableType(VariableType.EVENT);
        Node sexNode = net.addNode(sex, NodeType.CHANCE);
        Node onsetNode = net.addNode(onset, NodeType.EVENT);
        Node illNode = net.addNode(ill, NodeType.CHANCE);
        net.addLink(sexNode, onsetNode, true);
        net.addLink(onsetNode, illNode, true);
        sexNode.setPotential(new TablePotential(List.of(sex), PotentialRole.CONDITIONAL_PROBABILITY,
                                                new double[]{0.5, 0.5}));
        timeToOnset = new DistributionTablePotential(new ArrayList<>(List.of(onset, sex)),
                                                     PotentialRole.CONDITIONAL_PROBABILITY, "Exact", "Nu");
        timeToOnset.getTableWithEvents().setValues(new double[]{2, 5});
        onsetNode.setPotential(timeToOnset);
        becomingIll = new TransitionTablePotential(new ArrayList<>(List.of(ill, onset)),
                                                   PotentialRole.CONDITIONAL_PROBABILITY);
        becomingIll.setValues(new double[]{0, 1});
        illNode.setPotential(becomingIll);
    }

    @Test void aProbabilityOfATransitionIsWrittenAndTheOthersAreAdjusted() throws Exception {
        JTable table = tableOf(ill);

        assertTrue(write(table, 1, 0, "0.3"));

        assertArrayEquals(new double[]{0.7, 0.3}, becomingIll.getTablePotential().getValues(), 1e-12);
        assertEquals(List.of(0.3, 0.7), List.of(table.getValueAt(1, 0), table.getValueAt(2, 0)));
        assertFalse(write(table, 0, 0, "7"));
    }

    @Test void aParameterOfAnEventIsWritten() throws Exception {
        JTable table = tableOf(onset);

        assertTrue(write(table, 1, 1, "2*3"));

        assertArrayEquals(new double[]{2, 6}, parameters());
        assertEquals(6.0, table.getValueAt(1, 1));
        assertFalse(write(table, 0, 1, "7"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"'abc'", "abc", "1/0", "sqrt(-1)", "Infinity", "NaN"})
    void whatIsNotAFiniteNumberIsRefused(String written) throws Exception {
        JTable time = tableOf(onset);
        JTable transition = tableOf(ill);

        assertThrows(UnrecoverableException.class, () -> write(time, 1, 1, written));
        assertThrows(UnrecoverableException.class, () -> write(transition, 1, 0, written));

        assertArrayEquals(new double[]{2, 5}, parameters());
        assertEquals(5.0, time.getValueAt(1, 1));
        assertArrayEquals(new double[]{0, 1}, becomingIll.getTablePotential().getValues());
    }

    @ParameterizedTest
    @ValueSource(strings = {"{Age}*2", "Age", "7"})
    void aFormulaIsWrittenInTheTableOfARelationWithANumericParent(String formula) throws Exception {
        Variable age = new Variable("Age");
        net.addNode(age, NodeType.CHANCE);
        net.addLink(net.getNode(age), net.getNode(onset), true);
        DistributionTablePotential timeByAge = new DistributionTablePotential(
                new ArrayList<>(List.of(onset, sex, age)), PotentialRole.CONDITIONAL_PROBABILITY, "Exact", "Nu");
        net.getNode(onset).setPotential(timeByAge);
        JTable table = tableOf(onset);

        assertTrue(write(table, 1, 1, formula));

        assertEquals(formula, timeByAge.getTableWithEvents().getTableWithFunctions().getFunctionValues()[1]);
        assertEquals(formula, table.getValueAt(1, 1));
    }

    private double[] parameters() {
        return timeToOnset.getTableWithEvents().getTablePotential().getValues();
    }

    /** The visible table with the columns of values of the relation of {@code variable}. */
    private JTable tableOf(Variable variable) throws Exception {
        List<JTable> tables = new ArrayList<>();
        SwingUtilities.invokeAndWait(() -> {
            Node node = net.getNode(variable);
            TableWithEventsPanel panel = variable == onset
                    ? new DistributionTablePotentialPanel(node).getTableWithEventsPanel()
                    : new TransitionTablePotentialPanel(node);
            panel.getEventValuesTable().onTables(tables::add);
        });
        return tables.getLast();
    }

    /** Writes in a cell and presses Enter; returns false if the cell cannot be edited. */
    private static boolean write(JTable table, int row, int column, String text) throws Exception {
        boolean[] edited = new boolean[1];
        AtomicReference<RuntimeException> refusal = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            edited[0] = table.editCellAt(row, column);
            if (edited[0]) {
                ((JTextComponent) table.getEditorComponent()).setText(text);
                try {
                    table.getCellEditor().stopCellEditing();
                } catch (RuntimeException e) {
                    refusal.set(e);
                }
            }
        });
        if (refusal.get() != null) {
            throw refusal.get();
        }
        return edited[0];
    }
}
