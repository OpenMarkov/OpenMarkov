/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.common;

import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.linkEdits.AddLinkEdit;
import org.openmarkov.core.action.base.linkEdits.RemoveLinkEdit;
import org.openmarkov.core.developmentStaticAnalysis.ToCheck;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.gui.exception.ThereIsNoNodeInDataException;
import org.openmarkov.java.swing.ComponentUtilities;

import javax.swing.event.ListSelectionEvent;
import java.awt.event.ActionEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * Key table that lists the parents of a node and lets the user add and remove parents. Each change adds or removes
 * the link in the network at once. The table has the following features:
 * <ul>
 * <li>Its elements aren't modifiable.</li>
 * <li>New parents are chosen among the nodes of the network that are not yet parents of the node and whose link to
 * it the constraints of the network admit.</li>
 * <li>A node can be added only once.</li>
 * <li>The first column is treated as the rest of columns.</li>
 * <li>The information of a row (except the first column) can't be taken up or
 * down.</li>
 * <li>The rows can be removed.</li>
 * </ul>
 *
 * @author jmendoza
 * @author jlgozalo
 * @version 1.0 jlgozalo - change class modifier to public
 */
public class PrefixedDataTablePanel extends KeyTablePanel {
    
    /**
     * Static field for serializable class.
     */
    private static final long serialVersionUID = 2127072068749928448L;
    final ArrayList<PNEdit> edits = new ArrayList<PNEdit>();
    /**
     * Prefixed data.
     */
    private final Object[][] prefixedData;
    /**
     * Array that contains the prefixed data that is not in the table.
     */
    private Object[][] absentData = null;
    /**
     * String that appears in the titlebar of the dialog box showed to add new
     * rows.
     */
    private final String titleToSelectRows;
    private final Node node;
    
    /**
     * Creates the table of the parents of {@code node}.
     *
     * @param newColumns           array of texts that appear in the header of the columns.
     * @param newData              content of the cells.
     * @param newPrefixedData      kept by the panel but not used: the nodes offered as new parents are taken from the
     *                             network.
     * @param newTitleToSelectRows title of the window where the user can select new rows.
     * @param firstColumnHidden    if true, the first column is not shown.
     */
    public PrefixedDataTablePanel(Node node, String[] newColumns, Object[][] newData, Object[][] newPrefixedData,
                                  String newTitleToSelectRows, boolean firstColumnHidden) {
        
        super(newColumns, new Object[0][0], false, false, false, true);
        this.node = node;
        prefixedData = newPrefixedData.clone();
        titleToSelectRows = newTitleToSelectRows;
        initialize();
        valuesTable.setFirstColumnHidden(firstColumnHidden);
        setData(newData);
    }
    
    private static Object[][] fillArrayWithNodes(List<Node> nodes) {
        
        int i;
        int l = nodes.size();
        Object[][] result = new Object[l][2];
        for (i = 0; i < l; i++) {
            result[i][0] = "p_" + i; //internal name for the parent
            result[i][1] = nodes.get(i).getName();
        }
        
        return result;
    }
    
    /**
     * Sets a new table model with new data.
     *
     * @param newData new data for the table.
     */
    @Override public void setData(Object[][] newData) {
        
        data = newData.clone();
        tableModel = null;
        valuesTable.setModel(getTableModel());
        absentData = absentPrefixedData();
        setEnabledAddValue(absentData.length != 0);
        
    }
    
    /** @return the names of the nodes offered as new parents */
    List<String> getOfferedNames() {
        List<String> names = new ArrayList<>();
        for (Object[] row : absentData) {
            names.add((String) row[1]);
        }
        return names;
    }
    
    /**
     * Invoked when the button 'add' is pressed: asks the user to choose new parents among the nodes offered, and adds a
     * link from each of them to the node.
     */
    @Override protected void actionPerformedAddValue(ActionEvent e) throws DoEditException, ThereIsNoNodeInDataException {
        Object[][] newData;
        int newIndex = valuesTable.getRowCount();
        if (absentData == null) {
            throw new ThereIsNoNodeInDataException();
        }
        newData = requestNewData();
        if (newData != null) {
            for (int i = 0; i < newData.length; i++) {
                String name = (String) newData[i][1];
                for (PNEdit edit : edits) {
                    if (((AddLinkEdit) edit).getNodeFrom().getName().equals(name)) {
                        edit.executeEdit();
                        tableModel.insertRow(newIndex + i, newData[i]);
                        edits.remove(edit);
                        break;
                    }
                    
                }
            }
            valuesTable.setRowSelectionInterval(newIndex, newIndex);
            absentData = absentPrefixedData();
            setEnabledAddValue(absentData.length != 0);
        }
        
    }
    
