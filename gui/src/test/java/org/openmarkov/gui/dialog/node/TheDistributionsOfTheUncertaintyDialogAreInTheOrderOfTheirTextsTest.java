/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.node;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.testTags.TestSpeed;

import javax.swing.DefaultCellEditor;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JTable;
import javax.swing.ListCellRenderer;
import javax.swing.SwingUtilities;
import javax.swing.table.TableCellEditor;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The list of distributions of the uncertainty dialog is in the alphabetical order of the texts it shows, like the
 * list of the node window.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The dialog needs a screen")
class TheDistributionsOfTheUncertaintyDialogAreInTheOrderOfTheirTextsTest {

    @Test
    void theListIsInTheOrderOfItsTexts() throws Exception {
        List<String> texts = new ArrayList<>();
        SwingUtilities.invokeAndWait(() -> {
            JFrame owner = new JFrame();
            try {
                TablePotential potential = new TablePotential(List.of(new Variable("X", "a", "b", "c")),
                                                              PotentialRole.CONDITIONAL_PROBABILITY);
                UncertainValuesDialog dialog = new UncertainValuesDialog(owner, new EvidenceCase(), potential);
                texts.addAll(textsOfTheListOfDistributions(dialog));
                dialog.dispose();
            } catch (NonProjectablePotentialException e) {
                throw new IllegalStateException(e);
            } finally {
                owner.dispose();
            }
        });

        assertThat(texts).hasSizeGreaterThan(1).isSorted();
    }

    /** The texts that the list of distributions of {@code dialog} shows, in its order. */
    private static List<String> textsOfTheListOfDistributions(UncertainValuesDialog dialog) {
        JTable table = table(dialog);
        assertThat(table).as("the table of the dialog").isNotNull();
        for (int column = 0; column < table.getColumnCount(); column++) {
            TableCellEditor editor = table.getColumnModel().getColumn(column).getCellEditor();
            if (editor instanceof DefaultCellEditor cellEditor && cellEditor.getComponent() instanceof JComboBox<?> list) {
                @SuppressWarnings("unchecked")
                ListCellRenderer<Object> renderer = (ListCellRenderer<Object>) list.getRenderer();
                List<String> texts = new ArrayList<>();
                for (int i = 0; i < list.getItemCount(); i++) {
                    Component item = renderer.getListCellRendererComponent(new JList<>(), list.getItemAt(i), i, false,
                                                                           false);
                    texts.add(((JLabel) item).getText());
                }
                return texts;
            }
        }
        throw new AssertionError("The table of the dialog has no list of distributions");
    }

    private static JTable table(Container container) {
        for (Component child : container.getComponents()) {
            if (child instanceof JTable table) {
                return table;
            }
            if (child instanceof Container inner && table(inner) instanceof JTable table) {
                return table;
            }
        }
        return null;
    }
}
