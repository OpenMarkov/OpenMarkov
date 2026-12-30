/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.inference.common;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.core.testTags.TestSpeed;

import javax.swing.JTextField;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * The number of cycles is read from its field as a whole number, with or without spaces around it, not less than 1 nor
 * than the last cycle drawn in the network; any other text is refused with a message that names the field.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheNumberOfCyclesIsAWholeNumberTest {

    @ParameterizedTest(name = "«{0}»")
    @CsvSource(ignoreLeadingAndTrailingWhitespace = false, value = {"20,20", " 20 ,20", "2,2"})
    void aWholeNumberIsTaken(String written, int expected) {
        assertEquals(expected, InferenceOptionsDialog.numberOfCyclesIn(new JTextField(written), networkUpToCycle(2)));
    }

    @ParameterizedTest(name = "«{0}»")
    @ValueSource(strings = {"abc", "10.5", "", "3000000000"})
    void anyOtherTextIsRefused(String written) {
        UnrecoverableException thrown = assertThrows(
                UnrecoverableException.class,
                () -> InferenceOptionsDialog.numberOfCyclesIn(new JTextField(written), networkUpToCycle(2)));

        assertEquals("Argument Number of cycles (" + written
                     + ") is invalid because it must be a whole number, 2147483647 at most.",
                     thrown.getCause().getMessage());
    }

    @ParameterizedTest(name = "{0} with the network drawn up to cycle {1}")
    @CsvSource(delimiter = '|', value = {
            "1 | 2 | it must be at least 2, the last cycle drawn in the network",
            "0 | 1 | it must be at least 1, the last cycle drawn in the network",
            "-3 | 1 | it must be at least 1, the last cycle drawn in the network",
            "0 | 0 | it must be at least 1",
            "-3 | 0 | it must be at least 1"})
    void fewerCyclesThanThoseDrawnAreRefused(String written, int lastCycle, String reason) {
        UnrecoverableException thrown = assertThrows(
                UnrecoverableException.class,
                () -> InferenceOptionsDialog.numberOfCyclesIn(new JTextField(written), networkUpToCycle(lastCycle)));

        assertEquals("Argument Number of cycles (" + written + ") is invalid because " + reason + ".",
                     thrown.getCause().getMessage());
    }

    private static ProbNet networkUpToCycle(int last) {
        ProbNet network = new ProbNet(MIDType.getUniqueInstance());
        network.addNode(new Variable("Atemporal", "no", "yes"), NodeType.CHANCE);
        for (int cycle = 0; cycle <= last; cycle++) {
            network.addNode(new Variable("State [" + cycle + "]", "no", "yes"), NodeType.CHANCE);
        }
        return network;
    }
}
