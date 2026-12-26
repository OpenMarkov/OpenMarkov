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
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.List;
import java.util.Random;
import java.util.stream.DoubleStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * In a simulation, a «Probability distribution» gives samples of its distribution, with the parameters that the states
 * of its parents choose; the same random number gives the same value.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AProbabilityDistributionIsSampledWithItsParametersTest {

    private static final int SAMPLES = 20_000;

    private final Variable cost = new Variable("Cost");
    private final Variable sex = new Variable("Sex", "woman", "man");

    @ParameterizedTest
    @ValueSource(doubles = {0.1, 0.6, 0.9})
    void anExactValueIsTheOneOfTheStateOfTheParent(double randomNumber) throws Exception {
        UnivariateDistrPotential exact = new UnivariateDistrPotential(List.of(cost, sex), "Exact", "nu",
                                                                      PotentialRole.UNSPECIFIED);
        exact.setParameters(new double[]{5, 8});

        assertEquals(5, sample(exact, 0, randomNumber));
        assertEquals(8, sample(exact, 1, randomNumber));
    }

    @Test void aNormalDistributionHasItsMeanAndDeviation() throws Exception {
        assertMeanAndDeviation("Normal", "mu, sigma", new double[]{30, 7}, 30, 7);
    }

    /** The gamma distribution has no function that gives its value from its accumulated probability. */
    @Test void aGammaDistributionHasItsMeanAndDeviation() throws Exception {
        assertMeanAndDeviation("Gamma", "k, theta", new double[]{4, 2}, 8, 4);
    }

    private void assertMeanAndDeviation(String name, String parametrization, double[] parameters, double mean,
                                        double deviation) throws Exception {
        UnivariateDistrPotential distribution = new UnivariateDistrPotential(List.of(cost), name, parametrization,
                                                                             PotentialRole.UNSPECIFIED);
        distribution.setParameters(parameters);
        Random random = new Random(7);
        double[] samples = new double[SAMPLES];
        for (int i = 0; i < SAMPLES; i++) {
            samples[i] = distribution.sampleConditionedVariable(new double[]{random.nextDouble()}, new EvidenceCase());
        }

        double measuredMean = DoubleStream.of(samples).average().orElseThrow();
        double variance = DoubleStream.of(samples).map(sample -> Math.pow(sample - measuredMean, 2)).average().orElseThrow();
        assertEquals(mean, measuredMean, 0.02 * mean);
        assertEquals(deviation, Math.sqrt(variance), 0.03 * deviation);
        assertEquals(sampleOf(distribution, 0.3), sampleOf(distribution, 0.3));
        assertNotEquals(sampleOf(distribution, 0.3), sampleOf(distribution, 0.4));
    }

    private static double sampleOf(UnivariateDistrPotential distribution, double randomNumber) throws Exception {
        return distribution.sampleConditionedVariable(new double[]{randomNumber}, new EvidenceCase());
    }

    private double sample(UnivariateDistrPotential distribution, int stateOfSex, double randomNumber) throws Exception {
        State state = sex.getStates()[stateOfSex];
        return distribution.sampleConditionedVariable(new double[]{randomNumber},
                                                      new EvidenceCase(List.of(new Finding(sex, state))));
    }
}
