/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.window;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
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
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import javax.swing.SwingUtilities;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Checks that closing other tabs from the menu of a tab leaves selected the tab that was selected.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The main window needs a screen")
class ClosingOtherTabsKeepsTheSelectedOneTest {
    
    private final MainPanel mainPanel = MainGUI.INSTANCE.mainPanel;
    private final List<NetworkEditorPanel> tabs = new ArrayList<>();
    private boolean ignoreStorage;
    
    @BeforeEach void openThreeNetworks() throws Exception {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
        SwingUtilities.invokeAndWait(() -> {
            mainPanel.getNetworkEditors().forEach(mainPanel::forceClose);
            for (String name : List.of("first", "second", "third")) {
                tabs.add(mainPanel.getMainPanelListenerAssistant().createNewFrame(network(name)));
            }
        });
    }
    
    @AfterEach void closeThem() throws Exception {
        SwingUtilities.invokeAndWait(() -> mainPanel.getNetworkEditors().forEach(mainPanel::forceClose));
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }
    
    @Test void closingTheTabsToTheLeftOfTheLastOne() throws Exception {
        SwingUtilities.invokeAndWait(() -> mainPanel.closeTabsToTheLeftOf(tabs.get(2)));
        
        assertEquals(List.of(tabs.get(2)), mainPanel.getNetworkEditors());
        assertSame(tabs.get(2), mainPanel.getTabPanels().getSelectedComponent());
    }
    
    @Test void closingAllTheTabsButTheLastOne() throws Exception {
        SwingUtilities.invokeAndWait(() -> mainPanel.closeAllTabsBut(tabs.get(2)));
        
        assertEquals(List.of(tabs.get(2)), mainPanel.getNetworkEditors());
        assertSame(tabs.get(2), mainPanel.getTabPanels().getSelectedComponent());
    }
    
    @Test void closingTheFirstTabWithTheSecondOneSelected() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            mainPanel.getTabPanels().setSelectedComponent(tabs.get(1));
            mainPanel.closeTabs(List.of(tabs.get(0)));
        });
        
        assertEquals(List.of(tabs.get(1), tabs.get(2)), mainPanel.getNetworkEditors());
        assertSame(tabs.get(1), mainPanel.getTabPanels().getSelectedComponent());
    }
    
    @Test void closingTheTabsToTheRightOfTheFirstOne() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            mainPanel.getTabPanels().setSelectedComponent(tabs.get(0));
            mainPanel.closeTabsToTheRightOf(tabs.get(0));
        });
        
        assertEquals(List.of(tabs.get(0)), mainPanel.getNetworkEditors());
        assertSame(tabs.get(0), mainPanel.getTabPanels().getSelectedComponent());
    }
    
    private static ProbNet network(String name) {
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        net.setName(name);
        Variable a = new Variable("A", "a0", "a1");
        net.addNode(a, NodeType.CHANCE);
        net.addPotential(new TablePotential(List.of(a), PotentialRole.CONDITIONAL_PROBABILITY));
        return net;
    }
}
