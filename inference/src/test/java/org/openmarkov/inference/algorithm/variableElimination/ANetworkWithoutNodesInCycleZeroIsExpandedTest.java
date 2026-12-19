/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.inference.algorithm.variableElimination;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.TemporalNetOperations;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEPropagation;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A temporal network whose first nodes are in a later cycle than 0 is expanded up to the horizon and propagated.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ANetworkWithoutNodesInCycleZeroIsExpandedTest {

    private static final int HORIZON = 4;

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2})
    void fromItsFirstCycleToTheHorizon(int firstCycle) throws Exception {
        ProbNet expanded = TemporalNetOperations.expandNetwork(chainFrom(firstCycle));

        assertEquals(IntStream.rangeClosed(firstCycle, HORIZON).mapToObj(cycle -> "S [" + cycle + "]").toList(),
                     expanded.getNodes().stream().map(Node::getName).sorted().toList());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2})
    void theProbabilityHalvesInEachCycleAfterTheFirst(int firstCycle) throws Exception {
        ProbNet expanded = TemporalNetOperations.expandNetwork(chainFrom(firstCycle));
        VEPropagation propagation = new VEPropagation(expanded);
        propagation.setVariablesOfInterest(expanded.getVariables());

        var posteriors = propagation.getPosteriorValues();

        assertEquals(HORIZON - firstCycle + 1, posteriors.size());
        posteriors.forEach((cycle, posterior) ->
                assertEquals(0.8 / Math.pow(2, cycle.getTimeSlice() - firstCycle), posterior.getValues()[1], 1e-10,
                             cycle.getName()));
    }

    /** S is present with probability 0.8 in {@code firstCycle} and stays present in the next one with 0.5. */
    private static ProbNet chainFrom(int firstCycle) throws Exception {
        ProbNet net = new ProbNet(MIDType.getUniqueInstance());
        net.getInferenceOptions().getTemporalOptions().setHorizon(HORIZON);
        Variable first = cycleOfS(firstCycle);
        Variable second = cycleOfS(firstCycle + 1);
        net.addNode(first, NodeType.CHANCE).setPotential(
                new TablePotential(List.of(first), PotentialRole.CONDITIONAL_PROBABILITY, new double[]{0.2, 0.8}));
        Node secondNode = net.addNode(second, NodeType.CHANCE);
        net.addLink(first, second, true);
        secondNode.setPotential(new TablePotential(List.of(second, first), PotentialRole.CONDITIONAL_PROBABILITY,
                                                   new double[]{1, 0, 0.5, 0.5}));
        return net;
    }

    private static Variable cycleOfS(int cycle) {
        Variable variable = new Variable("S [" + cycle + "]", "absent", "present");
        variable.setBaseName("S");
        variable.setTimeSlice(cycle);
        return variable;
    }
}
