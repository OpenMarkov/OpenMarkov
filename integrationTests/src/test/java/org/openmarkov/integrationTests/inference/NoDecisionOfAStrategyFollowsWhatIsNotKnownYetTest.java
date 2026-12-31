/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.inference;

import networks.NetworkPredicate;
import networks.Networks;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.openmarkov.core.inference.BasicOperations;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.StrategyTree;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEOptimalIntervention;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import java.net.URL;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In the optimal strategy of the influence diagrams of the repository, no decision comes after something that is not
 * known when it is made.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
class NoDecisionOfAStrategyFollowsWhatIsNotKnownYetTest {

    /** All but the two of the repository that are there because this version does not read them. */
    static Stream<URL> influenceDiagrams() {
        return Stream.concat(Networks.getNetworks(NetworkPredicate.ofType(InfluenceDiagramType.getUniqueInstance()))
                                     .filter(url -> !url.getPath().matches(".*ID-decide-test-0\\.\\d\\.0\\.pgmx")),
                             Stream.of(NoDecisionOfAStrategyFollowsWhatIsNotKnownYetTest.class
                                               .getResource("/networks/id/ID-three-dec-two-util.pgmx")));
    }

    @ParameterizedTest @MethodSource("influenceDiagrams")
    void theStrategyIsInOrder(URL diagram) throws Exception {
        ProbNet net = new PGMXReader().read(diagram).probNet();
        List<List<String>> order = BasicOperations.calculatePartialOrder(net).stream()
                                                  .map(group -> group.stream().map(Variable::getName).toList()).toList();

        assertInOrder(new VEOptimalIntervention(net).getOptimalIntervention(), 0, order);
    }

    private static void assertInOrder(StrategyTree strategy, int previous, List<List<String>> order) {
        String variable = strategy.getRootVariable().getName();
        int position = 0;
        while (!order.get(position).contains(variable)) {
            position++;
        }
        assertTrue(position >= previous, variable + " comes too late");
        for (StrategyTree next : strategy.getNextInterventions()) {
            assertInOrder(next, position, order);
        }
    }
}
