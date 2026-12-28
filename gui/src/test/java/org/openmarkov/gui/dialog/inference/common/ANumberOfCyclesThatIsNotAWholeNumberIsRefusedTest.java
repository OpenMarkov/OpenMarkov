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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.PNEditListener;
import org.openmarkov.core.action.core.AddNodeEdit;
import org.openmarkov.core.action.core.MulticriteriaEdit;
import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.inference.MulticriteriaOptions;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.core.testTags.TestSpeed;

import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The inference options refuse a number of cycles that is not a whole number or is less than 1: the dialog stays open
 * and the network is left as it was. An OK that fails, for this or for another reason, does not stop the following edits from marking
 * the network as modified.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The dialog needs a screen")
class ANumberOfCyclesThatIsNotAWholeNumberIsRefusedTest {

    private ProbNet network;

    private InferenceOptionsDialog dialog;

    @BeforeEach void openTheOptionsOfATemporalNetworkWithTwoCriteria() throws Exception {
        network = new ProbNet(MIDType.getUniqueInstance());
        network.setDecisionCriteria(List.of(new Criterion("Cost", "€"), new Criterion("Effectiveness", "QALY")));
        network.addNode(new Variable("My utility node"), NodeType.UTILITY);
        network.getInferenceOptions().getTemporalOptions().setHorizon(5);
        network.getPNESupport().setWithUndo(true);
        // The dialog is modal, so its constructor is not waited for
        
        SwingUtilities.invokeLater(
                () -> new InferenceOptionsDialog(network, null, MulticriteriaOptions.Type.COST_EFFECTIVENESS).showIfNeccesary());
        for (long end = System.currentTimeMillis() + 20_000; dialog == null && System.currentTimeMillis() < end; ) {
            Thread.sleep(20);
            for (Window window : Window.getWindows()) {
                if (window instanceof InferenceOptionsDialog shown && shown.isShowing()) {
                    dialog = shown;
                }
            }
        }
        assertNotNull(dialog, "the inference options did not show");
    }

    @AfterEach void closeTheDialog() throws Exception {
        SwingUtilities.invokeAndWait(dialog::dispose);
    }

    @ParameterizedTest(name = "«{0}»")
    @ValueSource(strings = {"abc", "10.5", "", "0", "-3"})
    void theDialogNamesTheFieldAndStaysOpen(String written) throws Exception {
        RuntimeException thrown = pressOkWith(written);

        assertInstanceOf(UnrecoverableException.class, thrown);
        assertInstanceOf(InvalidArgumentException.class, thrown.getCause());
        assertTrue(thrown.getCause().getMessage().startsWith("Argument Number of cycles (" + written + ") is invalid"),
                   thrown.getCause().getMessage());
        assertTrue(dialog.isShowing());
        assertEquals(5, network.getInferenceOptions().getTemporalOptions().getHorizon());
        assertFalse(network.getPNESupport().networkIsModified());
    }

    @Test void theNextEditMarksTheNetworkAsModified() throws Exception {
        pressOkWith("abc");

        addANode();

        assertTrue(network.getPNESupport().networkIsModified());
    }

    @Test void onceCorrectedTheNumberIsTaken() throws Exception {
        pressOkWith("abc");

        assertNull(pressOkWith("12"));

        assertFalse(dialog.isShowing());
        assertEquals(12, network.getInferenceOptions().getTemporalOptions().getHorizon());
    }

    @Test void theNextEditMarksTheNetworkAsModifiedAlsoIfTheCriteriaCannotBeChanged() throws Exception {
        PNEditListener refusal = new PNEditListener() {
            @Override public void beforeEditExecutes(PNEdit edit) {
                if (edit instanceof MulticriteriaEdit) {
                    throw new IllegalStateException("refused by the test");
                }
            }
        };
        network.getPNESupport().addListener(refusal);
        // The dialog holds another discount, so OK changes the criteria
        network.getDecisionCriteria().getFirst().setDiscount(0.5);
        assertInstanceOf(IllegalStateException.class, pressOkWith("12"));
        network.getPNESupport().removeListener(refusal);

        addANode();

        assertTrue(network.getPNESupport().networkIsModified());
        assertEquals(5, network.getInferenceOptions().getTemporalOptions().getHorizon());
    }

    private void addANode() throws Exception {
        new AddNodeEdit(network, new Variable("Added", "no", "yes"), NodeType.CHANCE, null).executeEdit();
    }

    /** Returns what OK throws with {@code written} as the number of cycles, or null. */
    private RuntimeException pressOkWith(String written) throws Exception {
        AtomicReference<RuntimeException> thrown = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            numberOfCycles(dialog.getContentPane()).setText(written);
            try {
                dialog.getOKButton().doClick();
            } catch (RuntimeException exception) {
                thrown.set(exception);
            }
        });
        return thrown.get();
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
