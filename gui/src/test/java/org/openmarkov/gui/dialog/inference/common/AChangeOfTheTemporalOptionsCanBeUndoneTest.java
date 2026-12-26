/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.inference.common;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.inference.MulticriteriaOptions;
import org.openmarkov.core.inference.TemporalOptions;
import org.openmarkov.core.inference.TemporalOptions.TransitionTime;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.dialog.common.OkCancelDialog;
import org.openmarkov.gui.dialog.inference.temporalevolution.TemporalEvolutionDialog;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import javax.swing.JRadioButton;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Changing the number of cycles or the moment of the transitions, in the inference options or in those of the temporal
 * evolution, marks the network as modified and can be undone; an OK that changes nothing does neither.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The dialogs need a screen")
class AChangeOfTheTemporalOptionsCanBeUndoneTest {

    private ProbNet network;

    @BeforeEach void aNetworkOfTwentyCycles() throws Exception {
        network = new PGMXReader().read(getClass().getResource("/MID-decision-in-a-cycle.pgmx")).probNet();
        network.getInferenceOptions().getTemporalOptions().setHorizon(20);
        network.getInferenceOptions().getTemporalOptions().setTransition(TransitionTime.BEGINNING);
        network.getPNESupport().setWithUndo(true);
    }

    @AfterEach void closeTheWindows() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            for (Window window : Window.getWindows()) {
                window.dispose();
            }
        });
    }

    @Test void inTheInferenceOptions() throws Exception {
        InferenceOptionsDialog dialog = inferenceOptions();

        accept(dialog, "10", "Half");

        assertChangedAndUndone(10, TransitionTime.HALF);
    }

    @Test void inTheTemporalEvolution() throws Exception {
        TemporalEvolutionDialog dialog = shown(TemporalEvolutionDialog.class,
                                               () -> new TemporalEvolutionDialog(null, network, new EvidenceCase()));

        accept(dialog, "10", null);

        assertChangedAndUndone(10, TransitionTime.BEGINNING);
    }

    @Test void anOkWithoutChangesLeavesNothingToUndo() throws Exception {
        InferenceOptionsDialog dialog = inferenceOptions();

        accept(dialog, "20", null);

        assertFalse(network.getPNESupport().networkIsModified());
        assertFalse(network.getPNESupport().getCanUndo());
    }

    private void assertChangedAndUndone(int cycles, TransitionTime transition) throws Exception {
        assertOptions(cycles, transition);
        assertTrue(network.getPNESupport().networkIsModified());

        network.getPNESupport().undo();

        assertOptions(20, TransitionTime.BEGINNING);
        assertFalse(network.getPNESupport().networkIsModified());
        assertFalse(network.getPNESupport().getCanUndo());
    }

    private void assertOptions(int cycles, TransitionTime transition) {
        TemporalOptions options = network.getInferenceOptions().getTemporalOptions();
        assertEquals(cycles, options.getHorizon());
        assertEquals(transition, options.getTransition());
    }

    private InferenceOptionsDialog inferenceOptions() throws Exception {
        return shown(InferenceOptionsDialog.class,
                     () -> new InferenceOptionsDialog(network, null, MulticriteriaOptions.Type.UNICRITERION)
                             .showIfNeccesary());
    }

    /** Opens a modal dialog, which is not waited for, and returns it once it is shown. */
    private static <T extends OkCancelDialog> T shown(Class<T> type, Runnable opening) throws Exception {
        SwingUtilities.invokeLater(opening);
        T dialog = null;
        for (long end = System.currentTimeMillis() + 20_000; dialog == null && System.currentTimeMillis() < end; ) {
            Thread.sleep(20);
            for (Window window : Window.getWindows()) {
                if (type.isInstance(window) && window.isShowing()) {
                    dialog = type.cast(window);
                }
            }
        }
        assertNotNull(dialog, "the dialog did not show");
        return dialog;
    }

    /** Writes the number of cycles, chooses the transition whose name has {@code transition}, if any, and accepts. */
    private static void accept(OkCancelDialog dialog, String cycles, String transition) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            for (Component component : componentsOf(dialog.getContentPane())) {
                if (component instanceof JTextField field && "numSlicesTextField".equals(field.getName())) {
                    field.setText(cycles);
                }
                if (transition != null && component instanceof JRadioButton button
                        && button.getText().contains(transition)) {
                    button.setSelected(true);
                }
            }
        });
        SwingUtilities.invokeLater(() -> dialog.getOKButton().doClick());
        for (long end = System.currentTimeMillis() + 20_000; dialog.isShowing() && noResults(dialog)
                && System.currentTimeMillis() < end; ) {
            Thread.sleep(20);
        }
    }

    /** Whether no other window has been opened. */
    private static boolean noResults(Window dialog) {
        for (Window window : Window.getWindows()) {
            if (window != dialog && window.isShowing()) {
                return false;
            }
        }
        return true;
    }

    private static List<Component> componentsOf(Container container) {
        List<Component> components = new ArrayList<>();
        for (Component component : container.getComponents()) {
            components.add(component);
            if (component instanceof Container inner) {
                components.addAll(componentsOf(inner));
            }
        }
        return components;
    }
}
