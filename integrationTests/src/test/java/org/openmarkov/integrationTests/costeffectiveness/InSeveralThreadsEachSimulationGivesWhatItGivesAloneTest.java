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
import org.openmarkov.core.model.network.CEP;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.modelUncertainty.XORShiftRandom;
import org.openmarkov.core.model.network.potential.GTablePotential;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VECEPSA;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * In several threads, the probabilistic cost-effectiveness analysis gives in each simulation the numbers that the
 * simulation gives alone, with the seed it receives from the seed of the analysis.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class InSeveralThreadsEachSimulationGivesWhatItGivesAloneTest {

    private static final long SEED = 2026;

    private static final int SIMULATIONS = 300;

    @Test void eachSimulation() throws Exception {
        ProbNet probNet = new PGMXReader().read(
                Networks.getNetworks().filter(url -> url.getPath().endsWith("/id/ID-CEA-test-2therapies.pgmx"))
                        .findFirst().orElseThrow()).probNet();
        Random seedsOfTheSimulations = new XORShiftRandom();
        seedsOfTheSimulations.setSeed(SEED);
        List<Double> alone = new ArrayList<>();
        for (int simulation = 0; simulation < SIMULATIONS; simulation++) {
            alone.addAll(numbers(analysis(probNet, 1, false, seedsOfTheSimulations.nextLong())));
        }

        List<Double> together = numbers(analysis(probNet, SIMULATIONS, true, SEED));

        assertEquals(alone, together);
    }

    @SuppressWarnings("rawtypes")
    private static Collection<GTablePotential> analysis(ProbNet probNet, int simulations, boolean severalThreads,
                                                        long seed) throws Exception {
        VECEPSA analysis = new VECEPSA(probNet);
        analysis.setDecisionVariable(probNet.getNodes(NodeType.DECISION).getFirst().getVariable());
        analysis.setPreResolutionEvidence(new EvidenceCase());
        analysis.setNumSimulations(simulations);
        analysis.setUseMultithreading(severalThreads);
        analysis.setSeed(seed);
        return analysis.getCEPPotentials();
    }

    /** The cost and the effectiveness of each option in each simulation. */
    @SuppressWarnings("rawtypes")
    private static List<Double> numbers(Collection<GTablePotential> simulations) {
        List<Double> numbers = new ArrayList<>();
        for (GTablePotential<?> simulation : simulations) {
            for (Object option : simulation.elementTable) {
                numbers.add(((CEP) option).getCost(0));
                numbers.add(((CEP) option).getEffectiveness(0));
            }
        }
        return numbers;
    }
}
