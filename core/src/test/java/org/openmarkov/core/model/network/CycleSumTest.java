/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network;

import org.junit.jupiter.api.Test;
import org.openmarkov.core.inference.TemporalOptions.TransitionTime;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A cost of 100, 200, 300 and 400 in the cycles 0 to 3 of a temporal evolution, and the cube of the cycle, for which
 * Simpson's rules are exact.
 *
 * @author jperez-martin
 */
class CycleSumTest {

    private static final double[] COSTS = {100, 200, 300, 400};

    @Test void eachIntervalContributesTheValueTheSumGivesIt() {
        assertArrayEquals(new double[] {0, 100, 200, 300}, CycleSum.LEFT_RIEMANN_SUM.contributions(COSTS), 1E-9);
        assertArrayEquals(new double[] {0, 200, 300, 400}, CycleSum.RIGHT_RIEMANN_SUM.contributions(COSTS), 1E-9);
        assertArrayEquals(new double[] {0, 150, 250, 350}, CycleSum.TRAPEZOIDAL_RULE.contributions(COSTS), 1E-9);
    }

    @Test void simpsonsRulesContributeOnlyWhereABlockEnds() {
        double[] cubes = {0, 1, 8, 27, 64, 125, 216};
        double[] oneThird = CycleSum.SIMPSONS_ONE_THIRD_RULE.contributions(cubes);
        assertEquals(0, oneThird[0]);
        assertTrue(Double.isNaN(oneThird[1]) && Double.isNaN(oneThird[3]) && Double.isNaN(oneThird[5]));
        assertEquals(Math.pow(2, 4) / 4, oneThird[2], 1E-9);
        assertEquals(Math.pow(6, 4) / 4, CycleSum.SIMPSONS_ONE_THIRD_RULE.total(cubes), 1E-9);
        double[] threeEighths = CycleSum.SIMPSONS_THREE_EIGHTHS_RULE.contributions(cubes);
        assertTrue(Double.isNaN(threeEighths[1]) && Double.isNaN(threeEighths[2]));
        assertEquals(Math.pow(3, 4) / 4, threeEighths[3], 1E-9);
        assertEquals(Math.pow(6, 4) / 4, CycleSum.SIMPSONS_THREE_EIGHTHS_RULE.total(cubes), 1E-9);
    }

    @Test void simpsonsRulesNeedWholeBlocks() {
        assertTrue(CycleSum.TRAPEZOIDAL_RULE.admits(1));
        assertFalse(CycleSum.TRAPEZOIDAL_RULE.admits(0));
        assertTrue(CycleSum.SIMPSONS_ONE_THIRD_RULE.admits(4));
        assertFalse(CycleSum.SIMPSONS_ONE_THIRD_RULE.admits(3));
        assertFalse(CycleSum.SIMPSONS_ONE_THIRD_RULE.admits(0));
        assertTrue(CycleSum.SIMPSONS_THREE_EIGHTHS_RULE.admits(6));
        assertFalse(CycleSum.SIMPSONS_THREE_EIGHTHS_RULE.admits(4));
    }

    /** The total is the one of the expanded network with each moment of the transitions. */
    @Test void eachMomentOfTheTransitionsIsOneOfTheSums() {
        assertEquals(CycleSum.RIGHT_RIEMANN_SUM, CycleSum.of(TransitionTime.BEGINNING));
        assertEquals(CycleSum.TRAPEZOIDAL_RULE, CycleSum.of(TransitionTime.HALF));
        assertEquals(CycleSum.LEFT_RIEMANN_SUM, CycleSum.of(TransitionTime.END));
        assertEquals(200 + 300 + 400, CycleSum.RIGHT_RIEMANN_SUM.total(COSTS), 1E-9);
        assertEquals(100 / 2.0 + 200 + 300 + 400 / 2.0, CycleSum.TRAPEZOIDAL_RULE.total(COSTS), 1E-9);
        assertEquals(100 + 200 + 300, CycleSum.LEFT_RIEMANN_SUM.total(COSTS), 1E-9);
    }
}
