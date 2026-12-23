/*
 * Copyright (c) CISIAD, UNED, Spain,  2018. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.modelUncertainty;

import org.junit.jupiter.api.Test;
import org.openmarkov.core.exception.InvalidArgumentException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * @author manolo
 */
public class TriangularFunctionTest extends ProbDensFunctionTest {
    
    @Override public ProbDensFunction newProbDensFunctionInstance() {
        return new TriangularFunction();
    }
    
    @Override public double[] initializeParams() {
        return new double[]{3.0, 11.0, 5.0};
    }

    @Test
    void theModeCanBeAtEitherEnd() {
        assertDoesNotThrow(() -> new TriangularFunction(0, 0.2, 0).verifyParametersDomain(true));
        assertDoesNotThrow(() -> new TriangularFunction(0.8, 1, 1).verifyParametersDomain(true));
    }

    @Test
    void theModeCannotBeOutsideTheRangeNorTheRangeEmpty() {
        assertThrows(InvalidArgumentException.class,
                     () -> new TriangularFunction(0, 0.2, -0.1).verifyParametersDomain(true));
        assertThrows(InvalidArgumentException.class,
                     () -> new TriangularFunction(0, 0.2, 0.3).verifyParametersDomain(true));
        assertThrows(InvalidArgumentException.class,
                     () -> new TriangularFunction(0.2, 0.2, 0.2).verifyParametersDomain(true));
    }
}
