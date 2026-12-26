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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.PurposeType;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.model.network.type.DESNetworkType;
import org.openmarkov.core.model.network.type.DecisionAnalysisNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.exception.MismatchedValueException;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.MainPanel;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In the properties of a node, the lists "Purpose" and "Relevance" and the box "Always observed" show what the node has:
 * also after a change is refused. "Purpose" only offers "Initial event" to the events, and admits no other text.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The dialog needs a screen")
class ThePropertiesOfANodeShowWhatTheNodeHasAfterARefusalTest {

    private static final String INITIAL = PurposeType.INITIAL_EVENT.getName();

    private static boolean ignoreStorage;

    /** Building the main window must not read or write the preferences of whoever runs the tests. */
    @BeforeAll static void ignoreTheStoredPreferences() {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
    }

    @AfterAll static void restoreTheStoredPreferences() {
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    @Test void aRefusedPurposeDoesNotStayInTheList() throws Exception {
        ProbNet net = new ProbNet(DESNetworkType.getUniqueInstance());
        event(net, "Onset").setPurpose(INITIAL);
        Node relapse = event(net, "Relapse");
        relapse.setPurpose(PurposeType.TERMINAL_EVENT.getName());

        inThePropertiesOf(relapse, dialog -> {
            JComboBox<?> purposes = purposesOf(dialog);
            assertEquals("Terminal event", purposes.getSelectedItem());

            assertThrows(UnrecoverableException.class, () -> purposes.setSelectedItem("Initial event"));

            assertEquals(PurposeType.TERMINAL_EVENT.getName(), relapse.getPurpose());
            assertEquals("Terminal event", purposes.getSelectedItem());

            purposes.setSelectedItem("Symptom");
            assertEquals(PurposeType.SYMPTOM.getName(), relapse.getPurpose());
        });
    }

    @Test void aRefusedAlwaysObservedDoesNotStayMarked() throws Exception {
        ProbNet net = new ProbNet(DecisionAnalysisNetworkType.getUniqueInstance());
        Node therapy = net.addNode(new Variable("Therapy", "no", "yes"), NodeType.DECISION);
        Node symptom = net.addNode(new Variable("Symptom", "absent", "present"), NodeType.CHANCE);
        net.addLink(therapy, symptom, true);

        inThePropertiesOf(symptom, dialog -> {
            JCheckBox alwaysObserved = (JCheckBox) named(dialog, "jCheckboxAlwaysObserved");

            assertThrows(UnrecoverableException.class, alwaysObserved::doClick);

            assertFalse(symptom.isAlwaysObserved());
            assertFalse(alwaysObserved.isSelected());
        });
    }

    @ParameterizedTest @ValueSource(strings = {"abc", "", "NaN", "Infinity"})
    void aRelevanceThatIsNotANumberIsToldAndDoesNotStayInItsBox(String written) throws Exception {
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        Node sex = net.addNode(new Variable("Sex", "male", "female"), NodeType.CHANCE);
        sex.setRelevance(7);

        inThePropertiesOf(sex, dialog -> {
            JComboBox<?> relevances = (JComboBox<?>) named(dialog, "jComboBoxNodeRelevance");
            assertEquals(7.0, relevances.getSelectedItem());

            var refusal = assertThrows(UnrecoverableException.class, () -> relevances.setSelectedItem(written));

            assertInstanceOf(MismatchedValueException.class, refusal.getCause());
            assertEquals(7.0, relevances.getSelectedItem());
            assertEquals(7, sex.getRelevance());

            relevances.setSelectedItem("3.5");
            assertEquals(3.5, sex.getRelevance());
        });
    }

    @Test void onlyAnEventIsOfferedToBeTheInitialOne() throws Exception {
        ProbNet net = new ProbNet(DESNetworkType.getUniqueInstance());
        Node onset = event(net, "Onset");
        Node sex = net.addNode(new Variable("Sex", "male", "female"), NodeType.CHANCE);

        inThePropertiesOf(onset, dialog -> assertTrue(textsOf(purposesOf(dialog)).contains("Initial event")));
        inThePropertiesOf(sex, dialog -> {
            assertFalse(textsOf(purposesOf(dialog)).contains("Initial event"));
            assertTrue(textsOf(purposesOf(dialog)).contains("Symptom"));
        });
    }

    @Test void aNodeThatIsNotAnEventStillShowsThatItHasThePurposeOfTheInitialOne() throws Exception {
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        Node sex = net.addNode(new Variable("Sex", "male", "female"), NodeType.CHANCE);
        sex.setPurpose(INITIAL);

        inThePropertiesOf(sex, dialog -> {
            assertEquals("Initial event", purposesOf(dialog).getSelectedItem());
            assertEquals(INITIAL, sex.getPurpose());
        });
    }

    @Test void theListOfPurposesAdmitsNoOtherText() throws Exception {
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        Node sex = net.addNode(new Variable("Sex", "male", "female"), NodeType.CHANCE);

        inThePropertiesOf(sex, dialog -> assertFalse(purposesOf(dialog).isEditable()));
    }

    private static Node event(ProbNet net, String name) {
        Variable variable = new Variable(name, "no", "yes");
        variable.setVariableType(VariableType.EVENT);
        return net.addNode(variable, NodeType.EVENT);
    }

    /** Opens the network in the main window, does {@code check} with the properties of the node, and closes both. */
    private static void inThePropertiesOf(Node node, Consumer<NodePropertiesDialog> check) throws Exception {
        node.getProbNet().setName("properties of a node");
        MainPanel mainPanel = MainGUI.INSTANCE.mainPanel;
        NetworkEditorPanel tab = mainPanel.getMainPanelListenerAssistant().createNewFrame(node.getProbNet());
        NodePropertiesDialog[] dialog = new NodePropertiesDialog[1];
        try {
            SwingUtilities.invokeAndWait(() -> {
                try {
                    dialog[0] = new NodePropertiesDialog(MainGUI.INSTANCE, tab,
                                                         tab.getVisualNetwork().getVisualNodeOf(node), false, false);
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
                check.accept(dialog[0]);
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

    private static JComboBox<?> purposesOf(Container dialog) {
        return (JComboBox<?>) named(dialog, "jComboBoxNodePurpose");
    }

    private static List<Object> textsOf(JComboBox<?> list) {
        return IntStream.range(0, list.getItemCount()).mapToObj(i -> (Object) list.getItemAt(i)).toList();
    }

    private static Component named(Container container, String name) {
        for (Component component : container.getComponents()) {
            if (name.equals(component.getName())) {
                return component;
            }
            if (component instanceof Container inner) {
                Component found = named(inner, name);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
