/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.window.edition.networkEditorPanel;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.action.core.SetPotentialEdit;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.dialog.PropagationOptionsDialog;
import org.openmarkov.gui.dialog.common.OkCancelDialog;
import org.openmarkov.gui.dialog.node.NodePropertiesDialog;
import org.openmarkov.gui.dialog.node.PotentialEditDialog;
import org.openmarkov.gui.graphic.FSVariableBox;
import org.openmarkov.gui.graphic.VisualNode;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.MainPanel;

import javax.swing.AbstractButton;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In inference mode each node shows the numbers and the finding of the current evidence case: after propagating the
 * other cases, after removing a finding, and after looking at the properties or the relation of
 * a node, which leave the findings of every case as they were.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The editor needs a screen")
class TheNodesShowTheNumbersAndFindingsOfTheCurrentCaseTest {

    private static boolean ignoreStorage;

    private final Variable a = new Variable("A", "no", "yes");
    private final Variable b = new Variable("B", "no", "yes");
    private final ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
    private final Node nodeA = net.addNode(a, NodeType.CHANCE);
    private final Node nodeB = net.addNode(b, NodeType.CHANCE);
    private final MainPanel mainPanel = MainGUI.INSTANCE.mainPanel;
    private NetworkEditorPanel tab;
    private EvidenceManager evidence;

    @BeforeAll static void leaveThePreferencesAlone() {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
    }

