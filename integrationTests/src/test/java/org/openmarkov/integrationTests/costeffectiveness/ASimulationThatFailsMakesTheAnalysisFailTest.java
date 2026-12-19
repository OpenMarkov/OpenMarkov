/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.costeffectiveness;

import networks.Networks;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VECEPSA;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * When a simulation of the probabilistic cost-effectiveness analysis fails, the analysis fails with its exception, in
 * one thread and in several.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ASimulationThatFailsMakesTheAnalysisFailTest {

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void withItsException(boolean severalThreads) throws Exception {
        ProbNet probNet = new PGMXReader().read(
                Networks.getNetworks().filter(url -> url.getPath().endsWith("/id/ID-CEA-test-2therapies.pgmx"))
                        .findFirst().orElseThrow()).probNet();
        // A state that the variable does not have
        EvidenceCase evidence = new EvidenceCase();
        evidence.addFinding(new Finding(probNet.getVariable("Disease"), 2));
        VECEPSA analysis = new VECEPSA(probNet);
        analysis.setDecisionVariable(probNet.getNodes(NodeType.DECISION).getFirst().getVariable());
        analysis.setPreResolutionEvidence(evidence);
        analysis.setNumSimulations(5);
        analysis.setUseMultithreading(severalThreads);

        assertThrows(ArrayIndexOutOfBoundsException.class, analysis::getCEPPotentials);
    }
}
