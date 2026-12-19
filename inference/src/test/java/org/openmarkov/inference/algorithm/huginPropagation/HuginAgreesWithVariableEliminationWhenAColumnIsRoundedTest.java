/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.inference.algorithm.huginPropagation;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEPropagation;
import org.openmarkov.inference.testutils.TestNetworks;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

/**
 * With a column that adds up to one only within rounding, Hugin gives the probabilities of variable elimination.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class HuginAgreesWithVariableEliminationWhenAColumnIsRoundedTest {

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void theProbabilityOfAParentOfTheRoundedNode(boolean withFinding) throws Exception {
        ProbNet asia = TestNetworks.buildAsia();
        double[] bronchitis = ((TablePotential) asia.getNode("Bronchitis").getPotentials().getFirst()).getValues();
        bronchitis[1] -= 0.0005;
        EvidenceCase evidence = new EvidenceCase();
        if (withFinding) {
            evidence.addFinding(new Finding(asia.getVariable("Dyspnea"), 0));
        }
        Variable smoker = asia.getVariable("Smoker");

        HuginPropagation hugin = new HuginPropagation(asia);
        hugin.compilePriorPotentials();
        hugin.setPreResolutionEvidence(evidence);
        VEPropagation elimination = new VEPropagation(asia);
        elimination.setVariablesOfInterest(List.of(smoker));
        elimination.setPostResolutionEvidence(evidence);

        assertArrayEquals(elimination.getPosteriorValues().get(smoker).getValues(),
                          hugin.getPosteriorValues().get(smoker).getValues(), 1e-10);
    }
}
