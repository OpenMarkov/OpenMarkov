/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.inference.algorithm.variableElimination;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.LinearCombinationPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UnivariateDistrPotential;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEEvaluation;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

/**
 * A Markov model of two cycles: S starts in s0 and changes of state in each cycle, X is 10 with s0 and 20 with s1,
 * and the utility of each cycle is X. The expected utility is 20 + 10, whether X is given as a «Table of values» or
 * as a «Probability distribution» with the same numbers.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ADistributionInTheCyclesIsEvaluatedLikeATableOfValuesTest {

    private static Variable inCycle(int cycle, String name, String... states) {
        Variable variable = states.length == 0 ? new Variable(name) : new Variable(name, states);
        variable.setTimeSlice(cycle);
        return variable;
    }

    private static double[] expectedUtility(boolean asADistribution) throws Exception {
        ProbNet net = new ProbNet(MIDType.getUniqueInstance());
        Variable s0 = inCycle(0, "S", "s0", "s1");
        Variable s1 = inCycle(1, "S", "s0", "s1");
        Variable x1 = inCycle(1, "X");
        Variable u1 = inCycle(1, "U");
        Node nodeOfS0 = net.addNode(s0, NodeType.CHANCE);
        Node nodeOfS1 = net.addNode(s1, NodeType.CHANCE);
        Node nodeOfX = net.addNode(x1, NodeType.CHANCE);
        Node nodeOfU = net.addNode(u1, NodeType.UTILITY);
        Criterion criterion = new Criterion("Cost", "euro");
        net.setDecisionCriteria(new ArrayList<>(List.of(criterion)));
        u1.setDecisionCriterion(criterion);
        net.addLink(s0, s1, true);
        net.addLink(s1, x1, true);
        net.addLink(x1, u1, true);
        nodeOfS0.setPotential(new TablePotential(List.of(s0), PotentialRole.CONDITIONAL_PROBABILITY,
                                                 new double[]{ 1, 0 }));
        nodeOfS1.setPotential(new TablePotential(List.of(s1, s0), PotentialRole.CONDITIONAL_PROBABILITY,
                                                 new double[]{ 0, 1, 1, 0 }));
        if (asADistribution) {
            UnivariateDistrPotential distribution = new UnivariateDistrPotential(
                    new ArrayList<>(List.of(x1, s1)), PotentialRole.CONDITIONAL_PROBABILITY);
            distribution.setParameters(new double[]{ 10, 20 });
            nodeOfX.setPotential(distribution);
        } else {
            nodeOfX.setPotential(new ExactDistrPotential(List.of(x1, s1), PotentialRole.CONDITIONAL_PROBABILITY,
                                                         new double[]{ 10, 20 }));
        }
        LinearCombinationPotential utility = new LinearCombinationPotential(List.of(u1, x1),
                                                                            PotentialRole.UNSPECIFIED);
        utility.setCoefficients(new double[]{ 0, 1 });
        nodeOfU.setPotential(utility);
        net.getInferenceOptions().getTemporalOptions().setHorizon(2);
        return new VEEvaluation(net).getUtility().getValues();
    }

    @Test void asATableOfValues() throws Exception {
        assertArrayEquals(new double[]{ 30 }, expectedUtility(false), 1e-9);
    }

    @Test void asAProbabilityDistribution() throws Exception {
        assertArrayEquals(new double[]{ 30 }, expectedUtility(true), 1e-9);
    }
}
