/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.component;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.UniformPotential;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * In the Domain tab of the properties of a node, a limit typed as a text that is not a number leaves the domain and
 * the cell as they were and warns the user, instead of ending in an unexpected error.
 *
 * @author Manuel Arias
 */
class ALimitThatIsNotANumberIsRefusedWithAWarningTest {

    private static final String[] COLUMNS = {"Id", "Name", "(", "Low", ",", "High", ")"};
    private static final int UPPER_LIMIT_COLUMN = 5;

    private Variable variable;
    private WatchedPanel panel;

    /** The panel under test, with the warning dialog silenced and counted. */
    private static final class WatchedPanel extends DiscretizeTablePanel {
        private int warnings;
        private String typed;

        private WatchedPanel(Node node) {
            super(COLUMNS, node);
        }

        @Override protected void warnLimitNotANumber(String typed) {
            warnings++;
            this.typed = typed;
        }
    }

    @BeforeEach
    void setUp() {
        ProbNet net = new ProbNet();
        variable = new Variable("N", true, 0, 100, true, 0.1);
        Node node = net.addNode(variable, NodeType.CHANCE);
        node.setPotential(new UniformPotential(PotentialRole.CONDITIONAL_PROBABILITY, variable));
        panel = new WatchedPanel(node);
        panel.setDataFromPartitionedInterval(variable.getPartitionedInterval(), variable.getStates());
    }

    @ParameterizedTest
    @ValueSource(strings = {"36,5", "abc", "NaN"})
    void aTextThatIsNotANumberLeavesTheLimitAndWarns(String text) {
        assertDoesNotThrow(() -> panel.getValuesTable().getModel().setValueAt(text, 0, UPPER_LIMIT_COLUMN));
        assertArrayEquals(new double[] {0, 100}, variable.getPartitionedInterval().getLimits());
        assertEquals("100.0", panel.getValuesTable().getModel().getValueAt(0, UPPER_LIMIT_COLUMN),
                     "the cell must show the limit the variable still has");
        assertEquals(1, panel.warnings, "the user must be told why the limit was not changed");
        assertEquals(text, panel.typed);
    }

    @Test
    void aNumberChangesTheLimitWithoutWarning() {
        panel.getValuesTable().getModel().setValueAt("36.5", 0, UPPER_LIMIT_COLUMN);
        assertArrayEquals(new double[] {0, 36.5}, variable.getPartitionedInterval().getLimits());
        assertEquals(0, panel.warnings);
    }
}
