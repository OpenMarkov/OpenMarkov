/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.desnets;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.inference.InferenceOptions;
import org.openmarkov.core.model.network.EqualCriterion;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;

import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * The window of the results of a simulation opens with the cost-effectiveness plane, and its second tab is the table;
 * without a plane it has only the table.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheResultsWindowOpensWithTheCostEffectivenessPlaneTest {

    private static final SimulationSummaryResults RESULTS = new SimulationSummaryResults(
            new InferenceOptions(), new Variable("Therapy", "none", "drug"),
            List.of(new EqualCriterion("cost"), new EqualCriterion("effectiveness")));

    @Test void thePlaneIsTheFirstTab() {
        JPanel plane = new JPanel();

        JTabbedPane tabs = (JTabbedPane) DESResultsWindow.content(RESULTS, "Plane", plane);

        assertEquals(2, tabs.getTabCount());
        assertSame(plane, tabs.getSelectedComponent());
        assertEquals("Plane", tabs.getTitleAt(0));
        assertEquals("Simulation Results", tabs.getTitleAt(1));
    }

    @Test void withoutAPlaneThereAreNoTabs() {
        assertFalse(DESResultsWindow.content(RESULTS, null, null) instanceof JTabbedPane);
    }
}
