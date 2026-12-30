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
import org.openmarkov.core.model.network.CEP;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.ceanalysis.DANDecompositionIntoSymmetricDANsCEA;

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
class AnObservedNodeIsCountedOnceTest extends HandMadeDecisionNetwork {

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

    private static double[] constant(int size, double value) {
        double[] values = new double[size];
        Arrays.fill(values, value);
        return values;
    }
}
