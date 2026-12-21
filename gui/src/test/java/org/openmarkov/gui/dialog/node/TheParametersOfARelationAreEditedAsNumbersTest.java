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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.modelUncertainty.ExactFunction;
import org.openmarkov.core.model.network.modelUncertainty.UncertainValue;
import org.openmarkov.core.model.network.potential.ConditionalGaussianPotential;
import org.openmarkov.core.model.network.potential.DiscretizedCauchyPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UncertainTablePotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.component.ValuesTable;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.dialog.common.ConditionalGaussianPotentialPanel;
import org.openmarkov.gui.dialog.common.DiscretizedCauchyPotentialPanel;
import org.openmarkov.gui.dialog.common.PotentialPanel;
import org.openmarkov.gui.exception.MismatchedValueException;

import javax.swing.JButton;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * The parameters of a «Conditional Gaussian» and a «Discretized Cauchy» are edited as numbers, not as probabilities: a
 * value can be greater than 1 and does not change the others, and the dialog changes them only when it is accepted.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
class TheParametersOfARelationAreEditedAsNumbersTest {

    private static final Variable CHILD = new Variable("X", "low", "medium", "high");
    private static final Variable P = new Variable("P", "no", "yes");
    private static final Variable Q = new Variable("Q", "a", "b", "c");

    private static TablePotential table(List<Variable> variables, double... values) {
        return new TablePotential(variables, PotentialRole.CONDITIONAL_PROBABILITY, values);
    }

    /** The parameter has its parents in another order. */
    @Test void aParameterComesBackAsItWas() throws Exception {
        TablePotential mean = new UncertainTablePotential(List.of(Q, P), PotentialRole.CONDITIONAL_PROBABILITY);
        mean.setValues(new double[] { 1, 2, 3, 4, 5, 6 });
        UncertainValue uncertain = new UncertainValue(new ExactFunction(4));
        mean.setUncertainValues(new UncertainValue[] { null, null, null, uncertain, null, null });
        mean.setComment("Measured");

        TablePotential edited = RelationParameterDialog.parameterOf(
                RelationParameterDialog.nodeOf("Mean of X", mean, List.of(P, Q)), List.of(P, Q));

        assertEquals(List.of(P, Q), edited.getVariables());
        assertArrayEquals(new double[] { 1, 4, 2, 5, 3, 6 }, edited.getValues());
        assertEquals(Arrays.asList(null, uncertain, null, null, null, null), Arrays.asList(edited.getUncertainValues()));
        assertEquals("Measured", edited.getComment());
        assertEquals(PotentialRole.CONDITIONAL_PROBABILITY, edited.getPotentialRole());
    }

    @Test void aParameterThatDependsOnOneOfTheParentsIsShownForAll() throws Exception {
        TablePotential edited = RelationParameterDialog.parameterOf(
                RelationParameterDialog.nodeOf("Mean of X", table(List.of(P), 170, 175), List.of(P, Q)), List.of(P, Q));

        assertArrayEquals(new double[] { 170, 175, 170, 175, 170, 175 }, edited.getValues());
    }

    @DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The dialogs are windows")
    @ParameterizedTest @ValueSource(booleans = { true, false })
    void theMeanOfAGaussian(boolean withParent) throws Exception {
        List<Variable> variables = withParent ? List.of(CHILD, P) : List.of(CHILD);
        List<Variable> parents = variables.subList(1, variables.size());
        var relation = new ConditionalGaussianPotential(variables, PotentialRole.CONDITIONAL_PROBABILITY);
        relation.setMean(table(parents, withParent ? new double[] { 170, 175 } : new double[] { 170 }));
        relation.setVariance(table(parents, withParent ? new double[] { 25, 30 } : new double[] { 25 }));
        Node node = node(variables, relation);

        edit(node, new ConditionalGaussianPotentialPanel(node), 0, dialog -> accept(dialog, "172"));

        var edited = assertInstanceOf(ConditionalGaussianPotential.class, node.getPotential());
        TablePotential mean = assertInstanceOf(TablePotential.class, edited.getMean());
        assertEquals(parents, mean.getVariables());
        assertArrayEquals(withParent ? new double[] { 172, 175 } : new double[] { 172 }, mean.getValues());
        assertArrayEquals(((TablePotential) relation.getVariance()).getValues(),
                          ((TablePotential) edited.getVariance()).getValues());
    }

