/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.inference.algorithm.variableElimination;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.model.network.CEP;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.DecisionAnalysisNetworkType;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.model.network.type.NetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.evaluation.DANDecompositionIntoSymmetricDANsEvaluation;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VECEAnalysis;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEEvaluation;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A network with a decision, whether to do a test, on which no utility depends gives the same results as if doing the
 * test had a cost of 0. The result of the test depends on the disease and on the symptom, and the therapy is chosen
 * without knowing it.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ADecisionOnWhichNoUtilityDependsTest {

    private static final double TOLERANCE = 1e-9;

    private final Criterion cost = new Criterion("cost", "euro");
    private final Criterion effectiveness = new Criterion("effectiveness", "QALY");
    private final Variable symptom = new Variable("Symptom", "absent", "present");
    private final Variable disease = new Variable("Disease", "absent", "present");
    private final Variable test = new Variable("Do test?", "no", "yes");
    private final Variable result = new Variable("Result", "not done", "negative", "positive");
    private final Variable therapy = new Variable("Therapy", "no", "yes");

    /** @param testHasCost whether there is a utility that is 0 with every option of the decision about the test */
    private ProbNet network(NetworkType type, List<Criterion> criteria, boolean testHasCost) {
        cost.setCECriterion(Criterion.CECriterion.Cost);
        effectiveness.setCECriterion(Criterion.CECriterion.Effectiveness);
        ProbNet net = new ProbNet(type);
        net.setDecisionCriteria(new ArrayList<>(criteria));
        PotentialRole role = PotentialRole.CONDITIONAL_PROBABILITY;
        add(net, NodeType.CHANCE, symptom).setPotential(new TablePotential(List.of(symptom), role, new double[] { 0.7, 0.3 }));
        add(net, NodeType.CHANCE, disease, symptom).setPotential(
                new TablePotential(List.of(disease, symptom), role, new double[] { 0.9, 0.1, 0.4, 0.6 }));
        add(net, NodeType.DECISION, test, symptom);
        add(net, NodeType.CHANCE, result, disease, test, symptom).setPotential(
                new TablePotential(List.of(result, disease, test, symptom), role, new double[] {
                        0.5, 0.4, 0.1,  0.5, 0.4, 0.1,  0, 0.9, 0.1,  0, 0.1, 0.9,
                        0.5, 0.4, 0.1,  0.5, 0.4, 0.1,  0, 0.6, 0.4,  0, 0.4, 0.6 }));
        add(net, NodeType.DECISION, therapy, symptom, test);
        addUtility(net, "Cost of therapy", criteria.getFirst(), new double[] { 0, 1, 1, 3 }, symptom, therapy);
        addUtility(net, "Quality of life", criteria.getLast(), new double[] { 10, 2, 9, 8 }, disease, therapy);
        if (testHasCost) {
            addUtility(net, "Cost of test", criteria.getFirst(), new double[] { 0, 0 }, test);
        }
        if (type == DecisionAnalysisNetworkType.getUniqueInstance()) {
            net.getNode(symptom).setAlwaysObserved(true);
            for (State option : test.getStates()) {
                net.getLink(net.getNode(test), net.getNode(result), true).addRevealingState(option);
            }
        }
        return net;
    }

    private static Node add(ProbNet net, NodeType type, Variable variable, Variable... parents) {
        Node node = net.addNode(variable, type);
        for (Variable parent : parents) {
            net.addLink(net.getNode(parent), node, true);
        }
        return node;
    }

    private static void addUtility(ProbNet net, String name, Criterion criterion, double[] values, Variable... parents) {
        Variable utility = new Variable(name);
        utility.setDecisionCriterion(criterion);
        List<Variable> variables = new ArrayList<>(List.of(utility));
        variables.addAll(List.of(parents));
        add(net, NodeType.UTILITY, utility, parents).setPotential(
                new ExactDistrPotential(variables, PotentialRole.UNSPECIFIED, values));
    }

    private static EvidenceCase findings(Finding... findings) throws Exception {
        EvidenceCase evidence = new EvidenceCase();
        for (Finding finding : findings) {
            evidence.addFinding(finding);
        }
        return evidence;
    }

    private CEP partition(EvidenceCase evidence, boolean testHasCost) throws Exception {
        VECEAnalysis analysis = new VECEAnalysis(
                network(InfluenceDiagramType.getUniqueInstance(), List.of(cost, effectiveness), testHasCost));
        analysis.setPreResolutionEvidence(evidence);
        return analysis.getCEP();
    }

    @ParameterizedTest @ValueSource(ints = { -1, 0, 1, 2 })
    void theCostEffectivenessAnalysisGivesItsResult(int stateOfTheResult) throws Exception {
        EvidenceCase evidence = findings(new Finding(disease, 1));
        if (stateOfTheResult >= 0) {
            evidence.addFinding(new Finding(result, stateOfTheResult));
        }

        CEP partition = partition(evidence, false);
        CEP expected = partition(evidence, true);

        assertFalse(partition.isZero());
        assertArrayEquals(expected.getCosts(), partition.getCosts(), TOLERANCE);
        assertArrayEquals(expected.getEffectivities(), partition.getEffectivities(), TOLERANCE);
        assertArrayEquals(expected.getThresholds(), partition.getThresholds(), TOLERANCE);
    }

    @Test void theCostEffectivenessAnalysisStillSaysThatTheFindingsAreImpossible() throws Exception {
        assertTrue(partition(findings(new Finding(disease, 1), new Finding(test, 1), new Finding(result, 0)), false).isZero());
    }

    /** With the disease and a positive result, the symptom has a probability of 5/14 or of 9/14. */
    @Test void theEvaluationOfAnInfluenceDiagramGivesItsUtilityAndTheProbabilityOfTheFindings() throws Exception {
        VEEvaluation evaluation = new VEEvaluation(
                network(InfluenceDiagramType.getUniqueInstance(), List.of(effectiveness), false));
        evaluation.setPreResolutionEvidence(findings(new Finding(disease, 1), new Finding(result, 2)));

        assertEquals(0.7 * 0.1 * 0.5 + 0.3 * 0.6 * 0.35, evaluation.getProbability().getValues()[0], TOLERANCE);
        assertEquals(8 + 1 * 5.0 / 14 + 3 * 9.0 / 14, evaluation.getUtility().getValues()[0], TOLERANCE);
    }

    @Test void theEvaluationOfADecisionAnalysisNetworkGivesItsUtilityAndTheProbabilityOfTheFindings() throws Exception {
        DANDecompositionIntoSymmetricDANsEvaluation evaluation = new DANDecompositionIntoSymmetricDANsEvaluation(
                network(DecisionAnalysisNetworkType.getUniqueInstance(), List.of(effectiveness), false),
                findings(new Finding(disease, 1)));

        assertEquals(0.25, evaluation.getProbability().getValues()[0], TOLERANCE);
        assertEquals(8 + 1 * 0.07 / 0.25 + 3 * 0.18 / 0.25, evaluation.getUtility().getValues()[0], TOLERANCE);
    }
}
