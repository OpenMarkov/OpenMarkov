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
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEPropagation;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The posterior of a node without parents adds up to one, and its table keeps its numbers, whether it adds up to one
 * except for the rounding of the computer or it does not add up to one.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class APropagationLeavesTheTablesOfTheNetworkAsTheyWereTest {

    @ParameterizedTest @ValueSource(strings = { "0.7 0.2 0.1", "0.5 0.4" })
    void theTableOfANodeWithoutParents(String numbers) throws Exception {
        double[] values = Arrays.stream(numbers.split(" ")).mapToDouble(Double::parseDouble).toArray();
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        Variable x = new Variable("X", values.length);
        net.addNode(x, NodeType.CHANCE);
        TablePotential table = new TablePotential(List.of(x), PotentialRole.CONDITIONAL_PROBABILITY, values.clone());
        net.getNode(x).setPotential(table);

        VEPropagation propagation = new VEPropagation(net);
        propagation.setVariablesOfInterest(List.of(x));
        double[] posterior = propagation.getPosteriorValues().get(x).getValues();

        assertEquals(1, Arrays.stream(posterior).sum(), 1E-12);
        assertArrayEquals(values, table.getValues(), 0.0);
    }
}