    @DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The dialogs are windows")
    @Test void aCancelledDialogChangesNothing() throws Exception {
        var relation = new ConditionalGaussianPotential(List.of(CHILD, P), PotentialRole.CONDITIONAL_PROBABILITY);
        relation.setMean(table(List.of(P), 170, 175));
        Node node = node(List.of(CHILD, P), relation);

        edit(node, new ConditionalGaussianPotentialPanel(node), 0, dialog -> {
            write(dialog, "172");
            dialog.getCancelButton().doClick();
        });

        assertArrayEquals(new double[] { 170, 175 },
                          ((TablePotential) ((ConditionalGaussianPotential) node.getPotential()).getMean()).getValues());
    }

    @DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The dialogs are windows")
    @Test void theScaleOfACauchyMustBePositive() throws Exception {
        var relation = new DiscretizedCauchyPotential(List.of(CHILD, P), PotentialRole.CONDITIONAL_PROBABILITY);
        Node node = node(List.of(CHILD, P), relation);

        edit(node, new DiscretizedCauchyPotentialPanel(node), 1, dialog -> {
            for (String refused : List.of("0", "-3")) {
                write(dialog, refused);
                Exception thrown = assertThrows(RuntimeException.class, dialog::doOkClickBeforeHide);
                assertInstanceOf(MismatchedValueException.class, thrown.getCause());
            }
            accept(dialog, "2.5");
        });

        assertArrayEquals(new double[] { 2.5, 1 },
                          ((TablePotential) ((DiscretizedCauchyPotential) node.getPotential()).getScale()).getValues());
    }

    private static Node node(List<Variable> variables, Potential relation) {
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        variables.forEach(variable -> net.addNode(variable, NodeType.CHANCE));
        return net.addPotential(relation);
    }

    private static void accept(RelationParameterDialog dialog, String value) {
        write(dialog, value);
        dialog.getOKButton().doClick();
    }

    /** Writes {@code value} for the first configuration of the parents. */
    private static void write(RelationParameterDialog dialog, String value) {
        JTable table = found(found(dialog.getContentPane(), ValuesTable.class).getFirst(), JTable.class).stream()
                .filter(candidate -> candidate.isCellEditable(candidate.getRowCount() - 1, 0)).findFirst().orElseThrow();
        table.setValueAt(value, table.getRowCount() - 1, 0);
    }

    /** Presses the given button of the panel, does {@code actions} in the dialog that opens and accepts the panel. */
    private static void edit(Node node, PotentialPanel panel, int button, Consumer<RelationParameterDialog> actions)
            throws Exception {
        boolean ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
        try {
            SwingUtilities.invokeAndWait(() -> {
                SwingUtilities.invokeLater(() -> {
                    RelationParameterDialog dialog = Arrays.stream(Window.getWindows()).filter(Window::isVisible)
                            .filter(RelationParameterDialog.class::isInstance).map(RelationParameterDialog.class::cast)
                            .findFirst().orElseThrow();
                    try {
                        actions.accept(dialog);
                    } finally {
                        dialog.dispose();
                    }
                });
                found(panel, JButton.class).get(button).doClick();
            });
            panel.saveChanges();
        } finally {
            UserPreference.IGNORE_STORAGE = ignoreStorage;
        }
    }

    private static <T> List<T> found(Container container, Class<T> type) {
        List<T> found = new ArrayList<>();
        for (Component component : container.getComponents()) {
            if (type.isInstance(component)) {
                found.add(type.cast(component));
            } else if (component instanceof Container inner) {
                found.addAll(found(inner, type));
            }
        }
        return found;
    }
}
