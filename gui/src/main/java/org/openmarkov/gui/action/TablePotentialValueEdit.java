/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.action;

import org.openmarkov.core.action.core.PotentialChangeEdit;
import org.openmarkov.core.exception.ThereIsNoPotentialInNodeException;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.gui.component.PotentialsTablePanelOperations;

import java.util.LinkedList;

/**
 * Edit that changes one value of the potential of a node, a {@link TablePotential} or the table of an
 * {@link ExactDistrPotential}, by replacing the potential with a changed copy. In a {@code TablePotential}, the other
 * editable values of the column are adjusted, in the order of the priority list, so that they sum to 1 with the new
 * value.
 *
 * @author mpalacios
 * @version 1.1 28/05/2016 - cmyago - Eliminated the different treatment of the utility nodes and introduces the behaviour of ExactDistrPotential
 * - adding the attribute getExactDistrPotential
 */
public class TablePotentialValueEdit extends PotentialChangeEdit {
    /**
     * The column of the edited cell in the table
     */
    private final int col;
    /**
     * The row of the edited cell in the table
     */
    private final int row;
    /**
     * The new value of the edited cell
     */
    private Double newValue;
    /**
     * The positions of the values of the edited column in the order they were edited, the last edited one last
     */
    private final LinkedList<Integer> priorityList;
    /**
     * The index of the state of the node whose value is edited
     */
    private final int indexSelected;
    /**
     * The changed copy of the table
     */
    private final TablePotential tablePotential;
    /**
     * Old table potential
     */
    private TablePotential oldTablePotential;
    
    /**
     * True if the tablePotential belongs to a ExactDistrPotential
     */
    private final boolean isExactDistrPotential;
    
    /**
     * The potential of the node and its changed copy, when the potential is an {@link ExactDistrPotential}
     */
    private ExactDistrPotential oldExactDistrPotential;
    private ExactDistrPotential exactDistrPotential;
    /**
     * The position, in the values of the table, of the value of the first state in the edited column
     */
    private final int increment;
    
    /**
     * Pseudo-util class with common operations used  in potential tables
     */
    private final PotentialsTablePanelOperations tablePotentialsPanelOperations;

    private final Object[][] notEditablePostitions;
    private final Node node;
    
    // Constructor
    
    /**
     * Creates the edit and computes the changed copy of the potential at once.
     *
     * @param node                 the node to be edited
     * @param newValue             the new value
     * @param col                  the column in the edited table
     * @param row                  the row in the edited table
     * @param priorityList         the positions edited before in the same column, or an empty list for a new
     *                             column; for a {@code TablePotential} the edit updates it in place
     * @param notEditablePositions the cells of the table, by row and column, that are not editable: those that hold
     *                             a non-null value
     */
    public TablePotentialValueEdit(Node node, Double newValue, int row, int col, LinkedList<Integer> priorityList,
                                   Object[][] notEditablePositions) throws ThereIsNoPotentialInNodeException {
        super(node, null, null);
        this.node = node;
        Potential potential = node.getPotential();
        this.isExactDistrPotential = potential instanceof ExactDistrPotential;
        if (potential instanceof ExactDistrPotential exactDistr) {
            this.oldExactDistrPotential = exactDistr;
            this.oldTablePotential = exactDistr.getTablePotential();
        } else if (potential instanceof TablePotential table) {
            this.oldTablePotential = table;
        }
        this.row = row;
        this.col = col;
        this.tablePotentialsPanelOperations = new PotentialsTablePanelOperations();
        this.newValue = newValue;
        this.priorityList = priorityList;
        this.notEditablePostitions = notEditablePositions;
        this.indexSelected = tablePotentialsPanelOperations.calculateLastEditableRow(node) - row;
        this.increment = PotentialsTablePanelOperations.getPotentialStartIndexOfColumn(col, node);

        /**
         * the values of the changed copy
         */
        double[] newTable;
        if (isExactDistrPotential) {
            this.exactDistrPotential = new ExactDistrPotential(potential.getVariables(),
                                                               potential.getPotentialRole());
            
            TablePotential newPotential = (TablePotential) (oldExactDistrPotential.getTablePotential().copy());
            this.exactDistrPotential.setTablePotential(newPotential);
            this.tablePotential = newPotential;
            newTable = this.exactDistrPotential.getTablePotential().getValues();
        } else {
            this.tablePotential = (TablePotential) oldTablePotential.copy();
            newTable = this.tablePotential.getValues();
        }
        
        // Get the potential index
        /**
         * Index of the value selected
         */
        int potentialSelected = tablePotentialsPanelOperations.getPotentialIndex(row, col, node);
        
        if (!getExactDistrPotential()) {
            if (priorityList.isEmpty()) {
                // User is editing a new column of potentials //node
                priorityList = getPriorityListInitialization();
            } else {
                // the user is editing a the same column of potentials that last
                // time
                priorityList.remove((Integer) potentialSelected);
                priorityList.add(potentialSelected);
            }
            PotentialsTablePanelOperations.redistributeProbabilities(
                    newTable, potentialSelected, newValue, priorityList, this::isEditablePosition);
            this.oldPotential = oldTablePotential;
            this.newPotential = tablePotential;
        } else {
            newTable[potentialSelected] = newValue;
            tablePotential.getValues()[potentialSelected] = newValue;
            this.oldPotential = oldExactDistrPotential;
            this.newPotential = exactDistrPotential;
        }
    }
    
