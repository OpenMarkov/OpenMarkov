/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.window.edition.networkEditorPanel;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.action.core.MulticriteriaEdit;
import org.openmarkov.core.inference.MulticriteriaOptions;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.action.MoveNodeEdit;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.graphic.NumericVariableBox;
import org.openmarkov.gui.window.MainGUI;

import javax.swing.SwingUtilities;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * When the scale of a criterion is changed in inference mode, the numbers of the nodes are those of the new scale: at
 * once with automatic propagation, and after «Propagate evidence» with manual propagation.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The main window needs a screen")
class TheNumbersFollowTheOptionsChangedInInferenceModeTest {

    private final Criterion cost = new Criterion("Cost", "€");
    private final Criterion effectiveness = new Criterion("Effectiveness", "QALY");
    private ProbNet network;
    private Node utility;
    private NetworkEditorPanel tab;

    /** Treating costs 50 € and adds one unit of effectiveness, so it is only worth it when a unit is worth more. */
    @BeforeEach void openADecisionThatDependsOnTheScale() throws Exception {
        UserPreference.IGNORE_STORAGE = true;
        network = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        network.setName("treatment");
        network.setDecisionCriteria(List.of(cost, effectiveness));
        network.getInferenceOptions().getMultiCriteriaOptions()
               .setMulticriteriaType(MulticriteriaOptions.Type.UNICRITERION);
        Variable treat = new Variable("Treat", "no", "yes");
        Node decision = network.addNode(treat, NodeType.DECISION);
        addUtility("Money", cost, decision, 0, -50);
        utility = addUtility("Health", effectiveness, decision, 1, 2);
        SwingUtilities.invokeAndWait(() -> {
            tab = MainGUI.INSTANCE.mainPanel.getMainPanelListenerAssistant().createNewFrame(network);
            network.getPNESupport().setWithUndo(true);
        });
    }

    @AfterEach void closeTheTab() throws Exception {
        SwingUtilities.invokeAndWait(() -> MainGUI.INSTANCE.mainPanel.forceClose(tab));
    }

    @Test void atOnceWithAutomaticPropagation() throws Exception {
        inferWithAutomaticPropagation(true);
        assertEquals(1, health());

        changeTheScaleOfTheEffectivenessTo(100);

        assertEquals(2, health());
        assertTrue(tab.getEvidenceManager().getEvidenceCasesCompilationState(0));
    }

    @Test void whenAskedWithManualPropagation() throws Exception {
        inferWithAutomaticPropagation(false);
        propagateEvidence();

        changeTheScaleOfTheEffectivenessTo(100);

        assertFalse(tab.getEvidenceManager().getEvidenceCasesCompilationState(0));
        assertFalse(tab.isPropagationActive(), "«Propagate evidence» is offered");
        propagateEvidence();
        assertEquals(2, health());
    }

    @Test void movingANodeDoesNotAskForAnotherPropagation() throws Exception {
        inferWithAutomaticPropagation(false);
        SwingUtilities.invokeAndWait(() -> {
            try {
                new MoveNodeEdit(List.of(tab.getVisualNetwork().getVisualNodeOf(utility))).executeEdit();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
        assertTrue(tab.getEvidenceManager().getEvidenceCasesCompilationState(0));
    }

    private Node addUtility(String name, Criterion criterion, Node decision, double ifNo, double ifYes) throws Exception {
        Variable variable = new Variable(name);
        variable.setDecisionCriterion(criterion);
        Node node = network.addNode(variable, NodeType.UTILITY);
        network.addLink(decision, node, true);
        node.setPotential(new ExactDistrPotential(List.of(variable, decision.getVariable()),
                                                  PotentialRole.CONDITIONAL_PROBABILITY, new double[]{ifNo, ifYes}));
        return node;
    }

    private void inferWithAutomaticPropagation(boolean automatic) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                tab.setAutomaticPropagation(automatic);
                tab.setPropagationActive(automatic);
                tab.setWorkingMode(NetworkEditorPanel.WorkingMode.INFERENCE);
                tab.updateIndividualProbabilitiesAndUtilities();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
    }

    private void propagateEvidence() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                tab.propagateEvidence(MainGUI.INSTANCE.mainPanel.getMainPanelMenuAssistant());
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
    }

    /** Does the edit of «Inference options» and waits for what it leaves for later. */
    private void changeTheScaleOfTheEffectivenessTo(double scale) throws Exception {
        Criterion changed = new Criterion(effectiveness);
        changed.setUnicriterizationScale(scale);
        SwingUtilities.invokeAndWait(() -> {
            try {
                new MulticriteriaEdit(network, List.of(new Criterion(cost), changed),
                                      network.getInferenceOptions().getMultiCriteriaOptions()).executeEdit();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
        SwingUtilities.invokeAndWait(() -> { });
    }

    private double health() {
        return ((NumericVariableBox) tab.getVisualNetwork().getVisualNodeOf(utility).getInnerBox())
                .getVisualState().getStateValue(0);
    }
}
