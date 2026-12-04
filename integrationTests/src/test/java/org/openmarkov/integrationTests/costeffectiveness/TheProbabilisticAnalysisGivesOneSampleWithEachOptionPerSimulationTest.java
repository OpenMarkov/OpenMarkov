/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.costeffectiveness;

import networks.Networks;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.inference.CEPSAResults;
import org.openmarkov.core.model.network.CEP;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.GTablePotential;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VECEPSA;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Ten simulations of the probabilistic cost-effectiveness analysis of the therapy of a network whose parameters have
 * uncertainty, turned into the results the cost-effectiveness plane draws.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheProbabilisticAnalysisGivesOneSampleWithEachOptionPerSimulationTest {

    @Test void eachSampleHasTheCEPOfEachOptionOfItsSimulation() throws Exception {
        ProbNet probNet = new PGMXReader().read(
                Networks.getNetworks().filter(url -> url.getPath().endsWith("/id/ID-CEA-test-2therapies.pgmx"))
                        .findFirst().orElseThrow()).probNet();
        Variable therapy = probNet.getVariable("Therapy");
        VECEPSA analysis = new VECEPSA(probNet);
        analysis.setDecisionVariable(therapy);
        analysis.setPreResolutionEvidence(new EvidenceCase());
        analysis.setNumSimulations(10);
        analysis.setUseMultithreading(false);
        analysis.setSeed(2026L);
        List<GTablePotential> simulations = List.copyOf(analysis.getCEPPotentials());

        CEPSAResults results = CEPSAResults.fromPotentials(therapy, simulations);

        assertEquals(List.of("no", "therapy 1", "therapy 2"), results.getOptionNames());
        assertEquals(10, results.getNumSamples());
        for (int sample = 0; sample < simulations.size(); sample++) {
            for (int option = 0; option < therapy.getNumStates(); option++) {
                assertSame((CEP) simulations.get(sample).elementTable.get(option), results.get(sample, option));
            }
        }
    }
}
