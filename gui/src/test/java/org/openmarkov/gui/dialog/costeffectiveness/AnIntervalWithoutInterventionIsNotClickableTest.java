/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.costeffectiveness;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.model.network.CEP;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.StrategyTree;
import org.openmarkov.core.testTags.TestSpeed;

import javax.swing.JComponent;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * In the table of cost-effectiveness intervals, the cell of an interval without intervention neither looks clickable
 * nor opens anything.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The dialog needs a screen")
class AnIntervalWithoutInterventionIsNotClickableTest {

    private static final int INTERVENTION = 4;

    @Test void onlyTheCellWithAnInterventionLooksClickable() throws Exception {
        SwingUtilities.invokeAndWait(() -> assertDoesNotThrow(() -> {
            Variable therapy = new Variable("Therapy", "no", "yes");
            CEP partition = new CEP(new StrategyTree[]{new StrategyTree(therapy, therapy.getStates()[0]), null},
                                    new double[]{0, 1000}, new double[]{8, 9}, new double[]{1000}, 0,
                                    Double.POSITIVE_INFINITY);
            CEPDialog dialog = new CEPDialog(null, partition, new ProbNet());
            try {
                JTable table = dialog.getJTableFromCEP(partition);
                assertEquals("---", table.getValueAt(1, INTERVENTION));

                JComponent with = (JComponent) table.prepareRenderer(table.getCellRenderer(0, INTERVENTION), 0, INTERVENTION);
                JComponent without = (JComponent) table.prepareRenderer(table.getCellRenderer(1, INTERVENTION), 1, INTERVENTION);
                assertNotNull(with.getToolTipText());
                assertNull(without.getToolTipText());
                assertNotEquals(with.getBackground(), without.getBackground());

                click(table, 1);
            } finally {
                dialog.dispose();
            }
        }));
    }

    private static void click(JTable table, int row) {
        Rectangle cell = table.getCellRect(row, INTERVENTION, false);
        table.dispatchEvent(new MouseEvent(table, MouseEvent.MOUSE_CLICKED, 0, 0, (int) cell.getCenterX(),
                                           (int) cell.getCenterY(), 1, false));
    }
}
