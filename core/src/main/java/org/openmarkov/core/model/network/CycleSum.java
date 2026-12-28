/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network;

import org.openmarkov.core.inference.TemporalOptions;

import java.util.Arrays;

/**
 * The ways of adding up the values of the points 0 to n of a temporal evolution, as defined in Elbasha and Chhatwal
 * (2016), with an interval of length one from each point to the next. Each sum adds up blocks of intervals: one
 * interval for the Riemann sums and the trapezoidal rule, two for Simpson's 1/3 rule and three for his 3/8 rule.
 *
 * @author jperez-martin
 */
public enum CycleSum {
    /** The value at the end of each interval: the transitions at the beginning of the cycle. */
    RIGHT_RIEMANN_SUM(1),
    /** The mean of the values at both ends of each interval: the transitions at the half of the cycle. */
    TRAPEZOIDAL_RULE(1),
    /** The value at the beginning of each interval: the transitions at the end of the cycle. */
    LEFT_RIEMANN_SUM(1),
    SIMPSONS_ONE_THIRD_RULE(2),
    SIMPSONS_THREE_EIGHTHS_RULE(3);

    private final int intervalsPerBlock;

    CycleSum(int intervalsPerBlock) {
        this.intervalsPerBlock = intervalsPerBlock;
    }

    /** @return the sum that gives the same total as {@code transition}, the moment of the transitions */
    public static CycleSum of(TemporalOptions.TransitionTime transition) {
        return switch (transition) {
            case BEGINNING -> RIGHT_RIEMANN_SUM;
            case HALF -> TRAPEZOIDAL_RULE;
            case END -> LEFT_RIEMANN_SUM;
        };
    }

    /** @return the intervals that each block of this sum adds up */
    public int getIntervalsPerBlock() {
        return intervalsPerBlock;
    }

    /**
     * @return whether this sum can add up {@code intervals} intervals: at least one block, and only whole blocks
     */
    public boolean admits(int intervals) {
        return intervals >= intervalsPerBlock && intervals % intervalsPerBlock == 0;
    }

    /**
     * @param values the value at each point, from 0 to n
     * @return for each point, what the block of intervals that ends in it contributes to the total; 0 for point 0,
     * where no block ends, and {@link Double#NaN} for each point inside a block
     */
    public double[] contributions(double[] values) {
        double[] contributions = new double[values.length];
        Arrays.fill(contributions, Double.NaN);
        contributions[0] = 0;
        for (int k = intervalsPerBlock; k < values.length; k += intervalsPerBlock) {
            contributions[k] = switch (this) {
                case LEFT_RIEMANN_SUM -> values[k - 1];
                case RIGHT_RIEMANN_SUM -> values[k];
                case TRAPEZOIDAL_RULE -> (values[k - 1] + values[k]) / 2;
                case SIMPSONS_ONE_THIRD_RULE -> (values[k - 2] + 4 * values[k - 1] + values[k]) / 3;
                case SIMPSONS_THREE_EIGHTHS_RULE ->
                        3 * (values[k - 3] + 3 * values[k - 2] + 3 * values[k - 1] + values[k]) / 8;
            };
        }
        return contributions;
    }

    /**
     * @param values the value at each point, from 0 to n
     * @return the sum of the whole blocks of intervals from point 0: the total when this sum {@link #admits} n
     */
    public double total(double[] values) {
        return Arrays.stream(contributions(values)).filter(contribution -> !Double.isNaN(contribution)).sum();
    }
}
