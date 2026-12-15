/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.testTags.TestSpeed;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A variable read from a file may have a precision of 0.5 or 0.25, which round to a multiple of the precision, also
 * when the value has ten million or more.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class RoundingToAHalfOrAQuarterGivesTheNearestMultipleTest {

    @Test void aSmallValueGoesToTheNearestMultiple() {
        assertEquals(3.5, Util.roundWithPrecision(3.3, "0.5"));
        assertEquals(-3.5, Util.roundWithPrecision(-3.3, "0.5"));
        assertEquals(3.25, Util.roundWithPrecision(3.3, "0.25"));
    }

    @Test void aValueOfTenMillionOrMoreKeepsItsSize() {
        assertEquals(12345679.0, Util.roundWithPrecision(12345678.9, "0.5"));
        assertEquals(12345678.75, Util.roundWithPrecision(12345678.8, "0.25"));
        assertEquals(20000000.0, Util.roundWithPrecision(20000000, "0.5"));
        assertEquals(20000000.0, Util.roundWithPrecision(20000000, "0.25"));
        assertEquals(-20000000.0, Util.roundWithPrecision(-20000000, "0.25"));
    }

    @Test void aValueTooLargeToHaveAFractionIsNotChanged() {
        assertEquals(1e20, Util.roundWithPrecision(1e20, "0.5"));
        assertEquals(-1e20, Util.roundWithPrecision(-1e20, "0.25"));
    }
}