    /***
     * Checks if the value at {@code position} in the values of tablePotential is in an editable cell: one that the
     * not-editable positions leave empty, or that lies outside them. The cell is looked up in the edited column.
     * @param position the position
     * @return true if the cell is editable
     */
    private boolean isEditablePosition(int position) {
        boolean editable = false;
        int row = getRowPosition(position);
        if (this.notEditablePostitions.length > row && this.notEditablePostitions[0].length > col) {
            if (this.notEditablePostitions[row][col] == null) {
                editable = true;
            }
        } else {
            editable = true;
        }
        return editable;
    }
    
    /**
     * Returns the changed copy of the table: the new potential itself, or the table of the new
     * {@link ExactDistrPotential}.
     */
    public TablePotential getPotential() {
        return tablePotential;
    }
    
    /**
     * Fills the priority list, which must be empty, with the positions in the table of tablePotential of the column
     * containing the edited value.
     * The list first contains the positions corresponding to the not edited cells
     * and the last position corresponds to the edited cell
     *
     * @return the priority list initialised with the value edited in the
     * last place of the list
     */
    private LinkedList<Integer> getPriorityListInitialization() {
        for (int i = 0; i < node.getVariable().getNumStates(); i++) {
            if (i != indexSelected) {
                priorityList.add(i + increment);
            }
        }
        priorityList.add(indexSelected + increment);
        return priorityList;
    }
    
    public LinkedList<Integer> getPriorityList() {
        return priorityList;
    }
    
    /*
     * private double roundingDouble(double number) { double positions =
     * Math.pow( 10, (double) decimalPositions ); return Math.round( number *
     * positions ) / positions; }
     */
    
    /**
     * Returns the row of the table that shows the value at {@code position} in the values of the potential.
     *
     * @param position position of the value in the array of values
     * @return the row in the table
     */
    public int getRowPosition(int position) {
        try {
            int lastRow = tablePotentialsPanelOperations.calculateLastEditableRow(node);
            return lastRow - position % tablePotential.getDimensions()[0];
        } catch (ThereIsNoPotentialInNodeException e) {
            throw new UnreachableException(e);
        }
    }
    
    /**
     * Returns the row of the edited cell.
     */
    public int getRowPosition() {
        return row;
    }
    
    /**
     * Gets the column where the value is edited
     *
     * @return the column edited
     */
    public int getColumnPosition() {
        return col;
    }
    

    
    /**
     * @return true if tablePotential comes from a ExactDistrPotential
     */
    public boolean getExactDistrPotential() {
        return isExactDistrPotential;
    }
    
}
