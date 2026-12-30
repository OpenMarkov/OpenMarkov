/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.inference.algorithm;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.Arrays;
import java.util.List;

/**
 * In an asymmetric decision analysis network, the optimal strategy and the tree of any depth are worth what is worked
 * out by hand.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AnAsymmetricNetworkIsEvaluatedTest extends HandMadeDecisionNetwork {

    private final Variable treat = new Variable("Treat", "no", "yes");

    /** The sign is known only with the symptom: 0.5 * 2.5 + 0.5 * 5. */
    @Test void anObservedNodeRevealsAnotherInOneState() throws Exception {
        Variable symptom = new Variable("Symptom", "absent", "present");
        Variable sign = new Variable("Sign", "negative", "positive");
        addObserved(symptom, List.of(), 0.5, 0.5);
        addChance(sign, List.of(symptom), 0.5, 0.5, 0.5, 0.5);
        reveal(symptom, sign, 1);
        net.addNode(treat, NodeType.DECISION);
        addUtility(List.of(treat, sign), 5, 0, 0, 5);

        assertUtility(3.75);
    }

    /** With the test, the detail is known only after a positive result: 0.5 * 8 + 0.5 * 10. Without it, 5. */
    @Test void aNodeThatADecisionRevealsRevealsAnotherInOneState() throws Exception {
        Variable test = new Variable("Test", "no", "yes");
        Variable result = new Variable("Result", "negative", "positive");
        Variable detail = new Variable("Detail", "low", "high");
        net.addNode(test, NodeType.DECISION);
        addChance(result, List.of(test), 0.5, 0.5, 0.5, 0.5);
        reveal(test, result, 1);
        addChance(detail, List.of(result), 0.8, 0.2, 0.2, 0.8);
        reveal(result, detail, 1);
        net.addNode(treat, NodeType.DECISION);
        net.addLink(test, treat, true);
        addUtility(List.of(treat, detail), 10, 0, 0, 10);

        assertUtility(9);
    }

    private void reveal(Variable parent, Variable child, int... states) {
        net.getLink(net.getNode(parent), net.getNode(child), true).setRevealingStates(
                Arrays.stream(states).mapToObj(state -> parent.getStates()[state]).toList());
    }

    private void addUtility(List<Variable> parents, double... values) {
        addUtility("Utility", net.getDecisionCriteria().getFirst(), parents, values);
    }
}
