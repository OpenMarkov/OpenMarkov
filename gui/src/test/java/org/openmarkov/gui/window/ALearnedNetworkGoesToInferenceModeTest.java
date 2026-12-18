/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.window;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.menutoolbar.common.ActionCommands;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import javax.swing.SwingUtilities;
import java.awt.event.ActionEvent;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A network opened in a tab as the learning window opens the network it has learned goes to the inference mode with
 * the button of the working mode, also when no other network is open (error 487 of the pending list).
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The main window needs a screen")
class ALearnedNetworkGoesToInferenceModeTest {

    @Test void withTheButtonOfTheWorkingMode() throws Exception {
        boolean ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        net.setName("learned");
        Variable a = new Variable("A", "a0", "a1");
        net.addNode(a, NodeType.CHANCE);
        net.addPotential(new TablePotential(List.of(a), PotentialRole.CONDITIONAL_PROBABILITY));
        MainPanel mainPanel = MainGUI.INSTANCE.mainPanel;
        NetworkEditorPanel[] tab = new NetworkEditorPanel[1];
        try {
            SwingUtilities.invokeAndWait(() -> {
                tab[0] = mainPanel.getMainPanelListenerAssistant().createNewFrame(net);
                mainPanel.getMainPanelListenerAssistant().actionPerformed(new ActionEvent(
                        mainPanel, ActionEvent.ACTION_PERFORMED, ActionCommands.CHANGE_WORKING_MODE.getCommandName()));
            });
            assertEquals(NetworkEditorPanel.WorkingMode.INFERENCE, tab[0].getWorkingMode());
        } finally {
            SwingUtilities.invokeAndWait(() -> {
                if (tab[0] != null) {
                    mainPanel.forceClose(tab[0]);
                }
            });
            UserPreference.IGNORE_STORAGE = ignoreStorage;
        }
    }
}
