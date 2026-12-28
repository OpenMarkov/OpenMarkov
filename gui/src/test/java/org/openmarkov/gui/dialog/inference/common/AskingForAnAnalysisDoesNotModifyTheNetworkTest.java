/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.inference.common;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.openmarkov.core.action.core.AddNodeEdit;
import org.openmarkov.core.inference.MulticriteriaOptions;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.java.swing.ComponentUtilities;

import javax.swing.JRadioButton;
import javax.swing.SwingUtilities;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Accepting the inference options of an analysis without changing them leaves the network as not modified and with
 * nothing to undo, also when the analysis before was of the other type or the network has no main unit. A type chosen by the user when no analysis has
 * been asked for is a change of the network.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The dialog needs a screen")
class AskingForAnAnalysisDoesNotModifyTheNetworkTest {

    private ProbNet network;

    @BeforeEach void aNetworkWithTwoCriteria() {
        network = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        network.setDecisionCriteria(List.of(new Criterion("Cost", "€"), new Criterion("Effectiveness", "QALY")));
        network.addNode(new Variable("Utility"), NodeType.UTILITY);
        network.getPNESupport().setWithUndo(true);
        network.getPNESupport().onSave();
    }

    @ParameterizedTest @EnumSource(MulticriteriaOptions.Type.class)
    void acceptingTheOptionsUntouched(MulticriteriaOptions.Type asked) throws Exception {
        for (MulticriteriaOptions.Type before : MulticriteriaOptions.Type.values()) {
            network.getInferenceOptions().setMultiCriteriaOptions(new MulticriteriaOptions(before, " "));

            accept(asked, null);

            assertEquals(asked, type());
            assertFalse(network.getPNESupport().networkIsModified());
            assertFalse(network.getPNESupport().getCanUndo());
        }
    }

    @Test void whatWasDoneBeforeCanStillBeUndoneAndRedone() throws Exception {
        new AddNodeEdit(network, new Variable("Disease", "no", "yes"), NodeType.CHANCE, null).executeEdit();
        accept(MulticriteriaOptions.Type.COST_EFFECTIVENESS, null);

        network.getPNESupport().undo();

        assertEquals(1, network.getNumNodes());
        assertFalse(network.getPNESupport().networkIsModified());
        assertEquals(MulticriteriaOptions.Type.COST_EFFECTIVENESS, type());
        network.getPNESupport().redo();
        assertEquals(2, network.getNumNodes());
        assertEquals(MulticriteriaOptions.Type.COST_EFFECTIVENESS, type());
    }

    @Test void theTypeChosenByTheUserIsAChangeOfTheNetwork() throws Exception {
        accept(null, "effectiveness");

        assertEquals(MulticriteriaOptions.Type.COST_EFFECTIVENESS, type());
        assertTrue(network.getPNESupport().networkIsModified());
        network.getPNESupport().undo();
        assertEquals(MulticriteriaOptions.Type.UNICRITERION, type());
    }

    private MulticriteriaOptions.Type type() {
        return network.getInferenceOptions().getMultiCriteriaOptions().getMulticriteriaType();
    }

    /** Accepts the options that precede an analysis of type {@code asked}, after choosing the type {@code chosen}. */
    private void accept(MulticriteriaOptions.Type asked, String chosen) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            InferenceOptionsDialog dialog = new InferenceOptionsDialog(network, null, asked);
            if (chosen != null) {
                ComponentUtilities.findComponent(dialog.getContentPane(), JRadioButton.class,
                                                 button -> button.getText().toLowerCase().contains(chosen)).doClick();
            }
            dialog.getOKButton().doClick();
            dialog.dispose();
        });
    }
}
