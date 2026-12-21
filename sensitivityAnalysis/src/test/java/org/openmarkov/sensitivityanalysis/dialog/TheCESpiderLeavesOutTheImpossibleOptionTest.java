/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.sensitivityanalysis.dialog;

import org.jfree.chart.ChartPanel;
import org.jfree.data.xy.XYSeriesCollection;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.condition.DisabledIf;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.modelUncertainty.AxisVariation;
import org.openmarkov.core.model.network.modelUncertainty.DeterministicAxisVariationType;
import org.openmarkov.core.model.network.modelUncertainty.SystematicSampling;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.io.probmodel.reader.PGMXReader;
import org.openmarkov.sensitivityanalysis.model.SensitivityAnalysisModel;

import javax.swing.JComboBox;
import javax.swing.JRadioButton;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The cost-effectiveness spider of the decision about doing the test, with a result of the test as a finding, which
 * rules out one of its two options: only the other one is offered and drawn, with its absolute values.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The spider is a window")
class TheCESpiderLeavesOutTheImpossibleOptionTest {

    @ParameterizedTest
    @CsvSource({ "negative, yes, 150", "not-performed, no, 0" })
    void theOtherOptionIsDrawn(String resultOfTheTest, String possibleOption, double cost) throws Exception {
        boolean ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
        try {
            ProbNet probNet = new PGMXReader().read(getClass().getResource("/ID-CEA-test-2therapies.pgmx")).probNet();
            EvidenceCase evidence = new EvidenceCase();
            evidence.addFinding(probNet, "Test", resultOfTheTest);
            SensitivityAnalysisModel model = new SensitivityAnalysisModel();
            model.setSelectedUncertainParametersXAxis(new ArrayList<>(
                    SensitivityAnalysisController.byLabel(SystematicSampling.getUncertainParameters(probNet)).values()));
            AxisVariation variation = new AxisVariation();
            variation.setVariationType(DeterministicAxisVariationType.RORV);
            variation.setVariationValue(1.05);
            model.setHorizontalAxisVariation(variation);
            model.setNumberOfIterationsSimulations(4);
            model.setDecisionVariable(probNet.getVariable("Dec:Test"));
            SwingUtilities.invokeAndWait(() -> {
                try {
                    CESpiderDialog dialog = new CESpiderDialog(MainGUI.INSTANCE, probNet, evidence, model);
                    check(dialog.getContentPane(), possibleOption, cost);
                    dialog.dispose();
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            });
        } finally {
            UserPreference.IGNORE_STORAGE = ignoreStorage;
        }
    }

    private static void check(Container spider, String possibleOption, double cost) {
        for (JComboBox<?> selector : found(spider, JComboBox.class)) {
            assertEquals(1, selector.getItemCount());
            assertEquals(possibleOption, ((State) selector.getItemAt(0)).getName());
            selector.setSelectedIndex(0);
        }
        assertEquals(List.of(true, false),
                     found(spider, JRadioButton.class).stream().map(JRadioButton::isSelected).toList());
        XYSeriesCollection points = (XYSeriesCollection) found(spider, ChartPanel.class).getFirst().getChart()
                .getXYPlot().getDataset();
        assertEquals(5, points.getItemCount(0));
        assertEquals(cost, points.getYValue(0, 2), 1e-6);
    }

    private static <T> List<T> found(Container container, Class<T> type) {
        List<T> found = new ArrayList<>();
        for (Component component : container.getComponents()) {
            if (type.isInstance(component)) {
                found.add(type.cast(component));
            } else if (component instanceof Container inner) {
                found.addAll(found(inner, type));
            }
        }
        return found;
    }
}
