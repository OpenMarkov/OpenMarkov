/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.bnEvaluation.dialog;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.UniformPotential;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.MainPanel;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import javax.swing.AbstractButton;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In «Bayesian network evaluation», when the network open in the main window cannot be evaluated, the option «Network
 * already open» is off and its tooltip says why (error 703 of the pending list).
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The main window needs a screen")
class TheOptionOfTheOpenNetworkSaysWhyItIsOffTest {

    /** A Bayesian network A → B whose nodes have a table only if they are named in {@code withTable}. */
    private static ProbNet network(String... withTable) {
        ProbNet net = new ProbNet();
        net.setName("evaluated");
        Variable a = new Variable("A", "no", "yes");
        Variable b = new Variable("B", "no", "yes");
        net.addNode(a, NodeType.CHANCE);
        net.addNode(b, NodeType.CHANCE);
        net.addLink(a, b, true);
        for (String name : withTable) {
            List<Variable> variables = name.equals("A") ? List.of(a) : List.of(b, a);
            net.getNode(name).setPotential(new UniformPotential(variables, PotentialRole.CONDITIONAL_PROBABILITY));
        }
        return net;
    }

    @Test void whenTheDialogOpensAndWhenTheOpenNetworkChanges() throws Exception {
        boolean ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
        MainPanel mainPanel = MainGUI.INSTANCE.mainPanel;
        List<NetworkEditorPanel> tabs = new ArrayList<>();
        BNEvaluationDialog[] dialog = new BNEvaluationDialog[1];
        try {
            SwingUtilities.invokeAndWait(() -> {
                tabs.add(mainPanel.getMainPanelListenerAssistant().createNewFrame(network("A")));
                dialog[0] = new BNEvaluationDialog(MainGUI.INSTANCE);
                dialog[0].reload(MainPanel.getCurrentProbNet());
                AbstractButton option = openNetworkOption(dialog[0]);
                assertFalse(option.isEnabled());
                assertEquals("These nodes have no probability table: B", option.getToolTipText());

                tabs.add(mainPanel.getMainPanelListenerAssistant().createNewFrame(network("A", "B")));
                dialog[0].reload(MainPanel.getCurrentProbNet());
                assertTrue(option.isEnabled());
                assertNull(option.getToolTipText());
            });
        } finally {
            SwingUtilities.invokeAndWait(() -> {
                if (dialog[0] != null) {
                    dialog[0].dispose();
                }
                tabs.forEach(mainPanel::forceClose);
            });
            UserPreference.IGNORE_STORAGE = ignoreStorage;
        }
    }

    private static AbstractButton openNetworkOption(Container container) {
        for (Component component : container.getComponents()) {
            if (component instanceof AbstractButton button && "Network already open".equals(button.getText())) {
                return button;
            }
            if (component instanceof Container inner) {
                AbstractButton found = openNetworkOption(inner);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
