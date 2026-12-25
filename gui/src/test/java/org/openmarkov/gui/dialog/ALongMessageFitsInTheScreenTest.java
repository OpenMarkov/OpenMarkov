/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.java.swing.ComponentUtilities;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JTextArea;
import java.awt.Component;
import java.awt.Container;
import java.awt.Toolkit;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The window of an error breaks the long lines of its message between words, and shows the whole message.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The width of the screen is needed")
class ALongMessageFitsInTheScreenTest {

    @Test void aLongLineIsBroken() {
        String message = "node of the network ".repeat(50).trim();

        JOptionPane pane = ExceptionDialog.paneThatFitsInTheScreen(message);

        assertTrue(pane.getPreferredSize().width < Toolkit.getDefaultToolkit().getScreenSize().width);
        assertTrue(lines(pane).size() > 1);
        assertEquals(message, String.join(" ", lines(pane)).replaceAll(" +", " "));
    }

    @Test void theShortLinesStayAsTheyAre() {
        assertEquals(List.of("These nodes have no relation:", "- Smoker", "- Bronchitis"),
                     lines(ExceptionDialog.paneThatFitsInTheScreen(
                             "These nodes have no relation:\n- Smoker\n- Bronchitis")));
    }

    @Test void aMessageHigherThanTheScreenScrolls() {
        String message = "- a node of the network\n".repeat(500).trim();

        JOptionPane pane = ExceptionDialog.paneThatFitsInTheScreen(message);

        assertTrue(pane.getPreferredSize().height < Toolkit.getDefaultToolkit().getScreenSize().height);
        assertEquals(message, ComponentUtilities.findComponent(pane, JTextArea.class, _ -> true).getText());
    }

    private static List<String> lines(Container container) {
        List<String> lines = new ArrayList<>();
        for (Component child : container.getComponents()) {
            if (child instanceof JLabel label && label.getText() != null && !label.getText().isBlank()) {
                lines.add(label.getText().trim());
            } else if (child instanceof Container inner) {
                lines.addAll(lines(inner));
            }
        }
        return lines;
    }
}
