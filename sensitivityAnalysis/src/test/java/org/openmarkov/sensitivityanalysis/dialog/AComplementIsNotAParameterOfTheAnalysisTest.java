/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.sensitivityanalysis.dialog;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.modelUncertainty.ComplementFunction;
import org.openmarkov.core.model.network.modelUncertainty.SystematicSampling;
import org.openmarkov.core.model.network.modelUncertainty.UncertainValue;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The sensitivity analysis does not offer a complement as a parameter, even if it has a name, which the network keeps.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AComplementIsNotAParameterOfTheAnalysisTest {

    @Test void aComplementWithANameIsNotOffered() throws Exception {
        ProbNet network = new PGMXReader().read(getClass().getResource("/ID-decide-test.pgmx")).probNet();
        Set<String> offered = offered(network);
        TablePotential disease = (TablePotential) network.getNode("Disease").getPotentials().getFirst();
        assertTrue(disease.getUncertainValues()[0].getProbDensFunction() instanceof ComplementFunction);

        disease.getUncertainValues()[0] = new UncertainValue(new ComplementFunction(1), "no disease");

        assertTrue(SystematicSampling.getUncertainParameters(network).stream()
                                     .anyMatch(parameter -> "no disease".equals(parameter.getName())));
        assertTrue(offered.contains("prevalence"));
        assertFalse(offered(network).contains("no disease"));
        assertEquals(offered, offered(network));
    }

    private static Set<String> offered(ProbNet network) {
        return SensitivityAnalysisController.byLabel(SystematicSampling.getUncertainParameters(network)).keySet();
    }
}
