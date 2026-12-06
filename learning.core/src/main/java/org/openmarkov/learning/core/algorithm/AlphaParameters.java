/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.core.algorithm;

import org.openmarkov.core.exception.InvalidArgumentException;

/**
 * The parameters of an algorithm whose only parameter is alpha, the number added to every count when the tables are
 * learned.
 *
 * @param alpha between 0 and 1
 * @author Manuel Arias
 */
public record AlphaParameters(double alpha) implements LearningParameters {

    /** The alpha that every algorithm uses when nobody has chosen another. */
    public static final double DEFAULT_ALPHA = 0.5;

    public static final AlphaParameters DEFAULT = new AlphaParameters(DEFAULT_ALPHA);

    /**
     * @throws InvalidArgumentException if alpha is not between 0 and 1
     */
    public AlphaParameters {
        checkAlpha(alpha);
    }

    /**
     * @throws InvalidArgumentException if {@code alpha} is not between 0 and 1
     */
    public static void checkAlpha(double alpha) {
        if (!(alpha >= 0 && alpha <= 1)) {
            throw new InvalidArgumentException(alpha, "alpha", "must be between 0 and 1");
        }
    }
}
