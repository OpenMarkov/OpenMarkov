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

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A numeric column that the model network does not discretize keeps its values: when there is no model network, when
 * it lacks the variable, and when it gives the variable states without intervals, whose order the column takes and to
 * which it adds the values that the model network lacks. So does a K-means column with fewer observed values than
 * intervals. A column that the model network discretizes takes its intervals.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AColumnTheModelNetworkDoesNotDiscretizeKeepsItsValuesTest {

    private static final int[][] CASES = {{0}, {1}, {1}, {0}, {1}};

    private static CaseDatabase database() {
        return new CaseDatabase(List.of(new Variable("X", "0", "1")), CASES);
    }

    private static CaseDatabase discretize(CaseDatabase database, Discretization.Option option, int intervals,
                                           ProbNet modelNet) throws Exception {
        Map<String, Discretization.Option> options = new HashMap<>(Map.of("X", option));
        Map<String, Integer> numIntervals = new HashMap<>(Map.of("X", intervals));
        return Discretization.process(database, options, numIntervals, modelNet);
    }

    private static List<String> states(CaseDatabase database) {
        return Arrays.stream(database.getVariables().getFirst().getStates()).map(State::getName).toList();
    }

    @Test
    void whenTheModelNetworkGivesItStatesWithoutIntervals() throws Exception {
        ProbNet modelNet = new ProbNet();
        modelNet.addNode(new Variable("X", "0", "1"), NodeType.CHANCE);
        CaseDatabase result = discretize(database(), Discretization.Option.MODEL_NET, 2, modelNet);
        assertEquals(List.of("0", "1"), states(result));
        assertArrayEquals(CASES, result.getCases());
    }

    @Test
    void aValueTheModelNetworkLacksIsKeptAsAnotherState() throws Exception {
        ProbNet modelNet = new ProbNet();
        modelNet.addNode(new Variable("X", "1", "0"), NodeType.CHANCE);
        CaseDatabase database = new CaseDatabase(List.of(new Variable("X", "0", "1", "2")), new int[][] {{0}, {2}, {1}});
        CaseDatabase result = discretize(database, Discretization.Option.MODEL_NET, 2, modelNet);
        assertEquals(List.of("1", "0", "2"), states(result));
        assertArrayEquals(new int[][] {{1}, {2}, {0}}, result.getCases());
    }

    @Test
    void whenThereIsNoModelNetwork() throws Exception {
        CaseDatabase result = discretize(database(), Discretization.Option.MODEL_NET, 2, null);
        assertEquals(List.of("0", "1"), states(result));
        assertArrayEquals(CASES, result.getCases());
    }

    @Test
    void whenTheModelNetworkLacksTheVariable() throws Exception {
        ProbNet modelNet = new ProbNet();
        modelNet.addNode(new Variable("Y", "0", "1"), NodeType.CHANCE);
        CaseDatabase result = discretize(database(), Discretization.Option.MODEL_NET, 2, modelNet);
        assertEquals(List.of("0", "1"), states(result));
        assertArrayEquals(CASES, result.getCases());
    }

    @Test
    void whenKMeansHasFewerObservedValuesThanIntervals() throws Exception {
        CaseDatabase result = discretize(database(), Discretization.Option.KMEANS, 6, null);
        assertEquals(List.of("0", "1"), states(result));
        assertArrayEquals(CASES, result.getCases());
    }

    @Test
    void aColumnTheModelNetworkDiscretizesTakesItsIntervals() throws Exception {
        ProbNet modelNet = new ProbNet();
        modelNet.addNode(new Variable("X", new State[] {new State("low"), new State("high")},
                                      new PartitionedInterval(new double[] {0, 0.5, 1}, new boolean[] {false, true, true}), 0.001),
                         NodeType.CHANCE);
        CaseDatabase result = discretize(database(), Discretization.Option.MODEL_NET, 2, modelNet);
        assertEquals(List.of("low", "high"), states(result));
        assertArrayEquals(CASES, result.getCases());
    }
}
