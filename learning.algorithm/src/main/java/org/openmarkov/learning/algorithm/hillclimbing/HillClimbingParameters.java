/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.algorithm.hillclimbing;

import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.learning.core.algorithm.AlphaParameters;
import org.openmarkov.learning.core.algorithm.LearningParameters;

import java.util.Objects;

/**
 * The parameters of the hill climbing algorithm.
 *
 * @param alpha          between 0 and 1
 * @param metric         the name of the metric that scores each network, as {@code @MetricType} gives it
 * @param maxNumParents  the largest number of parents of a node; 0 means no limit
 * @author Manuel Arias
 */
public record HillClimbingParameters(double alpha, String metric, int maxNumParents) implements LearningParameters {

    public static final HillClimbingParameters DEFAULT =
            new HillClimbingParameters(AlphaParameters.DEFAULT_ALPHA, "K2", 5);

    /**
     * @throws InvalidArgumentException if alpha is not between 0 and 1 or the maximum number of parents is negative
     */
    public HillClimbingParameters {
        AlphaParameters.checkAlpha(alpha);
        Objects.requireNonNull(metric, "metric");
        if (maxNumParents < 0) {
            throw new InvalidArgumentException(maxNumParents, "maxNumParents",
                                               "must be an integer greater or equal to 0 (0 = unlimited)");
        }
    }
}
