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
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.StringWithProperties;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.DECPOMDPType;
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
 * In the table of the agents of a network, the name of another agent is refused, which is told once, and the cell gets
 * back the old name; the next change of name is that of the agent of its row.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AnAgentKeepsItsNameWhenTheNewOneIsTakenTest {

    private ProbNet net;
    private Variable decisionOfThePatient;
    private WatchedPanel panel;

    private static class WatchedPanel extends NetworkAgentsTablePanel {
        private final List<String> warnings = new ArrayList<>();

        private WatchedPanel(ProbNet net) {
            super(new String[]{ "Key", "Agents" }, net);
            setDataFromAdvancedProperties(net.getAgents());
        }

        /** As the dialog of the warning, takes the focus from the cell, which writes its text again. */
        @Override protected void warnAgentRenameRejected(String reason) {
            warnings.add(reason);
            shown().stopCellEditing();
        }

        /** The part of the table that shows the names. */
        private OMJTable shown() {
            return (OMJTable) valuesTable.getViewport().getView();
        }
    }

    @BeforeEach void aDoctorAndAPatientWhoDecides() throws Exception {
        net = new ProbNet(DECPOMDPType.getUniqueInstance());
        StringWithProperties patient = new StringWithProperties("Patient");
        net.setAgents(new ArrayList<>(List.of(new StringWithProperties("Doctor"), patient)));
        decisionOfThePatient = new Variable("D", "no", "yes");
        decisionOfThePatient.setTimeSlice(0);
        decisionOfThePatient.setAgent(patient);
        net.addNode(decisionOfThePatient, NodeType.DECISION);
        SwingUtilities.invokeAndWait(() -> panel = new WatchedPanel(net));
    }

    /** Writes in the editor of the cell and leaves it, as the user does. */
    private void type(int row, String text) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JTable table = panel.shown();
            assertTrue(table.editCellAt(row, 0));
            ((JTextComponent) table.getEditorComponent()).setText(text);
            table.getCellEditor().stopCellEditing();
        });
    }

    private List<String> agents() {
        return net.getAgents().stream().map(StringWithProperties::getString).toList();
    }

    private List<Object> shownNames() {
        return List.of(panel.shown().getValueAt(0, 0), panel.shown().getValueAt(1, 0));
    }

    @Test void theCellGetsBackTheOldNameAndTheNextChangeIsThatOfItsRow() throws Exception {
        type(1, "Doctor");

        assertFalse(panel.shown().isEditing());
        assertEquals(List.of("There already is an agent by name Doctor."), panel.warnings);
        assertEquals(List.of("Doctor", "Patient"), shownNames());
        assertEquals(List.of("Doctor", "Patient"), agents());

        type(0, "Nurse");

        assertEquals(List.of("Nurse", "Patient"), shownNames());
        assertEquals(List.of("Nurse", "Patient"), agents());
        assertEquals("Patient", decisionOfThePatient.getAgent().getString());
    }

    @Test void aNameThatNoAgentHasIsTaken() throws Exception {
        type(1, "Relative");

        assertEquals(List.of(), panel.warnings);
        assertEquals(List.of("Doctor", "Relative"), agents());
        assertEquals("Relative", decisionOfThePatient.getAgent().getString());
    }
}
