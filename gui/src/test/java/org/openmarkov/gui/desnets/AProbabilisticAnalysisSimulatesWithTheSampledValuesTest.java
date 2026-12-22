/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.desnets;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.EqualCriterion;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.modelUncertainty.RangeFunction;
import org.openmarkov.core.model.network.modelUncertainty.UncertainValue;
import org.openmarkov.core.model.network.potential.DistributionTablePotential;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.type.DESNetworkType;
import org.openmarkov.core.testTags.TestSpeed;

import javax.swing.ProgressMonitor;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A network of events simulated for 10 years. «Care» costs 100 a year, with an uncertainty from 0 to 1000; «Surgery»
 * costs 1 when «Operation» happens, after a time drawn from an exponential distribution of rate 0.2.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AProbabilisticAnalysisSimulatesWithTheSampledValuesTest {

    private static final int SERIES = 20;
    private static final Criterion CARE = new Criterion("Care cost");
    private static final Criterion SURGERY = new Criterion("Surgery cost");

    private static ProbNet network(boolean psa, Long seed) {
        ProbNet network = new ProbNet(DESNetworkType.getUniqueInstance());
        network.setDecisionCriteria(List.of(CARE, SURGERY));
        network.getInferenceOptions().getTemporalOptions().setHorizon(10);
        var options = network.getInferenceOptions().getMonteCarloOptions();
        options.setNumSeries(SERIES);
        options.setNumSimulations(3);
        options.setPsa(psa);
        options.setSeed(seed);
        Variable operation = new Variable("Operation", "no", "yes");
        operation.setVariableType(VariableType.EVENT);
        Variable care = new Variable("Care");
        care.setDecisionCriterion(CARE);
        Variable surgery = new Variable("Surgery");
        surgery.setDecisionCriterion(SURGERY);
        Node operationNode = network.addNode(operation, NodeType.EVENT);
        Node careNode = network.addNode(care, NodeType.UTILITY);
        Node surgeryNode = network.addNode(surgery, NodeType.UTILITY);
        network.addLink(operationNode, surgeryNode, true);
        DistributionTablePotential time = new DistributionTablePotential(
                List.of(operation), PotentialRole.CONDITIONAL_PROBABILITY, "Exponential", "Lambda");
        time.getTablePotential().setValues(new double[] { 0.2 });
        operationNode.setPotential(time);
        ExactDistrPotential careCost = new ExactDistrPotential(List.of(care), PotentialRole.UNSPECIFIED,
                                                               new double[] { 100 });
        careCost.setUncertainValues(new UncertainValue[] { new UncertainValue(new RangeFunction(0, 1000)) });
        careNode.setPotential(careCost);
        surgeryNode.setPotential(new ExactDistrPotential(List.of(surgery), PotentialRole.UNSPECIFIED,
                                                         new double[] { 1 }));
        return network;
    }

    /** The mean of {@code criterion} in each series. */
    private static double[] means(ProbNet network, Criterion criterion) throws Exception {
        DESInference inference = new DESInference(network);
        ProgressMonitor monitor = new ProgressMonitor(null, "", null, 0, 0);
        monitor.setMillisToDecideToPopup(Integer.MAX_VALUE);
        assertTrue(inference.simulateEverySeries(monitor));
        SimulationSummaryResults results = inference.simulationSummaryResults;
        results.calculateStatisticalProperties();
        String option = inference.decisionVariable.getStates()[0].getName();
        return IntStream.range(0, SERIES).mapToDouble(series -> results.getSeriesList().get(series).get(option)
                .getSimulationResults(new EqualCriterion(criterion)).getMean()).toArray();
    }

    private static long different(double[] means) {
        return IntStream.range(0, means.length).mapToLong(i -> Math.round(means[i] * 1e6)).distinct().count();
    }

    @Test void eachSeriesOfTheAnalysisHasItsOwnValues() throws Exception {
        double[] care = means(network(true, 1L), CARE);

        assertEquals(SERIES, different(care));
        for (double cost : care) {
            assertTrue(cost >= 0 && cost <= 10_000, "cost " + cost);
        }
    }

    @Test void withoutTheAnalysisTheFixedValueIsUsed() throws Exception {
        for (double cost : means(network(false, null), CARE)) {
            assertEquals(1000, cost, 1e-6);
        }
    }

    @Test void theNetworkKeepsItsUncertainValues() throws Exception {
        ProbNet network = network(true, null);
        means(network, CARE);

        ExactDistrPotential care = (ExactDistrPotential) network.getNode("Care").getPotentials().getFirst();
        assertInstanceOf(RangeFunction.class, care.getUncertainValues()[0].getProbDensFunction());
        assertArrayEquals(new double[] { 100 }, care.getValues());
    }

    @Test void theSameSeedGivesTheSameSeries() throws Exception {
        assertArrayEquals(means(network(true, 7L), CARE), means(network(true, 7L), CARE));
        double[] surgery = means(network(false, 7L), SURGERY);
        assertTrue(different(surgery) > 1, "the operation does not depend on chance");
        assertArrayEquals(surgery, means(network(false, 7L), SURGERY));
    }

    @Test void withoutASeedEachSimulationIsDifferent() throws Exception {
        assertTrue(different(new double[] { means(network(true, null), CARE)[0], means(network(true, null), CARE)[0] }) == 2);
    }
}
