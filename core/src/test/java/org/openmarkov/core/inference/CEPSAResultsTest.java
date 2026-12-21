/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.inference;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.CEP;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The results of a probabilistic cost-effectiveness analysis of two options, built sample by sample.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class CEPSAResultsTest {

    private static final boolean[] BOTH = { true, true };

    private static CEPSAResults.Builder twoOptions() {
        return new CEPSAResults.Builder(List.of("none", "drug"), "cost", "effectiveness");
    }

    /**
     * Three samples: at a willingness to pay of 1000 the drug has the greatest net monetary benefit in the first two
     * (100 against 0, 700 against 100) and none in the third (-100 against 0).
     */
    private static CEPSAResults threeSamples() {
        return twoOptions()
                .addSample(new double[] { 0, 900 }, new double[] { 0, 1 })
                .addSample(new double[] { 900, 1300 }, new double[] { 1, 2 })
                .addSample(new double[] { 0, 1100 }, new double[] { 0, 1 })
                .build();
    }

    @Test void eachOptionGetsTheFractionOfTheSamplesInWhichItIsBest() {
        assertArrayEquals(new double[] { 1.0 / 3, 2.0 / 3 }, threeSamples().probabilityOfBeingCostEffective(1000, BOTH),
                          1e-12);
    }

    @Test void anOptionNotShownNeitherWinsNorTakesPart() {
        assertArrayEquals(new double[] { 1, 0 },
                          threeSamples().probabilityOfBeingCostEffective(1000, new boolean[] { true, false }));
    }

    @Test void aTieGoesToTheFirstOption() {
        CEPSAResults tie = twoOptions().addSample(new double[] { 0, 1000 }, new double[] { 0, 1 }).build();

        assertArrayEquals(new double[] { 1, 0 }, tie.probabilityOfBeingCostEffective(1000, BOTH));
    }

    @Test void withoutSamplesNoOptionWins() {
        assertArrayEquals(new double[] { 0, 0 }, twoOptions().build().probabilityOfBeingCostEffective(1000, BOTH));
    }

    @Test void theValuesOfASampleAreThoseOfItsOption() {
        CEPSAResults results = threeSamples();

        assertEquals(3, results.getNumSamples());
        assertEquals(List.of("none", "drug"), results.getOptionNames());
        assertEquals(1300, results.get(1, 1).getCost(0.0));
        assertEquals(2, results.get(1, 1).getEffectiveness(123456.0));
        assertEquals("cost", results.getCostLabel());
        assertEquals("effectiveness", results.getEffectivenessLabel());
    }

    @Test void onlyAResultWithSeveralIntervalsDependsOnTheWillingnessToPay() {
        assertFalse(threeSamples().dependsOnWillingnessToPay());

        CEP twoIntervals = new CEP.CEPBuilder().addRow(null, 10, 1, 5000).build(null, 20, 3);
        CEP oneInterval = new CEP.CEPBuilder().build(null, 0, 0);
        CEPSAResults results = twoOptions().addSample(new CEP[] { oneInterval, twoIntervals }).build();

        assertTrue(results.dependsOnWillingnessToPay());
        assertEquals(10, results.get(0, 1).getCost(4000.0));
        assertEquals(20, results.get(0, 1).getCost(6000.0));
    }

    /** The first option has the greatest net monetary benefit in both samples, but it is possible only in the first. */
    @Test void anImpossibleOptionNeitherWinsNorTakesPart() {
        CEP best = new CEP.CEPBuilder().build(null, 0, 5);
        CEP worse = new CEP.CEPBuilder().build(null, 100, 1);
        CEPSAResults results = new CEPSAResults.Builder(List.of("a", "b", "c"), "cost", "effectiveness")
                .addSample(new CEP[] { best, worse, CEP.getZeroPartition() })
                .addSample(new CEP[] { CEP.getZeroPartition(), worse, CEP.getZeroPartition() })
                .build();

        assertTrue(results.isPossible(0));
        assertTrue(results.isPossible(1));
        assertFalse(results.isPossible(2));
        assertFalse(results.dependsOnWillingnessToPay());
        assertArrayEquals(new double[] { 0.5, 0.5, 0 },
                          results.probabilityOfBeingCostEffective(1000, new boolean[] { true, true, true }));
    }

    @Test void aSampleNeedsOneValuePerOption() {
        CEPSAResults.Builder builder = twoOptions();

        assertThrows(IllegalArgumentException.class, () -> builder.addSample(new double[] { 1 }, new double[] { 1, 2 }));
        assertThrows(IllegalArgumentException.class, () -> builder.addSample(new CEP[3]));
    }
}
