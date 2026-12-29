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
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.PartitionedInterval;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.DeltaPotential;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.model.network.type.DecisionAnalysisNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.evaluation.DANDecompositionIntoSymmetricDANsEvaluation;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEPropagation;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A "Delta" of a variable divided into intervals gives probability 1 to the interval of its value, whatever the value:
 * also when it is zero or negative.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ADeltaOfADiscretizedVariableIsCertainOfItsIntervalTest {

    private static final double DELTA = 1e-9;

    private final Variable age = new Variable("Age", new State[]{ new State("low"), new State("high") },
            new PartitionedInterval(new double[]{ -100, 50, 100 }, new boolean[]{ false, false, true }), 0.01);

    @ParameterizedTest @CsvSource({ "-30, 1, 0", "0, 1, 0", "30, 1, 0", "70, 0, 1" })
    void theTableHasAOneInTheIntervalOfTheValue(double value, double low, double high) throws Exception {
        assertArrayEquals(new double[]{ low, high }, delta(value).tableProject(new EvidenceCase(), null).getValues());
        assertArrayEquals(new double[]{ low, high }, delta(value).tableProject(null, null).getValues());
    }

    @Test void theIntervalIsTheOneOfThePresentLimits() throws Exception {
        DeltaPotential delta = delta(30);
        age.setPartitionedInterval(new PartitionedInterval(new double[]{ -100, 20, 100 },
                                                           new boolean[]{ false, false, true }));

        assertArrayEquals(new double[]{ 0, 1 }, delta.tableProject(new EvidenceCase(), null).getValues());
    }

    @ParameterizedTest @CsvSource({ "-30, 0.9", "0, 0.9", "30, 0.9", "70, 0.2" })
    void thePropagationGivesTheProbabilitiesOfTheInterval(double value, double expected) throws Exception {
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        Variable test = new Variable("Test", "negative", "positive");
        net.addNode(age, NodeType.CHANCE).setPotential(delta(value));
        net.addNode(test, NodeType.CHANCE);
        net.addLink(age, test, true);
        net.getNode(test).setPotential(new TablePotential(List.of(test, age), PotentialRole.CONDITIONAL_PROBABILITY,
                                                          new double[]{ 0.9, 0.1, 0.2, 0.8 }));
        VEPropagation propagation = new VEPropagation(net);
        propagation.setVariablesOfInterest(net.getVariables());

        assertEquals(expected, propagation.getPosteriorValues().get(test).getValues()[0], DELTA);
    }

    /** Treating is worth 10 when the age is low and 2 when it is high; not treating is worth 1. */
    @ParameterizedTest @CsvSource({ "-30, 10", "0, 10", "30, 10", "70, 2" })
    void theOptimalStrategyHasTheUtilityOfTheInterval(double value, double expected) throws Exception {
        ProbNet net = new ProbNet(DecisionAnalysisNetworkType.getUniqueInstance());
        Variable treat = new Variable("Treat", "no", "yes");
        Variable utility = new Variable("Utility");
        utility.setDecisionCriterion(net.getDecisionCriteria().getFirst());
        net.addNode(age, NodeType.CHANCE).setPotential(delta(value));
        net.getNode(age).setAlwaysObserved(true);
        net.addNode(treat, NodeType.DECISION);
        net.addNode(utility, NodeType.UTILITY);
        net.addLink(treat, utility, true);
        net.addLink(age, utility, true);
        net.getNode(utility).setPotential(new ExactDistrPotential(List.of(utility, treat, age), PotentialRole.UNSPECIFIED,
                                                                  new double[]{ 1, 10, 1, 2 }));

        assertEquals(expected, new DANDecompositionIntoSymmetricDANsEvaluation(net).getUtility().getValues()[0], DELTA);
    }

    private DeltaPotential delta(double value) {
        return new DeltaPotential(List.of(age), PotentialRole.CONDITIONAL_PROBABILITY, value);
    }
}
