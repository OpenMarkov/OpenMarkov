/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.integrationTests.costeffectiveness;

import networks.Networks;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.exception.InferenceStoppedException;
import org.openmarkov.core.inference.InferenceProgress;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VECEPSA;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks that a probabilistic cost-effectiveness analysis tells how many of its simulations are done and, asked to
 * stop, does not run the ones that are left.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@Timeout(value = 2, unit = TimeUnit.MINUTES)
class AProbabilisticAnalysisCanBeFollowedAndStoppedTest {

    private static VECEPSA analysis(int simulations, boolean severalThreads) throws Exception {
        ProbNet probNet = new PGMXReader().read(
                Networks.getNetworks().filter(url -> url.getPath().endsWith("/id/ID-CEA-test-2therapies.pgmx"))
                        .findFirst().orElseThrow()).probNet();
        VECEPSA analysis = new VECEPSA(probNet);
        analysis.setDecisionVariable(probNet.getVariable("Therapy"));
        analysis.setPreResolutionEvidence(new EvidenceCase());
        analysis.setNumSimulations(simulations);
        analysis.setUseMultithreading(severalThreads);
        analysis.setSeed(2026L);
        return analysis;
    }

    @ParameterizedTest(name = "in several threads: {0}") @ValueSource(booleans = { false, true })
    void whenItEndsAllItsSimulationsAreDone(boolean severalThreads) throws Exception {
        VECEPSA analysis = analysis(10, severalThreads);
        assertEquals(10, analysis.getCEPPotentials().size());
        assertEquals(InferenceProgress.Stage.SIMULATIONS, analysis.getProgress().getStage());
        assertEquals(1.0, analysis.getProgress().getFraction());
    }

    @ParameterizedTest(name = "in several threads: {0}") @ValueSource(booleans = { false, true })
    void askedToStopItDoesNotRunTheSimulationsThatAreLeft(boolean severalThreads) throws Exception {
        VECEPSA analysis = analysis(20_000, severalThreads);
        analysis.getProgress().stop();
        assertThrows(InferenceStoppedException.class, analysis::getCEPPotentials);
        assertTrue(analysis.getProgress().getFraction() < 0.01,
                   "the part done when it stopped: " + analysis.getProgress().getFraction());
    }
}
