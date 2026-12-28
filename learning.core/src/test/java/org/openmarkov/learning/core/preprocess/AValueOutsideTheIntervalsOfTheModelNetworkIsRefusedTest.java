/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.core.preprocess;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.PartitionedInterval;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.learning.core.exception.ValuesOutsideTheIntervalsException;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A database with values above or below the intervals that the model network gives to a variable is refused, with a
 * message that says which values and which variable. A missing value is not one of them.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AValueOutsideTheIntervalsOfTheModelNetworkIsRefusedTest {

    /** Discretizes the temperatures with «normal» in [35, 37.5] and «fever» in (37.5, 42). */
    private static CaseDatabase discretize(String... temperatures) throws Exception {
        ProbNet modelNet = new ProbNet();
        modelNet.addNode(new Variable("Temperature", new State[]{new State("normal"), new State("fever")},
                                      new PartitionedInterval(new double[]{35, 37.5, 42},
                                                              new boolean[]{false, true, false}), 0.01),
                         NodeType.CHANCE);
        int[][] cases = IntStream.range(0, temperatures.length).mapToObj(i -> new int[]{i}).toArray(int[][]::new);
        return Discretization.process(new CaseDatabase(List.of(new Variable("Temperature", temperatures)), cases),
                                      modelNet);
    }

    @Test
    void aboveAndBelow() {
        ValuesOutsideTheIntervalsException refusal = assertThrows(
                ValuesOutsideTheIntervalsException.class, () -> discretize("45", "36", "30", "38", "42"));

        assertEquals("30.0, 42.0, 45.0 of Temperature, whose intervals cover [35.0, 42.0)", refusal.valuesOutside);
        assertTrue(refusal.toString().contains(refusal.valuesOutside), refusal.toString());
    }

    @Test
    void theValuesInsideTakeTheirIntervalAndAMissingOneIsKept() throws Exception {
        CaseDatabase result = discretize("35", "37.5", "38", "?");

        assertArrayEquals(new int[][]{{0}, {0}, {1}, {2}}, result.getCases());
        assertEquals("?", result.getVariables().getFirst().getStateName(2));
    }
}
