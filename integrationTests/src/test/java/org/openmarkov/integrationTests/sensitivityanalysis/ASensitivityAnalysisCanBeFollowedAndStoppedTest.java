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
import org.junit.jupiter.api.function.Executable;
import org.openmarkov.core.exception.InferenceStoppedException;
import org.openmarkov.core.inference.InferenceProgress;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.modelUncertainty.AxisVariation;
import org.openmarkov.core.model.network.modelUncertainty.DeterministicAxisVariationType;
import org.openmarkov.core.model.network.modelUncertainty.SystematicSampling;
import org.openmarkov.core.model.network.modelUncertainty.UncertainParameter;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VECESensAnSpider;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VESensAnMap;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VESensAnPlot;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VESensAnTornadoSpider;
import org.openmarkov.integrationTests.IntegrationTest;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Each deterministic sensitivity analysis says how much of it is done, and stops when it is asked to.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ASensitivityAnalysisCanBeFollowedAndStoppedTest {

    private static final int INTERVALS = 4;

    private final InferenceProgress progress = new InferenceProgress();
    private final AxisVariation variation = new AxisVariation();
    private final EvidenceCase evidence = new EvidenceCase();
    private ProbNet network;
    private List<UncertainParameter> parameters;

    @BeforeEach void load() throws Exception {
        network = new PGMXReader().read(IntegrationTest.class.getResource("/networks/id/ID-CEA-test-2therapies.pgmx"))
                                  .probNet();
        parameters = SystematicSampling.getUncertainParameters(network).stream()
                                       .filter(UncertainParameter::isNamedParameter).toList();
        variation.setVariationType(DeterministicAxisVariationType.POPP);
        variation.setVariationValue(20);
    }

    @Test void theTornado() throws Throwable {
        check(progress, InferenceProgress.Stage.PARAMETERS,
              () -> new VESensAnTornadoSpider(network, evidence, parameters, variation, INTERVALS, null, progress));
    }

    @Test void thePlot() throws Throwable {
        check(progress, InferenceProgress.Stage.OPTIMAL_STRATEGY,
              () -> new VESensAnPlot(network, evidence, parameters.getFirst(), variation, INTERVALS, null, progress));
    }

    @Test void theMap() throws Throwable {
        check(progress, InferenceProgress.Stage.OPTIMAL_STRATEGY,
              () -> new VESensAnMap(network, evidence, parameters.getFirst(), variation, parameters.getLast(),
                                    variation, INTERVALS, null, progress));
    }

    @Test void theCostEffectivenessSpider() throws Throwable {
        VECESensAnSpider spider = new VECESensAnSpider(network);
        spider.setPreResolutionEvidence(evidence);
        spider.setDecisionVariable(network.getVariable("Therapy"));
        spider.setNumIterations(INTERVALS);
        spider.setUncertainParameters(parameters);
        spider.setAxisVariation(variation);
        check(spider.getProgress(), InferenceProgress.Stage.PARAMETERS, spider::getCEPotentials);
    }

    private static void check(InferenceProgress progress, InferenceProgress.Stage stage, Executable analysis)
            throws Throwable {
        progress.follow();
        analysis.execute();
        assertEquals(stage, progress.getStage());
        assertEquals(1, progress.getFraction(), 1e-9);

        progress.stop();
        assertThrows(InferenceStoppedException.class, analysis);
        assertEquals(0, progress.getFraction(), 0.1);
    }
}
