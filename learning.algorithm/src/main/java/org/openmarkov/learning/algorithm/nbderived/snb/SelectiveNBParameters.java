/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.algorithm.nbderived.snb;

import org.openmarkov.learning.core.algorithm.AlphaParameters;
import org.openmarkov.learning.core.algorithm.LearningParameters;

/**
 * The parameters of the selective naive Bayes classifier.
 *
 * @param alpha    between 0 and 1
 * @param forward  whether the search adds features, starting from none, rather than removing them, starting from all
 * @author Manuel Arias
 */
public record SelectiveNBParameters(double alpha, boolean forward) implements LearningParameters {

    public static final SelectiveNBParameters DEFAULT = new SelectiveNBParameters(AlphaParameters.DEFAULT_ALPHA, true);

    /**
     * @throws org.openmarkov.core.exception.InvalidArgumentException if alpha is not between 0 and 1
     */
    public SelectiveNBParameters {
        AlphaParameters.checkAlpha(alpha);
    }
}
