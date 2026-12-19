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
import org.openmarkov.gui.graphic.VisualNode;
import org.openmarkov.gui.menutoolbar.common.ActionCommands;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import javax.swing.SwingUtilities;
import java.awt.event.ActionEvent;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Checks that going to a tab in inference mode whose expansion threshold differs from that of the tab left keeps the
 * nodes that the user contracted and the selection.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The main window needs a screen")
class ComingBackToATabKeepsItsNodesAsTheyWereTest {
    
    private final MainPanel mainPanel = MainGUI.INSTANCE.mainPanel;
    
    @Test void afterVisitingATabWithAnotherThreshold() throws Exception {
        boolean ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
        NetworkEditorPanel[] tabs = new NetworkEditorPanel[2];
        try {
            SwingUtilities.invokeAndWait(() -> {
                mainPanel.getNetworkEditors().forEach(mainPanel::forceClose);
                tabs[0] = mainPanel.getMainPanelListenerAssistant().createNewFrame(network("other"));
                act(ActionCommands.CHANGE_WORKING_MODE, mainPanel);
                act(ActionCommands.SET_NEW_EXPANSION_THRESHOLD, 8.0);
                tabs[1] = mainPanel.getMainPanelListenerAssistant().createNewFrame(network("visited"));
                act(ActionCommands.CHANGE_WORKING_MODE, mainPanel);
                tabs[1].getVisualNetwork().setSelectedNode("A", true);
                act(ActionCommands.NODE_CONTRACTION, mainPanel);
                tabs[1].getVisualNetwork().setSelectedNode("B", true);
                tabs[1].getVisualNetwork().setSelectedNode("C", true);
                
                mainPanel.getTabPanels().setSelectedComponent(tabs[0]);
                mainPanel.getTabPanels().setSelectedComponent(tabs[1]);
            });
            
            assertEquals(8.0, tabs[0].getExpansionThreshold(), "threshold of the other tab");
            assertEquals(5.0, tabs[1].getExpansionThreshold(), "threshold of the tab");
            assertFalse(node(tabs[1], "A").isExpanded(), "the node that was contracted is expanded");
            assertEquals(2, tabs[1].getVisualNetwork().getSelectedNodes().size(), "selected nodes");
        } finally {
            SwingUtilities.invokeAndWait(() -> mainPanel.getNetworkEditors().forEach(mainPanel::forceClose));
            UserPreference.IGNORE_STORAGE = ignoreStorage;
        }
    }
    
    private void act(ActionCommands command, Object source) {
        mainPanel.getMainPanelListenerAssistant().actionPerformed(
                new ActionEvent(source, ActionEvent.ACTION_PERFORMED, command.getCommandName()));
    }
    
    private static VisualNode node(NetworkEditorPanel tab, String name) {
        return tab.getVisualNetwork().getAllNodes().stream()
                  .filter(visualNode -> visualNode.getNode().getName().equals(name)).findFirst().orElseThrow();
    }
    
    private static ProbNet network(String name) {
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        net.setName(name);
        for (String variableName : List.of("A", "B", "C")) {
            Variable variable = new Variable(variableName, "no", "yes");
            net.addNode(variable, NodeType.CHANCE);
            net.addPotential(new TablePotential(List.of(variable), PotentialRole.CONDITIONAL_PROBABILITY));
        }
        return net;
    }
}
