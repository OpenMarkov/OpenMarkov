/*
 * Copyright (c) CISIAD, UNED, Spain,  2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.component;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.PartitionedInterval;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.UniformPotential;
import org.openmarkov.gui.configuration.UserPreference;

import java.awt.Rectangle;
import java.awt.event.MouseEvent;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.openmarkov.gui.component.DiscretizeTablePanel.INTERVAL_NAME_COLUMN_INDEX;
import static org.openmarkov.gui.component.DiscretizeTablePanel.LOWER_BOUND_VALUE_COLUMN_INDEX;
import static org.openmarkov.gui.component.DiscretizeTablePanel.UPPER_BOUND_SYMBOL_COLUMN_INDEX;
import static org.openmarkov.gui.component.DiscretizeTablePanel.UPPER_BOUND_VALUE_COLUMN_INDEX;

/**
 * In the table of the intervals of a node, a click on the upper limit of the last interval shows «Insert positive
 * infinity», a click on the lower limit of the first one shows «Insert negative infinity», and each button changes
 * that limit in one step, which can be undone.
 *
 * @author Manuel Arias
 */
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The clicks need a screen")
class TheButtonsOfInfinityAppearOnTheLimitTheyChangeTest {

    private static final String[] COLUMNS = {"Id", "Name", "(", "Low", ",", "High", ")"};
    // The table shows the last state in its first row
    private static final int HIGH = 0;
    private static final int LOW = 2;

    private static boolean ignoreStorage;

    private final Variable variable =
            new Variable("D", new State[]{new State("low"), new State("medium"), new State("high")},
                         new PartitionedInterval(new double[]{0, 10, 20, 30}, new boolean[]{false, false, false, true}),
                         0.1);
    private final ProbNet net = new ProbNet();
    private final DiscretizeTablePanel panel;

    @BeforeAll static void leaveThePreferencesAlone() {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
    }

    @AfterAll static void restoreThePreferences() {
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    TheButtonsOfInfinityAppearOnTheLimitTheyChangeTest() {
        Node node = net.addNode(variable, NodeType.CHANCE);
        node.setPotential(new UniformPotential(PotentialRole.CONDITIONAL_PROBABILITY, variable));
        net.getPNESupport().setWithUndo(true);
        panel = new DiscretizeTablePanel(COLUMNS, node);
        panel.setDataFromPartitionedInterval(variable.getPartitionedInterval(), variable.getStates());
        panel.setSize(700, 300);
    }

    @Test void theUpperLimitOfTheLastIntervalBecomesPlusInfinity() {
        assertFalse(panel.getPositiveInfinityButton().isVisible());

        click(panel, HIGH, UPPER_BOUND_VALUE_COLUMN_INDEX);
        assertEquals("+", offered());
        panel.getPositiveInfinityButton().doClick();

        assertArrayEquals(new double[]{0, 10, 20, Double.POSITIVE_INFINITY}, limits());
        assertFalse(variable.getPartitionedInterval().getBelongsToLeftSide(3));
        assertEquals("+∞", panel.getValuesTable().getValueAt(HIGH, UPPER_BOUND_VALUE_COLUMN_INDEX, null));
        assertEquals("", offered());
        net.getPNESupport().undo();
        assertArrayEquals(new double[]{0, 10, 20, 30}, limits());
        assertFalse(net.getPNESupport().getCanUndo());
    }

    @Test void theLowerLimitOfTheFirstIntervalBecomesMinusInfinity() {
        click(panel, LOW, LOWER_BOUND_VALUE_COLUMN_INDEX);
        assertEquals("-", offered());
        panel.getNegativeInfinityButton().doClick();

        assertArrayEquals(new double[]{Double.NEGATIVE_INFINITY, 10, 20, 30}, limits());
        assertFalse(variable.getPartitionedInterval().isLeftClosed());
        assertEquals("-∞", panel.getValuesTable().getValueAt(LOW, LOWER_BOUND_VALUE_COLUMN_INDEX, null));
    }

    @Test void aClickAnywhereElseOffersNoInfinity() {
        for (int[] cell : new int[][]{{HIGH, LOWER_BOUND_VALUE_COLUMN_INDEX}, {LOW, UPPER_BOUND_VALUE_COLUMN_INDEX},
                {HIGH, UPPER_BOUND_SYMBOL_COLUMN_INDEX}, {HIGH, INTERVAL_NAME_COLUMN_INDEX}}) {
            click(panel, HIGH, UPPER_BOUND_VALUE_COLUMN_INDEX);
            click(panel, cell[0], cell[1]);
            assertEquals("", offered(), "row " + cell[0] + ", column " + cell[1]);
        }
    }

    @Test void withTheIntervalsInDecreasingOrderTheFirstRowIsTheLowestInterval() {
        panel.setUpMonotony(false);

        click(panel, 0, LOWER_BOUND_VALUE_COLUMN_INDEX);
        assertEquals("-", offered());
        click(panel, 2, UPPER_BOUND_VALUE_COLUMN_INDEX);
        assertEquals("+", offered());
    }

    private double[] limits() {
        return variable.getPartitionedInterval().getLimits();
    }

    /** The signs of the infinities whose buttons can be pressed. */
    private String offered() {
        return (panel.getPositiveInfinityButton().isVisible() && panel.getPositiveInfinityButton().isEnabled() ? "+" : "")
                + (panel.getNegativeInfinityButton().isVisible() && panel.getNegativeInfinityButton().isEnabled() ? "-" : "");
    }

    /** Presses, releases and clicks the left button on the cell; the first column is in the table of fixed columns. */
    static void click(DiscretizeTablePanel panel, int row, int column) {
        panel.getValuesTable().onScrollableTable(table -> {
            table.setSize(table.getPreferredSize());
            table.doLayout();
            Rectangle cell = table.getCellRect(row, column - 1, true);
            for (int id : new int[]{MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED, MouseEvent.MOUSE_CLICKED}) {
                table.dispatchEvent(new MouseEvent(table, id, System.currentTimeMillis(), 0, (int) cell.getCenterX(),
                                                   (int) cell.getCenterY(), 1, false, MouseEvent.BUTTON1));
            }
        });
    }
}
