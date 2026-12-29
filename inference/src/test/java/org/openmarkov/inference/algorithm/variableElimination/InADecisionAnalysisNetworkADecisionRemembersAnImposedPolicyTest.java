/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.inference.algorithm.variableElimination;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.DecisionAnalysisNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.evaluation.DANDecompositionIntoSymmetricDANsEvaluation;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEEvaluation;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEPropagation;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The symptom is always observed, and the first decision, which has an imposed policy, reveals a result. The utility is
 * 1 if a decision matches one of the three, and 0 otherwise.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class InADecisionAnalysisNetworkADecisionRemembersAnImposedPolicyTest {

    private final Variable symptom = new Variable("Symptom", 2);
    private final Variable first = new Variable("First", 2);
    private final Variable result = new Variable("Result", 2);
    private final Variable last = new Variable("Last", 2);
    private final Variable utility = new Variable("Utility");
    private ProbNet net;

    @BeforeEach void aSymptomAndTwoDecisions() {
        net = new ProbNet(DecisionAnalysisNetworkType.getUniqueInstance());
        utility.setDecisionCriterion(net.getDecisionCriteria().getFirst());
        net.addNode(symptom, NodeType.CHANCE).setAlwaysObserved(true);
        net.addNode(first, NodeType.DECISION);
        net.addNode(result, NodeType.CHANCE);
        net.addNode(last, NodeType.DECISION);
        net.addNode(utility, NodeType.UTILITY);
        net.addLink(net.getNode(first), net.getNode(result), true).setRevealingStates(List.of(first.getStates()));
        net.addLink(first, last, true);
        setTable(symptom, PotentialRole.CONDITIONAL_PROBABILITY, List.of(symptom), 0.6, 0.4);
        setTable(first, PotentialRole.POLICY, List.of(first), 0.6, 0.4);
        setTable(result, PotentialRole.CONDITIONAL_PROBABILITY, List.of(result, first), 0.7, 0.3, 0.4, 0.6);
    }

    @ParameterizedTest @ValueSource(strings = { "Symptom", "First", "Result" })
    void theLastDecisionMatchesWhatIsKnown(String known) throws Exception {
        theUtilityIsOneIfItMatches(last, net.getVariable(known));

        assertTheUtilityIs(1);
    }

    @ParameterizedTest @ValueSource(strings = { "Symptom", "First", "Result" })
    void theLastDecisionMatchesWhatIsKnownWithAnotherDecisionBefore(String known) throws Exception {
        aDecisionBeforeTheFirst();
        theUtilityIsOneIfItMatches(last, net.getVariable(known));

        assertTheUtilityIs(1);
    }

    /** The most frequent option of the policy has probability 0.6. */
    @Test void aDecisionBeforeThePolicyDoesNotKnowWhatItWillTake() throws Exception {
        theUtilityIsOneIfItMatches(aDecisionBeforeTheFirst(), first);

        assertTheUtilityIs(0.6);
    }

    private Variable aDecisionBeforeTheFirst() {
        Variable before = new Variable("Before", 2);
        net.addNode(before, NodeType.DECISION);
        net.addLink(before, first, true);
        return before;
    }

    private void theUtilityIsOneIfItMatches(Variable decision, Variable matched) {
        net.addLink(decision, utility, true);
        net.addLink(matched, utility, true);
        net.getNode(utility).setPotential(new ExactDistrPotential(List.of(utility, decision, matched),
                                                                  PotentialRole.UNSPECIFIED, new double[]{ 1, 0, 0, 1 }));
    }

    private void setTable(Variable variable, PotentialRole role, List<Variable> variables, double... values) {
        net.getNode(variable).setPotential(new TablePotential(variables, role, values));
    }

    private void assertTheUtilityIs(double expected) throws Exception {
        assertEquals(expected, new VEEvaluation(net).getUtility().getValues()[0], 1e-9);
        assertEquals(expected, new DANDecompositionIntoSymmetricDANsEvaluation(net).getUtility().getValues()[0], 1e-9);
        VEPropagation propagation = new VEPropagation(net);
        propagation.setVariablesOfInterest(List.of(utility));
        assertEquals(expected, propagation.getPosteriorValues().get(utility).getValues()[0], 1e-9);
    }
}
