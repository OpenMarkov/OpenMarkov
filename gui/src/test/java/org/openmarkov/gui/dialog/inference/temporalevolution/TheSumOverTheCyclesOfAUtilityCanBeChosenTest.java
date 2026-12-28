/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.inference.temporalevolution;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.junit.jupiter.api.io.TempDir;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import javax.swing.JRadioButton;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Health is sick in cycle 0 with probability 0.5 without therapy; a healthy patient falls sick with probability 0.2
 * and a sick one stays sick with probability 0.7. Being sick costs 100 in each cycle, and the network is evaluated up
 * to cycle 3 with the transitions at the beginning of the cycle: without therapy the cost of the cycles 0 to 3 is 50,
 * 45, 42.5 and 41.25.
 * <p>
 * The window of the temporal evolution of the cost shows the curve of the cost, and adds up its cycles as the network
 * says, and as the user chooses then; Simpson's rules only when the number of cycles admits them.
 *
 * @author jperez-martin
 */
@Tag(TestSpeed.SLOW)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The main window needs a screen")
class TheSumOverTheCyclesOfAUtilityCanBeChosenTest {

    private static final StringDatabase strings = StringDatabase.getUniqueInstance();

    /** The row of the option «no» of the therapy. */
    private static final int NO_THERAPY = 0;

    private static boolean ignoreStorage;

    private static NetworkEditorPanel tab;

    private TraceTemporalEvolutionDialog dialog;

    @BeforeAll static void openTheNetwork(@TempDir Path folder) throws Exception {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
        Path file = folder.resolve("MID-decision-in-a-cycle.pgmx");
        try (InputStream network = TheSumOverTheCyclesOfAUtilityCanBeChosenTest.class.getResourceAsStream(
                "/MID-decision-in-a-cycle.pgmx")) {
            Files.copy(network, file);
        }
        SwingUtilities.invokeAndWait(() -> {
            try {
                MainGUI.INSTANCE.mainPanel.openNetwork(file.toString());
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
            tab = MainGUI.INSTANCE.mainPanel.getMainPanelListenerAssistant().getCurrentNetworkEditorPanel();
        });
    }

    @AfterAll static void closeTheNetwork() throws Exception {
        SwingUtilities.invokeAndWait(() -> tab.close());
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    @BeforeEach void openTheEvolutionOfTheCost() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ProbNet net = tab.getProbNet();
            try {
                dialog = new TraceTemporalEvolutionDialog(MainGUI.INSTANCE, net.getNode("Cost [0]"),
                                                          new EvidenceCase(), net.getVariable("Therapy [0]"));
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
    }

    @AfterEach void closeTheDialog() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            if (dialog != null) {
                dialog.dispose();
            }
        });
    }

    @Test void theCyclesAreAddedUpAsTheTransitionsOfTheNetworkSay() throws Exception {
        assertTrue(onTheWindow(() -> radioButton("TemporalEvolutionResultDialog.CycleSum.RIGHT_RIEMANN_SUM")
                .isSelected()));

        click("TemporalEvolutionResultDialog.Display.Accumulate");

        assertEquals(0, costUpTo(0), 1E-9);
        assertEquals(45 + 42.5 + 41.25, costUpTo(3), 1E-9);
    }

    @Test void anotherSumCanBeChosen() throws Exception {
        click("TemporalEvolutionResultDialog.Display.Accumulate");
        click("TemporalEvolutionResultDialog.CycleSum.TRAPEZOIDAL_RULE");

        assertEquals(50 / 2.0 + 45 + 42.5 + 41.25 / 2, costUpTo(3), 1E-9);
    }

    /**
     * The instantaneous values are the curve whose area is added up: the cost of cycle 0 is 50 although, with the
     * transitions at the beginning of the cycle, it does not count. The window showed it when it opened, and 0 once
     * the sum was chosen again.
     */
    @Test void theInstantaneousValuesAreTheCurveWhateverTheSum() throws Exception {
        assertEquals(50, costIn(0), 1E-9);

        click("TemporalEvolutionResultDialog.CycleSum.TRAPEZOIDAL_RULE");
        assertEquals(50, costIn(0), 1E-9);
        click("TemporalEvolutionResultDialog.CycleSum.RIGHT_RIEMANN_SUM");

        assertEquals(50, costIn(0), 1E-9);
        assertEquals(41.25, costIn(3), 1E-9);
    }

    @Test void simpsonsRulesGiveCumulativeValuesOnlyWhereABlockEnds() throws Exception {
        assertFalse(onTheWindow(() -> radioButton("TemporalEvolutionResultDialog.CycleSum.SIMPSONS_ONE_THIRD_RULE")
                .isEnabled()), "3 cycles are not an even number");
        assertEquals(strings.getString("TemporalEvolutionResultDialog.CycleSum.EvenNumberOfCycles"),
                     onTheWindow(() -> radioButton("TemporalEvolutionResultDialog.CycleSum.SIMPSONS_ONE_THIRD_RULE")
                             .getToolTipText()));

        click("TemporalEvolutionResultDialog.CycleSum.SIMPSONS_THREE_EIGHTHS_RULE");
        assertEquals(42.5, costIn(2), 1E-9);
        click("TemporalEvolutionResultDialog.Display.Accumulate");

        assertEquals("-", onTheWindow(() -> table().getValueAt(NO_THERAPY, 2 + 2)));
        assertEquals(3 * (50 + 3 * 45 + 3 * 42.5 + 41.25) / 8, costUpTo(3), 1E-9);
    }

    private void click(String key) throws Exception {
        SwingUtilities.invokeAndWait(() -> radioButton(key).doClick());
    }

    /** The cost without therapy added up to {@code cycle}, as the table shows it when the values are cumulative. */
    private double costUpTo(int cycle) throws Exception {
        return costIn(cycle);
    }

    /** The value of the table for the cost without therapy in {@code cycle}. */
    private double costIn(int cycle) throws Exception {
        return ((Number) onTheWindow(() -> table().getValueAt(NO_THERAPY, 2 + cycle))).doubleValue();
    }

    private <T> T onTheWindow(Callable<T> question) throws Exception {
        List<T> answer = new ArrayList<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                answer.add(question.call());
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
        return answer.getFirst();
    }

    private JTable table() {
        List<JTable> found = new ArrayList<>();
        collect(dialog.getContentPane(), JTable.class, found);
        assertEquals(1, found.size(), "tables in the window");
        return found.getFirst();
    }

    private JRadioButton radioButton(String key) {
        List<JRadioButton> found = new ArrayList<>();
        collect(dialog.getContentPane(), JRadioButton.class, found);
        return found.stream().filter(button -> button.getText().equals(strings.getString(key))).findFirst()
                    .orElseThrow(() -> new AssertionError("no radio button " + key));
    }

    private static <T extends Component> void collect(Container container, Class<T> kind, List<T> found) {
        for (Component component : container.getComponents()) {
            if (kind.isInstance(component)) {
                found.add(kind.cast(component));
            } else if (component instanceof Container inner) {
                collect(inner, kind, found);
            }
        }
    }
}
