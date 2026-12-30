/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.inference.algorithm;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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

    /** The disease is absent 0.7 of the times, and then there is no stage. The treatment is worth 1 if it is right. */
    @ParameterizedTest @CsvSource({ "NOTHING_ELSE, 0.7", "A_UTILITY_OF_THE_STAGE, 1.6", "A_DECISION_BEFORE, 2.7",
            "A_UTILITY_OF_THE_TREATMENT_AND_THE_STAGE, 1.3" })
    void aHiddenNodeRulesOutAnother(Addition addition, double expected) throws Exception {
        Variable disease = new Variable("Disease", "absent", "present");
        Variable stage = new Variable("Stage", "early", "late");
        addChance(disease, List.of(), 0.7, 0.3);
        addChance(stage, List.of(disease), 0, 0, 0.5, 0.5);
        forbid(disease, 0, stage, 0);
        forbid(disease, 0, stage, 1);
        net.addNode(treat, NodeType.DECISION);
        addUtility(List.of(treat, disease), 1, 0, 0, 1);
        switch (addition) {
            case NOTHING_ELSE -> { }
            case A_UTILITY_OF_THE_STAGE -> addUtility("Second", List.of(stage), 2, 4);
            case A_DECISION_BEFORE -> {
                Variable refer = new Variable("Refer", "no", "yes");
                net.addNode(refer, NodeType.DECISION);
                net.addLink(refer, treat, true);
                addUtility("Second", List.of(refer), 0, 2);
            }
            case A_UTILITY_OF_THE_TREATMENT_AND_THE_STAGE -> addUtility("Second", List.of(treat, stage), 0, 2, 4, 0);
        }

        assertUtility(expected);
    }

    /**
     * A contraindication, half of the times, leaves only the analysis. The treatment is worth 5 if it is right, and
     * without a revealed result it is right half of the times.
     */
    @ParameterizedTest @CsvSource({ "true, 5", "false, 3.75" })
    void anObservationLimitsADecisionThatReveals(boolean theAnalysisRevealsToo, double expected) throws Exception {
        Variable contraindication = new Variable("Contraindication", "absent", "present");
        Variable test = new Variable("Test", "analysis", "biopsy");
        Variable result = new Variable("Result", "negative", "positive");
        addObserved(contraindication, List.of(), 0.5, 0.5);
        net.addNode(test, NodeType.DECISION);
        net.addLink(contraindication, test, true);
        forbid(contraindication, 1, test, 1);
        addChance(result, List.of(test), 0.5, 0.5, 0.5, 0.5);
        reveal(test, result, theAnalysisRevealsToo ? new int[] { 0, 1 } : new int[] { 1 });
        net.addNode(treat, NodeType.DECISION);
        net.addLink(test, treat, true);
        addUtility(List.of(treat, result), 5, 0, 0, 5);

        assertUtility(expected);
    }

    private enum Addition {
        NOTHING_ELSE, A_UTILITY_OF_THE_STAGE, A_DECISION_BEFORE, A_UTILITY_OF_THE_TREATMENT_AND_THE_STAGE
    }

    private void reveal(Variable parent, Variable child, int... states) {
        net.getLink(net.getNode(parent), net.getNode(child), true).setRevealingStates(
                Arrays.stream(states).mapToObj(state -> parent.getStates()[state]).toList());
    }

    private void addUtility(List<Variable> parents, double... values) {
        addUtility("Utility", parents, values);
    }

    private void addUtility(String name, List<Variable> parents, double... values) {
        addUtility(name, net.getDecisionCriteria().getFirst(), parents, values);
    }
}
