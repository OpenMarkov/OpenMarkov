/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.sensitivityAnalysis.dialog;

import org.jfree.chart.ChartPanel;
import org.jfree.chart.ChartRenderingInfo;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.Marker;
import org.jfree.chart.ui.Layer;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.inference.CEPSAResults;
import org.openmarkov.core.testTags.TestSpeed;

import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The label of the line of the reference willingness to pay in the acceptability curve is drawn inside the plot, below
 * its top edge, so that nothing of it is cut. Its pixels are those that change when the label is removed.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheWillingnessToPayLabelOfTheAcceptabilityCurveIsWholeTest {

    private static final int WIDTH = 800;

    private static final int HEIGHT = 500;

    @Test void theLabelStartsBelowTheTopEdgeOfThePlot() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JFreeChart curve = acceptabilityCurve();
            Marker line = (Marker) curve.getXYPlot().getDomainMarkers(Layer.FOREGROUND).iterator().next();
            ChartRenderingInfo info = new ChartRenderingInfo();
            BufferedImage withLabel = curve.createBufferedImage(WIDTH, HEIGHT, info);
            line.setLabel(null);
            BufferedImage withoutLabel = curve.createBufferedImage(WIDTH, HEIGHT);

            int firstRowOfTheLabel = firstDifferentRow(withLabel, withoutLabel);

            double topOfThePlot = info.getPlotInfo().getDataArea().getMinY();
            assertTrue(firstRowOfTheLabel >= 0, "the label is not drawn");
            assertTrue(firstRowOfTheLabel > Math.ceil(topOfThePlot),
                       "the label starts at row " + firstRowOfTheLabel + ", on the top edge of the plot, "
                       + topOfThePlot);
        });
    }

    private static JFreeChart acceptabilityCurve() {
        CEProbabilisticPanel panel = new CEProbabilisticPanel(
                new CEPSAResults.Builder(List.of("none", "drug"), "cost", "effectiveness")
                        .addSample(new double[] { 0, 100 }, new double[] { 0, 1 }).build());
        List<ChartPanel> charts = new ArrayList<>();
        collect(panel, charts);
        return charts.get(1).getChart();
    }

    /** The first row in which the two images differ, or -1 if they are equal. */
    private static int firstDifferentRow(BufferedImage one, BufferedImage other) {
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                if (one.getRGB(x, y) != other.getRGB(x, y)) {
                    return y;
                }
            }
        }
        return -1;
    }

    private static void collect(Container container, List<ChartPanel> found) {
        for (Component component : container.getComponents()) {
            if (component instanceof ChartPanel chart) {
                found.add(chart);
            } else if (component instanceof Container inner) {
                collect(inner, found);
            }
        }
    }
}
