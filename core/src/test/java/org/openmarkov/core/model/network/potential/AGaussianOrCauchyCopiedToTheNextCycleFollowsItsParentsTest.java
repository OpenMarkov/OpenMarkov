/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.potential;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.TemporalNetOperations;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * When a temporal model is expanded, a «Conditional Gaussian» or «Discretized Cauchy» relation is copied to the next
 * cycle. The copy takes its mean and its variance, or its median and its scale, from the parents of that cycle.
 * <p>
 * H is low, medium or high around 0 when S is s0 and around 2 when it is s1.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AGaussianOrCauchyCopiedToTheNextCycleFollowsItsParentsTest {

    private static Variable inCycle(int cycle, String name, String... states) {
        Variable variable = new Variable(name, states);
        variable.setTimeSlice(cycle);
        return variable;
    }

    private static TablePotential table(double[] values, Variable... variables) {
        return new TablePotential(List.of(variables), PotentialRole.CONDITIONAL_PROBABILITY, values);
    }

    private static void assertTheCopyAnswersLikeTheRelation(boolean cauchy) throws Exception {
        ProbNet net = new ProbNet(MIDType.getUniqueInstance());
        Variable s0 = inCycle(0, "S", "s0", "s1");
        Variable s1 = inCycle(1, "S", "s0", "s1");
        Variable h1 = inCycle(1, "H", "low", "medium", "high");
        net.addNode(s0, NodeType.CHANCE).setPotential(table(new double[]{ 0.5, 0.5 }, s0));
        net.addNode(s1, NodeType.CHANCE);
        net.addLink(s0, s1, true);
        net.getNode(s1).setPotential(table(new double[]{ 0.9, 0.1, 0.2, 0.8 }, s1, s0));
        net.addNode(h1, NodeType.CHANCE);
        net.addLink(s1, h1, true);
        Potential relation;
        if (cauchy) {
            DiscretizedCauchyPotential ofH = new DiscretizedCauchyPotential(List.of(h1, s1),
                                                                            PotentialRole.CONDITIONAL_PROBABILITY);
            ofH.setMedian(table(new double[]{ 0, 2 }, s1));
            ofH.setScale(table(new double[]{ 1, 1 }, s1));
            relation = ofH;
        } else {
            ConditionalGaussianPotential ofH = new ConditionalGaussianPotential(List.of(h1, s1),
                                                                                PotentialRole.CONDITIONAL_PROBABILITY);
            ofH.setMean(table(new double[]{ 0, 2 }, s1));
            ofH.setVariance(table(new double[]{ 1, 1 }, s1));
            relation = ofH;
        }
        net.getNode(h1).setPotential(relation);
        net.getInferenceOptions().getTemporalOptions().setHorizon(2);
        double[] expected = relation.tableProject(new EvidenceCase(), null).getValues();
        assertFalse(Arrays.equals(Arrays.copyOfRange(expected, 0, 3), Arrays.copyOfRange(expected, 3, 6)),
                    "the relation depends on S");

        ProbNet expanded = TemporalNetOperations.expandNetwork(net);

        TablePotential inCycle2 = expanded.getNode(expanded.getVariable("H [2]")).getPotentials().getFirst()
                                          .tableProject(new EvidenceCase(), null);
        assertEquals(List.of("H [2]", "S [2]"), inCycle2.getVariables().stream().map(Variable::getName).toList());
        assertArrayEquals(expected, inCycle2.getValues(), 1e-12);
    }

    @Test void aGaussian() throws Exception {
        assertTheCopyAnswersLikeTheRelation(false);
    }

    @Test void aCauchy() throws Exception {
        assertTheCopyAnswersLikeTheRelation(true);
    }
}
