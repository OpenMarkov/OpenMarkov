/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.sensitivityanalysis;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.modelUncertainty.AxisVariation;
import org.openmarkov.core.model.network.modelUncertainty.DeterministicAxisVariationType;
import org.openmarkov.core.model.network.modelUncertainty.SystematicSampling;
import org.openmarkov.core.model.network.modelUncertainty.UncertainParameter;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VESensAnMap;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VESensAnPlot;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VESensAnTornadoSpider;
import org.openmarkov.integrationTests.IntegrationTest;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * In ID-decide-test, once the disease is known the utility does not depend on the prevalence. The analyses of
 * sensitivity still give the windows one value for each point of the sweep, here 5, and for each option of the
 * decision of the scope: the same value at every point.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheSensitivityAnalysisHasAValueForEachPointTest {

    private static final int INTERVALS = 4;
    private static final int POINTS = INTERVALS + 1;
    private static final double DELTA = 1e-9;

    private ProbNet probNet;
    private AxisVariation variation;

    @BeforeEach void load() throws Exception {
        probNet = new PGMXReader().read(IntegrationTest.class.getResource("/networks/id/ID-decide-test.pgmx"))
                                  .probNet();
        variation = new AxisVariation();
        variation.setVariationType(DeterministicAxisVariationType.PORV);
        variation.setVariationValue(20);
    }

    private UncertainParameter parameter(String name) {
        return SystematicSampling.getUncertainParameters(probNet).stream()
                                 .filter(parameter -> name.equals(parameter.getName())).findFirst().orElseThrow();
    }

    /** The findings given as pairs of the name of a variable and the name of its state. */
    private EvidenceCase knowing(String... variablesAndStates) throws Exception {
        EvidenceCase evidence = new EvidenceCase();
        for (int i = 0; i < variablesAndStates.length; i += 2) {
            Variable variable = probNet.getVariable(variablesAndStates[i]);
            evidence.addFinding(new Finding(variable, variable.getStateIndex(variablesAndStates[i + 1])));
        }
        return evidence;
    }

    /** The scenario the dialog proposes for «Therapy» when the disease is present. */
    private EvidenceCase scenarioOfTherapy() throws Exception {
        return knowing("Disease", "present", "Do test?", "no", "Result of test", "not done");
    }

    /** Each value repeated {@code times} times, one value after the other. */
    private static double[] each(int times, double... values) {
        double[] repeated = new double[values.length * times];
        for (int i = 0; i < values.length; i++) {
            Arrays.fill(repeated, i * times, (i + 1) * times, values[i]);
        }
        return repeated;
    }

    private double[] plot(EvidenceCase evidence, String decision) throws Exception {
        return plot("prevalence", evidence, decision);
    }

    private double[] plot(String name, EvidenceCase evidence, String decision) throws Exception {
        UncertainParameter parameter = parameter(name);
        return new VESensAnPlot(probNet, evidence, parameter, variation, INTERVALS,
                                decision == null ? null : probNet.getVariable(decision))
                .getUncertainParametersPotentials().get(parameter).getValues();
    }

    private double[] tornado(EvidenceCase evidence, String decision) throws Exception {
        UncertainParameter prevalence = parameter("prevalence");
        return new VESensAnTornadoSpider(probNet, evidence, List.of(prevalence), variation, INTERVALS,
                                         decision == null ? null : probNet.getVariable(decision))
                .getUncertainParametersPotentials().get(prevalence).getValues();
    }

    private double[] map(String vertical, EvidenceCase evidence, String decision) throws Exception {
        UncertainParameter prevalence = parameter("prevalence");
        return new VESensAnMap(probNet, evidence, prevalence, variation, parameter(vertical), variation, INTERVALS,
                               decision == null ? null : probNet.getVariable(decision))
                .getUncertainParametersPotentials().get(prevalence).getValues();
    }

    @Test void thePlotOfADecisionWithAScenario() throws Exception {
        assertArrayEquals(each(POINTS, 4, 7.25), plot(scenarioOfTherapy(), "Therapy"), DELTA);
    }

    @Test void thePlotOfADecisionFollowedByAnother() throws Exception {
        assertArrayEquals(each(POINTS, 7.25, 7.05), plot(knowing("Disease", "present"), "Do test?"), DELTA);
    }

    @Test void thePlotOfTheWholeNetwork() throws Exception {
        assertArrayEquals(each(POINTS, 7.25), plot(knowing("Disease", "present"), null), DELTA);
    }

    @Test void theTornadoAndTheSpiderOfADecisionWithAScenario() throws Exception {
        assertArrayEquals(each(POINTS, 4, 7.25), tornado(scenarioOfTherapy(), "Therapy"), DELTA);
    }

    @Test void theTornadoAndTheSpiderOfADecisionFollowedByAnother() throws Exception {
        assertArrayEquals(each(POINTS, 7.25, 7.05), tornado(knowing("Disease", "present"), "Do test?"), DELTA);
    }

    @Test void theTornadoAndTheSpiderOfTheWholeNetwork() throws Exception {
        assertArrayEquals(each(POINTS, 7.25), tornado(knowing("Disease", "present"), null), DELTA);
    }

    @Test void theMapOfADecisionWithAScenario() throws Exception {
        assertArrayEquals(each(POINTS * POINTS, 4, 7.25), map("specificity", scenarioOfTherapy(), "Therapy"),
                          DELTA);
    }

    @Test void theMapOfTheWholeNetwork() throws Exception {
        assertArrayEquals(each(POINTS * POINTS, 7.25), map("specificity", knowing("Disease", "present"), null),
                          DELTA);
    }

    /**
     * With the disease known, only the utility of treating it counts: each row of the map has the value of the
     * plot of that parameter at its point.
     */
    @Test void theMapWhenOnlyTheVerticalParameterCounts() throws Exception {
        double[] plot = plot("utility treated disease", scenarioOfTherapy(), "Therapy");
        double[] rows = new double[2 * POINTS * POINTS];
        for (int i = 0; i < rows.length; i++) {
            rows[i] = plot[i / POINTS];
        }

        double[] map = map("utility treated disease", scenarioOfTherapy(), "Therapy");

        assertNotEquals(plot[POINTS], plot[POINTS + INTERVALS], DELTA);
        assertArrayEquals(rows, map, DELTA);
    }
}
