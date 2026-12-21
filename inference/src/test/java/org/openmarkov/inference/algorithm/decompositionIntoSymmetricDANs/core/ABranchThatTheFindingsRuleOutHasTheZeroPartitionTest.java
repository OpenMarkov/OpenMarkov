/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.core;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.CEP;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.LinkOperations;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.DecisionAnalysisNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.ceanalysis.DANDecompositionIntoSymmetricDANsCEA;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In the cost-effectiveness analysis of a decision analysis network, a branch that the findings rule out has the
 * partition of probability zero. The network has a disease, a test whose result is «not done» only if it is not done,
 * and a therapy.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ABranchThatTheFindingsRuleOutHasTheZeroPartitionTest {

    private static final double DELTA = 1e-9;

    private final Variable disease = new Variable("Disease", "absent", "present");
    private final Variable test = new Variable("Test", "no", "yes");
    private final Variable result = new Variable("Result", "not done", "negative", "positive");
    private final Variable therapy = new Variable("Therapy", "no", "yes");

    /** @param typeOfTest whether the test is a decision or, being a chance variable, is known from the start */
    private ProbNet network(NodeType typeOfTest) {
        ProbNet net = new ProbNet(DecisionAnalysisNetworkType.getUniqueInstance());
        Criterion cost = new Criterion("cost", "euro");
        cost.setCECriterion(Criterion.CECriterion.Cost);
        Criterion effectiveness = new Criterion("effectiveness", "QALY");
        effectiveness.setCECriterion(Criterion.CECriterion.Effectiveness);
        net.setDecisionCriteria(new ArrayList<>(List.of(cost, effectiveness)));
        Variable costs = new Variable("Costs");
        costs.setDecisionCriterion(cost);
        Variable health = new Variable("Health");
        health.setDecisionCriterion(effectiveness);
        Node diseaseNode = net.addNode(disease, NodeType.CHANCE);
        Node testNode = net.addNode(test, typeOfTest);
        Node resultNode = net.addNode(result, NodeType.CHANCE);
        Node therapyNode = net.addNode(therapy, NodeType.DECISION);
        Node costsNode = net.addNode(costs, NodeType.UTILITY);
        Node healthNode = net.addNode(health, NodeType.UTILITY);
        net.addLink(diseaseNode, resultNode, true);
        Link<Node> testToResult = net.addLink(testNode, resultNode, true);
        net.addLink(resultNode, therapyNode, true);
        net.addLink(testNode, costsNode, true);
        net.addLink(therapyNode, costsNode, true);
        net.addLink(diseaseNode, healthNode, true);
        net.addLink(therapyNode, healthNode, true);
        diseaseNode.setPotentials(List.of(new TablePotential(List.of(disease), PotentialRole.CONDITIONAL_PROBABILITY,
                                                             new double[]{0.8, 0.2})));
        if (typeOfTest == NodeType.CHANCE) {
            testNode.setPotentials(List.of(new TablePotential(List.of(test), PotentialRole.CONDITIONAL_PROBABILITY,
                                                              new double[]{0.4, 0.6})));
            testNode.setAlwaysObserved(true);
        }
        resultNode.setPotentials(List.of(new TablePotential(List.of(result, disease, test),
                PotentialRole.CONDITIONAL_PROBABILITY, new double[]{1, 0, 0, 1, 0, 0, 0, 0.9, 0.1, 0, 0.1, 0.9})));
        LinkOperations.initializesRestrictionsPotential(testToResult);
        LinkOperations.setCompatibilityValue(testToResult, test.getState("no"), result.getState("negative"), 0);
        LinkOperations.setCompatibilityValue(testToResult, test.getState("no"), result.getState("positive"), 0);
        LinkOperations.setCompatibilityValue(testToResult, test.getState("yes"), result.getState("not done"), 0);
        testToResult.addRevealingState(test.getState("yes"));
        costsNode.setPotentials(List.of(new ExactDistrPotential(List.of(costs, test, therapy),
                PotentialRole.UNSPECIFIED, new double[]{0, 100, 1000, 1100})));
        healthNode.setPotentials(List.of(new ExactDistrPotential(List.of(health, disease, therapy),
                PotentialRole.UNSPECIFIED, new double[]{10, 2, 9, 8})));
        return net;
    }

    private static DANDecompositionIntoSymmetricDANsCEA analysis(ProbNet net, Finding... findings) throws Exception {
        EvidenceCase evidence = new EvidenceCase();
        for (Finding finding : findings) {
            evidence.addFinding(finding);
        }
        return new DANDecompositionIntoSymmetricDANsCEA(net, evidence);
    }

    private Finding finding(Variable variable, String state) throws Exception {
        return new Finding(variable, variable.getState(state));
    }

    @ParameterizedTest @EnumSource(names = {"CHANCE", "DECISION"})
    void impossibleFindingsGiveTheZeroPartition(NodeType typeOfTest) throws Exception {
        ProbNet net = network(typeOfTest);

        var notDone = analysis(net, finding(test, "no"), finding(result, "negative"));
        var done = analysis(net, finding(test, "yes"), finding(result, "not done"));

        assertEquals(0, notDone.getProbability().getValues()[0]);
        assertTrue(notDone.getCEP().isZero());
        assertEquals(0, done.getProbability().getValues()[0]);
        assertTrue(done.getCEP().isZero());
    }

    @Test void aResultThatRulesOutTheFirstStateOfAChanceVariableIsEvaluated() throws Exception {
        var analysis = analysis(network(NodeType.CHANCE), finding(result, "negative"));

        // 0.6 · (0.8 · 0.9 + 0.2 · 0.1), and the effectiveness without therapy after a negative result
        assertEquals(0.444, analysis.getProbability().getValues()[0], DELTA);
        CEP partition = analysis.getCEP();
        assertFalse(partition.isZero());
        assertArrayEquals(new double[]{100}, partition.getCosts(), DELTA);
        assertArrayEquals(new double[]{(0.72 * 10 + 0.02 * 2) / 0.74}, partition.getEffectivities(), DELTA);
    }

    @Test void aResultThatRulesOutAnOptionLeavesTheOther() throws Exception {
        var analysis = analysis(network(NodeType.DECISION), finding(result, "negative"));

        assertEquals(0.74, analysis.getProbability().getValues()[0], DELTA);
        assertArrayEquals(new double[]{100}, analysis.getCEP().getCosts(), DELTA);
    }
}
