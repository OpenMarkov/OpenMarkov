/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.common;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.DeltaPotential;
import org.openmarkov.core.model.network.potential.GLMPotential;
import org.openmarkov.core.model.network.potential.GLMPotential.MatrixType;
import org.openmarkov.core.model.network.potential.LinearCombinationPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.WeibullHazardPotential;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.core.testTags.TestSpeed;

import javax.swing.AbstractButton;
import javax.swing.JComboBox;
import javax.swing.table.DefaultTableModel;
import java.awt.Component;
import java.awt.Container;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In the panels of a regression and of a Weibull hazard, each covariate keeps its variance and its covariances when
 * the user removes a covariate, moves it, adds one or chooses another time variable, whether the uncertainty is given as
 * a covariance matrix or as its Cholesky decomposition.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ACovariateKeepsItsUncertaintyWhenTheTableChangesTest {

    /** Lower triangle of the covariances of three coefficients. */
    private static final double[] COVARIANCES = {4, 2, 9, 1, 3, 16};
    /** Its Cholesky decomposition. */
    private static final double[] DECOMPOSITION = {2, 1, Math.sqrt(8), 0.5, 2.5 / Math.sqrt(8), Math.sqrt(16 - 0.25 - 6.25 / 8)};

    private Variable child;
    private Variable age;
    private Node node;

    @BeforeEach void aNodeWhoseParentIsTheAge() {
        ProbNet probNet = new ProbNet(MIDType.getUniqueInstance());
        age = new Variable("Age [1]", true, 0.0, Double.POSITIVE_INFINITY, false, 1.0);
        age.setTimeSlice(1);
        child = new Variable("Child [1]", "no", "yes");
        child.setTimeSlice(1);
        Node ageNode = probNet.addNode(age, NodeType.CHANCE);
        ageNode.setPotential(new DeltaPotential(List.of(age), PotentialRole.CONDITIONAL_PROBABILITY, 65));
        node = probNet.addNode(child, NodeType.CHANCE);
        probNet.addLink(ageNode, node, true);
    }

    private static double[] given(MatrixType type) {
        return (type == MatrixType.COVARIANCE ? COVARIANCES : DECOMPOSITION).clone();
    }

    private GLMPotentialPanel regression(MatrixType type) {
        LinearCombinationPotential regression = new LinearCombinationPotential(List.of(child, age),
                PotentialRole.CONDITIONAL_PROBABILITY, new VariableExpression[] {VariableExpression.Common.CONSTANT,
                age.asVariableExpression(), new VariableExpression(List.of(age), "{Age [1]}^2")},
                new double[] {1.5, -2.0, 0.3});
        if (type == MatrixType.COVARIANCE) {
            regression.setCovarianceMatrix(given(type));
        } else {
            regression.setCholeskyDecomposition(given(type));
        }
        node.setPotential(regression);
        return new GLMPotentialPanel(node);
    }

    private WeibullPotentialPanel hazard(MatrixType type, VariableExpression... covariates) {
        node.setPotential(new WeibullHazardPotential(List.of(child, age), PotentialRole.CONDITIONAL_PROBABILITY,
                                                     covariates, new double[] {0.3, 1.5, -2.0}, given(type), type));
        return new WeibullPotentialPanel(node);
    }

    private static void press(Container panel, int row, Function<GLMPanel, AbstractButton> button) {
        GLMPanel covariates = (GLMPanel) find(panel, GLMPanel.class::isInstance);
        covariates.valuesTable.setRowSelectionInterval(row, row);
        button.apply(covariates).doClick();
    }

    private static Component find(Container container, Predicate<Component> wanted) {
        for (Component component : container.getComponents()) {
            if (wanted.test(component)) {
                return component;
            }
            Component found = component instanceof Container inner ? find(inner, wanted) : null;
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    /** Checks the covariances of the relation of the node, multiplying the decomposition if that is what it has. */
    private void assertCovariances(MatrixType type, double... expected) {
        GLMPotential saved = (GLMPotential) node.getPotentials().getFirst();
        if (type == MatrixType.COVARIANCE) {
            assertArrayEquals(expected, saved.getCovarianceMatrix());
        } else {
            assertNull(saved.getCovarianceMatrix());
            for (int i = 0; i < saved.getCovariates().length; i++) {
                assertTrue(saved.getCholeskyDecomposition()[i * (i + 3) / 2] > 0, "diagonal of row " + i);
            }
        }
        assertArrayEquals(expected, timesItsTranspose(saved.getCholeskyDecomposition()), 1e-12);
    }

    private static double[] timesItsTranspose(double[] triangle) {
        double[] product = new double[triangle.length];
        int index = 0;
        for (int i = 0; index < triangle.length; i++) {
            for (int j = 0; j <= i; j++, index++) {
                for (int k = 0; k <= j; k++) {
                    product[index] += triangle[i * (i + 1) / 2 + k] * triangle[j * (j + 1) / 2 + k];
                }
            }
        }
        return product;
    }

    private List<String> covariates() {
        return Arrays.stream(((GLMPotential) node.getPotentials().getFirst()).getCovariates())
                     .map(VariableExpression::toString).toList();
    }

    @ParameterizedTest @EnumSource(MatrixType.class)
    void removingACovariateTakesItsOwnNumbers(MatrixType type) throws Exception {
        GLMPotentialPanel panel = regression(type);

        press(panel, 1, GLMPanel::getRemoveValueButton);
        panel.saveChanges();

        assertEquals(2, covariates().size());
        assertCovariances(type, 4, 1, 16);
    }

    @ParameterizedTest @EnumSource(MatrixType.class)
    void movingACovariateUpMovesItsNumbers(MatrixType type) throws Exception {
        GLMPotentialPanel panel = regression(type);

        press(panel, 2, GLMPanel::getUpValueButton);
        panel.saveChanges();

        assertCovariances(type, 4, 1, 16, 2, 3, 9);
    }

    @ParameterizedTest @EnumSource(MatrixType.class)
    void movingACovariateDownMovesItsNumbers(MatrixType type) throws Exception {
        GLMPotentialPanel panel = regression(type);

        press(panel, 0, GLMPanel::getDownValueButton);
        panel.saveChanges();

        assertCovariances(type, 9, 2, 4, 3, 1, 16);
    }

    @ParameterizedTest @EnumSource(MatrixType.class)
    void removingACovariateOfAWeibullHazardTakesItsOwnNumbers(MatrixType type) throws Exception {
        WeibullPotentialPanel panel = hazard(type, age.asVariableExpression(), VariableExpression.Common.GAMMA,
                                             VariableExpression.Common.CONSTANT);

        press(panel, 0, GLMPanel::getRemoveValueButton);
        panel.saveChanges();

        assertEquals(List.of("Gamma", "Constant"), covariates());
        assertCovariances(type, 9, 3, 16);
    }

    @ParameterizedTest @EnumSource(MatrixType.class)
    void theCovariateChosenAsTimeVariableTakesItsOwnNumbers(MatrixType type) throws Exception {
        WeibullPotentialPanel panel = hazard(type, age.asVariableExpression(), VariableExpression.Common.GAMMA,
                                             VariableExpression.Common.CONSTANT);

        ((JComboBox<?>) find(panel, component -> component instanceof JComboBox<?> box
                && box.getItemAt(0).toString().contains("No time variable"))).setSelectedItem(age.getName());
        panel.saveChanges();

        assertEquals(List.of("Gamma", "Constant"), covariates());
        assertCovariances(type, 9, 3, 16);
    }

    @ParameterizedTest @EnumSource(MatrixType.class)
    void aNewCovariateHasZerosWhereItIsInserted(MatrixType type) {
        double[] numbers = given(type);
        DefaultTableModel table = new DefaultTableModel(4, 4);
        for (int i = 0, index = 0; i < 3; i++) {
            for (int j = 0; j <= i; j++) {
                table.setValueAt(numbers[index++], i + 1, j + 1);
            }
        }

        UncertaintyTable.follow(table, new Object[] {"a", "new", "b", "c"}, new int[] {0, -1, 1, 2}, type);

        double[] after = new double[10];
        for (int i = 0, index = 0; i < 4; i++) {
            for (int j = 0; j <= i; j++) {
                after[index++] = (Double) table.getValueAt(i + 1, j + 1);
            }
        }
        assertEquals("new", table.getValueAt(2, 0));
        assertArrayEquals(new double[] {4, 0, 0, 2, 0, 9, 1, 0, 3, 16},
                          type == MatrixType.COVARIANCE ? after : timesItsTranspose(after), 1e-12);
    }

    @Test void aCellThatTheUserEmptiedCountsAsZero() throws Exception {
        DefaultTableModel table = new DefaultTableModel(3, 3);
        table.setValueAt(4.0, 1, 1);
        table.setValueAt(9.0, 2, 2);

        UncertaintyTable.follow(table, new Object[] {"b", "a"}, new int[] {1, 0}, MatrixType.COVARIANCE);

        assertEquals(0.0, table.getValueAt(2, 1));
    }
}
