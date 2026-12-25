/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.sensitivityanalysis.dialog;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.condition.DisabledIf;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.openmarkov.core.exception.InferenceStoppedException;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.modelUncertainty.AxisVariation;
import org.openmarkov.core.model.network.modelUncertainty.DeterministicAxisVariationType;
import org.openmarkov.core.model.network.modelUncertainty.SystematicSampling;
import org.openmarkov.core.model.network.modelUncertainty.UncertainParameter;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.io.probmodel.reader.PGMXReader;
import org.openmarkov.java.swing.ComponentUtilities;
import org.openmarkov.sensitivityanalysis.model.AnalysisType;
import org.openmarkov.sensitivityanalysis.model.SensitivityAnalysisModel;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Window;
import java.util.Collections;
import java.util.Iterator;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * While a long sensitivity analysis is computed, the window answers and shows how far it has got; «Stop» stops the
 * analysis, and its results are not shown.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The analysis opens a window")
class ALongAnalysisShowsItsProgressAndCanBeStoppedTest {

    @ParameterizedTest
    @EnumSource(value = AnalysisType.class, names = {"TORNADO_SPIDER", "PLOT", "MAP", "SPIDER_CE"})
    void stopStopsIt(AnalysisType type) throws Exception {
        ProbNet network = new PGMXReader().read(getClass().getResource("/ID-CEA-test-2therapies.pgmx")).probNet();
        SensitivityAnalysisModel model = longAnalysis(type, network);
        boolean[] progressSeen = new boolean[1];
        Throwable[] outcome = new Throwable[1];
        SwingUtilities.invokeAndWait(() -> {
            JFrame owner = new JFrame();
            Timer user = new Timer(20, _ -> progressSeen[0] |= pressStop());
            user.start();
            try {
                open(type, owner, network, model).dispose();
            } catch (Throwable failure) {
                outcome[0] = failure;
            } finally {
                user.stop();
                owner.dispose();
            }
        });

        assertTrue(progressSeen[0], "the progress was not shown");
        assertInstanceOf(InferenceStoppedException.class, outcome[0]);
    }

    /** An analysis that takes several seconds: many parameters if the analysis has them, or else many intervals. */
    private static SensitivityAnalysisModel longAnalysis(AnalysisType type, ProbNet network) {
        Iterator<UncertainParameter> parameters =
                SensitivityAnalysisController.byLabel(SystematicSampling.getUncertainParameters(network)).values().iterator();
        AxisVariation variation = new AxisVariation();
        variation.setVariationType(DeterministicAxisVariationType.POPP);
        variation.setVariationValue(20);
        SensitivityAnalysisModel model = new SensitivityAnalysisModel();
        boolean oneParameter = type == AnalysisType.PLOT || type == AnalysisType.MAP;
        model.setSelectedUncertainParametersXAxis(Collections.nCopies(oneParameter ? 1 : 100_000, parameters.next()));
        model.setSelectedUncertainParametersYAxis(Collections.nCopies(1, parameters.next()));
        model.setHorizontalAxisVariation(variation);
        model.setVerticalAxisVariation(variation);
        model.setNumberOfIterationsSimulations(type == AnalysisType.PLOT ? 1_000_000 : type == AnalysisType.MAP ? 1_000 : 4);
        model.setDecisionVariable(type == AnalysisType.SPIDER_CE ? network.getVariable("Dec:Test") : null);
        return model;
    }

    private static JDialog open(AnalysisType type, Window owner, ProbNet network, SensitivityAnalysisModel model)
            throws Exception {
        EvidenceCase evidence = new EvidenceCase();
        return switch (type) {
            case TORNADO_SPIDER -> new TornadoSpiderDialog(owner, network, evidence, model);
            case PLOT -> new PlotDialog(owner, network, evidence, model);
            case MAP -> new MapDialog(owner, network, evidence, model);
            case SPIDER_CE -> new CESpiderDialog(owner, network, evidence, model);
            default -> throw new IllegalArgumentException(type.name());
        };
    }

    /** Presses «Stop» in the window with the progress, if it is shown. */
    private static boolean pressStop() {
        for (Window window : Window.getWindows()) {
            if (window instanceof JDialog dialog && dialog.isShowing() && "longTaskDialog".equals(dialog.getName())) {
                ComponentUtilities.findComponent(dialog.getContentPane(), JButton.class,
                                                 button -> "stopLongTaskButton".equals(button.getName())).doClick();
                return true;
            }
        }
        return false;
    }
}
