/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.ThrowingSupplier;
import org.openmarkov.core.model.network.type.DecisionAnalysisNetworkType;
import org.openmarkov.core.testTags.TestSpeed;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The searches of the decisions above a node end in a network with a cycle, and give each decision once.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheDecisionsAboveANodeAreFoundInANetworkWithACycleTest {

    private final ProbNet net = new ProbNet(DecisionAnalysisNetworkType.getUniqueInstance());

    private Node node(String name, NodeType type) {
        return net.addNode(new Variable(name, "no", "yes"), type);
    }

    /** A → B → A, B → T and T → U, where T is the only decision. */
    private void aCycleAboveTheDecision() {
        Node a = node("A", NodeType.CHANCE);
        Node b = node("B", NodeType.CHANCE);
        Node t = node("T", NodeType.DECISION);
        net.addLink(a, b, true);
        net.addLink(b, a, true);
        net.addLink(b, t, true);
        net.addLink(t, net.addNode(new Variable("U"), NodeType.UTILITY), true);
    }

    private static <T> T inTime(ThrowingSupplier<T> search) {
        return assertTimeoutPreemptively(Duration.ofSeconds(10), search);
    }

    @Test void theDecisionBelowTheCycleGoesFirst() {
        aCycleAboveTheDecision();

        assertEquals(List.of(net.getNode("T")), inTime(() -> ProbNetOperations.getParentlessDecisions(net)));
        assertFalse(inTime(() -> ProbNetOperations.hasOrderAsymmetry(net)));
    }

    @Test void noDecisionIsAboveTheCycle() {
        aCycleAboveTheDecision();

        assertFalse(inTime(() -> ProbNetOperations.hasPredecessorDecision(net.getNode("T"), net)));
        assertEquals(List.of(), inTime(() -> ProbNetOperations.getPredecessorDecisions(net.getNode("A"), net)));
    }

    @Test void aSecondDecisionAfterTheCycleIsOrdered() {
        aCycleAboveTheDecision();
        Node second = node("S", NodeType.DECISION);
        net.addLink(net.getNode("T"), second, true);
        net.addLink(net.getNode("A"), second, true);

        assertFalse(inTime(() -> ProbNetOperations.hasOrderAsymmetry(net)));
        assertTrue(inTime(() -> ProbNetOperations.hasPredecessorDecision(second, net)));
        assertEquals(List.of(net.getNode("T")), inTime(() -> ProbNetOperations.getPredecessorDecisions(second, net)));
    }

    @Test void aDecisionReachedByTwoPathsAppearsOnce() {
        Node decision = node("D", NodeType.DECISION);
        Node result = node("R", NodeType.CHANCE);
        for (String name : List.of("X", "Y")) {
            Node between = node(name, NodeType.CHANCE);
            net.addLink(decision, between, true);
            net.addLink(between, result, true);
        }

        assertEquals(List.of(decision), ProbNetOperations.getPredecessorDecisions(result, net));
    }
}
