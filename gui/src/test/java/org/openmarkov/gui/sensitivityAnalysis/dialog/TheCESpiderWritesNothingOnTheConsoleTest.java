/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.sensitivityAnalysis.dialog;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.modelUncertainty.AxisVariation;
import org.openmarkov.core.model.network.modelUncertainty.DeterministicAxisVariationType;
import org.openmarkov.core.model.network.modelUncertainty.SystematicSampling;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.io.probmodel.reader.PGMXReader;
import org.openmarkov.sensitivityanalysis.model.SensitivityAnalysisModel;

import javax.swing.SwingUtilities;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * The cost-effectiveness spider does not write its results on the standard output (error 502).
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The spider is a window")
class TheCESpiderWritesNothingOnTheConsoleTest {

    @Test void theAnalysisOfTheTwoTherapies() throws Exception {
        boolean ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
        PrintStream standardOutput = System.out;
        ByteArrayOutputStream written = new ByteArrayOutputStream();
        try {
            ProbNet probNet = new PGMXReader().read(getClass().getResource("/ID-CEA-test-2therapies.pgmx")).probNet();
            SensitivityAnalysisModel model = new SensitivityAnalysisModel();
            model.setSelectedUncertainParametersXAxis(new ArrayList<>(
                    SensitivityAnalysisController.byLabel(SystematicSampling.getUncertainParameters(probNet)).values()));
            AxisVariation variation = new AxisVariation();
            variation.setVariationType(DeterministicAxisVariationType.RORV);
            variation.setVariationValue(1.25);
            model.setHorizontalAxisVariation(variation);
            model.setNumberOfIterationsSimulations(10);
            model.setDecisionVariable(probNet.getVariable("Therapy"));
            System.setOut(new PrintStream(written, true, StandardCharsets.UTF_8));
            SwingUtilities.invokeAndWait(() -> {
                try {
                    new CESpiderDialog(MainGUI.INSTANCE, probNet, new EvidenceCase(), model).dispose();
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            });
        } finally {
            System.setOut(standardOutput);
            UserPreference.IGNORE_STORAGE = ignoreStorage;
        }

        String output = written.toString(StandardCharsets.UTF_8);
        assertFalse(output.contains("UncertainParameter@") || output.contains("Number of intervals"), output);
    }
}
