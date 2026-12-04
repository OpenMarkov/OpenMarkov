/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.sensitivityAnalysis.dialog;

import org.jfree.chart.ChartPanel;
import org.jfree.data.xy.XYSeriesCollection;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.inference.CEPSAResults;
import org.openmarkov.core.testTags.TestSpeed;

import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * In the box of the reference willingness to pay of the acceptability curve, a text that is not a number of at least 0
 * puts back the value the box had and leaves the curve, which ends near twice that value, as it was; a number moves it.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AWillingnessToPayThatIsNotANumberLeavesTheChartAsItWasTest {

    @ParameterizedTest
    @ValueSource(strings = { "", "1E", ".", "1.2.3", "1E400" })
    void theBoxPutsBackItsValue(String typed) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CEProbabilisticPanel panel = twoOptions();
            JTextField box = only(panel, JTextField.class);

            box.setText(typed);
            box.postActionEvent();

            assertEquals(30000, Double.parseDouble(box.getText()));
            assertEquals(59940, endOfTheCurve(panel));
        });
    }

    @Test void aNumberMovesTheCurve() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CEProbabilisticPanel panel = twoOptions();
            JTextField box = only(panel, JTextField.class);

            box.setText("45000");
            box.postActionEvent();

            assertEquals(89910, endOfTheCurve(panel));
        });
    }

    /** A single sample with two options whose results do not depend on the willingness to pay. */
    private static CEProbabilisticPanel twoOptions() {
        return new CEProbabilisticPanel(new CEPSAResults.Builder(List.of("none", "drug"), "cost", "effectiveness")
                                                .addSample(new double[] { 0, 100 }, new double[] { 0, 1 }).build());
    }

    /** The last willingness to pay of the acceptability curve. */
    private static double endOfTheCurve(Container panel) {
        List<ChartPanel> charts = new ArrayList<>();
        collect(panel, ChartPanel.class, charts);
        XYSeriesCollection curve = (XYSeriesCollection) charts.get(1).getChart().getXYPlot().getDataset();
        return curve.getXValue(0, curve.getItemCount(0) - 1);
    }

    private static <T> T only(Container container, Class<T> type) {
        List<T> found = new ArrayList<>();
        collect(container, type, found);
        assertEquals(1, found.size());
        return found.getFirst();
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
