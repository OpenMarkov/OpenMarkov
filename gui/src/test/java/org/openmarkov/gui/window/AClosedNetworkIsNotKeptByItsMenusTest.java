/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.window;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.DisabledIf;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.graphic.VisualNode;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import javax.swing.SwingUtilities;
import java.lang.ref.WeakReference;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Checks that the contextual menus built for a network do not keep its editor in memory after it is closed.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The main window needs a screen")
class AClosedNetworkIsNotKeptByItsMenusTest {
    
    private final MainPanel mainPanel = MainGUI.INSTANCE.mainPanel;
    
    @ParameterizedTest(name = "after the menus of {0}") @ValueSource(strings = {"the background", "a node"})
    @Timeout(value = 1, unit = TimeUnit.MINUTES)
    void theEditorIsReleased(String element) throws Exception {
        boolean ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
        WeakReference<?>[] closed = new WeakReference<?>[1];
        try {
            SwingUtilities.invokeAndWait(() -> {
                NetworkEditorPanel tab = mainPanel.getMainPanelListenerAssistant().createNewFrame(network("closed"));
                VisualNode node = tab.getVisualNetwork().getAllNodes().getFirst();
                for (int rightClick = 0; rightClick < 50; rightClick++) {
                    tab.editorInputHandler().contextualMenuOf(element.equals("a node") ? node : null);
                }
                tab.setSelectedAllObjects(false);
                closed[0] = new WeakReference<>(tab);
                mainPanel.forceClose(tab);
                // Another tab comes and goes, so that the window no longer has the closed one as its last tab
                mainPanel.forceClose(mainPanel.getMainPanelListenerAssistant().createNewFrame(network("other")));
            });
            for (int round = 0; round < 50 && closed[0].get() != null; round++) {
                System.gc();
                Thread.sleep(50);
                SwingUtilities.invokeAndWait(() -> { });
            }
            assertNull(closed[0].get(), "the editor of the closed network is still in memory");
        } finally {
            UserPreference.IGNORE_STORAGE = ignoreStorage;
        }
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
