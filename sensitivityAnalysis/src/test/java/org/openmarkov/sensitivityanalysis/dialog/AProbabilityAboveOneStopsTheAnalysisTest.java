/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.sensitivityanalysis.dialog;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.modelUncertainty.AxisVariation;
import org.openmarkov.core.model.network.modelUncertainty.DeterministicAxisVariationType;
import org.openmarkov.core.model.network.modelUncertainty.SystematicSampling;
import org.openmarkov.core.model.network.modelUncertainty.UncertainParameter;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.MainPanel;
import org.openmarkov.io.probmodel.reader.PGMXReader;
import org.openmarkov.sensitivityanalysis.exceptions.UncertainParameterException;
import org.openmarkov.sensitivityanalysis.model.AnalysisType;
import org.openmarkov.sensitivityanalysis.model.SensitivityAnalysisModel;

import javax.swing.SwingUtilities;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * If the interval that a sensitivity analysis gives a probability goes above 1, the analysis is not run and the
 * message names the parameter (error 499). In ID-decide-test, «prevalence» has reference value 0.14.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
class AProbabilityAboveOneStopsTheAnalysisTest {

    private static ProbNet network() throws Exception {
        return new PGMXReader().read(AProbabilityAboveOneStopsTheAnalysisTest.class.getResource("/ID-decide-test.pgmx"))
                               .probNet();
    }

    private static UncertainParameter prevalence(ProbNet probNet) {
        return SensitivityAnalysisController.byLabel(SystematicSampling.getUncertainParameters(probNet)).get("prevalence");
    }

    private static AxisVariation ratio(double value) {
        AxisVariation variation = new AxisVariation();
        variation.setVariationType(DeterministicAxisVariationType.RORV);
        variation.setVariationValue(value);
        return variation;
    }

    @Test void aRatioOf10IsRefusedNamingTheParameter() throws Exception {
        List<UncertainParameter> prevalence = List.of(prevalence(network()));

        UncertainParameterException.ProbabilityAboveOne refused = assertThrows(
                UncertainParameterException.ProbabilityAboveOne.class,
                () -> SensitivityAnalysisController.refuseProbabilitiesAboveOne(prevalence, ratio(10)));
        assertEquals("The values of the parameter prevalence would go up to 1.4, and a probability cannot be greater "
                     + "than 1. Choose a smaller variation.", refused.getExceptionMessage());
    }

    @Test void aRatioOf5IsAccepted() throws Exception {
        SensitivityAnalysisController.refuseProbabilitiesAboveOne(List.of(prevalence(network())), ratio(5));
    }

    @Test
    @DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The analysis opens a window")
    void thePlotIsNotDrawn() throws Exception {
        boolean ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
        try {
            ProbNet probNet = network();
            SensitivityAnalysisController[] controller = new SensitivityAnalysisController[1];
            SwingUtilities.invokeAndWait(() -> controller[0] = new SensitivityAnalysisController(MainGUI.INSTANCE,
                MainPanel.getCurrentNetworkEditorPanel()));
            controller[0].setProbNet(probNet);
            SensitivityAnalysisModel model = controller[0].getSensitivityAnalysisModel();
            model.setAnalysisType(AnalysisType.PLOT);
            model.setSelectedUncertainParametersXAxis(List.of(prevalence(probNet)));
            model.setHorizontalAxisVariation(ratio(10));
            model.setNumberOfIterationsSimulations(10);

            assertThrows(UncertainParameterException.ProbabilityAboveOne.class,
                         () -> controller[0].runAnalysis(new EvidenceCase()));
            controller[0].closeAllPlots();
        } finally {
            UserPreference.IGNORE_STORAGE = ignoreStorage;
        }
    }
}
