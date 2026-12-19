/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.sensitivityanalysis.dialog;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.inference.CEPSAResults;
import org.openmarkov.core.model.network.CEP;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VECEPSA;
import org.openmarkov.io.probmodel.reader.PGMXReader;
import org.openmarkov.sensitivityanalysis.model.SensitivityAnalysisModel;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The probabilistic cost-effectiveness analysis that the sensitivity analysis dialog runs uses several threads or one,
 * as its model says: with the same seed, it gives the numbers of the analysis run directly in that way.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheProbabilisticAnalysisUsesSeveralThreadsWhenAskedTest {

    private static final long SEED = 2026;

    private static final int SIMULATIONS = 50;

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void asTheModelSays(boolean severalThreads) throws Exception {
        ProbNet probNet = new PGMXReader().read(Objects.requireNonNull(
                getClass().getResource("/ID-CEA-test-2therapies.pgmx"))).probNet();
        SensitivityAnalysisModel model = new SensitivityAnalysisModel();
        model.setDecisionVariable(probNet.getVariable("Therapy"));
        model.setNumberOfIterationsSimulations(SIMULATIONS);
        model.setSeed(SEED);
        model.setMultithreading(severalThreads);

        CEPSAResults fromTheDialog = SensitivityAnalysisController.probabilisticCEAnalysis(null, probNet, new EvidenceCase(),
                                                                                           model);

        VECEPSA direct = new VECEPSA(probNet);
        direct.setDecisionVariable(model.getDecisionVariable());
        direct.setPreResolutionEvidence(new EvidenceCase());
        direct.setNumSimulations(SIMULATIONS);
        direct.setUseMultithreading(severalThreads);
        direct.setSeed(SEED);
        assertEquals(numbers(CEPSAResults.fromPotentials(model.getDecisionVariable(), direct.getCEPPotentials())),
                     numbers(fromTheDialog));
    }

    /** The cost and the effectiveness of each option in each simulation. */
    private static List<Double> numbers(CEPSAResults results) {
        List<Double> numbers = new ArrayList<>();
        for (int sample = 0; sample < results.getNumSamples(); sample++) {
            for (int option = 0; option < results.getNumOptions(); option++) {
                CEP cep = results.get(sample, option);
                numbers.add(cep.getCost(0.0));
                numbers.add(cep.getEffectiveness(0.0));
            }
        }
        return numbers;
    }
}
