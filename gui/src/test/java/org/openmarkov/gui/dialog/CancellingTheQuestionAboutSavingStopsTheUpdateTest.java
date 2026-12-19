/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.action.core.AddNodeEdit;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.Point2D;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.dialog.common.OptionDialog;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.MainPanel;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;
import org.openmarkov.java.swing.ComponentUtilities;

import javax.swing.JButton;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Window;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks that an update that the user accepted does not go on when the user then cancels the question about saving a
 * network with unsaved changes.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The main window needs a screen")
class CancellingTheQuestionAboutSavingStopsTheUpdateTest {
    
    @Test @Timeout(value = 1, unit = TimeUnit.MINUTES)
    void yesToTheUpdateAndCancelToSaving() throws Exception {
        boolean ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
        MainPanel mainPanel = MainGUI.INSTANCE.mainPanel;
        NetworkEditorPanel[] tab = new NetworkEditorPanel[1];
        Deque<String> answers = new ArrayDeque<>(List.of("Yes", "Cancel"));
        Timer answering = new Timer(50, _ -> answer(answers));
        AtomicBoolean goesOn = new AtomicBoolean(true);
        try {
            SwingUtilities.invokeAndWait(() -> {
                mainPanel.getNetworkEditors().forEach(mainPanel::forceClose);
                ProbNet net = network();
                tab[0] = mainPanel.getMainPanelListenerAssistant().createNewFrame(net);
                try {
                    new AddNodeEdit(net, new Variable("B", "b0", "b1"), NodeType.CHANCE,
                                    new Point2D.Double(60, 60)).executeEdit();
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
                answering.start();
                goesOn.set(UpdateHandler.theUserAcceptsTheUpdate());
            });
            
            assertTrue(tab[0].getModified(), "the network has unsaved changes");
            assertTrue(answers.isEmpty(), "both questions were asked");
            assertFalse(goesOn.get(), "the update goes on");
        } finally {
            answering.stop();
            SwingUtilities.invokeAndWait(() -> {
                if (tab[0] != null) {
                    mainPanel.forceClose(tab[0]);
                }
            });
            UserPreference.IGNORE_STORAGE = ignoreStorage;
        }
    }
    
    /** Presses, in the question that is showing, the button of the next answer; with no answer left, closes it. */
    private static void answer(Deque<String> answers) {
        for (Window window : Window.getWindows()) {
            if (window instanceof OptionDialog<?> question && question.isShowing()) {
                String text = answers.poll();
                if (text == null) {
                    question.dispose();
                    return;
                }
                // The text of a button is HTML that underlines its first letter
                ComponentUtilities.findComponents(question, JButton.class, button -> text.equals(
                        button.getText().replaceAll("<[^>]*>", ""))).findFirst().orElseThrow().doClick();
                return;
            }
        }
    }
    
    private static ProbNet network() {
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        net.setName("unsaved");
        Variable a = new Variable("A", "a0", "a1");
        net.addNode(a, NodeType.CHANCE);
        net.addPotential(new TablePotential(List.of(a), PotentialRole.CONDITIONAL_PROBABILITY));
        return net;
    }
}
