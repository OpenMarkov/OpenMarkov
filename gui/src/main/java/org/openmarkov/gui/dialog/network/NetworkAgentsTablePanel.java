/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.network;

import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.StateAction;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.StringWithProperties;
import org.openmarkov.core.action.core.NetworkAgentEdit;
import org.openmarkov.gui.exception.AlreadyExistingAgentException;

import javax.swing.JOptionPane;
import javax.swing.event.TableModelEvent;
import javax.swing.table.TableModel;
import java.awt.event.ActionEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Table panel for editing the list of agents defined in a network, supporting
 * add, remove, rename, and reorder operations. Each change is applied to the network at once, as an edit.
 */
@SuppressWarnings("serial") public class NetworkAgentsTablePanel extends AdvancedPropertiesTablePanel {
    
    private final ProbNet probNet;
    /**
     * Each time an agent has been edited the corresponding edit is stored
     */
    private final ArrayList<PNEdit> edits = new ArrayList<PNEdit>();
    
    public NetworkAgentsTablePanel(String[] newColumns, ProbNet probNet) {
        super(newColumns, new Object[0][0], "a");
        this.probNet = probNet;
    }
    
    /**
     * Renames the agent of the edited row with the name typed in the table. When another agent already has that name,
     * the user is told and the cell gets back the old one.
     */
    @Override public void tableChanged(TableModelEvent tableEvent) {
        if (tableEvent.getType() == TableModelEvent.UPDATE && !restoringName) {
            int column = tableEvent.getColumn();
            int row = tableEvent.getLastRow();
            if (column == -1 || row == -1) {
                return;
            }
            
            String originalAgentName = probNet.getAgents().get(row).string;
            String newName = (String) ((TableModel) tableEvent.getSource()).getValueAt(row, column);
            var agentsNames = new HashSet<>(probNet.getAgents()
                                                   .stream()
                                                   .map(StringWithProperties::getString)
                                                   .collect(Collectors.toSet()));
            agentsNames.remove(originalAgentName);
            if (agentsNames.contains(newName)) {
                // The cell loses the focus with the warning, and then writes what it has again
                warnAgentRenameRejected(new AlreadyExistingAgentException(newName).getExceptionMessage());
                restoreName(originalAgentName, row, column);
                return;
            }
            Object[][] dataTable = agentsArray();
            NetworkAgentEdit networkAgentEdit =
                    new NetworkAgentEdit(probNet, StateAction.RENAME, originalAgentName, dataTable);
            try {
                networkAgentEdit.executeEdit();
                edits.add(networkAgentEdit);
            } catch (DoEditException e) {
                throw new UnrecoverableException(e);
            }
            setDataFromAdvancedProperties(probNet.getAgents());
            try {
                valuesTable.setRowSelectionInterval(row, row);
            } catch (IllegalArgumentException _) {
            
            }
        }
    }
    
    /** Tells the user that the new name of an agent was refused, and why. Tests override it to silence the dialog. */
    protected void warnAgentRenameRejected(String reason) {
        JOptionPane.showMessageDialog(this, reason, stringDatabase.getString("AgentNotRenamed.Title"),
                                      JOptionPane.WARNING_MESSAGE);
    }
    
    private Object[][] agentsArray() {
        List<Object[]> arr = new ArrayList<>();
        for (var row : valuesTable.getModel().getDataVector()) {
            arr.add(new Object[]{row.get(1)});
        }
        return arr.stream().toArray(Object[][]::new);
    }
    
    /** Adds an agent named {@code Agent n}, with the smallest number {@code n} that no agent has, and selects it. */
    @Override protected void actionPerformedAddValue(ActionEvent e) throws DoEditException {
        var existingAgents = probNet.getAgents().stream().map(agent -> agent.string).collect(Collectors.toSet());
        int prependedIndex = 1;
        while (existingAgents.contains("Agent " + prependedIndex)) {
            prependedIndex++;
        }
        String option = "Agent " + prependedIndex;
        
        int newIndex = valuesTable.getRowCount();
        
        NetworkAgentEdit networkAgentEdit = new NetworkAgentEdit(probNet, StateAction.ADD, option, null);
        //doEdit
        networkAgentEdit.executeEdit();
        edits.add(networkAgentEdit);
        
        setDataFromAdvancedProperties(probNet.getAgents());
        valuesTable.setRowSelectionInterval(newIndex, newIndex);
    }
    
    @Override protected void actionPerformedRemoveValue(ActionEvent e) throws DoEditException {
        int selectedRow = valuesTable.getSelectedRow();
        String agentName = (String) valuesTable.getValueAt(selectedRow, 1, e.getSource());
        NetworkAgentEdit networkAgentEdit = new NetworkAgentEdit(probNet, StateAction.REMOVE, agentName, null);
        networkAgentEdit.executeEdit();
        edits.add(networkAgentEdit);
        //StringsWithProperties agents = probNet.getAgents();
        setDataFromAdvancedProperties(probNet.getAgents());
        // The neighbour is selected; there is none when the last agent is removed
        int neighbour = Math.min(selectedRow, valuesTable.getRowCount() - 1);
        if (neighbour >= 0) {
            valuesTable.setRowSelectionInterval(neighbour, neighbour);
        }
    }

    /** A network may have no agents, as most have none. */
    @Override protected int minimumRowCount() {
        return 0;
    }
    
    
    public static <T> void swap(T[] arr, int index1, int index2) {
        T temp = arr[index1];
        arr[index1] = arr[index2];
        arr[index2] = temp;
    }
    
    @Override protected void actionPerformedUpValue(ActionEvent e) throws DoEditException {
        int selectedRow = valuesTable.getSelectedRow();
        var agents = agentsArray();
        swap(agents, selectedRow, selectedRow - 1);
        
        NetworkAgentEdit networkAgentEdit = new NetworkAgentEdit(probNet, StateAction.UP, "", agents);
        networkAgentEdit.executeEdit();
        edits.add(networkAgentEdit);
        setDataFromAdvancedProperties(probNet.getAgents());
        valuesTable.setRowSelectionInterval(selectedRow - 1, selectedRow - 1);
    }
    
    @Override protected void actionPerformedDownValue(ActionEvent e) throws DoEditException {
        int selectedRow = valuesTable.getSelectedRow();
        var agents = agentsArray();
        swap(agents, selectedRow, selectedRow + 1);
        
        NetworkAgentEdit networkAgentEdit = new NetworkAgentEdit(probNet, StateAction.DOWN, "", agents);
        networkAgentEdit.executeEdit();
        edits.add(networkAgentEdit);
        setDataFromAdvancedProperties(probNet.getAgents());
        valuesTable.setRowSelectionInterval(selectedRow + 1, selectedRow + 1);
    }
    
}
