/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.testTags.TestSpeed;

import java.lang.reflect.InvocationTargetException;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The text of an unexpected error, which the user sends to the developers, has the causes of the error and where each
 * one was thrown.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheWindowOfAnErrorNamesItsCauseTest {

    @Test void theCauseOfAWrappedErrorIsInTheText() {
        String text = UnexpectedThrowableDialog.stringifyThrowable(
                new InvocationTargetException(new StringIndexOutOfBoundsException("Range [0, 20) out of bounds")));

        assertTrue(text.startsWith(InvocationTargetException.class.getName()), text);
        assertTrue(text.contains("Caused by: " + StringIndexOutOfBoundsException.class.getName()
                                 + ": Range [0, 20) out of bounds"), text);
        assertTrue(text.contains(getClass().getName() + ".theCauseOfAWrappedErrorIsInTheText"), text);
    }
}
