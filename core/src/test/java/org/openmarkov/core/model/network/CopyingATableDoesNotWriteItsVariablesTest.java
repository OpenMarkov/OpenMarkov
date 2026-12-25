/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Writing a variable is slow, so copying a table does it only for the message about a variable that is missing.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class CopyingATableDoesNotWriteItsVariablesTest {

    /** A variable that counts how many times it is written. */
    private static class CountingVariable extends Variable {
        int timesWritten;

        CountingVariable(String name) {
            super(name, "no", "yes");
        }

        @Override public String toString() {
            timesWritten++;
            return super.toString();
        }
    }

    private final CountingVariable variable = new CountingVariable("A");
    private final Potential table = new TablePotential(List.of(variable), PotentialRole.CONDITIONAL_PROBABILITY,
                                                       new double[]{0.3, 0.7});

    @Test void aCopyDoesNotWriteTheVariables() {
        ProbNet copyNet = new ProbNet();
        Variable copied = new Variable("A", "no", "yes");
        copyNet.addNode(copied, NodeType.CHANCE);

        Potential copy = table.deepCopy(copyNet);

        assertSame(copied, copy.getVariable(0));
        assertEquals(0, variable.timesWritten);
    }

    @Test void theMessageAboutAMissingVariableSaysWhatWasBeingCopied() {
        InvalidArgumentException failure = assertThrows(InvalidArgumentException.class,
                                                        () -> table.deepCopy(new ProbNet()));

        assertTrue(failure.getMessage().contains("TablePotential over ["), failure.getMessage());
    }
}
