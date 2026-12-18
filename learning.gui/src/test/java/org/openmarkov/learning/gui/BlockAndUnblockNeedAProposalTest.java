/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.gui;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.junit.jupiter.api.io.TempDir;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;
import org.openmarkov.learning.gui.interactive.BlockedEditDialog;
import org.openmarkov.learning.gui.interactive.EditProposalTable;
import org.openmarkov.learning.gui.interactive.InteractiveLearningDialog;

import javax.swing.JButton;
import javax.swing.SwingUtilities;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.openmarkov.learning.gui.LearningInTheWindow.button;
import static org.openmarkov.learning.gui.LearningInTheWindow.close;
import static org.openmarkov.learning.gui.LearningInTheWindow.field;
import static org.openmarkov.learning.gui.LearningInTheWindow.interactiveDialog;
import static org.openmarkov.learning.gui.LearningInTheWindow.startLearning;

/**
 * In the interactive learning, «Block edit» is off when no proposal is left, and «Unblock edit» is off when no proposal
 * is blocked; with a proposal, each of them is on.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The learning window needs a screen")
class BlockAndUnblockNeedAProposalTest {
    private static boolean ignoreStorage;
    private static boolean mainWindowShown;
    private static File dataset;

    @BeforeAll static void prepare(@TempDir Path folder) throws Exception {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
        mainWindowShown = MainGUI.INSTANCE.isVisible();
        dataset = LearningInTheWindow.prepare(folder);
    }

    @AfterAll static void restore() throws Exception {
        UserPreference.IGNORE_STORAGE = ignoreStorage;
        SwingUtilities.invokeAndWait(() -> MainGUI.INSTANCE.setVisible(mainWindowShown));
    }

    @Test void theButtonsFollowTheirTables() throws Exception {
        AtomicReference<List<String>> states = new AtomicReference<>(new ArrayList<>());
        SwingUtilities.invokeAndWait(() -> {
            NetworkEditorPanel tab = startLearning(dataset, false);
            InteractiveLearningDialog dialog = interactiveDialog();
            EditProposalTable table = (EditProposalTable) field(dialog, "editionsTable");
            BlockedEditDialog blockedDialog = (BlockedEditDialog) field(dialog, "blockedEditDialog");
            JButton block = button(dialog, "btnBlockEdit");
            JButton unblock = (JButton) field(blockedDialog, "btnUnblockEdit");
            EditProposalTable blocked = (EditProposalTable) field(blockedDialog, "editionsTable");
            states.get().add("at the start: block " + block.isEnabled() + ", unblock " + unblock.isEnabled());
            block.doClick();
            states.get().add("one blocked: block " + block.isEnabled() + ", unblock " + unblock.isEnabled()
                             + ", " + blocked.getRowCount() + " blocked");
            unblock.doClick();
            states.get().add("unblocked: unblock " + unblock.isEnabled() + ", " + blocked.getRowCount()
                             + " blocked, selected " + blocked.getSelectedEditProposal());
            JButton apply = button(dialog, "btnEdit");
            while (apply.isEnabled() && table.getRowCount() > 0) {
                apply.doClick();
            }
            states.get().add("no proposal left: block " + block.isEnabled() + ", selected " + table.getSelectedEdit());
            close(tab);
        });
        assertEquals(List.of("at the start: block true, unblock false",
                             "one blocked: block true, unblock true, 1 blocked",
                             "unblocked: unblock false, 0 blocked, selected null",
                             "no proposal left: block false, selected null"), states.get());
    }
}
