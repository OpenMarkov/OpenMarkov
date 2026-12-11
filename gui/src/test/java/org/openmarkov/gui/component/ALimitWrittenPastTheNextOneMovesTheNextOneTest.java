/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.component;

import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.PartitionedInterval;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.UniformPotential;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

/**
 * In the Domain tab of the properties of a node, a limit written past the next one, or before the previous one, moves
 * that one aside, so the limits of the variable stay in order.
 *
 * @author Manuel Arias
 */
class ALimitWrittenPastTheNextOneMovesTheNextOneTest {

    private static final String[] COLUMNS = {"Id", "Name", "(", "Low", ",", "High", ")"};
    private static final int LOWER_LIMIT_COLUMN = 3;
    private static final int UPPER_LIMIT_COLUMN = 5;
    // The table shows the last state in its first row.
    private static final int HIGH = 0;
    private static final int MEDIUM = 1;

    /** Low from 0 to 10, medium from 10 to 20 and high from 20 to 30, each one closed on its left. */
    private static Variable discretized() {
        return new Variable("D", new State[] {new State("low"), new State("medium"), new State("high")},
                            new PartitionedInterval(new double[] {0, 10, 20, 30},
                                                    new boolean[] {false, false, false, true}), 0.1);
    }

    private static double[] limitsAfterWriting(Variable variable, int row, int column, String text) {
        ProbNet net = new ProbNet();
        Node node = net.addNode(variable, NodeType.CHANCE);
        node.setPotential(new UniformPotential(PotentialRole.CONDITIONAL_PROBABILITY, variable));
        DiscretizeTablePanel panel = new DiscretizeTablePanel(COLUMNS, node);
        panel.setDataFromPartitionedInterval(variable.getPartitionedInterval(), variable.getStates());
        panel.getValuesTable().getModel().setValueAt(text, row, column);
        return variable.getPartitionedInterval().getLimits();
    }

    @Test
    void anUpperLimitPastTheNextOneMovesIt() {
        assertArrayEquals(new double[] {0, 10, 40, 40},
                          limitsAfterWriting(discretized(), MEDIUM, UPPER_LIMIT_COLUMN, "40"));
    }

    @Test
    void aLowerLimitBeforeThePreviousOneMovesIt() {
        assertArrayEquals(new double[] {0, 4.9, 5, 30},
                          limitsAfterWriting(discretized(), HIGH, LOWER_LIMIT_COLUMN, "5"));
    }

    @Test
    void aLowerLimitBeforeTheFirstOneTakesTheFirstOneToMinusInfinity() {
        assertArrayEquals(new double[] {Double.NEGATIVE_INFINITY, -3, 20, 30},
                          limitsAfterWriting(discretized(), MEDIUM, LOWER_LIMIT_COLUMN, "-3"));
    }

    @Test
    void theUpperLimitOfANumericVariableBelowItsLowerLimitMovesIt() {
        Variable numeric = new Variable("N", true, 0, 100, true, 0.1);
        assertArrayEquals(new double[] {-5, -5}, limitsAfterWriting(numeric, 0, UPPER_LIMIT_COLUMN, "-5"));
    }

    @Test
    void theLowerLimitOfANumericVariableAboveItsUpperLimitMovesIt() {
        Variable numeric = new Variable("N", true, 0, 100, true, 0.1);
        assertArrayEquals(new double[] {200, 200}, limitsAfterWriting(numeric, 0, LOWER_LIMIT_COLUMN, "200"));
    }
}
