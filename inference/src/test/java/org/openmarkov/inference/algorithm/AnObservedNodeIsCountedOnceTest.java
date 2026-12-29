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
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.model.decisiontree.EvaluationType;
import org.openmarkov.core.model.decisiontree.ProbAndCEP;
import org.openmarkov.core.model.decisiontree.ProbAndUtilityAndStrategy;
import org.openmarkov.core.model.network.CEP;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.LinkOperations;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.DecisionAnalysisNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.ceanalysis.DANDecompositionIntoSymmetricDANsCEA;
import org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.evaluation.DANDecompositionIntoSymmetricDANsEvaluation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * In a decision analysis network, a scenario counts once, also when an observed node does not exist in it or has only one
 * possible state.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AnObservedNodeIsCountedOnceTest {

    private static final double DELTA = 1e-9;
    private static final int[] DEPTHS = { 0, 1, 5 };

    private final ProbNet net = new ProbNet(DecisionAnalysisNetworkType.getUniqueInstance());

    /** The cost is 10 and the effectiveness 1 whatever happens. */
    @ParameterizedTest @ValueSource(strings = { "0.999 0.001", "1 0", "1 0 0" })
    void theCostEffectivenessWithAnObservedNode(String probabilities) throws Exception {
        double[] values = Arrays.stream(probabilities.split(" ")).mapToDouble(Double::parseDouble).toArray();
        Variable symptom = new Variable("Symptom", values.length);
        Variable treat = new Variable("Treat", "no", "yes");
        addObserved(symptom, List.of(), values);
        net.addNode(treat, NodeType.DECISION);
        useCostAndEffectiveness();
        addUtility("Price", net.getDecisionCriteria().get(0), List.of(symptom, treat), constant(2 * values.length, 10));
        addUtility("Health", net.getDecisionCriteria().get(1), List.of(symptom, treat), constant(2 * values.length, 1));

        assertCostAndEffectiveness(10, 1);
    }

    /** Only testing reveals the result, which is then always negative. */
    @Test void theCostEffectivenessWithANodeThatADecisionReveals() throws Exception {
        Variable test = new Variable("Test", "no", "yes");
        Variable result = new Variable("Result", "negative", "positive");
        Variable treat = new Variable("Treat", "no", "yes");
        net.addNode(test, NodeType.DECISION);
        net.addNode(treat, NodeType.DECISION);
        net.addLink(test, treat, true);
        addChance(result, List.of(test), 0.5, 0.5, 1, 0);
        net.getLink(net.getNode(test), net.getNode(result), true).setRevealingStates(List.of(test.getStates()[1]));
        useCostAndEffectiveness();
        addUtility("Price", net.getDecisionCriteria().get(0), List.of(treat, result), constant(4, 10));
        addUtility("Health", net.getDecisionCriteria().get(1), List.of(treat, result), constant(4, 1));

        assertCostAndEffectiveness(10, 1);
    }

    /** 0.8 of the times there is no symptom, which is worth 1; the rest it is treated, which is worth 5. */
    @Test void aNodeThatDoesNotExistWithoutTheSymptom() throws Exception {
        Variable treat = new Variable("Treat", "no", "yes");
        Variable symptom = symptomAndSeverity(0, 0);
        Variable severity = net.getVariable("Severity");
        for (int state = 0; state < 2; state++) {
            forbid(symptom, 0, severity, state);
        }
        net.addNode(treat, NodeType.DECISION);
        addUtility("Utility", net.getDecisionCriteria().getFirst(), List.of(treat, symptom), 1, 0, 0, 5);

        assertUtility(1.8);
    }

    /** The absence of the symptom makes the severity certain, and forbids the last option of the decision. */
    @Test void aNodeWithACertainStateWithoutTheSymptom() throws Exception {
        Variable treat = new Variable("Treat", "no", "low", "high");
        Variable symptom = symptomAndSeverity(1, 0);
        net.addNode(treat, NodeType.DECISION);
        net.addLink(symptom, treat, true);
        forbid(symptom, 0, treat, 2);
        addUtility("Utility", net.getDecisionCriteria().getFirst(), List.of(treat, symptom), 1, 0, 0, 0, 5, 4);

        assertUtility(1.8);
    }

    private Variable symptomAndSeverity(double mildWithoutSymptom, double severeWithoutSymptom) {
        Variable symptom = new Variable("Symptom", "absent", "present");
        addObserved(symptom, List.of(), 0.8, 0.2);
        addObserved(new Variable("Severity", "mild", "severe"), List.of(symptom),
                    mildWithoutSymptom, severeWithoutSymptom, 0.5, 0.5);
        return symptom;
    }

    private void forbid(Variable parent, int parentState, Variable child, int childState) {
        LinkOperations.setCompatibilityValue(net.getLink(net.getNode(parent), net.getNode(child), true),
                                             parent.getStates()[parentState], child.getStates()[childState], 0);
    }

    private void assertUtility(double expected) throws Exception {
        assertEquals(expected, new DANDecompositionIntoSymmetricDANsEvaluation(net).getUtility().getValues()[0], DELTA);
        for (int depth : DEPTHS) {
            assertEquals(expected, ((ProbAndUtilityAndStrategy) new DecisionTreeExpansion(EvaluationType.UNICRITERION)
                    .expandTree(net, new EvidenceCase(), depth).getEvaluation()).getUtility(), DELTA, "depth " + depth);
        }
    }

    private void assertCostAndEffectiveness(double cost, double effectiveness) throws Exception {
        List<CEP> partitions = new ArrayList<>();
        partitions.add((CEP) new DANDecompositionIntoSymmetricDANsCEA(net).getUtility().elementTable.get(0));
        for (int depth : DEPTHS) {
            partitions.add(((ProbAndCEP) new DecisionTreeExpansion(EvaluationType.CE)
                    .expandTree(net, new EvidenceCase(), depth).getEvaluation()).getCep());
        }
        for (CEP partition : partitions) {
            assertEquals(1, partition.getNumIntervals());
            assertEquals(cost, partition.getCosts()[0], DELTA);
            assertEquals(effectiveness, partition.getEffectivities()[0], DELTA);
        }
    }

    private void useCostAndEffectiveness() {
        Criterion cost = new Criterion("Cost", "euro");
        cost.setCECriterion(Criterion.CECriterion.Cost);
        Criterion effectiveness = new Criterion("Effectiveness", "QALY");
        effectiveness.setCECriterion(Criterion.CECriterion.Effectiveness);
        net.setDecisionCriteria(List.of(cost, effectiveness));
    }

    private void addObserved(Variable variable, List<Variable> parents, double... probabilities) {
        addChance(variable, parents, probabilities);
        net.getNode(variable).setAlwaysObserved(true);
    }

    private void addChance(Variable variable, List<Variable> parents, double... probabilities) {
        net.addNode(variable, NodeType.CHANCE);
        net.getNode(variable).setPotential(new TablePotential(family(variable, parents),
                                                              PotentialRole.CONDITIONAL_PROBABILITY, probabilities));
    }

    private void addUtility(String name, Criterion criterion, List<Variable> parents, double... values) {
        Variable utility = new Variable(name);
        utility.setDecisionCriterion(criterion);
        net.addNode(utility, NodeType.UTILITY);
        net.getNode(utility).setPotential(new ExactDistrPotential(family(utility, parents), PotentialRole.UNSPECIFIED,
                                                                  values));
    }

    /** Draws the links of the parents and returns the child followed by them. */
    private List<Variable> family(Variable child, List<Variable> parents) {
        parents.forEach(parent -> net.addLink(parent, child, true));
        List<Variable> variables = new ArrayList<>(List.of(child));
        variables.addAll(parents);
        return variables;
    }

    private static double[] constant(int size, double value) {
        double[] values = new double[size];
        Arrays.fill(values, value);
        return values;
    }
}
