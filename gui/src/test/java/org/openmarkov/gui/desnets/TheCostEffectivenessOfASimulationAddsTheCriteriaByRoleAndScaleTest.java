/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.desnets;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.inference.CEPSAResults;
import org.openmarkov.core.inference.InferenceOptions;
import org.openmarkov.core.model.network.Criterion.CECriterion;
import org.openmarkov.core.model.network.EqualCriterion;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The results of two series of a simulation of three options, as the cost-effectiveness plane draws them: two criteria
 * whose role is cost, one of them with a scale of 2 and a discount, and one whose role is effectiveness. The criteria
 * are declared with the effectiveness first.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheCostEffectivenessOfASimulationAddsTheCriteriaByRoleAndScaleTest {

    private static final String[] OPTIONS = { "zeta", "alpha", "mid" };

    private static EqualCriterion criterion(String name, CECriterion role, double scale, double discount) {
        EqualCriterion criterion = new EqualCriterion(name);
        criterion.setCECriterion(role);
        criterion.setCeScale(scale);
        criterion.setDiscount(discount);
        return criterion;
    }

    private static final EqualCriterion LIFE_YEARS = criterion("life years", CECriterion.Effectiveness, 1, 0);

    private static final EqualCriterion DRUG = criterion("drug", CECriterion.Cost, 1, 0);

    private static final EqualCriterion CARE = criterion("care", CECriterion.Cost, 2, 0.03);

    /**
     * In series {@code s} and option {@code o}: life years {@code 10 s + o}, drug {@code 100 s + o}, care
     * {@code 1000 s + o} and, discounted, {@code 500 s + o}.
     */
    private static SimulationSummaryResults twoSeries(List<EqualCriterion> criteria) {
        Variable therapy = new Variable("Therapy", OPTIONS);
        SimulationSummaryResults results = new SimulationSummaryResults(new InferenceOptions(), therapy, criteria);
        for (int series = 1; series <= 2; series++) {
            results.addEmptySeries();
            for (int option = 0; option < OPTIONS.length; option++) {
                CriteriaValues values = new CriteriaValues(criteria);
                for (EqualCriterion criterion : criteria) {
                    double value = criterion == LIFE_YEARS ? 10 * series + option
                            : criterion == DRUG ? 100 * series + option : 1000 * series + option;
                    double discounted = criterion == CARE ? 500 * series + option : value;
                    values.setValue(criterion, value, discounted);
                }
                results.addCriteriaValues(series - 1, therapy.getStates()[option], 0, values);
            }
        }
        results.calculateStatisticalProperties();
        return results;
    }

    @Test void eachSeriesIsASampleWithTheOptionsInTheOrderOfTheDecision() {
        CEPSAResults results = twoSeries(List.of(LIFE_YEARS, DRUG, CARE)).toCEPSAResults();

        assertEquals(List.of(OPTIONS), results.getOptionNames());
        assertEquals(2, results.getNumSamples());
        for (int series = 1; series <= 2; series++) {
            for (int option = 0; option < OPTIONS.length; option++) {
                double cost = (100 * series + option) + 2 * (500 * series + option);
                assertEquals(cost, results.get(series - 1, option).getCost(0.0), OPTIONS[option] + ", series " + series);
                assertEquals(10 * series + option, results.get(series - 1, option).getEffectiveness(0.0));
            }
        }
    }

    @Test void anAxisTakesTheNameOfItsCriterionWhenItIsTheOnlyOne() {
        CEPSAResults results = twoSeries(List.of(LIFE_YEARS, DRUG, CARE)).toCEPSAResults();

        assertEquals("Cost", results.getCostLabel());
        assertEquals("life years", results.getEffectivenessLabel());
    }

    @Test void withoutACriterionOfEffectivenessThereIsNoCostEffectiveness() {
        assertTrue(twoSeries(List.of(LIFE_YEARS, DRUG, CARE)).hasCostAndEffectiveness());
        assertFalse(twoSeries(List.of(DRUG, CARE)).hasCostAndEffectiveness());
    }
}
