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
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.graphic.FSVariableBox;
import org.openmarkov.gui.graphic.VisualNode;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.MainPanel;

import javax.swing.SwingUtilities;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * With manual propagation, «Propagate evidence» propagates every evidence case that was waiting, and not only the
 * current one.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The editor needs a screen")
class PropagateEvidencePropagatesEveryPendingCaseTest {

    private static boolean ignoreStorage;

    @BeforeAll static void leaveThePreferencesAlone() {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
    }

    @AfterAll static void restoreThePreferences() {
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    @Test void eachCaseGetsItsOwnNumbers() throws Exception {
        List<String> shown = new ArrayList<>();
        SwingUtilities.invokeAndWait(() -> {
            Variable a = new Variable("A", "no", "yes");
            Variable b = new Variable("B", "no", "yes");
            ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
            net.setName("cases");
            net.addNode(a, NodeType.CHANCE);
            net.addNode(b, NodeType.CHANCE);
            net.addLink(a, b, true);
            net.addPotential(new TablePotential(List.of(a), PotentialRole.CONDITIONAL_PROBABILITY,
                                                new double[]{0.8, 0.2}));
            net.addPotential(new TablePotential(List.of(b, a), PotentialRole.CONDITIONAL_PROBABILITY,
                                                new double[]{0.9, 0.1, 0.3, 0.7}));
            MainPanel mainPanel = MainGUI.INSTANCE.mainPanel;
            NetworkEditorPanel tab = mainPanel.getMainPanelListenerAssistant().createNewFrame(net);
            try {
                tab.setWorkingMode(NetworkEditorPanel.WorkingMode.INFERENCE);
                tab.updateIndividualProbabilitiesAndUtilities();
                tab.setAutomaticPropagation(false);
                VisualNode nodeB = tab.getVisualNetwork().getVisualNodeOf(net.getNode(b));
                tab.createNewEvidenceCase();
                tab.getEvidenceManager().setNewFinding(nodeB, null, new Finding(b, b.getState("no")), false);
                tab.createNewEvidenceCase();
                tab.getEvidenceManager().setNewFinding(nodeB, null, new Finding(b, b.getState("yes")), false);

                tab.propagateEvidence(mainPanel.getMainPanelMenuAssistant());

                FSVariableBox boxOfA = (FSVariableBox) tab.getVisualNetwork().getVisualNodeOf(net.getNode(a))
                                                          .getInnerBox();
                for (int evidenceCase = 0; evidenceCase < tab.getEvidenceManager().getNumberOfCases(); evidenceCase++) {
                    shown.add(String.format("%s %.4f",
                                            tab.getEvidenceManager().getEvidenceCasesCompilationState(evidenceCase),
                                            boxOfA.getVisualState(a.getStateIndex("yes"))
                                                  .getStateValue(evidenceCase)).replace(',', '.'));
                }
            } catch (Exception e) {
                throw new IllegalStateException(e);
            } finally {
                mainPanel.forceClose(tab);
            }
        });

        // P(A = yes) without findings, given B = no and given B = yes
        assertEquals(List.of("true 0.2000", "true 0.0769", "true 0.6364"), shown);
    }
}
