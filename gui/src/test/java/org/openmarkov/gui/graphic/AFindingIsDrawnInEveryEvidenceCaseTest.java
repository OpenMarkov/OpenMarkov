/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.graphic;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.GUIColors;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.MainPanel;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import javax.swing.SwingUtilities;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Without propagation, an open node with a finding fills the bar of the state of the finding, and only that one, in
 * any of the evidence cases, also after its box has been made again for all of them. A numeric node fills its bar up to
 * the value of the finding.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The editor needs a screen")
class AFindingIsDrawnInEveryEvidenceCaseTest {

    private static boolean ignoreStorage;

    private final Variable smoker = new Variable("Smoker", "yes", "no");
    private final Variable age = new Variable("Age", true, 0, 100, true, 1);
    private NetworkEditorPanel tab;

    @BeforeAll static void leaveThePreferencesAlone() {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
    }

    @AfterAll static void restoreThePreferences() {
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    @Test void theBarOfTheStateOfTheFindingIsFilledInItsCase() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
            net.setName("findings");
            net.addNode(smoker, NodeType.CHANCE);
            net.addNode(age, NodeType.CHANCE);
            MainPanel mainPanel = MainGUI.INSTANCE.mainPanel;
            tab = mainPanel.getMainPanelListenerAssistant().createNewFrame(net);
            try {
                tab.setWorkingMode(NetworkEditorPanel.WorkingMode.INFERENCE);
                tab.setAutomaticPropagation(false);
                find(new Finding(smoker, 0));
                assertEquals(List.of(100, 0), filledPartOfTheBarsOf(smoker));
                assertEquals(List.of(0), filledPartOfTheBarsOf(age));

                tab.createNewEvidenceCase();
                find(new Finding(smoker, 1));
                find(new Finding(age, 25.0));
                nodeOf(smoker).updateNumCases(2);
                tab.updateAllVisualStates("", 1);
                assertEquals(List.of(0, 100), filledPartOfTheBarsOf(smoker));
                assertEquals(List.of(25), filledPartOfTheBarsOf(age));

                tab.getEvidenceManager().goToFirstEvidenceCase();
                assertEquals(List.of(100, 0), filledPartOfTheBarsOf(smoker));
                assertEquals(List.of(0), filledPartOfTheBarsOf(age));
            } catch (Exception failure) {
                throw new IllegalStateException(failure);
            } finally {
                mainPanel.forceClose(tab);
            }
        });
    }

    private void find(Finding finding) throws Exception {
        tab.getEvidenceManager().setNewFinding(nodeOf(finding.getVariable()), null, finding, false);
    }

    private VisualNode nodeOf(Variable variable) {
        return tab.getVisualNetwork().getVisualNodeOf(tab.getProbNet().getNode(variable));
    }

    /** The percentage of the bar of each state that has the colour of the current case, in multiples of five. */
    private List<Integer> filledPartOfTheBarsOf(Variable variable) {
        VisualNode node = nodeOf(variable);
        node.setExpanded(true);
        InnerBox box = node.getInnerBox();
        BufferedImage image = new BufferedImage(1200, 900, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        node.paint(graphics);
        Rectangle2D onTheScreen = node.getInnerBoxBounds(graphics);
        List<Rectangle2D> rows = IntStream.range(0, box.getNumStates())
                                          .mapToObj(state -> stateOf(box, state).getShape(graphics).getBounds2D()).toList();
        graphics.dispose();
        int colour = GUIColors.Inference.EVIDENCE_CASES_COLORS.get(tab.getEvidenceManager().getCurrentCase())
                                                              .background().getColor().getRGB();
        int left = (int) Math.round(onTheScreen.getX() + box.getBarX());
        return rows.stream().map(row -> {
            int longest = 0;
            for (int y = (int) (onTheScreen.getY() + row.getMinY()); y < onTheScreen.getY() + row.getMaxY(); y++) {
                int length = 0;
                while (length < box.getBarFullLength() && image.getRGB(left + length, y) == colour) {
                    length++;
                }
                longest = Math.max(longest, length);
            }
            return (int) Math.round(longest / box.getBarFullLength() * 20) * 5;
        }).toList();
    }

    private static VisualState stateOf(InnerBox box, int state) {
        return box instanceof FSVariableBox states ? states.getVisualState(state) : ((NumericVariableBox) box).getVisualState();
    }
}
