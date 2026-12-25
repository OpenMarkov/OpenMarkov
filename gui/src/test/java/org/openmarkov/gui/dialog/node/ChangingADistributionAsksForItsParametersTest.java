/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.node;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.condition.DisabledIf;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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
import java.awt.TextField;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * In the uncertainty dialog, choosing another distribution for a row asks for its parameters, also when another row
 * already has that distribution, and cancelling leaves the row as it was.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The dialog needs a screen")
class ChangingADistributionAsksForItsParametersTest {

    private static final int DISTRIBUTION = 1;
    private static final int PARAMETERS = 2;

    /** The rows are: present, a beta; absent, a complement. */
    @ParameterizedTest @CsvSource({"1, Beta, 2.0 3.0", "0, Complement, 2.0", "0, Triangular, 2.0 3.0 4.0"})
    void theParametersWrittenAreThoseOfTheRow(int row, String distribution, String parameters) throws Exception {
        List<List<Object>> rows = rowsAfterChoosing(row, distribution, true);

        assertEquals(distribution, rows.get(row).get(DISTRIBUTION));
        assertEquals(parameters, rows.get(row).get(PARAMETERS).toString().trim());
    }

    @ParameterizedTest @CsvSource({"0, Complement", "0, Triangular", "1, Beta", "1, Triangular"})
    void cancellingLeavesTheRowsAsTheyWere(int row, String distribution) throws Exception {
        List<List<Object>> rows = rowsAfterChoosing(row, distribution, false);

        assertEquals(List.of(List.of("present", "Beta", "14.0 86.0", "prevalence"),
                             List.of("absent", "Complement", "1.0", "no disease")), rows);
    }

    /**
     * The rows of the dialog after choosing {@code distribution} in {@code row}, with 2, 3, 4... as its parameters if
     * {@code accept}, or cancelling them.
     */
    private static List<List<Object>> rowsAfterChoosing(int row, String distribution, boolean accept) throws Exception {
        List<List<Object>> rows = new ArrayList<>();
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
                JTable table = componentsOf(dialog, JTable.class).getFirst();
                table.setRowSelectionInterval(row, row);
                SwingUtilities.invokeLater(() -> answerTheParameters(accept));
                table.setValueAt(distribution, row, DISTRIBUTION);
                for (int i = 0; i < table.getRowCount(); i++) {
                    int ofTheTable = i;
                    rows.add(IntStream.range(0, table.getColumnCount())
                                      .mapToObj(column -> table.getValueAt(ofTheTable, column)).toList());
                }
                dialog.dispose();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            } finally {
                owner.dispose();
            }
        });
        return rows;
    }

    private static void answerTheParameters(boolean accept) {
        for (Window window : Window.getWindows()) {
            if (window instanceof DistributionParameterDialog parameters && parameters.isVisible()) {
                int value = 2;
                for (TextField field : componentsOf(parameters, TextField.class)) {
                    field.setText(String.valueOf(value++));
                }
                (accept ? parameters.getOKButton() : parameters.getCancelButton()).doClick();
            }
        }
    }

    private static <T extends Component> List<T> componentsOf(Container container, Class<T> type) {
        List<T> found = new ArrayList<>();
        for (Component child : container.getComponents()) {
            if (type.isInstance(child)) {
                found.add(type.cast(child));
            } else if (child instanceof Container inner) {
                found.addAll(componentsOf(inner, type));
            }
        }
        return found;
    }
}
