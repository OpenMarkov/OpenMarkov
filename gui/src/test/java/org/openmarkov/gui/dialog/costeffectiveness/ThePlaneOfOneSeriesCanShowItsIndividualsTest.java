/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.costeffectiveness;

import org.jfree.chart.ChartPanel;
import org.jfree.chart.plot.XYPlot;
import org.jfree.data.Range;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.inference.CEPSAResults;
import org.openmarkov.core.testTags.TestSpeed;

import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JRadioButton;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * With one series of a simulation the plane has a point per option, its individuals can be shown behind, and the
 * acceptability curve is disabled, with the reason beside.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ThePlaneOfOneSeriesCanShowItsIndividualsTest {

    private static final String WHY_NO_CURVE =
            "The acceptability curve compares several series: simulate two or more to see it.";

    /** Three individuals: the drug costs 200, 300 and 400 more and gains 1 in all of them. */
    private static CEProbabilisticPanel panel() {
        CEPSAResults means = results().addSample(new double[] { 150, 450 }, new double[] { 2, 3 }).build();
        CEPSAResults individuals = results()
                .addSample(new double[] { 100, 300 }, new double[] { 1, 2 })
                .addSample(new double[] { 150, 450 }, new double[] { 2, 3 })
                .addSample(new double[] { 200, 600 }, new double[] { 3, 4 })
                .build();
        return CEProbabilisticPanel.ofOneSeries(means, individuals);
    }

    private static CEPSAResults.Builder results() {
        return new CEPSAResults.Builder(List.of("none", "drug"), "cost (EUR)", "QALY");
    }

    @Test void thePlaneStartsWithTheMeansInAbsoluteValues() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            XYPlot plane = plane(panel());
            assertEquals(1, plane.getDataset(0).getItemCount(1));
            assertEquals(3.0, plane.getDataset(0).getXValue(1, 0));
            assertEquals(450.0, plane.getDataset(0).getYValue(1, 0));
            assertEquals(1, plane.getDatasetCount());
        });
    }

    @Test void theCurveIsDisabledAndTheReasonIsSaid() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CEProbabilisticPanel panel = panel();
            JTabbedPane tabs = collect(panel, JTabbedPane.class).getFirst();
            assertTrue(tabs.isEnabledAt(0));
            assertFalse(tabs.isEnabledAt(1));
            assertEquals(WHY_NO_CURVE, tabs.getToolTipTextAt(1));
            assertTrue(collect(panel, JLabel.class).stream().anyMatch(label -> WHY_NO_CURVE.equals(label.getText())));
        });
    }

    @Test void theIndividualsAreDrawnBehindTheMeansAndAreRelativeToThemselves() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CEProbabilisticPanel panel = panel();
            boxOfTheIndividuals(panel).doClick();

            XYPlot plane = plane(panel);
            assertEquals(3, plane.getDataset(1).getItemCount(1));
            assertEquals(600.0, plane.getDataset(1).getYValue(1, 2));
            assertTrue(collect(panel, JLabel.class).stream()
                                                   .anyMatch(label -> label.getText() != null
                                                           && label.getText().startsWith("Each small point")));

            collect(panel, JRadioButton.class).get(1).doClick();
            plane = plane(panel);
            assertEquals(300.0, plane.getDataset(0).getYValue(1, 0));
            assertEquals(List.of(200.0, 300.0, 400.0),
                         List.of(plane.getDataset(1).getYValue(1, 0), plane.getDataset(1).getYValue(1, 1),
                                 plane.getDataset(1).getYValue(1, 2)));

            boxOfTheIndividuals(panel).doClick();
            assertEquals(1, plane(panel).getDatasetCount());
        });
    }

    @Test void aSinglePointHasRoomAroundIt() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CEPSAResults one = new CEPSAResults.Builder(List.of("only"), "cost (EUR)", "QALY")
                    .addSample(new double[] { 100 }, new double[] { 0 }).build();
            XYPlot plane = plane(CEProbabilisticPanel.ofOneSeries(one, one));
            assertEquals(new Range(50, 150), plane.getRangeAxis().getRange());
            assertEquals(new Range(-1, 1), plane.getDomainAxis().getRange());
        });
    }

    @Test void theResultsOfSeveralSamplesHaveTheCurveAndNoIndividuals() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CEProbabilisticPanel panel = new CEProbabilisticPanel(
                    results().addSample(new double[] { 1, 2 }, new double[] { 1, 2 }).build());
            assertTrue(collect(panel, JTabbedPane.class).getFirst().isEnabledAt(1));
            assertEquals(4, collect(panel, JCheckBox.class).size());
        });
    }

    private static JCheckBox boxOfTheIndividuals(Container panel) {
        return collect(panel, JCheckBox.class).stream().filter(box -> box.getText().equals("Show individuals"))
                                              .findFirst().orElseThrow();
    }

    private static XYPlot plane(Container panel) {
        return collect(panel, ChartPanel.class).getFirst().getChart().getXYPlot();
    }

    private static <T> List<T> collect(Container container, Class<T> type) {
        List<T> found = new ArrayList<>();
        for (Component component : container.getComponents()) {
            if (type.isInstance(component)) {
                found.add(type.cast(component));
            }
            if (component instanceof Container inner) {
                found.addAll(collect(inner, type));
            }
        }
        return found;
    }
}
