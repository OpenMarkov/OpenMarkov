/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.inference.temporalevolution;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.condition.DisabledIf;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The options of the temporal evolution refuse a number of cycles that is not a whole number or is less than 1: the
 * dialog stays open and the network keeps the number it had.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The dialog needs a screen")
class TheTemporalEvolutionRefusesANumberOfCyclesThatIsNotAWholeNumberTest {

    @ParameterizedTest(name = "«{0}»")
    @ValueSource(strings = {"abc", "10.5", "", "0", "-3"})
    void theDialogNamesTheFieldAndStaysOpen(String written) throws Exception {
        ProbNet network = new PGMXReader().read(getClass().getResource("/MID-decision-in-a-cycle.pgmx")).probNet();
        network.getInferenceOptions().getTemporalOptions().setHorizon(5);
        TemporalEvolutionDialog dialog = open(network);
        AtomicReference<RuntimeException> thrown = new AtomicReference<>();
        AtomicReference<Boolean> stillOpen = new AtomicReference<>();
        try {
            SwingUtilities.invokeAndWait(() -> {
                numberOfCycles(dialog.getContentPane()).setText(written);
                try {
                    dialog.getOKButton().doClick();
                } catch (RuntimeException exception) {
                    thrown.set(exception);
                }
                stillOpen.set(dialog.isShowing());
            });
        } finally {
            SwingUtilities.invokeAndWait(dialog::dispose);
        }

        assertInstanceOf(UnrecoverableException.class, thrown.get());
        assertInstanceOf(InvalidArgumentException.class, thrown.get().getCause());
        assertTrue(thrown.get().getCause().getMessage()
                         .startsWith("Argument Number of cycles (" + written + ") is invalid"),
                   thrown.get().getCause().getMessage());
        assertTrue(stillOpen.get());
        assertEquals(5, network.getInferenceOptions().getTemporalOptions().getHorizon());
    }

    /** The dialog is modal, so its constructor is not waited for. */
    private static TemporalEvolutionDialog open(ProbNet network) throws Exception {
        SwingUtilities.invokeLater(() -> new TemporalEvolutionDialog(null, network, new EvidenceCase()));
        TemporalEvolutionDialog dialog = null;
        for (long end = System.currentTimeMillis() + 20_000; dialog == null && System.currentTimeMillis() < end; ) {
            Thread.sleep(20);
            for (Window window : Window.getWindows()) {
                if (window instanceof TemporalEvolutionDialog shown && shown.isShowing()) {
                    dialog = shown;
                }
            }
        }
        assertNotNull(dialog, "the options of the temporal evolution did not show");
        return dialog;
    }

    private static JTextField numberOfCycles(Container container) {
        for (Component component : container.getComponents()) {
            if (component instanceof JTextField field && "numSlicesTextField".equals(field.getName())) {
                return field;
            }
            if (component instanceof Container inner) {
                JTextField field = numberOfCycles(inner);
                if (field != null) {
                    return field;
                }
            }
        }
        return null;
    }
}
