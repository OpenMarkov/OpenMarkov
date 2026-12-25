/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.potential;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.action.base.StateAction;
import org.openmarkov.core.action.core.NodeStateEdit;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Height has a «Conditional Gaussian» or a «Discretized Cauchy» whose two parameters are tables over its parent
 * Age. Each state of Height takes the probability of an interval of numbers, in the order of the states, so moving
 * one of them is refused with the reason and the network stays as it was. Moving a state of Age is still done, and
 * each state of Age keeps its distribution.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheStatesOfADiscretizedNormalOrCauchyKeepTheirOrderTest {

    private final Variable age = new Variable("Age", "young", "old");
    private final Variable height = new Variable("Height", "low", "medium", "high");
    private Node nodeOfAge;
    private Node nodeOfHeight;

    @BeforeEach void ageAndHeight() {
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        nodeOfAge = net.addNode(age, NodeType.CHANCE);
        nodeOfHeight = net.addNode(height, NodeType.CHANCE);
        net.addLink(age, height, true);
        nodeOfAge.setPotential(over(age, 0.5, 0.5));
    }

    private static TablePotential over(Variable variable, double... numbers) {
        return new TablePotential(List.of(variable), PotentialRole.CONDITIONAL_PROBABILITY, numbers);
    }

    /** Centre 0 for young and 2 for old; spread 1 for both. */
    private void aNormal() {
        ConditionalGaussianPotential normal =
                new ConditionalGaussianPotential(List.of(height, age), PotentialRole.CONDITIONAL_PROBABILITY);
        normal.setMean(over(age, 0, 2));
        normal.setVariance(over(age, 1, 1));
        nodeOfHeight.setPotential(normal);
    }

    /** Centre 0 for young and 2 for old; spread 1 for both. */
    private void aCauchy() {
        DiscretizedCauchyPotential cauchy =
                new DiscretizedCauchyPotential(List.of(height, age), PotentialRole.CONDITIONAL_PROBABILITY);
        cauchy.setMedian(over(age, 0, 2));
        cauchy.setScale(over(age, 1, 1));
        nodeOfHeight.setPotential(cauchy);
    }

    private static List<String> statesOf(Variable variable) {
        return Arrays.stream(variable.getStates()).map(State::getName).toList();
    }

    private double[] probabilitiesOfHeight() throws Exception {
        return nodeOfHeight.getPotentials().getFirst().tableProject(new EvidenceCase(), null).getValues();
    }

    private void aStateOfHeightIsNotMoved(String typeOfRelation) throws Exception {
        double[] before = probabilitiesOfHeight();

        DoEditException refused = assertThrows(DoEditException.class,
                                               new NodeStateEdit(nodeOfHeight, StateAction.DOWN, 0, "")::executeEdit);

        String why = refused.getExceptionMessage();
        assertTrue(why.contains("The states of Height cannot be put in another order while it has a relation of type "
                                + typeOfRelation) && why.contains("interval"), why);
        assertEquals(List.of("low", "medium", "high"), statesOf(height));
        assertArrayEquals(before, probabilitiesOfHeight());
    }

    private void aStateOfAgeIsMovedWithItsDistribution() throws Exception {
        double[] before = probabilitiesOfHeight();
        assertNotEquals(before[0], before[3]);

        new NodeStateEdit(nodeOfAge, StateAction.DOWN, 0, "").executeEdit();

        assertEquals(List.of("old", "young"), statesOf(age));
        double[] after = probabilitiesOfHeight();
        assertArrayEquals(Arrays.copyOfRange(before, 3, 6), Arrays.copyOfRange(after, 0, 3));
        assertArrayEquals(Arrays.copyOfRange(before, 0, 3), Arrays.copyOfRange(after, 3, 6));
    }

    @Test void aStateOfANodeWithADiscretizedNormalIsNotMoved() throws Exception {
        aNormal();
        aStateOfHeightIsNotMoved("Conditional Gaussian");
    }

    @Test void aStateOfANodeWithADiscretizedCauchyIsNotMoved() throws Exception {
        aCauchy();
        aStateOfHeightIsNotMoved("Discretized Cauchy");
    }

    @Test void aStateOfTheParentOfADiscretizedNormalIsStillMoved() throws Exception {
        aNormal();
        aStateOfAgeIsMovedWithItsDistribution();
    }

    @Test void aStateOfTheParentOfADiscretizedCauchyIsStillMoved() throws Exception {
        aCauchy();
        aStateOfAgeIsMovedWithItsDistribution();
    }

    @Test void aParentWhosePositionTheMeanReadsHasTheReasonOfTheMean() {
        aNormal();
        ConditionalGaussianPotential normal = (ConditionalGaussianPotential) nodeOfHeight.getPotentials().getFirst();
        normal.setMean(new LinearCombinationPotential(List.of(new Variable("Mean"), age),
                                                      PotentialRole.CONDITIONAL_PROBABILITY));

        String why = normal.whyStatesCannotBeReordered(age);

        assertTrue(why != null && why.contains("the states of Age cannot be put in another order")
                   && why.contains("Linear combination"), why);
    }
}
