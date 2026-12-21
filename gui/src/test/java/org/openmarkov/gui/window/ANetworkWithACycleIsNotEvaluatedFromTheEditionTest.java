/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.window;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.condition.DisabledIf;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.type.DecisionAnalysisNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.menutoolbar.common.ActionCommands;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import javax.swing.SwingUtilities;
import java.awt.event.ActionEvent;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The buttons that evaluate a network from the edition mode say which link closes a cycle, as the change to the
 * inference mode does.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The main window needs a screen")
class ANetworkWithACycleIsNotEvaluatedFromTheEditionTest {

    @ParameterizedTest
    @EnumSource(value = ActionCommands.class, names = {"DECISION_TREE", "DECISION_SHOW_OPTIMAL_STRATEGY",
                                                       "COST_EFFECTIVENESS_DETERMINISTIC"})
    void theButtonSaysWhy(ActionCommands command) throws Exception {
        boolean ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
        ProbNet net = ANetworkThatBreaksItsConstraintsOpensToBeCorrectedTest.withACycle(DecisionAnalysisNetworkType.getUniqueInstance());
        Node decision = net.getNode("C");
        decision.setNodeType(NodeType.DECISION);
        decision.setPotentials(new ArrayList<>());
        net.addLink(net.getNode("B"), decision, true);
        MainPanel mainPanel = MainGUI.INSTANCE.mainPanel;
        NetworkEditorPanel[] tab = new NetworkEditorPanel[1];
        List<Throwable> causes = new ArrayList<>();
        try {
            SwingUtilities.invokeAndWait(() -> {
                tab[0] = mainPanel.getMainPanelListenerAssistant().createNewFrame(net);
                try {
                    mainPanel.getMainPanelListenerAssistant().actionPerformed(
                            new ActionEvent(mainPanel, ActionEvent.ACTION_PERFORMED, command.getCommandName()));
                } catch (RuntimeException refusal) {
                    for (Throwable cause = refusal; cause != null; cause = cause.getCause()) {
                        causes.add(cause);
                    }
                }
            });
            assertTrue(causes.stream().anyMatch(cause -> cause instanceof ConstraintViolatedException
                               && cause.toString().contains("The link A → B closes a cycle.")),
                       causes.toString());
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
