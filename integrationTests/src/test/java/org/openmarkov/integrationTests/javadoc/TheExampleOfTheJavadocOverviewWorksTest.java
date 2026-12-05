/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.integrationTests.javadoc;

import networks.NetworkPredicate;
import networks.Networks;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.inference.tasks.Propagation;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEPropagation;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import java.net.URL;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/**
 * Runs the example shown in the overview page of the Javadoc; the overview takes the lines between the
 * {@code @start} and {@code @end} markers of this file.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheExampleOfTheJavadocOverviewWorksTest {

    @Test void itGivesTheProbabilityOfLungCancerOfASmokerInTheAsiaNetwork() throws Exception {
        URL file = Networks.findNetwork(NetworkPredicate.named("BN-asia.pgmx"));

        assertThat(probabilityOfLungCancerOfASmoker(file)).isCloseTo(0.1, within(1e-9));
    }

    private static double probabilityOfLungCancerOfASmoker(URL file) throws Exception {
        // @start region="example"
        ProbNet network = new PGMXReader().read(file).probNet();

        EvidenceCase evidence = new EvidenceCase();
        evidence.addFinding(network, "Smoker", "yes");

        Variable lungCancer = network.getVariable("LungCancer");
        Propagation propagation = new VEPropagation(network);
        propagation.setVariablesOfInterest(List.of(lungCancer));
        propagation.setPreResolutionEvidence(evidence);

        TablePotential posterior = propagation.getPosteriorValues().get(lungCancer);
        double probability = posterior.getValues()[lungCancer.getStateIndex("yes")];
        // @end
        return probability;
    }
}
