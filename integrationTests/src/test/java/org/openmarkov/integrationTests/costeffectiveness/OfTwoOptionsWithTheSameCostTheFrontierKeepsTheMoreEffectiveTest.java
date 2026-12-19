/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.costeffectiveness;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.CEP;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.StrategyTree;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.costEffectiveness.CEDecisionResults;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Two options of a decision cost the same, 10, and one gives an effectiveness of 5 and the other of 3. The efficient
 * frontier of the decision, which the tab of frontier interventions and the line of the plane show, is the first
 * one alone, whichever comes first among the states of the decision.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class OfTwoOptionsWithTheSameCostTheFrontierKeepsTheMoreEffectiveTest {

    private static CEP option(double cost, double effectiveness) throws Exception {
        return new CEP(new StrategyTree[]{ null }, new double[]{ cost }, new double[]{ effectiveness }, new double[0],
                       0, Double.POSITIVE_INFINITY);
    }

    private static List<Integer> frontier(CEP... options) {
        return CEDecisionResults.frontierOptions(new Variable("D", "no", "yes"), options, List.of(0, 1), 1000);
    }

    @Test void whenTheMoreEffectiveComesFirst() throws Exception {
        assertEquals(List.of(0), frontier(option(10, 5), option(10, 3)));
    }

    @Test void whenTheMoreEffectiveComesLast() throws Exception {
        assertEquals(List.of(1), frontier(option(10, 3), option(10, 5)));
    }
}
