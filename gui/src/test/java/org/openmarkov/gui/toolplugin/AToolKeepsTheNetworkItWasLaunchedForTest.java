/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.toolplugin;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.MainPanel;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import javax.swing.SwingUtilities;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * What the main window gives to a tool is the network that was in front when the tool was launched: it does not change
 * when another network comes to the front, and a network the tool opens goes to a new tab.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The main window needs a screen")
class AToolKeepsTheNetworkItWasLaunchedForTest {

    private final List<NetworkEditorPanel> tabs = new ArrayList<>();

    private boolean ignoreStorage;

    private static ProbNet network(String name) {
        ProbNet network = new ProbNet(BayesianNetworkType.getUniqueInstance());
        network.setName(name);
        network.addNode(new Variable("A", "absent", "present"), NodeType.CHANCE);
        return network;
    }

    @BeforeEach void ignoreTheStorage() {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
    }

    @AfterEach void closeTheNetworks() throws Exception {
        SwingUtilities.invokeAndWait(() -> tabs.forEach(MainGUI.INSTANCE.mainPanel::forceClose));
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    @Test void theNetworkOfTheContextIsTheOneInFrontWhenItWasBuilt() throws Exception {
        ProbNet launchedFor = network("launched for");
        SwingUtilities.invokeAndWait(() -> {
            MainPanel mainPanel = MainGUI.INSTANCE.mainPanel;
            tabs.add(mainPanel.getMainPanelListenerAssistant().createNewFrame(launchedFor));
            ToolContext context = mainPanel.toolContext();

            tabs.add(mainPanel.getMainPanelListenerAssistant().createNewFrame(network("in front later")));

            assertSame(MainGUI.INSTANCE, context.window());
            assertSame(tabs.getFirst(), context.network());
            assertSame(launchedFor, context.probNet());
        });
    }

    @Test void withoutANetworkInFrontTheContextHasNone() throws Exception {
        SwingUtilities.invokeAndWait(() -> assertNull(MainGUI.INSTANCE.mainPanel.toolContext().probNet()));
    }

    @Test void aNetworkOpenedByTheToolGoesToANewTabInFront() throws Exception {
        ProbNet opened = network("opened by the tool");
        SwingUtilities.invokeAndWait(() -> {
            ToolContext context = MainGUI.INSTANCE.mainPanel.toolContext();

            tabs.add(context.open(opened));

            assertSame(opened, tabs.getFirst().getProbNet());
            assertSame(tabs.getFirst(), MainPanel.getCurrentNetworkEditorPanel());
        });
    }
}
