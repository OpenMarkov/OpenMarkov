/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.menutoolbar.menu;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.UniformPotential;
import org.openmarkov.core.model.network.type.DynamicBayesianNetwork;
import org.openmarkov.core.model.network.type.DynamicLimidType;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.core.model.network.type.MarkovDANType;
import org.openmarkov.core.model.network.type.NetworkType;
import org.openmarkov.core.model.network.type.POMDPType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.menutoolbar.common.ActionCommands;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.MainPanel;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The menus of a temporal node and of the network have the temporal evolution enabled in a Markov influence diagram,
 * and disabled in the types of temporal networks that it does not evaluate.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The main window needs a screen")
class TheTemporalEvolutionIsOfferedOnlyWhereItIsEvaluatedTest {

    private static boolean ignoreStorage;

    @BeforeAll static void doNotTouchThePreferences() {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
    }

    @AfterAll static void restoreThePreferences() {
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    @Test void inAMarkovInfluenceDiagramItIs() throws Exception {
        assertOffered(true, MIDType.getUniqueInstance());
    }

    @Test void inTheOtherTemporalNetworksItIsNot() throws Exception {
        for (NetworkType type : List.of(DynamicBayesianNetwork.getUniqueInstance(), DynamicLimidType.getUniqueInstance(),
                                        POMDPType.getUniqueInstance(), MarkovDANType.getUniqueInstance())) {
            assertOffered(false, type);
        }
    }

    private static void assertOffered(boolean expected, NetworkType type) throws Exception {
        ProbNet net = new ProbNet(type);
        net.setName("network");
        Variable state = new Variable("State", "well", "ill");
        state.setTimeSlice(0);
        Node node = net.addNode(state, NodeType.CHANCE);
        node.setPotential(new UniformPotential(List.of(state), PotentialRole.CONDITIONAL_PROBABILITY));
        MainPanel mainPanel = MainGUI.INSTANCE.mainPanel;
        SwingUtilities.invokeAndWait(() -> {
            NetworkEditorPanel tab = mainPanel.getMainPanelListenerAssistant().createNewFrame(net);
            try {
                JPopupMenu ofTheNetwork = new NetworkContextualMenu((_, _) -> {
                }, tab);
                assertEquals(expected, isEnabled(ofTheNetwork, ActionCommands.TEMPORAL_EVOLUTION_BY_CRITERION), type.toString());

                tab.getVisualNetwork().setSelectedNode(state.getName(), true);
                JPopupMenu ofTheNode = new NodeContextualMenu((_, _) -> {
                }, tab.getVisualNetwork().getVisualNodeOf(node), tab);
                assertEquals(expected, isEnabled(ofTheNode, ActionCommands.TEMPORAL_EVOLUTION_ACTION), type.toString());
            } finally {
                mainPanel.forceClose(tab);
            }
        });
    }

    private static boolean isEnabled(JPopupMenu menu, ActionCommands command) {
        return Arrays.stream(menu.getComponents()).filter(JMenuItem.class::isInstance).map(JMenuItem.class::cast)
                     .filter(item -> command.getCommandName().equals(item.getActionCommand()))
                     .findFirst().orElseThrow().isEnabled();
    }
}
