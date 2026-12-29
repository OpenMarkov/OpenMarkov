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
import org.openmarkov.core.action.core.AbsorbParentsEdit;
import org.openmarkov.core.inference.BasicOperations;
import org.openmarkov.core.model.decisiontree.EvaluationType;
import org.openmarkov.core.model.decisiontree.ProbAndUtilityAndStrategy;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.PartitionedInterval;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.ProductPotential;
import org.openmarkov.core.model.network.potential.SumPotential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.DecisionAnalysisNetworkType;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.model.network.type.NetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.evaluation.DANDecompositionIntoSymmetricDANsEvaluation;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEEvaluation;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEPropagation;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A sum or a product of utilities that depend on a variable divided into intervals is counted once, as when the variable
 * has states.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ACombinationOfUtilitiesOverIntervalsIsCountedOnceTest {

    private static final double DELTA = 1e-9;

    private final Variable treat = new Variable("Treat", "no", "yes");
    private final Variable health = new Variable("Health");
    private final Variable comfort = new Variable("Comfort");
    private final Variable total = new Variable("Total");

    @ParameterizedTest @CsvSource({ "false, true, 10", "true, true, 10", "false, false, 24", "true, false, 24" })
    void theUtilityOfTheBestOption(boolean intervals, boolean sum, double expected) throws Exception {
        ProbNet diagram = net(InfluenceDiagramType.getUniqueInstance(), intervals, sum);
        ProbNet dan = net(DecisionAnalysisNetworkType.getUniqueInstance(), intervals, sum);

        assertEquals(expected, new VEEvaluation(diagram).getUtility().getValues()[0], DELTA);
        assertEquals(expected, new DANDecompositionIntoSymmetricDANsEvaluation(dan).getUtility().getValues()[0], DELTA);
        for (ProbNet net : List.of(diagram, dan)) {
            VEPropagation propagation = new VEPropagation(net);
            propagation.setVariablesOfInterest(net.getVariables());
            assertEquals(expected, propagation.getPosteriorValues().get(total).getValues()[0], DELTA);
            assertEquals(expected, ((ProbAndUtilityAndStrategy) new DecisionTreeExpansion(EvaluationType.UNICRITERION)
                    .expandTree(net, new EvidenceCase(), 5).getEvaluation()).getUtility(), DELTA);
        }
    }

    @ParameterizedTest @CsvSource({ "true, 10", "false, 24" })
    void absorbingTheParentsAndUndoingItKeepsTheUtility(boolean sum, double expected) throws Exception {
        ProbNet net = net(InfluenceDiagramType.getUniqueInstance(), true, sum);
        net.getPNESupport().setWithUndo(true);
        assertTrue(BasicOperations.haveParentsAndAreAllAbsorbable(net.getNode(total)));

        new AbsorbParentsEdit(net, net.getNode(total)).executeEdit();
        assertEquals(3, net.getNodes().size());
        assertEquals(expected, new VEEvaluation(net).getUtility().getValues()[0], DELTA);

        net.getPNESupport().undo();
        assertEquals(5, net.getNodes().size());
        assertEquals(expected, new VEEvaluation(net).getUtility().getValues()[0], DELTA);
    }

    /**
     * Health is worth 6 without treating and, treating, 10 with the first state of the age and 5 with the second; comfort
     * is worth 4 without treating and 1 treating. Not treating is the best option.
     */
    private ProbNet net(NetworkType type, boolean intervals, boolean sum) {
        ProbNet net = new ProbNet(type);
        Variable age = intervals
                ? new Variable("Age", new State[]{ new State("young"), new State("old") },
                               new PartitionedInterval(new double[]{ 0, 50, 100 }, new boolean[]{ false, false, true }), 0.01)
                : new Variable("Age", "young", "old");
        net.addNode(age, NodeType.CHANCE);
        net.addNode(treat, NodeType.DECISION);
        for (Variable utility : List.of(health, comfort, total)) {
            utility.setDecisionCriterion(net.getDecisionCriteria().getFirst());
            net.addNode(utility, NodeType.UTILITY);
        }
        net.addLink(treat, health, true);
        net.addLink(age, health, true);
        net.addLink(treat, comfort, true);
        net.addLink(health, total, true);
        net.addLink(comfort, total, true);
        net.getNode(age).setPotential(new TablePotential(List.of(age), PotentialRole.CONDITIONAL_PROBABILITY,
                                                         new double[]{ 0.4, 0.6 }));
        net.getNode(health).setPotential(new ExactDistrPotential(List.of(health, treat, age), PotentialRole.UNSPECIFIED,
                                                                 new double[]{ 6, 10, 6, 5 }));
        net.getNode(comfort).setPotential(new ExactDistrPotential(List.of(comfort, treat), PotentialRole.UNSPECIFIED,
                                                                  new double[]{ 4, 1 }));
        List<Variable> combined = List.of(total, health, comfort);
        net.getNode(total).setPotential(sum ? new SumPotential(combined, PotentialRole.UNSPECIFIED)
                                            : new ProductPotential(combined, PotentialRole.UNSPECIFIED));
        return net;
    }
}
