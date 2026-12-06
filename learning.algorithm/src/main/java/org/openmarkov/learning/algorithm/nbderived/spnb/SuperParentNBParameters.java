/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.algorithm.nbderived.spnb;

import org.openmarkov.learning.core.algorithm.AlphaParameters;
import org.openmarkov.learning.core.algorithm.LearningParameters;

/**
 * The parameters of the superparent naive Bayes classifier.
 *
 * @param alpha             between 0 and 1
 * @param sameSuperParent   whether the superparent chosen in the first step is kept in the next ones
 * @author Manuel Arias
 */
public record SuperParentNBParameters(double alpha, boolean sameSuperParent) implements LearningParameters {

    public static final SuperParentNBParameters DEFAULT =
            new SuperParentNBParameters(AlphaParameters.DEFAULT_ALPHA, true);

    /**
     * @throws org.openmarkov.core.exception.InvalidArgumentException if alpha is not between 0 and 1
     */
    public SuperParentNBParameters {
        AlphaParameters.checkAlpha(alpha);
    }
}
