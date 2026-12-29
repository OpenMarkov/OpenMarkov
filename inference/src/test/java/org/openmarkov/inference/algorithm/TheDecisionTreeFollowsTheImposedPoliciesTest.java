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
import org.openmarkov.core.model.decisiontree.DecisionTreeBranch;
import org.openmarkov.core.model.decisiontree.DecisionTreeNode;
import org.openmarkov.core.model.decisiontree.EvaluationType;
import org.openmarkov.core.model.decisiontree.ProbAndCEP;
import org.openmarkov.core.model.decisiontree.ProbAndUtilityAndStrategy;
import org.openmarkov.core.model.network.CEP;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.DecisionAnalysisNetworkType;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.model.network.type.NetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.ceanalysis.DANDecompositionIntoSymmetricDANsCEA;
import org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.evaluation.DANDecompositionIntoSymmetricDANsEvaluation;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A decision with an imposed policy is not optimized: its utility is the average of those of its options, weighted by
 * the policy, however many levels of the tree are expanded and also where an asymmetric network is decomposed.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheDecisionTreeFollowsTheImposedPoliciesTest {

    private static final double DELTA = 1e-9;

    private final Variable first = new Variable("First", 2);
    private final Variable result = new Variable("Result", 2);
    private final Variable last = new Variable("Last", 2);

    /** The options of the only decision are worth 10 and 0. */
    @ParameterizedTest @CsvSource({ "0, 0", "0, 1", "0, 5", "0.3, 0", "0.3, 1", "0.3, 5" })
    void theTreeAveragesTheOptions(double probabilityOfTheFirstOption, int depth) throws Exception {
        for (NetworkType type : List.of(InfluenceDiagramType.getUniqueInstance(),
                                        DecisionAnalysisNetworkType.getUniqueInstance())) {
            assertEquals(10 * probabilityOfTheFirstOption,
                         utility(tree(oneDecision(type, probabilityOfTheFirstOption), depth)), DELTA);
        }
    }

    @Test void eachBranchShowsTheProbabilityOfThePolicyAndTheUtilityOfTheOption() throws Exception {
        DecisionTreeNode root = tree(oneDecision(InfluenceDiagramType.getUniqueInstance(), 0), 5);

        assertEquals(NodeType.DECISION, root.getNodeType());
        assertTrue(root.hasImposedPolicy());
        List<DecisionTreeBranch> branches = root.getChildBranches();
        assertEquals(0, branches.get(0).getBranchProbability());
        assertEquals(1, branches.get(1).getBranchProbability());
        assertEquals(10, utility(branches.get(0).getChild()), DELTA);
        assertEquals(0, utility(branches.get(1).getChild()), DELTA);
    }

    @Test void aDecisionWithoutPolicyHasNoImposedOne() throws Exception {
        ProbNet net = oneDecision(InfluenceDiagramType.getUniqueInstance(), 0);
        net.removePotentials(net.getNode(first));

        DecisionTreeNode root = tree(net, 5);

        assertFalse(root.hasImposedPolicy());
        assertEquals(10, utility(root), DELTA);
    }

    /** Only the second option of the first decision reveals the result, which the last decision has to match. */
    @ParameterizedTest @CsvSource({ "1, 7", "0.5, 8.5", "0, 10" })
    void anAsymmetricNetworkAveragesTheOptions(double probabilityOfTheFirstOption, double expected) throws Exception {
        ProbNet net = asymmetric(probabilityOfTheFirstOption);
        addUtility(net, "Utility", net.getDecisionCriteria().getFirst(), List.of(result, last), 10, 0, 0, 10);

        assertEquals(expected, new DANDecompositionIntoSymmetricDANsEvaluation(net).getUtility().getValues()[0], DELTA);
        for (int depth : new int[]{ 0, 1, 5 }) {
            assertEquals(expected, utility(tree(net, depth)), DELTA, "depth " + depth);
        }
    }

    @Test void theCostEffectivenessOfAnAsymmetricNetworkAveragesTheOptions() throws Exception {
        ProbNet net = asymmetric(0.5);
        Criterion cost = new Criterion("Cost", "euro");
        cost.setCECriterion(Criterion.CECriterion.Cost);
        Criterion effectiveness = new Criterion("Effectiveness", "QALY");
        effectiveness.setCECriterion(Criterion.CECriterion.Effectiveness);
        net.setDecisionCriteria(List.of(cost, effectiveness));
        addUtility(net, "Price", cost, List.of(first), 0, 4);
        addUtility(net, "Health", effectiveness, List.of(result, last), 10, 0, 0, 10);

        assertCostAndEffectiveness(2, 8.5, (CEP) new DANDecompositionIntoSymmetricDANsCEA(net).getUtility().elementTable.get(0));
        for (int depth : new int[]{ 0, 1, 5 }) {
            DecisionTreeNode root = new DecisionTreeExpansion(EvaluationType.CE).expandTree(net, new EvidenceCase(), depth);
            assertCostAndEffectiveness(2, 8.5, ((ProbAndCEP) root.getEvaluation()).getCep());
        }
    }

    private static void assertCostAndEffectiveness(double cost, double effectiveness, CEP partition) {
        assertEquals(1, partition.getNumIntervals());
        assertEquals(cost, partition.getCosts()[0], DELTA);
        assertEquals(effectiveness, partition.getEffectivities()[0], DELTA);
    }

    private ProbNet oneDecision(NetworkType type, double probabilityOfTheFirstOption) {
        ProbNet net = new ProbNet(type);
        net.addNode(first, NodeType.DECISION);
        impose(net, probabilityOfTheFirstOption);
        addUtility(net, "Utility", net.getDecisionCriteria().getFirst(), List.of(first), 10, 0);
        return net;
    }

    private ProbNet asymmetric(double probabilityOfTheFirstOption) {
        ProbNet net = new ProbNet(DecisionAnalysisNetworkType.getUniqueInstance());
        net.addNode(first, NodeType.DECISION);
        net.addNode(result, NodeType.CHANCE);
        net.addNode(last, NodeType.DECISION);
        net.addLink(net.getNode(first), net.getNode(result), true).setRevealingStates(List.of(first.getStates()[1]));
        net.addLink(first, last, true);
        net.getNode(result).setPotential(new TablePotential(List.of(result, first), PotentialRole.CONDITIONAL_PROBABILITY,
                                                            new double[]{ 0.7, 0.3, 0.7, 0.3 }));
        impose(net, probabilityOfTheFirstOption);
        return net;
    }

    private void impose(ProbNet net, double probabilityOfTheFirstOption) {
        net.getNode(first).setPotential(new TablePotential(List.of(first), PotentialRole.POLICY, new double[]{
                probabilityOfTheFirstOption, 1 - probabilityOfTheFirstOption }));
    }

    private static void addUtility(ProbNet net, String name, Criterion criterion, List<Variable> parents,
                                       double... values) {
        Variable utility = new Variable(name);
        utility.setDecisionCriterion(criterion);
        net.addNode(utility, NodeType.UTILITY);
        parents.forEach(parent -> net.addLink(parent, utility, true));
        List<Variable> variables = new ArrayList<>(List.of(utility));
        variables.addAll(parents);
        net.getNode(utility).setPotential(new ExactDistrPotential(variables, PotentialRole.UNSPECIFIED, values));
    }

    private static DecisionTreeNode tree(ProbNet net, int depth) throws Exception {
        return new DecisionTreeExpansion(EvaluationType.UNICRITERION).expandTree(net, new EvidenceCase(), depth);
    }

    private static double utility(DecisionTreeNode node) {
        return ((ProbAndUtilityAndStrategy) node.getEvaluation()).getUtility();
    }
}
