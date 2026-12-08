/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.node;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.DecisionAnalysisNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.MainPanel;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import javax.swing.JCheckBox;
import javax.swing.JRadioButton;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In the properties of an always observed chance node, the user presses the button of the decision type, which the
 * network refuses: the node stays a chance node and its button is the only type button left selected.
 *
 * @author Manuel Arias
 */
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The dialog needs a screen")
class ARefusedTypeChangeLeavesOnlyTheTypeOfTheNodeMarkedTest {

    private static boolean ignoreStorage;

    /** Building the main window must not read or write the preferences of whoever runs the tests. */
    @BeforeAll static void ignoreTheStoredPreferences() {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
    }

    @AfterAll static void restoreTheStoredPreferences() {
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    @Tag(TestSpeed.MEDIUM)
    @Test void afterPressingTheDecisionButton() throws Exception {
        ProbNet net = new ProbNet(DecisionAnalysisNetworkType.getUniqueInstance());
        net.setName("refused type");
        Node symptom = net.addNode(new Variable("Symptom", "absent", "present"), NodeType.CHANCE);
        symptom.setAlwaysObserved(true);
        MainPanel mainPanel = MainGUI.INSTANCE.mainPanel;
        NetworkEditorPanel tab = mainPanel.getMainPanelListenerAssistant().createNewFrame(net);
        NodePropertiesDialog[] dialog = new NodePropertiesDialog[1];
        try {
            SwingUtilities.invokeAndWait(() -> {
                try {
                    dialog[0] = new NodePropertiesDialog(MainGUI.INSTANCE, tab,
                                                         tab.getVisualNetwork().getVisualNodeOf(symptom), false, false);
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
                List<JToggleButton> typeButtons = typeButtons(dialog[0]);
                JToggleButton chance = typeButtons.get(0);
                JToggleButton decision = typeButtons.get(1);
                assertTrue(chance.isSelected());
                assertTrue(decision.isEnabled());

                assertThrows(UnrecoverableException.class, decision::doClick);

                assertEquals(NodeType.CHANCE, symptom.getNodeType());
                assertTrue(chance.isSelected());
                assertFalse(decision.isSelected(), "the button of the refused type is still selected");
            });
        } finally {
            SwingUtilities.invokeAndWait(() -> {
                if (dialog[0] != null) {
                    dialog[0].dispose();
                }
                mainPanel.forceClose(tab);
            });
        }
    }

    /** The type buttons of the dialog, in the order in which it shows them: chance, decision, utility... */
    private static List<JToggleButton> typeButtons(Container container) {
        List<JToggleButton> found = new ArrayList<>();
        collect(container, found);
        return found;
    }

    private static void collect(Container container, List<JToggleButton> found) {
        for (Component component : container.getComponents()) {
            if (component instanceof JToggleButton button && !(component instanceof JCheckBox)
                    && !(component instanceof JRadioButton)) {
                found.add(button);
            }
            if (component instanceof Container inner) {
                collect(inner, found);
            }
        }
    }
}
