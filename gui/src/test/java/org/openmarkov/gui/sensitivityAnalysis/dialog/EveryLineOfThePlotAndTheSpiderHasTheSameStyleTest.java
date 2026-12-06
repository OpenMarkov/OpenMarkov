/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.sensitivityAnalysis.dialog;

import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.renderer.xy.XYLineAndShapeRenderer;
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
import org.openmarkov.io.probmodel.reader.PGMXReader;
import org.openmarkov.sensitivityanalysis.model.SensitivityAnalysisModel;

import javax.swing.SwingUtilities;
import java.awt.BasicStroke;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Every line of «Plot» with a decision, one for each option, and of the spider, one for each parameter, is drawn
 * thick and without a marker at each point, not only the first one (error 501).
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The charts are windows")
class EveryLineOfThePlotAndTheSpiderHasTheSameStyleTest {

    private interface Chart {
        JFreeChart of(ProbNet probNet, SensitivityAnalysisModel model) throws Exception;
    }

    private static JFreeChart chartIn(Container container) {
        for (Component component : container.getComponents()) {
            if (component instanceof ChartPanel panel) {
                return panel.getChart();
            }
            if (component instanceof Container child) {
                JFreeChart chart = chartIn(child);
                if (chart != null) {
                    return chart;
                }
            }
        }
        return null;
    }

    /** The chart that {@code chart} draws for ID-decide-test, with a ratio of 1.25 over the reference values. */
    private static JFreeChart draw(Chart chart, boolean withTheDecision) throws Exception {
        boolean ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
        try {
            ProbNet probNet = new PGMXReader().read(
                    EveryLineOfThePlotAndTheSpiderHasTheSameStyleTest.class.getResource("/ID-decide-test.pgmx")).probNet();
            SensitivityAnalysisModel model = new SensitivityAnalysisModel();
            List<UncertainParameter> parameters = new ArrayList<>(
                    SensitivityAnalysisController.byLabel(SystematicSampling.getUncertainParameters(probNet)).values());
            model.setSelectedUncertainParametersXAxis(parameters);
            AxisVariation variation = new AxisVariation();
            variation.setVariationType(DeterministicAxisVariationType.RORV);
            variation.setVariationValue(1.25);
            model.setHorizontalAxisVariation(variation);
            model.setNumberOfIterationsSimulations(10);
            if (withTheDecision) {
                model.setDecisionVariable(probNet.getVariable("Therapy"));
            }
            JFreeChart[] drawn = new JFreeChart[1];
            SwingUtilities.invokeAndWait(() -> {
                try {
                    drawn[0] = chart.of(probNet, model);
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            });
            return drawn[0];
        } finally {
            UserPreference.IGNORE_STORAGE = ignoreStorage;
        }
    }

    private static void assertEveryLineIsThickWithoutMarkers(JFreeChart chart) {
        XYPlot plot = chart.getXYPlot();
        XYLineAndShapeRenderer renderer = (XYLineAndShapeRenderer) plot.getRenderer();
        int lines = plot.getDataset().getSeriesCount();
        assertTrue(lines > 1, lines + " lines");
        for (int line = 0; line < lines; line++) {
            String name = plot.getDataset().getSeriesKey(line).toString();
            assertEquals(Boolean.FALSE, renderer.getSeriesShapesVisible(line), name);
            assertEquals(2.5f, ((BasicStroke) renderer.getSeriesStroke(line)).getLineWidth(), name);
        }
    }

    @Test void thePlotWithADecision() throws Exception {
        assertEveryLineIsThickWithoutMarkers(draw((probNet, model) -> {
            PlotDialog dialog = new PlotDialog(MainGUI.INSTANCE, probNet, new EvidenceCase(), model);
            JFreeChart chart = chartIn(dialog.getContentPane());
            dialog.dispose();
            return chart;
        }, true));
    }

    @Test void theSpider() throws Exception {
        assertEveryLineIsThickWithoutMarkers(draw((probNet, model) -> {
            TornadoSpiderDialog dialog = new TornadoSpiderDialog(MainGUI.INSTANCE, probNet, new EvidenceCase(), model);
            JFreeChart chart = dialog.getSpiderChartPanel().getChart();
            dialog.dispose();
            return chart;
        }, false));
    }
}
