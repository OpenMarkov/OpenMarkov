/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.node;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.modelUncertainty.BetaFunction;
import org.openmarkov.core.model.network.modelUncertainty.ComplementFunction;
import org.openmarkov.core.model.network.modelUncertainty.UncertainValue;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UncertainTablePotential;
import org.openmarkov.core.testTags.TestSpeed;

import javax.swing.JFrame;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In the uncertainty dialog, the name of a complement cannot be written: a row that becomes a complement loses its
 * name, and one that a file brings with a name keeps it.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AComplementHasNoNameInTheUncertaintyDialogTest {

    private static final int DISTRIBUTION = 1;
    private static final int NAME = 3;
    /** The rows go from the last state to the first. */
    private static final int BETA_ROW = 0;
    private static final int COMPLEMENT_ROW = 1;

    @DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The dialog needs a screen")
    @Test void onlyTheNameOfAParameterCanBeWritten() throws Exception {
        inTheDialog(table -> {
            assertTrue(table.isCellEditable(BETA_ROW, NAME));
            assertFalse(table.isCellEditable(COMPLEMENT_ROW, NAME));
            assertTrue(table.isCellEditable(COMPLEMENT_ROW, DISTRIBUTION));
            assertEquals("no disease", table.getValueAt(COMPLEMENT_ROW, NAME));
        });
    }

    @DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The dialog needs a screen")
    @Test void aRowThatBecomesAComplementLosesItsName() throws Exception {
        inTheDialog(table -> {
            assertEquals("prevalence", table.getValueAt(BETA_ROW, NAME));
            table.setRowSelectionInterval(BETA_ROW, BETA_ROW);
            SwingUtilities.invokeLater(AComplementHasNoNameInTheUncertaintyDialogTest::acceptTheParameters);

            table.setValueAt("Complement", BETA_ROW, DISTRIBUTION);

            assertEquals("Complement", table.getValueAt(BETA_ROW, DISTRIBUTION));
            assertNull(table.getValueAt(BETA_ROW, NAME));
        });
    }

    @Test void theNameOfAComplementIsNotThatOfAParameter() {
        UncertainValue complement = new UncertainValue(new ComplementFunction(1), "prevalence");
        UncertainValue beta = new UncertainValue(new BetaFunction(14, 86), "prevalence");

        assertNull(UncertainValuesDialog.repeatedName(List.of(complement, beta), Map.of()));
        assertFalse(complement.isNamedParameter());
        assertTrue(beta.isNamedParameter());
    }

    /** Presses OK in the dialog that asks for the parameters of the distribution just chosen. */
    private static void acceptTheParameters() {
        for (Window window : Window.getWindows()) {
            if (window instanceof DistributionParameterDialog parameters && parameters.isVisible()) {
                parameters.getOKButton().doClick();
            }
        }
    }

    /** Does {@code check} with the table of the dialog for a column with a beta and a complement, both with a name. */
    private static void inTheDialog(Consumer<JTable> check) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JFrame owner = new JFrame();
            try {
                TablePotential potential = new UncertainTablePotential(List.of(new Variable("Disease", "absent", "present")),
                                                                       PotentialRole.CONDITIONAL_PROBABILITY);
                potential.setValues(new double[]{0.86, 0.14});
                potential.setUncertainValues(new UncertainValue[]{
                        new UncertainValue(new ComplementFunction(1), "no disease"),
                        new UncertainValue(new BetaFunction(14, 86), "prevalence")});
                UncertainValuesDialog dialog = new UncertainValuesDialog(owner, new EvidenceCase(), potential);
                check.accept(table(dialog));
                dialog.dispose();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            } finally {
                owner.dispose();
            }
        });
    }

    private static JTable table(Container container) {
        for (Component child : container.getComponents()) {
            if (child instanceof JTable table) {
                return table;
            }
            if (child instanceof Container inner && table(inner) instanceof JTable table) {
                return table;
            }
        }
        return null;
    }
}
