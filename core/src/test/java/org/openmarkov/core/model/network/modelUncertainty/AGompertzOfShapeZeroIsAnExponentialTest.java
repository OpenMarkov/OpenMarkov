/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.modelUncertainty;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.testTags.TestSpeed;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The time drawn from a Gompertz of shape 0 is that of the exponential of the same rate.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AGompertzOfShapeZeroIsAnExponentialTest {

    @Test void itsQuantilesAreThoseOfTheExponential() {
        GompertzFunction gompertz = new GompertzFunction(0, 0.5);
        GompertzFunction almostZero = new GompertzFunction(1e-9, 0.5);

        assertEquals(0, gompertz.getInverseCumulativeDistributionFunction(0), 1e-12);
        assertEquals(1.3863, gompertz.getInverseCumulativeDistributionFunction(0.5), 1e-4);
        for (double probability : new double[]{0.1, 0.5, 0.9}) {
            assertEquals(almostZero.getInverseCumulativeDistributionFunction(probability),
                         gompertz.getInverseCumulativeDistributionFunction(probability), 1e-5);
        }
    }
}