    @AfterAll static void restoreThePreferences() {
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    TheNodesShowTheNumbersAndFindingsOfTheCurrentCaseTest() {
        net.setName("cases");
        net.addLink(nodeA, nodeB, true);
        nodeA.setPotential(new TablePotential(List.of(a), PotentialRole.CONDITIONAL_PROBABILITY, new double[]{0.8, 0.2}));
        nodeB.setPotential(new TablePotential(List.of(b, a), PotentialRole.CONDITIONAL_PROBABILITY,
                                              new double[]{0.9, 0.1, 0.3, 0.7}));
    }

    @Test void choosingAutomaticShowsTheNumbersOfTheCurrentCase() throws Exception {
        inInferenceMode(() -> {
            tab.setAutomaticPropagation(false);
            addCaseWith(b, "no");
            addCaseWith(b, "yes");
            tab.getEvidenceManager().goToPreviousEvidenceCase();
            assertEquals(1, evidence.getCurrentCase());

            chooseAutomaticPropagation();

            assertTrue(tab.isAutomaticPropagation());
            assertEquals(List.of("0.2000", "0.0769", "0.6364"), probabilitiesOfA());
            assertEquals(List.of("B"), nodesWithTheColourOfAFinding());
            assertTrue(showsTheCurrentCase(nodeA));
        });
    }

    @Test void aFindingThatIsRemovedLeavesItsCaseToBePropagated() throws Exception {
        inInferenceMode(() -> {
            tab.setAutomaticPropagation(false);
            set(b, "yes");
            tab.propagateEvidence(mainPanel.getMainPanelMenuAssistant());
            assertEquals(List.of("0.6364"), probabilitiesOfA());

            tab.getVisualNetwork().setSelectedNode(visual(nodeB), true);
            tab.removeFinding();
            assertFalse(evidence.getEvidenceCasesCompilationState(0));
            tab.propagateEvidence(mainPanel.getMainPanelMenuAssistant());

            assertEquals(List.of("0.2000"), probabilitiesOfA());
        });
    }

    @Test void aFindingTakenAwayWithASecondDoubleClickLeavesTheNodeWithoutItsColour() throws Exception {
        inInferenceMode(() -> {
            tab.setAutomaticPropagation(false);
            evidence.setNewFinding(visual(nodeB), null, new Finding(b, 1), true);
            assertEquals(List.of("B"), nodesWithTheColourOfAFinding());

            evidence.setNewFinding(visual(nodeB), null, new Finding(b, 1), true);
            assertEquals(List.of(), nodesWithTheColourOfAFinding());
        });
    }

    @Test void acceptingWhatCanOnlyBeSeenChangesNeitherTheNumbersNorTheFindings() throws Exception {
        inInferenceMode(() -> {
            addCaseWith(b, "yes");
            evidence.goToFirstEvidenceCase();
            List<String> numbers = probabilitiesOfA();
            assertEquals(List.of("0.2000", "0.6364"), numbers);

            for (Node node : List.of(nodeA, nodeB)) {
                accepting(NodePropertiesDialog.class, () -> tab.changeNodeProperties(visual(node), false));
                tab.getVisualNetwork().setSelectedNode(visual(node), true);
                accepting(PotentialEditDialog.class, () -> tab.showPotentialDialog(true));

                assertEquals(numbers, probabilitiesOfA());
                assertEquals("yes", evidence.getEvidenceCase(1).getFinding(b).getState());
                assertEquals(List.of(), nodesWithTheColourOfAFinding());
            }
        });
    }

    @Test void inEditionModeAChangeOfTheStatesRemovesTheFindingsAndAnotherOneDoesNot() throws Exception {
        inInferenceMode(() -> {
            addCaseWith(b, "yes");
            tab.setWorkingMode(NetworkEditorPanel.WorkingMode.EDITION);

            accepting(NodePropertiesDialog.class, () -> tab.changeNodeProperties(visual(nodeB), false));
            assertEquals("yes", evidence.getEvidenceCase(1).getFinding(b).getState());

            accepting(NodePropertiesDialog.class, () -> {
                SwingUtilities.invokeLater(() -> b.setStates(new Variable("B", "low", "high").getStates()));
                tab.changeNodeProperties(visual(nodeB), false);
            });
            assertTrue(evidence.getEvidenceCase(1).isEmpty());
            assertFalse(evidence.getEvidenceCasesCompilationState(1));
        });
    }

    @Test void withManualPropagationTheNumbersAreThoseOfTheNetworkAsItIsNow() throws Exception {
        inInferenceMode(() -> {
            tab.setAutomaticPropagation(false);
            tab.setPropagationActive(false);
            addCaseWith(b, "yes");
            tab.propagateEvidence(mainPanel.getMainPanelMenuAssistant());
            assertEquals(List.of("0.2000", "0.6364"), probabilitiesOfA());

            tab.setWorkingMode(NetworkEditorPanel.WorkingMode.EDITION);
            new SetPotentialEdit(nodeA, new TablePotential(List.of(a), PotentialRole.CONDITIONAL_PROBABILITY,
                                                           new double[]{0.5, 0.5})).executeEdit();
            assertFalse(evidence.getEvidenceCasesCompilationState(0) || evidence.getEvidenceCasesCompilationState(1));
            tab.setPropagationActive(false);
            tab.setWorkingMode(NetworkEditorPanel.WorkingMode.INFERENCE);
            tab.updateIndividualProbabilitiesAndUtilities();
            assertTrue(evidence.getEvidenceCasesCompilationState(1));
            assertFalse(evidence.getEvidenceCasesCompilationState(0));

            tab.propagateEvidence(mainPanel.getMainPanelMenuAssistant());
            assertEquals(List.of("0.5000", "0.8750"), probabilitiesOfA());
        });
    }

    private void set(Variable variable, String state) throws Exception {
        evidence.setNewFinding(visual(net.getNode(variable)), null, new Finding(variable, variable.getState(state)), false);
    }

    private void addCaseWith(Variable variable, String state) throws Exception {
        tab.createNewEvidenceCase();
        set(variable, state);
    }

    private VisualNode visual(Node node) {
        return tab.getVisualNetwork().getVisualNodeOf(node);
    }

    private static String fourDecimals(double value) {
        return String.format(Locale.US, "%.4f", value);
    }

    /** The probability of A = yes in each case. */
    private List<String> probabilitiesOfA() {
        List<String> probabilities = new ArrayList<>();
        for (int evidenceCase = 0; evidenceCase < evidence.getNumberOfCases(); evidenceCase++) {
            probabilities.add(fourDecimals(boxOf(nodeA).getVisualState(1).getStateValue(evidenceCase)));
        }
        return probabilities;
    }

    private FSVariableBox boxOf(Node node) {
        return (FSVariableBox) visual(node).getInnerBox();
    }

    private List<String> nodesWithTheColourOfAFinding() {
        return tab.getVisualNetwork().getAllNodes().stream().filter(VisualNode::hasAnyFinding)
                  .map(node -> node.getNode().getName()).toList();
    }

    /** Whether the node shows what it does when it is told to show the current case. */
    private boolean showsTheCurrentCase(Node node) {
        BufferedImage before = paint(node);
        tab.updateAllVisualStates("", evidence.getCurrentCase());
        BufferedImage after = paint(node);
        return Arrays.equals(pixelsOf(before), pixelsOf(after));
    }

    private static int[] pixelsOf(BufferedImage image) {
        return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
    }

    private BufferedImage paint(Node node) {
        visual(node).setExpanded(true);
        BufferedImage image = new BufferedImage(1200, 900, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        visual(node).paint(graphics);
        graphics.dispose();
        return image;
    }

    private void chooseAutomaticPropagation() {
        PropagationOptionsDialog dialog = new PropagationOptionsDialog(MainGUI.INSTANCE, tab, mainPanel.getInferenceToolBar());
        dialog.getButtonGroup().getElements().nextElement().setSelected(true);
        buttonsOf(dialog.getContentPane()).stream().filter(button -> "OK".equals(button.getText())).findFirst()
                                          .orElseThrow().doClick();
        dialog.dispose();
    }

    private static List<AbstractButton> buttonsOf(Container container) {
        List<AbstractButton> buttons = new ArrayList<>();
        for (Component component : container.getComponents()) {
            if (component instanceof AbstractButton button) {
                buttons.add(button);
            } else if (component instanceof Container inner) {
                buttons.addAll(buttonsOf(inner));
            }
        }
        return buttons;
    }

    /** Does {@code action}, which opens a window of {@code type}, and accepts the window when it is on the screen. */
    private static void accepting(Class<? extends OkCancelDialog> type, Action action) throws Exception {
        Timer accept = new Timer(50, null);
        accept.addActionListener(_ -> {
            for (Window window : Window.getWindows()) {
                if (type.isInstance(window) && window.isShowing()) {
                    accept.stop();
                    ((OkCancelDialog) window).getOKButton().doClick();
                }
            }
        });
        accept.start();
        try {
            action.run();
        } finally {
            accept.stop();
        }
    }

    private interface Action {
        void run() throws Exception;
    }

    private void inInferenceMode(Action check) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            tab = mainPanel.getMainPanelListenerAssistant().createNewFrame(net);
            evidence = tab.getEvidenceManager();
            try {
                tab.setWorkingMode(NetworkEditorPanel.WorkingMode.INFERENCE);
                tab.updateIndividualProbabilitiesAndUtilities();
                check.run();
            } catch (Exception failure) {
                throw new IllegalStateException(failure);
            } finally {
                mainPanel.forceClose(tab);
            }
        });
    }
}
