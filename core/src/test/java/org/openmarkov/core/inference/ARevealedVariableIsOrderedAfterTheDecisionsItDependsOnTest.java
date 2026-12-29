/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.inference;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.DecisionAnalysisNetworkType;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * In the partial order of a decision analysis network, a revealed variable goes after the last decision it depends on,
 * whichever decision reveals it.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ARevealedVariableIsOrderedAfterTheDecisionsItDependsOnTest {

    private final ProbNet net = new ProbNet(DecisionAnalysisNetworkType.getUniqueInstance());

    /** «Test», «Therapy» and «Afterwards» are made in this order; «Test» reveals «Result», on which «Therapy» acts. */
    @BeforeEach void setUp() {
        net.addNode(new Variable("Test", 2), NodeType.DECISION);
        net.addNode(new Variable("Therapy", 2), NodeType.DECISION);
        net.addNode(new Variable("Afterwards", 2), NodeType.DECISION);
        net.addNode(new Variable("Result", 2), NodeType.CHANCE);
        link("Test", "Therapy");
        link("Therapy", "Afterwards");
        link("Therapy", "Result");
        reveal("Test", "Result");
    }

    @Test void aResultThatDependsOnALaterDecision() {
        assertOrder(List.of("Test"), List.of("Therapy"), List.of("Result"), List.of("Afterwards"));
    }

    @Test void aResultThatDependsOnTheLastDecision() {
        link("Afterwards", "Result");

        assertOrder(List.of("Test"), List.of("Therapy"), List.of("Afterwards"), List.of("Result"));
    }

    @Test void aResultThatDoesNotDependOnALaterDecisionIsKnownBeforeIt() {
        net.addNode(new Variable("Quick result", 2), NodeType.CHANCE);
        reveal("Test", "Quick result");

        assertOrder(List.of("Test"), List.of("Quick result"), List.of("Therapy"), List.of("Result"),
                    List.of("Afterwards"));
    }

    /** «Report» does not depend on «Therapy», but «Result», which reveals it, does. */
    @Test void aVariableRevealedByAResultIsNotKnownBeforeTheResult() {
        net.addNode(new Variable("Report", 2), NodeType.CHANCE);
        reveal("Result", "Report");

        assertOrder(List.of("Test"), List.of("Therapy"), List.of("Result", "Report"), List.of("Afterwards"));
    }

    @SafeVarargs private void assertOrder(List<String>... expected) {
        assertEquals(List.of(expected), BasicOperations.calculatePartialOrder(net).stream()
                                                       .map(group -> group.stream().map(Variable::getName).toList())
                                                       .toList());
    }

    private void link(String from, String to) {
        net.addLink(net.getNode(from), net.getNode(to), true);
    }

    private void reveal(String from, String to) {
        net.addLink(net.getNode(from), net.getNode(to), true)
           .setRevealingStates(List.of(net.getVariable(from).getStates()));
    }
}
