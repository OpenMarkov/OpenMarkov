/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.sensitivityAnalysis.dialog;

import org.jfree.chart.ChartPanel;
import org.jfree.chart.plot.XYPlot;
import org.jfree.data.xy.XYSeriesCollection;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.inference.CEPSAResults;
import org.openmarkov.core.testTags.TestSpeed;

import javax.swing.JCheckBox;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * The panel of a probabilistic cost-effectiveness analysis draws three samples of two options written by hand: the
 * plane, relative to the first option, and the acceptability curve.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ThePanelDrawsResultsThatDoNotComeFromANetworkTest {

    /** The drug costs 200 more and gains 1 more in every sample; at a WTP of 0 the cheaper option always wins. */
    private static CEPSAResults threeSamples() {
        return new CEPSAResults.Builder(List.of("none", "drug"), "cost (EUR)", "QALY")
                .addSample(new double[] { 100, 300 }, new double[] { 1, 2 })
                .addSample(new double[] { 150, 350 }, new double[] { 2, 3 })
                .addSample(new double[] { 200, 400 }, new double[] { 3, 4 })
                .build();
    }

    @Test void thePlaneShowsEachSampleRelativeToTheFirstOption() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            XYPlot plane = charts(new CEProbabilisticPanel(threeSamples())).get(0).getChart().getXYPlot();
            XYSeriesCollection points = (XYSeriesCollection) plane.getDataset();

            assertEquals("QALY", plane.getDomainAxis().getLabel());
            assertEquals("cost (EUR)", plane.getRangeAxis().getLabel());
            assertEquals(List.of("none", "drug"), List.of(points.getSeriesKey(0), points.getSeriesKey(1)));
            for (int sample = 0; sample < 3; sample++) {
                assertEquals(0.0, points.getXValue(0, sample));
                assertEquals(0.0, points.getYValue(0, sample));
                assertEquals(1.0, points.getXValue(1, sample));
                assertEquals(200.0, points.getYValue(1, sample));
            }
        });
    }

    @Test void theCurveGivesTheFractionOfTheSamplesInWhichEachOptionIsBest() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            XYSeriesCollection curve = (XYSeriesCollection) charts(new CEProbabilisticPanel(threeSamples())).get(1)
                    .getChart().getXYPlot().getDataset();

            assertEquals(1000, curve.getItemCount(0));
            assertEquals(0.0, curve.getXValue(0, 0));
            assertEquals(1.0, curve.getYValue(0, 0));
            assertEquals(0.0, curve.getYValue(1, 0));
            assertEquals(0.0, curve.getYValue(0, 999));
            assertEquals(1.0, curve.getYValue(1, 999));
        });
    }

    @Test void hidingAnOptionInThePlaneHidesItInTheCurve() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CEProbabilisticPanel panel = new CEProbabilisticPanel(threeSamples());
            List<JCheckBox> checkBoxes = new ArrayList<>();
            collect(panel, JCheckBox.class, checkBoxes);

            checkBoxes.get(1).doClick();

            XYSeriesCollection curve = (XYSeriesCollection) charts(panel).get(1).getChart().getXYPlot().getDataset();
            assertEquals(1, curve.getSeriesCount());
            assertEquals("none", curve.getSeriesKey(0));
            assertFalse(checkBoxes.get(3).isSelected());
        });
    }

    /** The chart of the plane, then that of the curve. */
    private static List<ChartPanel> charts(Container panel) {
        List<ChartPanel> charts = new ArrayList<>();
        collect(panel, ChartPanel.class, charts);
        assertEquals(2, charts.size());
        return charts;
    }

    private static <T> void collect(Container container, Class<T> type, List<T> found) {
        for (Component component : container.getComponents()) {
            if (type.isInstance(component)) {
                found.add(type.cast(component));
            } else if (component instanceof Container inner) {
                collect(inner, type, found);
            }
        }
    }
}
