/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.potential;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The parameters of a «Conditional Gaussian» or a «Discretized Cauchy» just chosen depend on the parents of the node
 * and not on the node itself, so the relation can be converted to a table.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ANewGaussianOrCauchyRelationDependsOnTheParentsTest {

    private static final double DELTA = 1e-9;

    private static final List<Variable> VARIABLES = List.of(new Variable("X", "low", "medium", "high"),
            new Variable("P", "no", "yes"), new Variable("Q", "a", "b", "c"));

    @ParameterizedTest @ValueSource(ints = {0, 1, 2})
    void aConditionalGaussian(int numParents) throws Exception {
        ConditionalGaussianPotential gaussian = new ConditionalGaussianPotential(
                VARIABLES.subList(0, numParents + 1), PotentialRole.CONDITIONAL_PROBABILITY);

        assertEquals(VARIABLES.subList(1, numParents + 1), gaussian.getMean().getVariables());
        assertEquals(VARIABLES.subList(1, numParents + 1), gaussian.getVariance().getVariables());
        assertEveryDistributionAddsUpToOne(gaussian.tableProject(new EvidenceCase(), null));
    }

    @ParameterizedTest @ValueSource(ints = {0, 1, 2})
    void aDiscretizedCauchy(int numParents) throws Exception {
        DiscretizedCauchyPotential cauchy = new DiscretizedCauchyPotential(
                VARIABLES.subList(0, numParents + 1), PotentialRole.CONDITIONAL_PROBABILITY);

        assertEquals(VARIABLES.subList(1, numParents + 1), cauchy.getMedian().getVariables());
        assertEquals(VARIABLES.subList(1, numParents + 1), cauchy.getScale().getVariables());
        assertEveryDistributionAddsUpToOne(cauchy.tableProject(new EvidenceCase(), null));
    }

    /** The number of parents, their order and their number of states do not change the mean nor the median. */
    @Test
    void theMeanAndTheMedianStartAtZero() {
        Variable x = VARIABLES.getFirst(), p = VARIABLES.get(1), q = VARIABLES.get(2);
        for (List<Variable> variables : List.of(List.of(x), List.of(x, p), List.of(x, q), List.of(x, p, q), List.of(x, q, p))) {
            var gaussian = new ConditionalGaussianPotential(variables, PotentialRole.CONDITIONAL_PROBABILITY);
            var cauchy = new DiscretizedCauchyPotential(variables, PotentialRole.CONDITIONAL_PROBABILITY);
            double[] zeros = new double[((TablePotential) gaussian.getVariance()).getValues().length];

            assertArrayEquals(zeros, ((TablePotential) gaussian.getMean()).getValues(), variables.toString());
            assertArrayEquals(zeros, ((TablePotential) cauchy.getMedian()).getValues(), variables.toString());
        }
    }

    private static void assertEveryDistributionAddsUpToOne(TablePotential table) {
        double[] values = table.getValues();
        int numStates = VARIABLES.getFirst().getNumStates();
        for (int start = 0; start < values.length; start += numStates) {
            assertEquals(1, values[start] + values[start + 1] + values[start + 2], DELTA);
        }
    }
}
