/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.costeffectiveness;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.model.network.CEP;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VECEAnalysis;
import org.openmarkov.integrationTests.IntegrationTest;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The cost-effectiveness analysis of a network with findings that are impossible together gives the partition of
 * probability zero, for the whole network and for each option of a decision; if they are impossible only with some
 * option, that option has it. In the network, the result of the test is «not-performed» only if the test is not done.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ImpossibleFindingsHaveNoCostNorEffectivenessTest {

    private ProbNet net;

    @BeforeEach void readTheNetwork() throws Exception {
        net = new PGMXReader().read(IntegrationTest.class.getResource("/networks/id/ID-CEA-test-2therapies.pgmx"))
                              .probNet();
    }

    /**
     * @param decision   the decision whose options are analysed, or {@code null} for the whole network
     * @param testIsDone the finding on the decision about the test, or {@code null} if there is none
     */
    private List<CEP> partitions(String decision, String testIsDone, String result) throws Exception {
        EvidenceCase evidence = new EvidenceCase();
        if (testIsDone != null) {
            evidence.addFinding(finding("Dec:Test", testIsDone));
        }
        evidence.addFinding(finding("Test", result));
        VECEAnalysis analysis = new VECEAnalysis(net);
        analysis.setPreResolutionEvidence(evidence);
        analysis.setDecisionVariable(decision == null ? null : net.getVariable(decision));
        List<CEP> partitions = new ArrayList<>();
        for (Object partition : analysis.getUtility().elementTable) {
            partitions.add((CEP) partition);
        }
        return partitions;
    }

    private Finding finding(String name, String state) throws Exception {
        Variable variable = net.getVariable(name);
        return new Finding(variable, variable.getStateIndex(state));
    }

    @ParameterizedTest @NullSource @ValueSource(strings = "Therapy")
    void impossibleFindings(String decision) throws Exception {
        int numPartitions = decision == null ? 1 : net.getVariable(decision).getNumStates();

        for (List<CEP> partitions : List.of(partitions(decision, "yes", "not-performed"),
                                            partitions(decision, "no", "positive"))) {
            assertEquals(numPartitions, partitions.size());
            assertTrue(partitions.stream().allMatch(CEP::isZero));
        }
    }

    @Test void aFindingThatRulesOutOneOption() throws Exception {
        List<CEP> partitions = partitions("Dec:Test", null, "negative");

        assertEquals(List.of(true, false), partitions.stream().map(CEP::isZero).toList());
        assertEquals(150, partitions.get(1).getCost(0), 1e-6);
        assertEquals(9.848611, partitions.get(1).getEffectiveness(0), 1e-6);
    }

    @Test void possibleFindings() throws Exception {
        List<CEP> partitions = partitions("Therapy", "yes", "negative");

        assertFalse(partitions.stream().anyMatch(CEP::isZero));
        assertArrayEquals(new double[]{150, 20150, 70150},
                          partitions.stream().mapToDouble(partition -> partition.getCost(0)).toArray(), 1e-6);
    }
}
