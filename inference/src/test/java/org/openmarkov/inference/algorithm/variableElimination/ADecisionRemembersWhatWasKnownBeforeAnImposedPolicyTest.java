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
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEEvaluation;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEPropagation;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The first decision knows the symptom, and the last one comes after it. The utility is 1 if the last decision matches
 * the symptom, or the first decision, and 0 otherwise. The last decision remembers both, so the utility is 1 whatever
 * the policy imposed on the first one.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ADecisionRemembersWhatWasKnownBeforeAnImposedPolicyTest {

    private final Variable symptom = new Variable("Symptom", 2);
    private final Variable first = new Variable("First", 2);
    private final Variable last = new Variable("Last", 2);
    private final Variable utility = new Variable("Utility");
    private ProbNet net;

    @BeforeEach void aSymptomAndTwoDecisions() {
        net = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        utility.setDecisionCriterion(net.getDecisionCriteria().getFirst());
        net.addNode(symptom, NodeType.CHANCE);
        net.addNode(first, NodeType.DECISION);
        net.addNode(last, NodeType.DECISION);
        net.addNode(utility, NodeType.UTILITY);
        net.addLink(symptom, first, true);
        net.addLink(last, utility, true);
        setTable(symptom, PotentialRole.CONDITIONAL_PROBABILITY, List.of(symptom), 0.6, 0.4);
    }

    /** The policies copy the symptom, take each option half of the times and always take the same option. */
    @ParameterizedTest @ValueSource(strings = { "1 0 0 1", "0.5 0.5 0.5 0.5", "1 0 1 0" })
    void theLastDecisionMatchesTheSymptom(String policy) throws Exception {
        net.addLink(first, last, true);
        theUtilityIsOneIfTheLastDecisionMatches(symptom);
        setTable(first, PotentialRole.POLICY, List.of(first, symptom),
                 Arrays.stream(policy.split(" ")).mapToDouble(Double::parseDouble).toArray());

        assertTheUtilityIsOne();
    }

    @Test void theLastDecisionMatchesTheFirst() throws Exception {
        net.addLink(first, last, true);
        theUtilityIsOneIfTheLastDecisionMatches(first);
        setTable(first, PotentialRole.POLICY, List.of(first), 0.6, 0.4);

        assertTheUtilityIsOne();
    }

    @Test void theLastDecisionComesAfterAResultOfTheFirst() throws Exception {
        Variable result = new Variable("Result", 2);
        net.addNode(result, NodeType.CHANCE);
        net.addLink(first, result, true);
        net.addLink(result, last, true);
        setTable(result, PotentialRole.CONDITIONAL_PROBABILITY, List.of(result, first), 0.5, 0.5, 0.5, 0.5);
        theUtilityIsOneIfTheLastDecisionMatches(symptom);
        setTable(first, PotentialRole.POLICY, List.of(first), 0.5, 0.5);

        assertTheUtilityIsOne();
    }

    @ParameterizedTest @ValueSource(booleans = { false, true })
    void anotherDecisionIsMadeInBetween(boolean itHasAPolicy) throws Exception {
        Variable middle = new Variable("Middle", 2);
        net.addNode(middle, NodeType.DECISION);
        net.addLink(first, middle, true);
        net.addLink(middle, last, true);
        theUtilityIsOneIfTheLastDecisionMatches(symptom);
        setTable(first, PotentialRole.POLICY, List.of(first), 0.5, 0.5);
        if (itHasAPolicy) {
            setTable(middle, PotentialRole.POLICY, List.of(middle), 0.5, 0.5);
        }

        assertTheUtilityIsOne();
    }

    private void setTable(Variable variable, PotentialRole role, List<Variable> variables, double... values) {
        net.getNode(variable).setPotential(new TablePotential(variables, role, values));
    }

    private void theUtilityIsOneIfTheLastDecisionMatches(Variable matched) {
        net.addLink(matched, utility, true);
        net.getNode(utility).setPotential(new ExactDistrPotential(List.of(utility, matched, last),
                                                                  PotentialRole.UNSPECIFIED,
                                                                  new double[]{ 1, 0, 0, 1 }));
    }

    private void assertTheUtilityIsOne() throws Exception {
        VEPropagation propagation = new VEPropagation(net);
        propagation.setVariablesOfInterest(net.getVariables());

        assertEquals(1, new VEEvaluation(net).getUtility().getValues()[0], 1E-12);
        assertEquals(1, propagation.getPosteriorValues().get(utility).getValues()[0], 1E-12);
    }
}
