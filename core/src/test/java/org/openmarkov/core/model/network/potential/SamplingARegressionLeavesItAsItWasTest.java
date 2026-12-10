/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.potential;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * A sample of a regression whose coefficients have uncertainty is a relation of its own: the regression sampled, and
 * the samples drawn before, keep their values.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class SamplingARegressionLeavesItAsItWasTest {

    /** Y = 10 + 2 D, with D in {0, 1} and a variance of 1 in each coefficient. */
    private static LinearCombinationPotential regression() {
        Variable y = new Variable("Y");
        Variable d = new Variable("D", new State[] { new State("0"), new State("1") });
        LinearCombinationPotential regression = new LinearCombinationPotential(List.of(y, d),
                PotentialRole.UNSPECIFIED, new VariableExpression[] { VariableExpression.Common.CONSTANT,
                        new VariableExpression(List.of(d), "{D}") }, new double[] { 10, 2 });
        regression.setCovarianceMatrix(new double[] { 1, 0, 1 });
        return regression;
    }

    private static double[] values(Potential potential) throws Exception {
        return potential.tableProject(new EvidenceCase(), null).getValues();
    }

    @Test void theRegressionSampledKeepsItsValues() throws Exception {
        LinearCombinationPotential regression = regression();
        Potential sample = regression.sample(new Random(1));
        assertArrayEquals(new double[] { 10, 12 }, values(regression), 0);
        assertFalse(Arrays.equals(values(regression), values(sample)), "The sample must be drawn");
    }

    @Test void aSampleKeepsItsValuesWhenAnotherIsDrawn() throws Exception {
        LinearCombinationPotential regression = regression();
        Random random = new Random(1);
        Potential first = regression.sample(random);
        double[] valuesOfTheFirst = values(first);
        Potential second = regression.sample(random);
        assertArrayEquals(valuesOfTheFirst, values(first), 0);
        assertFalse(Arrays.equals(valuesOfTheFirst, values(second)), "Each sample must be drawn anew");
    }
}
