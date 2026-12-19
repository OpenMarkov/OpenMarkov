/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.io;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.UnivariateDistrPotential;
import org.openmarkov.core.model.network.potential.plugin.PotentialUtils;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEEvaluation;
import org.openmarkov.integrationTests.IntegrationTest;
import org.openmarkov.io.probmodel.reader.PGMXReader;
import org.openmarkov.io.probmodel.writer.PGMXWriter_0_2;
import org.openmarkov.io.probmodel.writer.PGMXWriter_1_0;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The utility «Health state» of ID-decide-test is given a «Probability distribution», as the selector of the type of
 * relation creates it: it shows 1 in each cell. The expected utility of the network is then 1, without the test and
 * without the therapy, and it is still 1 after saving the network and opening it again.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ANewProbabilityDistributionKeepsTheOnesItShowsTest {

    private ProbNet probNet;

    @BeforeEach void chooseTheDistribution() throws Exception {
        probNet = new PGMXReader().read(IntegrationTest.class.getResource("/networks/id/ID-decide-test.pgmx"))
                                  .probNet();
        Node healthState = probNet.getNode("Health state");
        Potential current = healthState.getPotential();
        healthState.setPotential(PotentialUtils.instanciateSafely(UnivariateDistrPotential.class,
                                                                  new ArrayList<>(current.getVariables()),
                                                                  current.getPotentialRole()));
    }

    private static double expectedUtility(ProbNet network) throws Exception {
        return new VEEvaluation(network).getUtility().getValues()[0];
    }

    private static ProbNet reopened(Path written) throws Exception {
        return new PGMXReader().read(written.toUri().toURL()).probNet();
    }

    @Test void theNetworkIsEvaluatedWithTheOnes() throws Exception {
        assertEquals(1.0, expectedUtility(probNet), 1e-9);
    }

    @Test void savedInFormat02() throws Exception {
        Path written = Files.createTempDirectory("distribution").resolve("written.pgmx");
        new PGMXWriter_0_2().write(written.toString(), probNet, List.of());

        assertEquals(1.0, expectedUtility(reopened(written)), 1e-9);
    }

    @Test void savedInFormat10() throws Exception {
        Path written = Files.createTempDirectory("distribution").resolve("written.pgmx");
        new PGMXWriter_1_0().write(written.toString(), probNet, List.of());

        assertEquals(1.0, expectedUtility(reopened(written)), 1e-9);
    }
}
