/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.inference.algorithm;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.model.decisiontree.DecisionTreeNode;
import org.openmarkov.core.model.decisiontree.EvaluationType;
import org.openmarkov.core.model.decisiontree.ProbAndCEP;
import org.openmarkov.core.model.decisiontree.ProbAndUtilityAndStrategy;
import org.openmarkov.core.model.network.CEP;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.PartitionedInterval;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.DeltaPotential;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.Potential;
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
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * The tree and the strategy of a network with a "Delta" in an observed node, or as the imposed policy of a decision, are
 * those of the network with the same relation written as a table.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheDecisionTreeOfARelationThatFixesAValueTest {

    private static final double DELTA = 1e-9;
    private static final int[] DEPTHS = { 0, 1, 5 };

    private final Variable treat = new Variable("Treat", "no", "yes");

    /** The options of the only decision, whose policy is fixed, are worth 10 and 2. */
    @ParameterizedTest @CsvSource({ "false, 0, 10", "false, 1, 2", "true, 0, 10", "true, 1, 2" })
    void anImposedPolicy(boolean intervals, int option, double expected) throws Exception {
        for (NetworkType type : List.of(InfluenceDiagramType.getUniqueInstance(),
                                        DecisionAnalysisNetworkType.getUniqueInstance())) {
            for (boolean table : new boolean[]{ true, false }) {
                ProbNet net = new ProbNet(type);
                Variable dose = variable("Dose", intervals);
                net.addNode(dose, NodeType.DECISION).setPotential(fixed(dose, option, PotentialRole.POLICY, table));
                addUtility(net, "Utility", net.getDecisionCriteria().getFirst(), List.of(dose), 10, 2);

                assertUtilityOfTheTree(expected, net);
            }
        }
    }

    /** Treating is worth 10 with the first state of the observed node and 2 with the second; not treating is worth 1. */
    @ParameterizedTest @CsvSource({ "false, 0, 10", "false, 1, 2", "true, 0, 10", "true, 1, 2" })
    void anObservedNode(boolean intervals, int state, double expected) throws Exception {
        for (NetworkType type : List.of(InfluenceDiagramType.getUniqueInstance(),
                                        DecisionAnalysisNetworkType.getUniqueInstance())) {
            for (boolean table : new boolean[]{ true, false }) {
                assertUtilityOfTheTree(expected, observed(type, variable("Age", intervals), state, table));
            }
        }
    }

    @ParameterizedTest @CsvSource({ "false", "true" })
    void aFindingAgainstTheFixedValueIsStillRefused(boolean intervals) throws Exception {
        for (NetworkType type : List.of(InfluenceDiagramType.getUniqueInstance(),
                                        DecisionAnalysisNetworkType.getUniqueInstance())) {
            Variable age = variable("Age", intervals);
            ProbNet net = observed(type, age, 0, false);
            EvidenceCase evidence = new EvidenceCase();
            evidence.addFinding(new Finding(age, age.getStates()[1]));

            for (int depth : DEPTHS) {
                assertThrows(IncompatibleEvidenceException.class,
                             () -> new DecisionTreeExpansion(EvaluationType.UNICRITERION).expandTree(net, evidence, depth));
            }
        }
    }

    /** Testing, which is fixed, reveals the disease, and the treatment has to match it: 10, instead of 5 without the test. */
    @ParameterizedTest @CsvSource({ "false", "true" })
    void anAsymmetricNetwork(boolean intervals) throws Exception {
        for (boolean table : new boolean[]{ true, false }) {
            ProbNet net = asymmetric(variable("Test", intervals), table);
            addUtility(net, "Utility", net.getDecisionCriteria().getFirst(),
                       List.of(net.getVariable("Disease"), treat), 10, 0, 0, 10);

            assertEquals(10, new DANDecompositionIntoSymmetricDANsEvaluation(net).getUtility().getValues()[0], DELTA);
            assertUtilityOfTheTree(10, net);
        }
    }

    @ParameterizedTest @CsvSource({ "false", "true" })
    void theCostEffectivenessOfAnAsymmetricNetwork(boolean intervals) throws Exception {
        for (boolean table : new boolean[]{ true, false }) {
            Variable test = variable("Test", intervals);
            ProbNet net = asymmetric(test, table);
            Criterion cost = new Criterion("Cost", "euro");
            cost.setCECriterion(Criterion.CECriterion.Cost);
            Criterion effectiveness = new Criterion("Effectiveness", "QALY");
            effectiveness.setCECriterion(Criterion.CECriterion.Effectiveness);
            net.setDecisionCriteria(List.of(cost, effectiveness));
            addUtility(net, "Price", cost, List.of(test), 0, 4);
            addUtility(net, "Health", effectiveness, List.of(net.getVariable("Disease"), treat), 10, 0, 0, 10);

            assertCostAndEffectiveness((CEP) new DANDecompositionIntoSymmetricDANsCEA(net).getUtility().elementTable.get(0));
            for (int depth : DEPTHS) {
                DecisionTreeNode root = new DecisionTreeExpansion(EvaluationType.CE).expandTree(net, new EvidenceCase(), depth);
                assertCostAndEffectiveness(((ProbAndCEP) root.getEvaluation()).getCep());
            }
        }
    }

    private static void assertCostAndEffectiveness(CEP partition) {
        assertEquals(1, partition.getNumIntervals());
        assertEquals(4, partition.getCosts()[0], DELTA);
        assertEquals(10, partition.getEffectivities()[0], DELTA);
    }

    private static void assertUtilityOfTheTree(double expected, ProbNet net) throws Exception {
        for (int depth : DEPTHS) {
            DecisionTreeNode root = new DecisionTreeExpansion(EvaluationType.UNICRITERION)
                    .expandTree(net, new EvidenceCase(), depth);
            assertEquals(expected, ((ProbAndUtilityAndStrategy) root.getEvaluation()).getUtility(), DELTA,
                         net.getNetworkType() + ", depth " + depth);
        }
    }

    private ProbNet observed(NetworkType type, Variable age, int state, boolean table) {
        ProbNet net = new ProbNet(type);
        net.addNode(age, NodeType.CHANCE).setPotential(fixed(age, state, PotentialRole.CONDITIONAL_PROBABILITY, table));
        net.addNode(treat, NodeType.DECISION);
        if (type instanceof DecisionAnalysisNetworkType) {
            net.getNode(age).setAlwaysObserved(true);
        } else {
            net.addLink(age, treat, true);
        }
        addUtility(net, "Utility", net.getDecisionCriteria().getFirst(), List.of(treat, age), 1, 10, 1, 2);
        return net;
    }

    private ProbNet asymmetric(Variable test, boolean table) {
        ProbNet net = new ProbNet(DecisionAnalysisNetworkType.getUniqueInstance());
        Variable disease = new Variable("Disease", "absent", "present");
        net.addNode(test, NodeType.DECISION).setPotential(fixed(test, 1, PotentialRole.POLICY, table));
        net.addNode(disease, NodeType.CHANCE);
        net.addNode(treat, NodeType.DECISION);
        net.addLink(net.getNode(test), net.getNode(disease), true).setRevealingStates(List.of(test.getStates()[1]));
        net.addLink(test, treat, true);
        net.getNode(disease).setPotential(new TablePotential(List.of(disease, test), PotentialRole.CONDITIONAL_PROBABILITY,
                                                             new double[]{ 0.5, 0.5, 0.5, 0.5 }));
        return net;
    }

    private static Variable variable(String name, boolean intervals) {
        return intervals
                ? new Variable(name, new State[]{ new State("low"), new State("high") },
                               new PartitionedInterval(new double[]{ 0, 50, 100 }, new boolean[]{ false, false, true }), 0.01)
                : new Variable(name, "low", "high");
    }

    /** The relation that is certain of a state, as a table or as a "Delta"; the values 0 and 70 are in the two intervals. */
    private static Potential fixed(Variable variable, int state, PotentialRole role, boolean table) {
        if (table) {
            return new TablePotential(List.of(variable), role, new double[]{ 1 - state, state });
        }
        return variable.getPartitionedInterval() == null
                ? new DeltaPotential(List.of(variable), role, variable.getStates()[state])
                : new DeltaPotential(List.of(variable), role, 70 * state);
    }

    private static void addUtility(ProbNet net, String name, Criterion criterion, List<Variable> parents, double... values) {
        Variable utility = new Variable(name);
        utility.setDecisionCriterion(criterion);
        net.addNode(utility, NodeType.UTILITY);
        parents.forEach(parent -> net.addLink(parent, utility, true));
        List<Variable> variables = new ArrayList<>(List.of(utility));
        variables.addAll(parents);
        net.getNode(utility).setPotential(new ExactDistrPotential(variables, PotentialRole.UNSPECIFIED, values));
    }
}
