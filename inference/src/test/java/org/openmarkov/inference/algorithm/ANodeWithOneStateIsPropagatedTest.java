/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.inference.algorithm;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.huginPropagation.HuginPropagation;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEPropagation;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

/**
 * A node with only one state and some parent has probability 1 whatever the findings in other nodes, with the two
 * exact algorithms.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ANodeWithOneStateIsPropagatedTest extends HandMadeNetwork {

    private final Variable parent = new Variable("Parent", "no", "yes");
    private final Variable child = new Variable("Child", "only");
    private final Variable apart = new Variable("Apart", "no", "yes");

    ANodeWithOneStateIsPropagatedTest() {
        super(BayesianNetworkType.getUniqueInstance());
        addChance(parent, List.of(), 0.3, 0.7);
        addChance(child, List.of(parent), 1, 1);
        addChance(apart, List.of(), 0.4, 0.6);
    }

    @ParameterizedTest @ValueSource(strings = { "Parent", "Apart" })
    void withAFindingInAnotherNode(String observed) throws Exception {
        assertProbabilityOne(net.getVariable(observed), child);
    }

    @Test void twoSuchNodesInAChain() throws Exception {
        Variable grandchild = new Variable("Grandchild", "single");
        addChance(grandchild, List.of(child), 1);

        assertProbabilityOne(parent, child, grandchild);
        assertProbabilityOne(apart, child, grandchild);
    }

    private void assertProbabilityOne(Variable observed, Variable... certain) throws Exception {
        EvidenceCase evidence = findingInTheFirstState(observed);
        HuginPropagation hugin = new HuginPropagation(net);
        hugin.setPreResolutionEvidence(evidence);
        for (Variable variable : certain) {
            assertArrayEquals(new double[] { 1 }, variableElimination(net, evidence, variable), DELTA);
            assertArrayEquals(new double[] { 1 }, hugin.getPosteriorValues().get(variable).getValues(), DELTA);
        }
    }

    private static double[] variableElimination(ProbNet net, EvidenceCase evidence, Variable variable)
            throws Exception {
        VEPropagation propagation = new VEPropagation(net);
        propagation.setVariablesOfInterest(net.getVariables());
        propagation.setPreResolutionEvidence(evidence);
        return propagation.getPosteriorValues().get(variable).getValues();
    }

    private static EvidenceCase findingInTheFirstState(Variable variable) throws Exception {
        EvidenceCase evidence = new EvidenceCase();
        evidence.addFinding(new Finding(variable, variable.getStates()[0]));
        return evidence;
    }

    /** In a decision analysis network, a node that a finding rules out is left with zeros, like any other node. */
    @Nested class RuledOutByAFinding extends HandMadeNetwork {

        @Test void theNodeIsLeftWithZeros() throws Exception {
            Variable symptom = new Variable("Symptom", "absent", "present");
            Variable sign = new Variable("Sign", "only");
            addObserved(symptom, List.of(), 0.8, 0.2);
            addChance(sign, List.of(symptom), 0, 1);
            forbid(symptom, 0, sign, 0);

            assertArrayEquals(new double[] { 0 }, variableElimination(net, findingInTheFirstState(symptom), sign), DELTA);
        }
    }
}
