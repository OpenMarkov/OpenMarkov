/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.component;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.PartitionedInterval;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.UniformPotential;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.dialog.common.KeyTable;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In the Domain tab of the properties of a node, the comma between the two limits of an interval is not a cell the
 * user can write in; the name, the symbols and the limits are.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheCommaBetweenTheLimitsCannotBeWrittenTest {

    private static final String[] COLUMNS = {"Id", "Name", "(", "Low", ",", "High", ")"};
    private static final int SEPARATOR_COLUMN = 4;
    // The table shows the last state in its first row.
    private static final int HIGH = 0;

    private KeyTable table;

    @BeforeEach
    void setUp() {
        Variable variable = new Variable("D", new State[] {new State("low"), new State("medium"), new State("high")},
                                         new PartitionedInterval(new double[] {0, 10, 20, 30},
                                                                 new boolean[] {false, false, false, true}), 0.1);
        ProbNet net = new ProbNet();
        Node node = net.addNode(variable, NodeType.CHANCE);
        node.setPotential(new UniformPotential(PotentialRole.CONDITIONAL_PROBABILITY, variable));
        DiscretizeTablePanel panel = new DiscretizeTablePanel(COLUMNS, node);
        panel.setDataFromPartitionedInterval(variable.getPartitionedInterval(), variable.getStates());
        table = panel.getValuesTable();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2})
    void theCommaOpensNoEditor(int row) {
        assertFalse(table.editCellAt(row, SEPARATOR_COLUMN, table.getModel()));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 5, 6})
    void theNameTheSymbolsAndTheLimitsOpenAnEditor(int column) {
        assertTrue(table.editCellAt(HIGH, column, table.getModel()));
    }
}
