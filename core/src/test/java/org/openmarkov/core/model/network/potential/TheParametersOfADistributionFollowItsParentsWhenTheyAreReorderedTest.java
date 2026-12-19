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
import org.openmarkov.core.action.core.SetPotentialVariablesEdit;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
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
 * K is normal, with a mean and a deviation for each configuration of its parents A and B. Putting the parents in
 * another order, or in the same one, leaves each configuration with its own parameters: what is written in its
 * cells, the numbers the distribution computes with and their uncertainty.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheParametersOfADistributionFollowItsParentsWhenTheyAreReorderedTest {

    private final Variable a = new Variable("A", "a0", "a1");
    private final Variable b = new Variable("B", "b0", "b1");
    private final Variable k = new Variable("K");
    private Node nodeOfK;

    /**
     * (1, 2) for a0 and b0, (10, 20) for a1 and b0, (100, 200) for a0 and b1, (1000, 2000) for a1 and b1; the
     * uncertainty of each cell is named after its number.
     */
    @BeforeEach void aNormalWithTwoParents() {
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        for (Variable parent : List.of(a, b)) {
            net.addNode(parent, NodeType.CHANCE).setPotential(
                    new TablePotential(List.of(parent), PotentialRole.CONDITIONAL_PROBABILITY,
                                       new double[]{ 0.5, 0.5 }));
        }
        nodeOfK = net.addNode(k, NodeType.CHANCE);
        net.addLink(a, k, true);
        net.addLink(b, k, true);
        UnivariateDistrPotential normal = new UnivariateDistrPotential(new ArrayList<>(List.of(k, a, b)),
                                                                       PotentialRole.CONDITIONAL_PROBABILITY);
        normal.setProbDensFunctionClass(normal.getProbDensFunction("Normal", "mu, sigma"));
        normal.setDistributionTable();
        double[] numbers = { 1, 2, 10, 20, 100, 200, 1000, 2000 };
        normal.setParameters(numbers);
        UncertainValue[] uncertainty = new UncertainValue[numbers.length];
        for (int i = 0; i < numbers.length; i++) {
            uncertainty[i] = new UncertainValue(new ExactFunction(numbers[i]), "of " + (int) numbers[i]);
        }
        normal.getDistributionTable().setUncertainValues(uncertainty);
        nodeOfK.setPotential(normal);
    }

    private void reorderTo(Variable first, Variable second) throws Exception {
        new SetPotentialVariablesEdit(nodeOfK, new ArrayList<>(List.of(k, first, second))).executeEdit();
    }

    private UnivariateDistrPotential normalOfK() {
        return (UnivariateDistrPotential) nodeOfK.getPotentials().getFirst();
    }

    private double[] parametersWhen(String stateOfA, String stateOfB) throws Exception {
        EvidenceCase configuration = new EvidenceCase();
        configuration.addFinding(new Finding(a, a.getStateIndex(stateOfA)));
        configuration.addFinding(new Finding(b, b.getStateIndex(stateOfB)));
        return normalOfK().probDensFunction(configuration).getParameters();
    }

    private void eachConfigurationKeepsItsParameters() throws Exception {
        assertArrayEquals(new double[]{ 1, 2 }, parametersWhen("a0", "b0"));
        assertArrayEquals(new double[]{ 10, 20 }, parametersWhen("a1", "b0"));
        assertArrayEquals(new double[]{ 100, 200 }, parametersWhen("a0", "b1"));
        assertArrayEquals(new double[]{ 1000, 2000 }, parametersWhen("a1", "b1"));
    }

    @Test void theNumbersItComputesWithWhenTheParentsChangePlaces() throws Exception {
        reorderTo(b, a);

        assertEquals(List.of(k, b, a), normalOfK().getVariables());
        eachConfigurationKeepsItsParameters();
    }

    @Test void theNumbersItComputesWithWhenTheParentsStayInTheirPlaces() throws Exception {
        reorderTo(a, b);

        assertEquals(List.of(k, a, b), normalOfK().getVariables());
        eachConfigurationKeepsItsParameters();
    }

    @Test void whatIsWrittenAndTheNumbersSayTheSame() throws Exception {
        reorderTo(b, a);

        AugmentedProbTable table = normalOfK().getDistributionTable();
        List<String> written = Arrays.stream(table.getFunctionValues()).map(VariableExpression::asStringExpression)
                                     .toList();
        assertEquals(List.of("1", "2", "100", "200", "10", "20", "1000", "2000"), written);
        assertArrayEquals(new double[]{ 1, 2, 100, 200, 10, 20, 1000, 2000 }, table.getValues());
    }

    @Test void theUncertaintyOfEachCell() throws Exception {
        reorderTo(b, a);

        List<String> names = Arrays.stream(normalOfK().getDistributionTable().getUncertainValues())
                                   .map(UncertainValue::getName).toList();
        assertEquals(List.of("of 1", "of 2", "of 100", "of 200", "of 10", "of 20", "of 1000", "of 2000"), names);
    }
}
