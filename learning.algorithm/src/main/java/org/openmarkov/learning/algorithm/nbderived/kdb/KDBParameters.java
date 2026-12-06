/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.algorithm.nbderived.kdb;

import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.learning.core.algorithm.AlphaParameters;
import org.openmarkov.learning.core.algorithm.LearningParameters;

/**
 * The parameters of the k-dependence Bayesian classifier.
 *
 * @param alpha        between 0 and 1
 * @param kDependence  the largest number of features that can be parents of a feature
 * @author Manuel Arias
 */
public record KDBParameters(double alpha, int kDependence) implements LearningParameters {

    public static final KDBParameters DEFAULT = new KDBParameters(AlphaParameters.DEFAULT_ALPHA, 0);

    /**
     * @throws InvalidArgumentException if alpha is not between 0 and 1 or k is negative
     */
    public KDBParameters {
        AlphaParameters.checkAlpha(alpha);
        if (kDependence < 0) {
            throw new InvalidArgumentException(kDependence, "k", "must be higher or equal to 0");
        }
    }
}
