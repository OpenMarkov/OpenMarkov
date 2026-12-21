/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.costeffectiveness;

import org.jfree.chart.ChartPanel;
import org.jfree.data.xy.XYSeriesCollection;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.inference.CEPSAResults;
import org.openmarkov.core.model.network.CEP;
import org.openmarkov.core.testTags.TestSpeed;

import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JRadioButton;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * An option that is impossible with the findings is neither drawn nor offered as a reference by the panel of a
 * probabilistic cost-effectiveness analysis; if it is impossible only in some samples, only those have no point.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ThePanelLeavesOutTheImpossibleOptionsTest {

    private static CEP cep(double cost, double effectiveness) {
        return new CEP.CEPBuilder().build(null, cost, effectiveness);
    }

    private static CEP impossible() {
        return CEP.getZeroPartition();
    }

    @Test void oneOfThreeOptions() throws Exception {
        CEPSAResults results = new CEPSAResults.Builder(List.of("none", "drug", "surgery"), "cost", "effectiveness")
                .addSample(new CEP[] { impossible(), cep(100, 1), cep(300, 3) })
                .addSample(new CEP[] { impossible(), cep(200, 2), impossible() })
                .build();
        SwingUtilities.invokeAndWait(() -> {
            CEProbabilisticPanel panel = new CEProbabilisticPanel(results);

            XYSeriesCollection points = points(panel);
            assertEquals(2, points.getSeriesCount());
            assertEquals(List.of("drug", "surgery"), List.of(points.getSeriesKey(0), points.getSeriesKey(1)));
            assertEquals(2, points.getItemCount(0));
            assertEquals(1, points.getItemCount(1));
            assertEquals(2.0, points.getXValue(1, 0));
            assertEquals(200.0, points.getYValue(1, 0));
            JComboBox<?> references = found(panel, JComboBox.class).getFirst();
            assertEquals(2, references.getItemCount());
            assertEquals("drug", references.getItemAt(0));
            assertEquals(List.of(false, true, true, false, true, true),
                         found(panel, JCheckBox.class).stream().map(Component::isEnabled).toList());

            references.setSelectedIndex(1);

            assertEquals(1, points(panel).getItemCount(0));
            assertEquals(-2.0, points(panel).getXValue(0, 0));
        });
    }

    @Test void withASinglePossibleOptionTheValuesAreAbsolute() throws Exception {
        CEPSAResults results = new CEPSAResults.Builder(List.of("no", "yes"), "cost", "effectiveness")
                .addSample(new CEP[] { impossible(), cep(150, 9.8) })
                .build();
        SwingUtilities.invokeAndWait(() -> {
            CEProbabilisticPanel panel = new CEProbabilisticPanel(results);

            assertEquals(1, points(panel).getSeriesCount());
            assertEquals(9.8, points(panel).getXValue(0, 0));
            assertEquals(150.0, points(panel).getYValue(0, 0));
            List<JRadioButton> absoluteAndRelative = found(panel, JRadioButton.class);
            assertEquals(List.of(true, false), absoluteAndRelative.stream().map(JRadioButton::isSelected).toList());
            assertEquals(List.of(true, false), absoluteAndRelative.stream().map(Component::isEnabled).toList());
        });
    }

    /** The points of the plane. */
    private static XYSeriesCollection points(Container panel) {
        return (XYSeriesCollection) found(panel, ChartPanel.class).getFirst().getChart().getXYPlot().getDataset();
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
