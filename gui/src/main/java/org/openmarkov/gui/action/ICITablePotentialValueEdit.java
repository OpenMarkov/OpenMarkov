/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.action;

import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.core.ICIPotentialEdit;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.canonical.ICIPotential;
import org.openmarkov.gui.component.PotentialsTablePanelOperations;

import java.util.LinkedList;
import java.util.List;

/**
 * Edit that modifies a single cell value in the table of an ICI potential (independence of causal interactions, such
 * as noisy-OR or noisy-MAX), automatically redistributing probabilities across the column to ensure they sum to 1.
 * Supports both noisy parameters and leaky parameters. The potential is changed by an {@link ICIPotentialEdit} that
 * this edit executes; undoing this edit itself changes nothing.
 */
@SuppressWarnings("serial") public class ICITablePotentialValueEdit extends PNEdit {
    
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
    private final Double newValue;
    private final Node node;
    /** The ICI potential being edited. */
    private final ICIPotential iciPotential;
    /** The variables of the ICI potential. */
    private final List<Variable> variables;
    /** The noisy parameters before the edit. */
    private double[] lastNoisyParameters;
    /** The noisy parameters after the edit. */
    private double[] newNoisyParameters;
    /** The parent variable whose noisy parameters are being edited. */
    private Variable noisyVariable;
    /** The leaky parameters before the edit. */
    private double[] lastLeakyParameters;
    /** The leaky parameters after the edit. */
    private double[] newLeakyParameters;
    /** Whether the edit targets leaky parameters (true) or noisy parameters (false). */
    private final boolean leakyFlag;
    
    //
    private final int position;
    
    private int columnGroup;
    /** Index of the selected value within the column group. */
    private final int indexSelected;
    /** Number of conditioned (child) states. */
    private final int conditionedStates;
    /**
     * The positions of the values of the edited column in the order they were edited, the last edited one last
     */
    private LinkedList<Integer> priorityList;
    // Constructor
    
    /**
     * Creates an edit that sets the cell at {@code row} and {@code col} of the table of the ICI potential of the node:
     * a noisy parameter of the parent whose columns include {@code col}, or a leaky parameter in the last column.
     *
     * @param node     the node to be edited; its first potential must be an {@link ICIPotential}
     * @param newValue the new value
     * @param col      the column in the edited table
     * @param row      the row in the edited table
     * @param priorityList the positions edited before in the same column, or an empty list for a new column; doing the
     *                     edit updates it in place
     */
    public ICITablePotentialValueEdit(Node node, Double newValue, int row, int col, LinkedList<Integer> priorityList) {
        super(node.getProbNet());
        this.node = node;
        this.row = row;
        this.col = col;
        this.newValue = newValue;
        this.priorityList = priorityList;
        this.indexSelected = node.getVariable().getNumStates() - (
                row - 2 + 1
        );
        
        this.iciPotential = getThisICIPotential(node.getPotentials());
        this.variables = iciPotential.getVariables();
        
        this.conditionedStates = variables.get(0).getNumStates();
        int[] numColumnsParents = new int[variables.size()];
        for (int i = 1; i < variables.size(); ++i) {
            numColumnsParents[i - 1] = variables.get(i).getNumStates();
        }
        numColumnsParents[variables.size() - 1] = 1;
        
        int[] acummulativeColumns = new int[variables.size()];
        acummulativeColumns[0] = numColumnsParents[0];
        for (int i = 1; i < numColumnsParents.length; ++i) {
            acummulativeColumns[i] = numColumnsParents[i] + acummulativeColumns[i - 1];
        }
        
        columnGroup = 0;
        //leak
        //columnGroup is 0 when leaky parameters
        if (col == acummulativeColumns[acummulativeColumns.length - 1]) {//last column for the table leak potential
            leakyFlag = true;
            this.lastLeakyParameters = iciPotential.getLeakyParameters();
            this.position = (columnGroup) * conditionedStates + (conditionedStates + 1) - row;
            newLeakyParameters = lastLeakyParameters.clone();
            
            //initializes priorityList for the leaky potential
			/*for (int i = 0 ;i <conditionedStates; i++){
				this.priorityList.add(i);
			}*/
            
            //noisy
        } else {
            leakyFlag = false;
            for (int i = 0; i < acummulativeColumns.length - 1; ++i) {
                if (i == 0) {
                    if (col <= acummulativeColumns[i]) {
                        this.noisyVariable = variables.get(i + 1);//first variable
                        columnGroup = (col - 1);
                        break;
                    }
                    
                } else if (acummulativeColumns[i - 1] < col && col <= acummulativeColumns[i]) {
                    this.noisyVariable = variables.get(i + 1);
                    columnGroup = (col - 1) - acummulativeColumns[i - 1];//offset within the noisy parameters array
                    break;
                }
            }
			/*int offset = 0;
			//initialize priorList for noisy potential
			for (int i = 0; i<noisyVariable.getNumStates(); i++){//columngroup
				if (columnGroup == i){
					for (int j = 0 ;j<conditionedStates; j++){
						this.priorityList.add(j+offset);
					}
					break;
				}
				offset += conditionedStates;
			}*/
            
            this.lastNoisyParameters = iciPotential.getNoisyParameters(noisyVariable);
            // number of previous columns of the variable*number of conditioned states + number of rows -1 - row
            this.position = (columnGroup) * conditionedStates + (conditionedStates + 1) - row;
            
            newNoisyParameters = lastNoisyParameters.clone();
            
        }
        
    }
    
