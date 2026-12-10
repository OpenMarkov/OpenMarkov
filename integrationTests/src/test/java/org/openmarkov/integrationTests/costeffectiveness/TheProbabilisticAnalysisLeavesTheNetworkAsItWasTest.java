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
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VECEAnalysis;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VECEPSA;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * After the probabilistic cost-effectiveness analysis of a network with a regression whose coefficients have
 * uncertainty, the cost-effectiveness analysis of that network gives what it gave before.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.SLOW)
class TheProbabilisticAnalysisLeavesTheNetworkAsItWasTest {

    /** The cost and the effectiveness of each option. */
    private static List<Double> costEffectiveness(ProbNet probNet, Variable decision) throws Exception {
        VECEAnalysis analysis = new VECEAnalysis(probNet);
        analysis.setPreResolutionEvidence(new EvidenceCase());
        analysis.setDecisionVariable(decision);
        List<Double> numbers = new ArrayList<>();
        for (Object option : analysis.getUtility().elementTable) {
            numbers.add(((CEP) option).getCost(0));
            numbers.add(((CEP) option).getEffectiveness(0));
        }
        return numbers;
    }

    @Test void theCostEffectivenessAnalysisGivesTheSameNumbers() throws Exception {
        ProbNet probNet = new PGMXReader().read(
                Networks.getNetworks().filter(url -> url.getPath().endsWith("/mid/MID-hip-Briggs.pgmx"))
                        .findFirst().orElseThrow()).probNet();
        Variable decision = probNet.getNodes(NodeType.DECISION).getFirst().getVariable();
        List<Double> before = costEffectiveness(probNet, decision);

        VECEPSA analysis = new VECEPSA(probNet);
        analysis.setDecisionVariable(decision);
        analysis.setPreResolutionEvidence(new EvidenceCase());
        analysis.setNumSimulations(3);
        analysis.setUseMultithreading(false);
        analysis.setSeed(2026L);
        analysis.getCEPPotentials();

        assertEquals(before, costEffectiveness(probNet, decision));
    }
}
