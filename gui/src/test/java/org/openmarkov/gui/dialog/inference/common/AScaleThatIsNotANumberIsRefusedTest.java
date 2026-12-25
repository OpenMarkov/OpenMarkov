/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.inference.common;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.inference.MulticriteriaOptions;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.java.swing.ComponentUtilities;

import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * In the table of the criteria, a scale or a discount that is not a finite number is refused with a message that names
 * the column, and the criterion keeps the one it had.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The dialog needs a screen")
class AScaleThatIsNotANumberIsRefusedTest {

    private InferenceOptionsDialog dialog;
    private JTable table;

    @BeforeEach void openTheOptionsOfATemporalNetworkWithTwoCriteria() throws Exception {
        ProbNet network = new ProbNet(MIDType.getUniqueInstance());
        network.setDecisionCriteria(List.of(new Criterion("Cost", "€"), new Criterion("Effectiveness", "QALY")));
        network.addNode(new Variable("My utility node"), NodeType.UTILITY);
        SwingUtilities.invokeAndWait(() -> {
            dialog = new InferenceOptionsDialog(network, null, MulticriteriaOptions.Type.COST_EFFECTIVENESS);
            table = ComponentUtilities.findComponent(dialog, JTable.class, _ -> true);
        });
    }

    @AfterEach void closeTheDialog() throws Exception {
        SwingUtilities.invokeAndWait(dialog::dispose);
    }

    @ParameterizedTest(name = "«{0}»")
    @ValueSource(strings = {"1,5", "NaN", "Infinity", "abc", ""})
    void theOldNumberIsKept(String written) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            assertRefused(written, InferenceOptionsDialog.CE_SCALE_COLUMN, "Scale");
            assertRefused(written, InferenceOptionsDialog.CE_DISCOUNT_COLUMN, "Discount");
        });
    }

    @Test void aNumberIsTaken() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            table.setValueAt("1.5", 1, InferenceOptionsDialog.CE_SCALE_COLUMN);
            assertEquals("1.5", table.getValueAt(1, InferenceOptionsDialog.CE_SCALE_COLUMN).toString());
        });
    }

    private void assertRefused(String written, int column, String name) {
        Object before = table.getValueAt(1, column);

        var thrown = assertThrows(UnrecoverableException.class, () -> table.setValueAt(written, 1, column));

        assertEquals("Argument " + name + " (" + written + ") is invalid because it must be a number, such as 0.5.",
                     assertInstanceOf(InvalidArgumentException.class, thrown.getCause()).getExceptionMessage());
        assertEquals(before, table.getValueAt(1, column));
    }
}
