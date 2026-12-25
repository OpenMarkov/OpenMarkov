/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.inference.temporalevolution;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.exception.NotAllNodesHavePoliciesException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.UniformPotential;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import javax.swing.JComboBox;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * After an OK of the options of the temporal evolution that fails, the scenario can be changed: the next OK uses the
 * new one, and does not find it contrary to the first.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The dialog needs a screen")
class AFailedOkDoesNotKeepTheScenarioTest {

    @Test void theScenarioCanBeChangedAfterAnOkThatFails() throws Exception {
        ProbNet network = networkWithTwoDecisionsWithoutPolicy();
        TemporalEvolutionDialog dialog = open(network);
        try {
            SwingUtilities.invokeAndWait(() -> {
                assertInstanceOf(NotAllNodesHavePoliciesException.class, whyOkFails(dialog));

                JComboBox<?> sex = scenario(dialog.getContentPane());
                sex.setSelectedIndex(1 - sex.getSelectedIndex());

                assertInstanceOf(NotAllNodesHavePoliciesException.class, whyOkFails(dialog));
            });
        } finally {
            SwingUtilities.invokeAndWait(dialog::dispose);
        }
    }

    private static Throwable whyOkFails(TemporalEvolutionDialog dialog) {
        return assertThrows(UnrecoverableException.class, () -> dialog.getOKButton().doClick()).getCause();
    }

    /** «Therapy [0]» is decided knowing «Sex», and there is another decision. */
    private ProbNet networkWithTwoDecisionsWithoutPolicy() throws Exception {
        ProbNet network = new PGMXReader().read(getClass().getResource("/MID-decision-in-a-cycle.pgmx")).probNet();
        Variable sex = new Variable("Sex", "man", "woman");
        network.addNode(sex, NodeType.CHANCE)
               .setPotential(new UniformPotential(List.of(sex), PotentialRole.CONDITIONAL_PROBABILITY));
        network.addLink(sex, network.getVariable("Therapy [0]"), true);
        network.addNode(new Variable("Other decision", "no", "yes"), NodeType.DECISION);
        return network;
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

    /** The selector of the state of «Sex», whose first item is one of its states. */
    private static JComboBox<?> scenario(Container container) {
        for (Component component : container.getComponents()) {
            if (component instanceof JComboBox<?> selector && selector.getItemAt(0).toString().contains("man")) {
                return selector;
            }
            if (component instanceof Container inner) {
                JComboBox<?> selector = scenario(inner);
                if (selector != null) {
                    return selector;
                }
            }
        }
        return null;
    }
}
