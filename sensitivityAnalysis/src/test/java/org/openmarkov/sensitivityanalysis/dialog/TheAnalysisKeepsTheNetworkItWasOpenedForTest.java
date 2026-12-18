/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.sensitivityanalysis.dialog;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.MainPanel;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import javax.swing.SwingUtilities;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * The dialog of the sensitivity analysis does not block the main window. When another network comes to the front, or
 * its own network is closed, the analysis keeps the network it was opened for and reads the findings of that one.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The main window needs a screen")
class TheAnalysisKeepsTheNetworkItWasOpenedForTest {

    private boolean ignoreStorage;

    private NetworkEditorPanel analysed;

    private NetworkEditorPanel other;

    private SensitivityAnalysisController controller;

    private static ProbNet network() throws Exception {
        return new PGMXReader().read(Objects.requireNonNull(
                TheAnalysisKeepsTheNetworkItWasOpenedForTest.class.getResource("/ID-one-chance-sa.pgmx"))).probNet();
    }

    private static Finding findingOnDisease(NetworkEditorPanel tab) throws Exception {
        Variable disease = tab.getProbNet().getVariable("Disease");
        return new Finding(disease, disease.getStates()[0]);
    }

    private static EvidenceCase evidenceOf(NetworkEditorPanel tab) {
        return tab.getEditorPanel().getEvidenceManager().getPreResolutionEvidence();
    }

    /** Opens the network to analyse, starts its analysis and then opens another network, which stays in front. */
    @BeforeEach void openTwoNetworks() throws Exception {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
        ProbNet first = network();
        ProbNet second = network();
        SwingUtilities.invokeAndWait(() -> {
            MainPanel mainPanel = MainGUI.INSTANCE.mainPanel;
            analysed = mainPanel.getMainPanelListenerAssistant().createNewFrame(first);
            controller = new SensitivityAnalysisController(MainGUI.INSTANCE, analysed);
            other = mainPanel.getMainPanelListenerAssistant().createNewFrame(second);
        });
    }

    @AfterEach void closeTheNetworks() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MainGUI.INSTANCE.mainPanel.forceClose(analysed);
            MainGUI.INSTANCE.mainPanel.forceClose(other);
        });
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    @Test void theFindingsOfTheNetworkInFrontAreNotTaken() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                evidenceOf(other).addFinding(findingOnDisease(other));
            } catch (Exception failure) {
                throw new IllegalStateException(failure);
            }
            assertSame(other, MainPanel.getCurrentNetworkEditorPanel(), "the other network is in front");

            controller.readPreResolutionEvidenceFromNetwork();
        });

        assertSame(analysed.getProbNet(), controller.getProbNet());
        assertEquals(List.of(), controller.getPreResolutionEvidence().getFindings());
    }

    @Test void theFindingsOfItsNetworkAreReadWithAnotherNetworkInFront() throws Exception {
        Finding[] finding = new Finding[1];
        SwingUtilities.invokeAndWait(() -> {
            try {
                finding[0] = findingOnDisease(analysed);
                evidenceOf(analysed).addFinding(finding[0]);
            } catch (Exception failure) {
                throw new IllegalStateException(failure);
            }

            controller.readPreResolutionEvidenceFromNetwork();
        });

        assertEquals(List.of(finding[0]), controller.getPreResolutionEvidence().getFindings());
    }

    @Test void theFindingsAreReadAfterClosingEveryNetwork() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MainGUI.INSTANCE.mainPanel.forceClose(analysed);
            MainGUI.INSTANCE.mainPanel.forceClose(other);

            controller.readPreResolutionEvidenceFromNetwork();
        });

        assertEquals(List.of(), controller.getPreResolutionEvidence().getFindings());
    }
}
