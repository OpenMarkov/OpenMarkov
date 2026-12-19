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
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.modelUncertainty.ExactFunction;
import org.openmarkov.core.model.network.modelUncertainty.UncertainValue;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * X is normal, with a mean and a deviation for each state of its parent A. Moving a state of A, here the last one a
 * place, leaves each state with its own parameters: what is written in its cells, the numbers the distribution computes with and their
 * uncertainty.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheParametersOfADistributionFollowTheStatesOfItsParentTest {

    private final Variable a = new Variable("A", "a0", "a1", "a2");
    private final Variable x = new Variable("X");
    private final UncertainValue[] uncertainty = new UncertainValue[6];
    private Node nodeOfA;
    private Node nodeOfX;

    /** (1, 2) for a0, (10, 20) for a1 and (100, 200) for a2; the uncertainty of each cell is named after its number. */
    @BeforeEach void aNormalWithAParent() {
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        nodeOfA = net.addNode(a, NodeType.CHANCE);
        nodeOfX = net.addNode(x, NodeType.CHANCE);
        net.addLink(a, x, true);
        nodeOfA.setPotential(new TablePotential(List.of(a), PotentialRole.CONDITIONAL_PROBABILITY,
                                                new double[]{ 0.2, 0.3, 0.5 }));
        UnivariateDistrPotential normal =
                new UnivariateDistrPotential(new ArrayList<>(List.of(x, a)), PotentialRole.CONDITIONAL_PROBABILITY);
        normal.setProbDensFunctionClass(normal.getProbDensFunction("Normal", "mu, sigma"));
        normal.setDistributionTable();
        double[] numbers = { 1, 2, 10, 20, 100, 200 };
        normal.setParameters(numbers);
        for (int i = 0; i < numbers.length; i++) {
            uncertainty[i] = new UncertainValue(new ExactFunction(numbers[i]), "of " + (int) numbers[i]);
        }
        normal.getDistributionTable().setUncertainValues(uncertainty.clone());
        nodeOfX.setPotential(normal);
    }

    private UnivariateDistrPotential normalOfX() {
        return (UnivariateDistrPotential) nodeOfX.getPotentials().getFirst();
    }

    private double[] parametersWhenAIs(String state) throws Exception {
        EvidenceCase configuration = new EvidenceCase();
        configuration.addFinding(new Finding(a, a.getStateIndex(state)));
        return normalOfX().probDensFunction(configuration).getParameters();
    }

    private int columnOf(String state) {
        return 2 * a.getStateIndex(state);
    }

    @Test void theNumbersItComputesWith() throws Exception {
        new NodeStateEdit(nodeOfA, StateAction.DOWN, 0, "").executeEdit();

        assertEquals(List.of("a0", "a2", "a1"), Arrays.stream(a.getStates()).map(State::getName).toList());
        assertArrayEquals(new double[]{ 1, 2 }, parametersWhenAIs("a0"));
        assertArrayEquals(new double[]{ 10, 20 }, parametersWhenAIs("a1"));
        assertArrayEquals(new double[]{ 100, 200 }, parametersWhenAIs("a2"));
    }

    @Test void whatIsWrittenAndTheNumbersSayTheSame() throws Exception {
        new NodeStateEdit(nodeOfA, StateAction.DOWN, 0, "").executeEdit();

        AugmentedProbTable table = normalOfX().getDistributionTable();
        List<String> written = Arrays.stream(table.getFunctionValues()).map(VariableExpression::asStringExpression)
                                     .toList();
        assertEquals(List.of("1", "2", "100", "200", "10", "20"), written);
        assertArrayEquals(new double[]{ 1, 2, 100, 200, 10, 20 }, table.getValues());
    }

    @Test void theUncertaintyOfEachCell() throws Exception {
        new NodeStateEdit(nodeOfA, StateAction.DOWN, 0, "").executeEdit();

        UncertainValue[] moved = normalOfX().getDistributionTable().getUncertainValues();
        assertEquals("of 1", moved[columnOf("a0")].getName());
        assertEquals("of 2", moved[columnOf("a0") + 1].getName());
        assertEquals("of 10", moved[columnOf("a1")].getName());
        assertEquals("of 100", moved[columnOf("a2")].getName());
    }

    @Test void theTableBeforeTheMoveIsNotTouched() {
        AugmentedProbTable before = normalOfX().getDistributionTable();

        AugmentedProbTable after =
                before.reorder(a, new State[]{ a.getStates()[1], a.getStates()[0], a.getStates()[2] });

        assertArrayEquals(new double[]{ 1, 2, 10, 20, 100, 200 }, before.getValues());
        assertEquals("of 1", before.getUncertainValues()[0].getName());
        assertArrayEquals(new double[]{ 10, 20, 1, 2, 100, 200 }, after.getValues());
        assertEquals("of 10", after.getUncertainValues()[0].getName());
    }
}
