/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.network;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.model.network.NetworkCurrency;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.component.OMJTable;

import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In the table of the decision criteria of a network, a name that the network refuses, because it is empty or another
 * criterion has it, is told once and the cell gets back the old name; the unit written then in that row is the unit
 * of the criterion of the row.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ACriterionKeepsItsNameWhenTheNewOneIsRefusedTest {

    private static final int NAME = 0;
    private static final int UNIT = 1;
    private static final int EFFECTIVENESS = 1;

    private ProbNet net;
    private WatchedPanel panel;

    private static class WatchedPanel extends DecisionCriteriaTablePanel {
        private final List<String> warnings = new ArrayList<>();

        private WatchedPanel(ProbNet net) {
            super(new String[]{ "ID", "Name", "Unit" }, net, null);
            setDataFromCriteria(net.getDecisionCriteria());
        }

        /** As the dialog of the warning, takes the focus from the cell, which writes its text again. */
        @Override protected void warnCriterionRenameRejected(String reason) {
            warnings.add(reason);
            shown().stopCellEditing();
        }

        /** The part of the table that shows the names and the units. */
        private OMJTable shown() {
            return (OMJTable) valuesTable.getViewport().getView();
        }
    }

    @BeforeEach void costInEurosAndEffectivenessInQalys() throws Exception {
        net = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        new NetworkCurrency("EUR", "€").giveToANewNetwork(net);
        SwingUtilities.invokeAndWait(() -> panel = new WatchedPanel(net));
    }

    /** Writes in the editor of the cell and leaves it, as the user does. */
    private void type(int row, int column, String text) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JTable table = panel.shown();
            assertTrue(table.editCellAt(row, column));
            ((JTextComponent) table.getEditorComponent()).setText(text);
            table.getCellEditor().stopCellEditing();
        });
    }

    private List<String> criteria() {
        return net.getDecisionCriteria().stream()
                  .map(criterion -> criterion.getCriterionName() + " " + criterion.getCriterionUnit()).toList();
    }

    private List<Object> rowOfTheEffectiveness() {
        return List.of(panel.shown().getValueAt(EFFECTIVENESS, NAME), panel.shown().getValueAt(EFFECTIVENESS, UNIT));
    }

    @ParameterizedTest @ValueSource(strings = { "Cost", "cost", "" })
    void theCellGetsBackTheOldNameAndTheUnitIsThatOfItsRow(String refused) throws Exception {
        type(EFFECTIVENESS, NAME, refused);

        assertFalse(panel.shown().isEditing());
        assertEquals(1, panel.warnings.size(), panel.warnings.toString());
        assertEquals(List.of("Effectiveness", "QALY"), rowOfTheEffectiveness());
        assertEquals("Effectiveness", panel.getValuesTable().getModel().getValueAt(EFFECTIVENESS, NAME + 1));
        assertEquals(List.of("Cost €", "Effectiveness QALY"), criteria());

        type(EFFECTIVENESS, UNIT, "years");

        assertEquals(List.of("Cost €", "Effectiveness years"), criteria());
    }

    @Test void aNameThatNoCriterionHasIsTaken() throws Exception {
        type(EFFECTIVENESS, NAME, "Benefit");
        type(EFFECTIVENESS, UNIT, "years");

        assertEquals(List.of(), panel.warnings);
        assertEquals(List.of("Benefit", "years"), rowOfTheEffectiveness());
        assertEquals(List.of("Cost €", "Benefit years"), criteria());
    }
}
