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
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.modelUncertainty.ComplementFunction;
import org.openmarkov.core.model.network.modelUncertainty.TriangularFunction;
import org.openmarkov.core.model.network.modelUncertainty.UncertainValue;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UncertainTablePotential;
import org.openmarkov.core.testTags.TestSpeed;

import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The uncertainty dialog says which distribution has a parameter that is not valid, and why; and its title says which
 * column it is for.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The dialog needs a screen")
class AWrongParameterOfADistributionIsNamedTest {

    private static final int PARAMETERS = 2;
    /** The rows go from the last state to the first. */
    private static final int TRIANGULAR_ROW = 0;

    private final Variable disease = new Variable("Disease", "absent", "present");
    private final Variable smoker = new Variable("Smoker", "no", "yes");
    private final Variable age = new Variable("Age", "young", "old");

    @Test void theReasonOfTheWrongParameterIsShown() throws Exception {
        String shown = whatIsShownWithTheParameters("0 0.2 -0.1");
        assertTrue(shown.contains("present") && shown.contains("mode (-0.1)") && shown.contains("minimum (0.0)"), shown);
        assertFalse(shown.contains("Complement"), shown);

        assertTrue(whatIsShownWithTheParameters("0 a 0.1").contains("«a» is not a number"));
        assertTrue(whatIsShownWithTheParameters(" ").contains("missing"));
        for (String notThree : List.of("0", "0 0.2 0.1 0.1")) {
            assertTrue(whatIsShownWithTheParameters(notThree).contains("must be 3 (minimum, maximum, mode)"), notThree);
        }
    }

    @Test void theTitleSaysTheColumn() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            assertEquals("P(Disease)", titleOf(List.of(disease), List.of()));
            assertEquals("P(Disease | Smoker = 'no', Age = 'old')", titleOf(
                    List.of(disease, smoker, age), List.of(new Finding(smoker, 0), new Finding(age, 1))));
        });
    }

    private static String titleOf(List<Variable> variables, List<Finding> column) {
        JFrame owner = new JFrame();
        try {
            TablePotential potential = new TablePotential(variables, PotentialRole.CONDITIONAL_PROBABILITY);
            UncertainValuesDialog dialog = new UncertainValuesDialog(owner, new EvidenceCase(column), potential);
            dialog.dispose();
            return dialog.getTitle();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        } finally {
            owner.dispose();
        }
    }

    /** The message shown when the triangular of the state «present» has these parameters and OK is pressed. */
    private String whatIsShownWithTheParameters(String parameters) throws Exception {
        String[] shown = {""};
        SwingUtilities.invokeAndWait(() -> {
            JFrame owner = new JFrame();
            Timer user = new Timer(50, _ -> shown[0] += closeTheMessage());
            try {
                TablePotential potential = new UncertainTablePotential(List.of(disease),
                                                                       PotentialRole.CONDITIONAL_PROBABILITY);
                potential.setValues(new double[]{0.9, 0.1});
                potential.setUncertainValues(new UncertainValue[]{
                        new UncertainValue(new ComplementFunction(1)),
                        new UncertainValue(new TriangularFunction(0, 0.2, 0.1))});
                UncertainValuesDialog dialog = new UncertainValuesDialog(owner, new EvidenceCase(), potential);
                table(dialog).getModel().setValueAt(parameters, TRIANGULAR_ROW, PARAMETERS);
                user.start();
                assertFalse(dialog.doOkClickBeforeHide());
                dialog.dispose();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            } finally {
                user.stop();
                owner.dispose();
            }
        });
        return shown[0];
    }

    /** Closes the message, if there is one, and returns its text. */
    private static String closeTheMessage() {
        for (Window window : Window.getWindows()) {
            if (window instanceof JDialog dialog && dialog.isShowing()
                    && dialog.getContentPane().getComponent(0) instanceof JOptionPane message) {
                dialog.dispose();
                return String.valueOf(message.getMessage());
            }
        }
        return "";
    }

    private static JTable table(Container container) {
        for (Component child : container.getComponents()) {
            if (child instanceof JTable table) {
                return table;
            }
            if (child instanceof Container inner) {
                JTable table = table(inner);
                if (table != null) {
                    return table;
                }
            }
        }
        return null;
    }
}
