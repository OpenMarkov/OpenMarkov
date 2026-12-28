/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.component;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.PartitionedInterval;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.action.PartitionedIntervalEdit;
import org.openmarkov.java.swing.ComponentUtilities;

import javax.swing.JButton;
import javax.swing.SwingUtilities;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * In a temporal network, a change in the domain of a variable is made in all its cycles: a limit written in the table
 * of «Domain», a limit that becomes infinite and a state that is added. Other variables keep their domain.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheDomainOfAVariableIsTheSameInEveryCycleTest {

    /** The columns of the table of «Domain»: key, name, symbol, lower limit, separator, upper limit and symbol. */
    private static final String[] COLUMNS = {"Id", "Name", "(", "Low", ",", "High", ")"};
    private static final int LOWER_LIMIT = 3;
    private static final int UPPER_LIMIT = 5;

    private ProbNet network;

    @BeforeEach void aTemporalNetwork() {
        network = new ProbNet(MIDType.getUniqueInstance());
        network.getPNESupport().setWithUndo(true);
    }

    @Test void aLimitWritten() throws Exception {
        Node first = numeric("Age [0]");
        Node second = numeric("Age [1]");
        Node another = numeric("Weight [1]");
        Node atemporal = numeric("Age");

        write(tableOf(first), 90.0, 0, UPPER_LIMIT);

        assertLimits(first, 40, 90);
        assertLimits(second, 40, 90);
        assertLimits(another, 40, 100);
        assertLimits(atemporal, 40, 100);
    }

    @Test void aLimitWrittenInTheLastCycle() throws Exception {
        Node first = numeric("Age [0]");
        Node second = numeric("Age [1]");

        write(tableOf(second), 50.0, 0, LOWER_LIMIT);

        assertLimits(first, 50, 100);
        assertLimits(second, 50, 100);
    }

    @Test void aLimitOfAnInterval() throws Exception {
        Node first = discretized("Age [0]");
        Node second = discretized("Age [1]");

        write(tableOf(first), 60.0, 0, LOWER_LIMIT);

        assertLimits(first, 40, 60, 100);
        assertLimits(second, 40, 60, 100);
    }

    @Test void aLimitThatBecomesInfinite() throws Exception {
        Node first = numeric("Age [0]");
        Node second = numeric("Age [1]");
        DiscretizeTablePanel table = tableOf(first);

        SwingUtilities.invokeAndWait(() -> {
            table.getPositiveInfinityButton().setEnabled(true);
            table.getPositiveInfinityButton().doClick();
        });

        assertLimits(first, 40, Double.POSITIVE_INFINITY);
        assertLimits(second, 40, Double.POSITIVE_INFINITY);
    }

    @Test void undoingTheChangeUndoesItInAllOfThem() throws Exception {
        Node first = numeric("Age [0]");
        Node second = numeric("Age [1]");
        new PartitionedIntervalEdit(first, new PartitionedInterval(false, 40, 90, true)).executeEdit();
        assertLimits(second, 40, 90);

        network.getPNESupport().undo();

        assertLimits(first, 40, 100);
        assertLimits(second, 40, 100);
    }

    @Test void anIntervalWithAnotherNumberOfPartsIsLeftAsItIs() throws Exception {
        Node first = numeric("Age [0]");
        Node second = discretized("Age [1]");

        new PartitionedIntervalEdit(first, new PartitionedInterval(false, 40, 90, true)).executeEdit();

        assertLimits(second, 40, 70, 100);
    }

    @Test void aStateAdded() throws Exception {
        Node first = network.addNode(new Variable("State [0]", "a", "b"), NodeType.CHANCE);
        Node second = network.addNode(new Variable("State [1]", "a", "b"), NodeType.CHANCE);
        DiscretizeTablePanel table = tableOf(first);
        table.setData(new Object[][]{{"b"}, {"a"}});

        JButton add = ComponentUtilities.findComponent(table, JButton.class,
                                                       button -> "KeyTablePanel.addValueButton".equals(button.getName()));

        SwingUtilities.invokeAndWait(add::doClick);

        assertEquals(3, first.getVariable().getNumStates());
        assertEquals(names(first), names(second));
    }

    private Node numeric(String name) {
        return network.addNode(new Variable(name, false, 40, 100, true, 0.01), NodeType.CHANCE);
    }

    private Node discretized(String name) {
        return network.addNode(new Variable(name, new State[]{new State("young"), new State("old")},
                                            new PartitionedInterval(new double[]{40, 70, 100},
                                                                    new boolean[]{true, true, true}), 0.01),
                               NodeType.CHANCE);
    }

    private static DiscretizeTablePanel tableOf(Node node) {
        DiscretizeTablePanel table = new DiscretizeTablePanel(COLUMNS, node);
        if (node.getVariable().getPartitionedInterval() != null) {
            table.setDataFromPartitionedInterval(node.getVariable().getPartitionedInterval(),
                                                 node.getVariable().getStates());
        }
        return table;
    }

    private static void write(DiscretizeTablePanel table, double limit, int row, int column) throws Exception {
        SwingUtilities.invokeAndWait(() -> table.getValuesTable().getModel().setValueAt(limit, row, column));
    }

    private static void assertLimits(Node node, double... limits) {
        assertArrayEquals(limits, node.getVariable().getPartitionedInterval().getLimits(), node.getName());
    }

    private static List<String> names(Node node) {
        return Arrays.stream(node.getVariable().getStates()).map(State::getName).toList();
    }
}
