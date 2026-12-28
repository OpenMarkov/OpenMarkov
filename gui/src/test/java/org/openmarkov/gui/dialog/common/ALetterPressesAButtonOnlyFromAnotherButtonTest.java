/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.common;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.testTags.TestSpeed;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.KeyboardFocusManager;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In a dialog, the first letter of a button presses it when the focus is on a button. On a cell of a table the letter
 * is written in the cell and the dialog stays open; with Alt it presses the button from there too. A question, which
 * has only buttons, is answered with the letter as soon as it opens.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The focus needs a screen")
class ALetterPressesAButtonOnlyFromAnotherButtonTest {

    private enum Answer implements OptionDialog.ToOptionsDialog {
        YES, NO;

        @Override public String buttonText() {
            return this == YES ? "Yes" : "No";
        }
    }

    private JDialog dialog;

    @AfterEach void closeTheDialog() throws Exception {
        SwingUtilities.invokeAndWait(() -> dialog.dispose());
    }

    @Test void onACellOfATableTheLetterIsWritten() throws Exception {
        for (char letter : new char[]{'o', 'c'}) {
            JTable table = showDialogWithATable();

            type(table, letter, 0);

            SwingUtilities.invokeAndWait(() -> {
                assertTrue(dialog.isVisible(), "«" + letter + "» has closed the dialog");
                assertTrue(table.isEditing());
                table.getCellEditor().stopCellEditing();
                assertEquals("yes" + letter, table.getValueAt(0, 0));
                dialog.dispose();
            });
        }
    }

    @Test void withAltTheLetterPressesTheButtonFromATable() throws Exception {
        JTable table = showDialogWithATable();

        type(table, 'c', InputEvent.ALT_DOWN_MASK);

        SwingUtilities.invokeAndWait(() -> {
            assertFalse(dialog.isVisible());
            assertEquals(OkCancelDialog.ChosenOption.Cancel, ((OkCancelDialog) dialog).getSelectedOption());
        });
    }

    @Test void fromAButtonTheLetterPressesAnother() throws Exception {
        showDialogWithATable();
        JButton ok = ((OkCancelDialog) dialog).getOKButton();
        giveTheFocusTo(ok);

        type(ok, 'c', 0);

        SwingUtilities.invokeAndWait(() -> {
            assertFalse(dialog.isVisible());
            assertEquals(OkCancelDialog.ChosenOption.Cancel, ((OkCancelDialog) dialog).getSelectedOption());
        });
    }

    @Test void aQuestionIsAnsweredWithTheLetter() throws Exception {
        SwingUtilities.invokeAndWait(() -> dialog = new OptionDialog<>(null, "Question", "Go on?", Answer.class));
        Answer[] answer = new Answer[1];
        @SuppressWarnings("unchecked") OptionDialog<Answer> question = (OptionDialog<Answer>) dialog;
        SwingUtilities.invokeLater(() -> answer[0] = question.request());
        waitUntil(() -> focusOwner() instanceof JButton && SwingUtilities.getWindowAncestor(focusOwner()) == dialog);

        type(focusOwner(), 'n', 0);

        waitUntil(() -> answer[0] != null);
        assertEquals(Answer.NO, answer[0]);
    }

    /** Shows a dialog whose content is a table with one cell, selected and with the focus, that is not being edited. */
    private JTable showDialogWithATable() throws Exception {
        JTable table = new JTable(new Object[][]{{"yes"}}, new Object[]{"State"});
        SwingUtilities.invokeAndWait(() -> {
            OkCancelDialog withTable = new OkCancelDialog(null);
            withTable.getComponentsPanel().add(table);
            withTable.pack();
            withTable.setModal(false);
            withTable.setVisible(true);
            dialog = withTable;
            table.changeSelection(0, 0, false, false);
        });
        giveTheFocusTo(table);
        return table;
    }

    private static void giveTheFocusTo(Component component) throws Exception {
        SwingUtilities.invokeAndWait(component::requestFocus);
        waitUntil(component::isFocusOwner);
    }

    /** Presses, types and releases the key of a letter on a component. */
    private static void type(Component target, char letter, int modifiers) throws Exception {
        int key = KeyEvent.getExtendedKeyCodeForChar(letter);
        SwingUtilities.invokeAndWait(() -> {
            long now = System.currentTimeMillis();
            target.dispatchEvent(new KeyEvent(target, KeyEvent.KEY_PRESSED, now, modifiers, key, letter));
            target.dispatchEvent(new KeyEvent(target, KeyEvent.KEY_TYPED, now, modifiers, KeyEvent.VK_UNDEFINED, letter));
            target.dispatchEvent(new KeyEvent(target, KeyEvent.KEY_RELEASED, now, modifiers, key, letter));
        });
    }

    private static Component focusOwner() {
        return KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
    }

    private static void waitUntil(BooleanSupplier condition) throws InterruptedException {
        for (long end = System.currentTimeMillis() + 10_000; !condition.getAsBoolean(); Thread.sleep(20)) {
            assertTrue(System.currentTimeMillis() < end, "it has not happened in ten seconds");
        }
    }
}
