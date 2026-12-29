/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.inference.algorithm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.openmarkov.core.model.decisiontree.EvaluationType;
import org.openmarkov.core.model.decisiontree.ProbAndUtilityAndStrategy;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.CEP;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.DecisionAnalysisNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.ceanalysis.DANDecompositionIntoSymmetricDANsCEA;
import org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.core.DANOperations;
import org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.evaluation.DANDecompositionIntoSymmetricDANsEvaluation;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEPropagation;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * In a decision analysis network, a result that a decision reveals but that also depends on a later one is known when
 * the later one is made.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class AResultIsKnownWhenTheDecisionsItDependsOnAreMadeTest {

    private static final double DELTA = 1e-9;

    private final ProbNet net = new ProbNet(DecisionAnalysisNetworkType.getUniqueInstance());
    private final Variable test = new Variable("Test", "a", "b");
    private final Variable therapy = new Variable("Therapy", "no", "yes");
    private final Variable result = new Variable("Result", "bad", "good");

    /** «Test» reveals «Result», on which «Therapy» acts. */
    @BeforeEach void setUp() {
        net.addNode(test, NodeType.DECISION);
        net.addNode(therapy, NodeType.DECISION);
        net.addLink(test, therapy, true);
        net.addNode(result, NodeType.CHANCE);
        net.getNode(result).setPotential(new TablePotential(family(result, List.of(test, therapy)),
                PotentialRole.CONDITIONAL_PROBABILITY,
                new double[] { 0.7, 0.3, 0.6, 0.4, 0.4, 0.6, 0.2, 0.8 }));
        linkToTheResult(test).setRevealingStates(List.of(test.getStates()));
    }

    /** The best is «b» and «yes», which matches the result 0.8 of the times. */
    @Test void theLastDecisionCannotDependOnAResultThatItInfluences() throws Exception {
        addUtility(List.of(therapy, result), 10, 0, 0, 10);

        assertUtility(8);
    }

    @Test void aDecisionAfterTheResultDependsOnIt() throws Exception {
        addUtility(List.of(addDecisionAfter(therapy), result), 10, 0, 0, 10);

        assertUtility(10);
    }

    /** «Therapy» reveals the result by itself, but only in one of its options. */
    @Test void aResultThatIsAlsoRevealedInOneOptionOfTheLaterDecision() throws Exception {
        linkToTheResult(therapy).setRevealingStates(List.of(therapy.getStates()[1]));
        addUtility(List.of(addDecisionAfter(therapy), result), 10, 0, 0, 10);

        assertStrategyAndTree(10);
    }

    @Test void theInferenceModeEndsWhenTheResultDoesNotInfluenceTheUtility() throws Exception {
        addUtility(List.of(addDecisionAfter(therapy)), 3, 7);

        assertInferenceMode(7);
    }

    /** With «a» the best is «no», which matches the result 0.7 of the times; with «b», «yes», 0.8 of the times. */
    @Test void aResultRevealedByADecisionWithAnImposedPolicy() throws Exception {
        net.getNode(test).setPotential(new TablePotential(List.of(test), PotentialRole.POLICY,
                                                            new double[] { 0.5, 0.5 }));
        addUtility(List.of(therapy, result), 10, 0, 0, 10);

        assertUtility(7.5);
    }

    @Test void theCostEffectiveness() throws Exception {
        Criterion cost = new Criterion("Cost", "euro");
        cost.setCECriterion(Criterion.CECriterion.Cost);
        Criterion effectiveness = new Criterion("Effectiveness", "QALY");
        effectiveness.setCECriterion(Criterion.CECriterion.Effectiveness);
        net.setDecisionCriteria(List.of(cost, effectiveness));
        addUtility(List.of(therapy, result), 10, 0, 0, 10);
        net.getVariable("Utility").setDecisionCriterion(effectiveness);

        CEP partition = (CEP) new DANDecompositionIntoSymmetricDANsCEA(net).getUtility().elementTable.get(0);

        assertEquals(1, partition.getNumIntervals());
        assertEquals(0, partition.getCosts()[0], DELTA);
        assertEquals(8, partition.getEffectivities()[0], DELTA);
    }

    @Test void onceTheTestIsMadeTheLinkOfTheTherapyRevealsTheResult() throws Exception {
        ProbNet afterTheTest = DANOperations.instantiate(net, test, test.getStates()[0]);

        assertEquals(1, afterTheTest.getLinks().size());
        Link<Node> link = afterTheTest.getLinks().getFirst();
        assertEquals(List.of("Therapy", "Result"), List.of(link.getFrom().getName(), link.getTo().getName()));
        assertEquals(List.of("no", "yes"), link.getRevealingStates().stream().map(State::getName).toList());
    }

    private void assertUtility(double expected) throws Exception {
        assertStrategyAndTree(expected);
        assertInferenceMode(expected);
    }

    private void assertInferenceMode(double expected) throws Exception {
        VEPropagation inferenceMode = new VEPropagation(net);
        inferenceMode.setVariablesOfInterest(net.getVariables());
        assertEquals(expected, inferenceMode.getPosteriorValues().get(net.getVariable("Utility")).getValues()[0], DELTA);
    }

    private void assertStrategyAndTree(double expected) throws Exception {
        assertEquals(expected, new DANDecompositionIntoSymmetricDANsEvaluation(net).getUtility().getValues()[0], DELTA);
        for (int depth : new int[] { 0, 1, 2, 5 }) {
            assertEquals(expected, ((ProbAndUtilityAndStrategy) new DecisionTreeExpansion(EvaluationType.UNICRITERION)
                    .expandTree(net, new EvidenceCase(), depth).getEvaluation()).getUtility(), DELTA, "depth " + depth);
        }
    }

    private Link<Node> linkToTheResult(Variable decision) {
        return net.getLink(net.getNode(decision), net.getNode(result), true);
    }

    private Variable addDecisionAfter(Variable previous) {
        Variable decision = new Variable("Afterwards", "bad", "good");
        net.addNode(decision, NodeType.DECISION);
        net.addLink(previous, decision, true);
        return decision;
    }

    private void addUtility(List<Variable> parents, double... values) {
        Variable utility = new Variable("Utility");
        utility.setDecisionCriterion(net.getDecisionCriteria().getFirst());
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
}