    /**
     * Converts an internal parameter index into the corresponding JTable row position.
     *
     * @param index       the parameter index
     * @param columnGroup the column group offset
     * @param numOfStates the number of conditioned states
     * @return the row position in the JTable
     */
    public static int toPositionOnJtable(int index, int columnGroup, int numOfStates) {
        
        return (columnGroup * numOfStates) + numOfStates + 1 - index;
        
    }
    
    /**
     * Writes the new value in a copy of the parameters, adjusts the other values of the column so that they sum to 1,
     * and executes an {@link ICIPotentialEdit} that gives the copy to the potential.
     */
    @Override protected void doEdit() throws DoEditException {
        if (priorityList.isEmpty()) {
            //User is editing a new column of potentials //node
            priorityList = getPriorityListInitialization();
            
        } else {
            //the user is editing the same column of potentials that last
            //time
            priorityList.remove((Integer) position);
            priorityList.add(position);
            
        }
        
        double[] params = leakyFlag ? newLeakyParameters : newNoisyParameters;
        PotentialsTablePanelOperations.redistributeProbabilities(
                params, position, newValue, priorityList, pos -> true);

        ICIPotentialEdit iciPotentialEdit = leakyFlag
                ? new ICIPotentialEdit(probNet, iciPotential, newLeakyParameters)
                : new ICIPotentialEdit(probNet, iciPotential, noisyVariable, newNoisyParameters);
        iciPotentialEdit.executeEdit();
    }
    
    @Override public void undo() {
        super.undo();
    }
    
    /**
     * Fills the priority list, which must be empty, with the positions of the column of the edited cell.
     * The edited cell is placed last so it has the lowest priority during redistribution.
     *
     * @return the initialized priority list
     */
    public LinkedList<Integer> getPriorityListInitialization() {
        
        if (!leakyFlag) {
            //noisy parameters
            int offset = 0;
            //initialize priorList for noisy potential
            for (int i = 0; i < noisyVariable.getNumStates(); i++) {//columngroup
                if (columnGroup == i) {
                    for (int j = 0; j < conditionedStates; j++) {
                        
                        if (j != indexSelected)
                            this.priorityList.add(j + offset);
                    }
                    priorityList.add(indexSelected + offset);
                    break;
                }
                offset += conditionedStates;
            }
        } else {//leaky parameters
            //initializes priorityList for the leaky potential
            for (int i = 0; i < conditionedStates; i++) {
                if (i != indexSelected)
                    priorityList.add(i);
            }
            priorityList.add(indexSelected);
        }
        return priorityList;
    }
    
    /**
     * Retrieves the ICI potential from a node's potential list.
     *
     * @param listPotentials the list of potentials belonging to the node
     * @return the first potential cast as an {@code ICIPotential}
     */
    private static ICIPotential getThisICIPotential(List<Potential> listPotentials) {
        return ((ICIPotential) listPotentials.get(0));
    }
    
    public boolean getLeakyFlag() {
        return leakyFlag;
    }
    
    public double getNewValue() {
        return newValue;
    }
    
    public ICIPotential getPotential() {
        return iciPotential;
    }
    
    /**
     * Returns the parent whose noisy parameters are edited, or {@code null} when the edit changes the leaky parameters.
     */
    public Variable getNoisyVariable() {
        return noisyVariable;
    }
    
    /**
     * Returns the position of the edited value in the noisy parameters of the parent or in the leaky parameters.
     */
    public int getPosition() {
        return position;
    }
    
    /**
     * Returns the row of the edited cell.
     */
    public int getRowPosition() {
        return row;
    }
    
    /**
     * Returns the row of the table that shows the value at {@code position} in the parameters being edited, for a
     * position in the edited column.
     */
    public int getRowPosition(int position) {
        
        return toPositionOnJtable(position, columnGroup, node.getVariable().
                                                             getNumStates());
        
    }
    
    /**
     * Returns the column of the edited cell.
     */
    public int getColumnPosition() {
        return col;
    }
    
    public LinkedList<Integer> getPriorityList() {
        return priorityList;
    }
    
    public double[] getNewNoisyValues() {
        return newNoisyParameters;
    }
    
    public double[] getNewLeakyValues() {
        return newLeakyParameters;
    }
    
    public double[] getLastNoisyValues() {
        return lastNoisyParameters;
    }
    
    public double[] getLastLeakyValues() {
        return lastLeakyParameters;
    }
    
    /*
     * First position is the noisy potential
     * Second position is the index within it
     * @param row the row
     * @param column the column
     * @return the result
     */
	/*private double roundingDouble(double number) {

		double positions = Math.pow( 10, (double) decimalPositions );
		return Math.round( number * positions ) / positions;
	}*/
 
}
