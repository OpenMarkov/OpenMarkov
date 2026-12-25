/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.stochasticPropagationOutput;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.testTags.TestSpeed;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * «Export stochastic propagation data» refuses, before calculating, a number of samples that is not a whole number of
 * 1 or more.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheNumberOfSamplesIsAWholeNumberTest {

    @ParameterizedTest(name = "«{0}»")
    @ValueSource(strings = {"10 000", "10k", "-5", "0", "3000000000", ""})
    void whatIsNotAWholeNumberIsRefused(String written) {
        Throwable refused = assertThrows(UnrecoverableException.class,
                                         () -> StochasticPropagationOutputFrame.numberOfSamples(written)).getCause();

        assertInstanceOf(InvalidArgumentException.class, refused);
        assertTrue(refused.getMessage().contains("must be a whole number between 1 and 2147483647"), refused.getMessage());
    }

    @Test void aWholeNumberIsTaken() {
        assertEquals(10_000, StochasticPropagationOutputFrame.numberOfSamples("10000"));
        assertEquals(25, StochasticPropagationOutputFrame.numberOfSamples(" 25 "));
    }
}
