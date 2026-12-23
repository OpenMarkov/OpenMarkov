/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.common;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.AugmentedProbTablePotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.action.AugmentedPotentialValueEdit;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In a table with formulas, a cell does not take a formula without variables whose result is not a finite number; and
 * such a formula that was already in the table does not stop the other cells of its column from being written.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AFormulaWithoutVariablesMustGiveAFiniteNumberTest {

    private static boolean isTaken(String formula) {
        VariableExpressionTextField field = new VariableExpressionTextField();
        field.setupWith(List.of(), formula);
        return field.isValidExpression();
    }

    @ParameterizedTest
    @ValueSource(strings = { "1/0", "sqrt(-1)", "'abc'" })
    void theCellRefusesWhatIsNotAFiniteNumber(String formula) {
        assertFalse(isTaken(formula));
    }

    @ParameterizedTest
    @ValueSource(strings = { "0.5", "1/4" })
    void theCellTakesAFiniteNumber(String formula) {
        assertTrue(isTaken(formula));
    }

    @Test void aNumberCanBeWrittenBesideADivisionByZero() throws Exception {
        Variable a = new Variable("A", "low", "medium", "high");
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        Node node = net.addNode(a, NodeType.CHANCE);
        AugmentedProbTablePotential table = new AugmentedProbTablePotential(List.of(a),
                                                                            PotentialRole.CONDITIONAL_PROBABILITY);
        VariableExpression[] cells = table.getAugmentedProbTable().getFunctionValues();
        cells[0] = new VariableExpression(List.of(), "0.2");
        cells[1] = new VariableExpression(List.of(), "0.3");
        cells[2] = new VariableExpression(List.of(), "1/0");
        node.setPotential(table);

        // The row of «medium», in the only column of numbers
        new AugmentedPotentialValueEdit(node, new VariableExpression(List.of(), "0.5"), 1, 1, List.of()).executeEdit();

        VariableExpression[] written = ((AugmentedProbTablePotential) node.getPotential()).getAugmentedProbTable()
                                                                                         .getFunctionValues();
        assertEquals(List.of("0.5", "0.5", "#"),
                     Arrays.stream(written).map(VariableExpression::asStringExpression).toList());
    }
}
