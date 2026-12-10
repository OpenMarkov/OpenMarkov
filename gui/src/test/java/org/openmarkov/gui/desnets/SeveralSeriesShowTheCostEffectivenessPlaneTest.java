/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.desnets;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.inference.InferenceOptions;
import org.openmarkov.core.model.network.Criterion.CECriterion;
import org.openmarkov.core.model.network.EqualCriterion;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * The results window of a simulation has a tab with the cost-effectiveness plane when there are two or more series and
 * a criterion of cost and one of effectiveness, even without a probabilistic sensitivity analysis.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class SeveralSeriesShowTheCostEffectivenessPlaneTest {

    private static EqualCriterion criterion(String name, CECriterion role) {
        EqualCriterion criterion = new EqualCriterion(name);
        criterion.setCECriterion(role);
        return criterion;
    }

    private static final EqualCriterion COST = criterion("cost", CECriterion.Cost);

    private static final EqualCriterion EFFECTIVENESS = criterion("effectiveness", CECriterion.Effectiveness);

    /** {@code numSeries} series of one individual with each of two options. */
    private static SimulationSummaryResults series(int numSeries, List<EqualCriterion> criteria) {
        Variable therapy = new Variable("Therapy", "none", "drug");
        SimulationSummaryResults results = new SimulationSummaryResults(new InferenceOptions(), therapy, criteria);
        for (int series = 0; series < numSeries; series++) {
            results.addEmptySeries();
            for (int option = 0; option < 2; option++) {
                CriteriaValues values = new CriteriaValues(criteria);
                for (EqualCriterion criterion : criteria) {
                    values.setValue(criterion, 10 * series + option, 10 * series + option);
                }
                results.addCriteriaValues(series, therapy.getStates()[option], 0, values);
            }
        }
        results.calculateStatisticalProperties();
        return results;
    }

    @Test void twoSeriesWithCostAndEffectivenessHaveThePlane() {
        assertEquals("Cost-effectiveness plane",
                     DESInference.planeTabTitle(false, series(2, List.of(COST, EFFECTIVENESS))));
    }

    @Test void oneSeriesHasNoPlane() {
        assertNull(DESInference.planeTabTitle(false, series(1, List.of(COST, EFFECTIVENESS))));
    }

    @Test void withoutACriterionOfEffectivenessThereIsNoPlane() {
        assertNull(DESInference.planeTabTitle(false, series(2, List.of(COST, criterion("other", CECriterion.Cost)))));
    }

    @Test void aProbabilisticSensitivityAnalysisAlwaysHasItsTab() {
        assertEquals("Probabilistic Sensitivity Analysis",
                     DESInference.planeTabTitle(true, series(1, List.of(COST, EFFECTIVENESS))));
    }
}