    /**
     * This method request the user to select one or more new elements to add.
     * The elements offered are the nodes that can become new parents of the node.
     *
     * @return the elements that the user has selected or null if he/she has
     * selected nothing.
     */
    private Object[][] requestNewData() {
        
        Object[][] possibleData = absentData;
        KeyListSelectionDialog dialog = new KeyListSelectionDialog(ComponentUtilities.getOwner(this), titleToSelectRows, possibleData, columns);
        
        return (dialog.requestSelectRows() == OkCancelDialog.ChosenOption.Ok) ? dialog.getSelectedRows() : null;
        
    }
    
    /**
     * Returns one row for each node of the network that is not the node or one of its parents and whose link to the
     * node the constraints of the network admit, and keeps in {@code edits} the edit that adds each of those links.
     *
     * @return the rows of the nodes that can become new parents: an internal key and the name of the node.
     */
    private Object[][] absentPrefixedData() {
        List<Node> allNodes = node.getProbNet().getNodes();
        List<Node> nodes = new ArrayList<Node>();
        edits.clear();
        
        for (Node otherNode : allNodes) {
            if (!node.getParents().contains(otherNode) && otherNode != node) {
                
                //LinkEdit linkEdit = new LinkEdit(node.getProbNet(),pNode.getName(), node.getName(), true, true);
                AddLinkEdit linkEdit = new AddLinkEdit(node.getProbNet(), otherNode.getVariable(), node.getVariable(),
                                                       true);
                // Only the parents that the rules of the network admit, which the edit itself is asked about; a
                // descendant, for example, would close a cycle (error 162)
                if (!linkEdit.constraintsWillBeMet()) {
                    continue;
                }
                @ToCheck(reasonKind = ToCheck.ReasonKind.PROBABLE_BUG, reasonDescription = "An edit is added without it being done")
                var check = false;
                edits.add(linkEdit);
                nodes.add(otherNode);
                
                
            }
            
        }
        return fillArrayWithNodes(nodes);
    }
    
    /**
     * Invoked when the button 'remove' is pressed: removes from the network the link from the parent of the selected
     * row to the node.
     */
    @Override
    protected void actionPerformedRemoveValue(ActionEvent e) throws DoEditException {
        int selectedRow = valuesTable.getSelectedRow();
        String name = (String) valuesTable.getValueAt(selectedRow, 1, e.getSource());
		/*LinkEdit linkEdit;
		linkEdit = new LinkEdit(node.getProbNet(), name,
				node.getName(), true, 
				false);*/
        ProbNet probNet = node.getProbNet();
        RemoveLinkEdit linkEdit;
        linkEdit = new RemoveLinkEdit(probNet, probNet.getVariable(name), node.getVariable(), true);
        ProbNet nodeProbNet = node.getProbNet();
        linkEdit.executeEdit();
        tableModel.removeRow(selectedRow);
        valuesTable.getRowCount();
        // Fixing issue #249
        // https://bitbucket.org/cisiad/org.openmarkov.issues/issue/249/removing-the-two-parents-of-a-node
        // No parent is selected after a removal
			/* if ((rowCount > 0) && (selectedRow >= rowCount)) {
				valuesTable.getSelectionModel().setSelectionInterval(
					selectedRow - 1, selectedRow - 1);
			}*/
        absentData = absentPrefixedData();
        setEnabledAddValue(true);
        // After deleting an item from the list,
        // the remove value button is disabled
        // till a new element is selected from the list
        setEnabledRemoveValue(false);
        
    }
    
    // ESCA-JAVA0025:
    
    /**
     * Does nothing: the parents cannot be reordered.
     */
    @Override protected void actionPerformedUpValue(ActionEvent e) {
    
    }
    
    // ESCA-JAVA0025:
    
    /**
     * Does nothing: the parents cannot be reordered.
     */
    @Override protected void actionPerformedDownValue(ActionEvent e) {
    
    }
    
    /**
     * Invoked when the row selection changes: the remove button is enabled when a row is selected, except that a
     * panel whose selection window does not have the title of the parents panel keeps it disabled while the table has
     * one or two rows.
     *
     * @param e selection event information.
     */
    /*
    Issue https://bitbucket.org/cisiad/org.openmarkov.issues/issue/221/button-delete-in-node-properties-parents
     */
    @Override public void valueChanged(ListSelectionEvent e) {
        super.valueChanged(e);
        
        boolean removeValueButtonEnabled = true;
        int rowCount = valuesTable.getRowCount();
        
        // If there are two rows or fewer
        if (rowCount <= 2) {
            // But at least there is one, it has not to be the nodes parent table, as
            // one parent may be removable
            if (rowCount >= 1 && this.titleToSelectRows != StringDatabase.getUniqueInstance()
                                                                         .getString("NodeParentsPanel.prefixedDataTablePanelParentsTable.Title")) {
                removeValueButtonEnabled = false;
            }
        }
        // The button is enabled or disabled accordingly
        removeValueButton.setEnabled(removeValueButtonEnabled && valuesTable.getSelectedRow() != -1);
    }
}
