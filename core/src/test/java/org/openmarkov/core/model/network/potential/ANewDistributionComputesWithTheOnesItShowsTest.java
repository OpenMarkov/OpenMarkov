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
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A «Probability distribution» that has just been created, or that has just been given another distribution, shows
 * 1 as the expression of each parameter, and 1 is the number it computes with.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ANewDistributionComputesWithTheOnesItShowsTest {

    private static UnivariateDistrPotential newDistribution(PotentialRole role) {
        return new UnivariateDistrPotential(new ArrayList<>(List.of(new Variable("X"), new Variable("S", "s0", "s1"))),
                                            role);
    }

    private static List<String> expressions(UnivariateDistrPotential distribution) {
        return Arrays.stream(distribution.getDistributionTable().getFunctionValues())
                     .map(VariableExpression::asStringExpression).toList();
    }

    @Test void aUtilityWhenItIsCreated() {
        UnivariateDistrPotential distribution = newDistribution(PotentialRole.UNSPECIFIED);

        assertEquals(List.of("1", "1"), expressions(distribution));
        assertArrayEquals(new double[]{ 1, 1 }, distribution.getDistributionTable().getValues());
    }

    @Test void aProbabilityWhenItIsGivenAnotherDistribution() {
        UnivariateDistrPotential distribution = newDistribution(PotentialRole.CONDITIONAL_PROBABILITY);
        distribution.setParameters(new double[]{ 5, 5 });

        distribution.setProbDensFunctionClass(distribution.getProbDensFunction("Normal", "mu, sigma"));
        distribution.setDistributionTable();

        assertEquals(List.of("1", "1", "1", "1"), expressions(distribution));
        assertArrayEquals(new double[]{ 1, 1, 1, 1 }, distribution.getDistributionTable().getValues());
    }
}
