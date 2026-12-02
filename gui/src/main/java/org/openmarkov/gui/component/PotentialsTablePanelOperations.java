/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.component;

//import java.util.ArrayList;

import org.openmarkov.core.exception.ThereIsNoPotentialInNodeException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.Util;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;

import java.util.List;
import java.util.function.IntPredicate;


/**
 * Operations shared by the tables of potentials: conversions between the cells of a table and the positions of the
 * values in the potential, and the redistribution of a column of probabilities when one of them is edited.
 *
 * @author jlgozalo
 * @author Manuel Arias
 * @version 2.0 cmyago - 27/05/2016
 */
public class PotentialsTablePanelOperations {

	/**
	 * Returns the first editable row of the table of the node: the number of variables of its first potential minus
	 * one, which for a conditional probability is the number of parents; 0 if the node has no potential.
	 */
    public int calculateFirstEditableRow(Node node) {
		return node.getPotentials().stream().findFirst().map(p -> p.getNumVariables()-1).orElse(0);
	}

	/**
	 * Returns the last editable row of the table of the node: the first editable row plus the number of states of the
	 * node minus one or, when the potential is an {@link ExactDistrPotential}, the first editable row itself.
	 *
	 * @param node node who "owns" the table
	 */
    public int calculateLastEditableRow(Node node) throws ThereIsNoPotentialInNodeException {
        Potential potential = node.getPotential();
        if (PotentialsTablePanelOperations.getIsExactDistrPotential(potential)) {
			return potential.getNumVariables() - 1;
		}
        return node.getPotential().getNumVariables() - 1 + node.getVariable().getStates().length - 1;
    }
	
	/**
	 * True if the class of the potential is ExactDistrPotential
	 *
	 * @param potential - The potential to check
	 * @return true if the class of the potential is ExactDistrPotential; false otherwise
	 */
    public static boolean getIsExactDistrPotential(Potential potential) {
		return (potential instanceof ExactDistrPotential);
		// potential.getClass().getName().equals("org.openmarkov.core.model.network.potential.ExactDistrPotential");
	}
    
    /**
     * Returns the position, in the values of the potential of the node, of the value shown in the cell at
     * {@code row} and {@code column}.
     */
    public int getPotentialIndex(int row, int column, Node node) throws ThereIsNoPotentialInNodeException {
		// First of all we get the start index of the column
		int potentialIndex = PotentialsTablePanelOperations.getPotentialStartIndexOfColumn(column, node);
		// We get the last editable row in the JTable
		int lastRow = calculateLastEditableRow(node);
		// Then we move a number of positions equals to the row (without the headers)
		potentialIndex += (lastRow - row);
		return potentialIndex;
	}


	/**
	 * Returns the position, in the values of {@code tableDistribution}, of the value shown in the cell at {@code row}
	 * and {@code column}.
	 */
    
    public static int getPotentialIndex(int row, int column, TablePotential tableDistribution) {
		// First of all we get the start index of the column
		int potentialIndex = PotentialsTablePanelOperations.getPotentialStartIndexOfColumn(column, tableDistribution);

		// We get the last editable row in the JTable
		int lastRow = PotentialsTablePanelOperations.calculateLastEditableRow(tableDistribution);

		// Then we move a number of positions equals to the row (without the headers)
		potentialIndex += (lastRow - row);
		return potentialIndex;
	}
    
    /**
     * Returns the position, in the values of the potential, of the value shown in the last editable row of the
     * column: that of the first state of the first variable, in the configuration of the other variables that the
     * column shows. Returns 0 when the potential has no dimensions.
     */
    public static int getPotentialStartIndexOfColumn(int column, TablePotential tablePotential) {

		// Index in tablePotential of the beginning of the column
		int position = 0;
		// Making the column 1 as the first (column 0)
		int temp = column - 1;

		// In this code we get the coordinates (states index) of the variable and
		// we calculate the position in the list of potentials. The position
		// The position is the product of each state index and the respective offset
		// s[0]*offset[0] + s[1]*offset[1] + ..... + s[n]*offset[n]

		// Dimensions--&gt; list with the states of each variable of the potential
		//
		int[] dimensions = tablePotential.getDimensions();
        if (dimensions == null) {
			return 0;
        }
        int numberOfDimensions = dimensions.length - 1;
        
        int lowerBound = 0;
		//if (getIsExactDistrPotential(potential)) lowerBound = -1;
		for (int i = numberOfDimensions; i > lowerBound; i--) {
			int dimension = dimensions[i];
			position += (temp % dimension) * tablePotential.getOffsets()[i];
			temp = temp / dimension;
		}
		return position;
	}
    
    /**
     * Returns the first editable row of the table of the potential: its number of variables minus one.
     */
    public static int calculateFirstEditableRow(TablePotential potential) {
        return potential.getNumVariables() - 1;
	}
    
    /**
     * Returns the last editable row of the table of the potential: the first editable row plus the number of states
     * of its first variable minus one.
     */
    public static int calculateLastEditableRow(TablePotential potential) {
        return potential.getNumVariables() - 1 + potential.getVariable(0).getStates().length - 1;
	}


	/**
	 * Returns the position, in the values of the first potential of the node, of the value shown in the last editable
	 * row of the column, as {@link #getPotentialStartIndexOfColumn(int, TablePotential)} does; for an
	 * {@link ExactDistrPotential}, the columns run over the configurations of all its variables. Returns 0 when the
	 * potential has no dimensions.
	 *
	 * @param column - the index of a column
	 * @param node   - the node with the potential
	 * @return index of the potential.
	 */
    public static int getPotentialStartIndexOfColumn(int column, Node node) throws ThereIsNoPotentialInNodeException {
		/*
		 * This code is here and in getPotentialIndex because this method is used not only in  getPotentialIndex
		 * but in org.openmarkov.gui.action.TablePotentialValueEdit
		 */
        Potential potential = node.getPotential();
        TablePotential tablePotential;

		if (potential instanceof ExactDistrPotential exactDistr)
			tablePotential = exactDistr.getTablePotential();
		else
			tablePotential = (TablePotential) potential;

		// Index in tablePotential of the beginning of the column
		int position = 0;
		// Making the column 1 as the first (column 0)
		int temp = column - 1;

		// Supposing Dimensions >=1 UNCLEAR

		// In this code we get the coordinates (states index) of the variable and
		// we calculate the position in the list of potentials. The position
		// The position is the product of each state index and the respective offset
		// s[0]*offset[0] + s[1]*offset[1] + ..... + s[n]*offset[n]

		// Dimensions--&gt; list with the states of each variable of the potential
		//
		int[] dimensions = tablePotential.getDimensions();
        if (dimensions == null) {
			return 0;
        }
        int numberOfDimensions = dimensions.length - 1;
        
        int lowerBound = 0;
		if (PotentialsTablePanelOperations.getIsExactDistrPotential(potential))
			lowerBound = -1;
		for (int i = numberOfDimensions; i > lowerBound; i--) {
			int dimension = dimensions[i];
			position += (temp % dimension) * tablePotential.getOffsets()[i];
			temp = temp / dimension;
		}
		return position;
	}
	
	public static final int DEFAULT_MAX_DECIMALS = 10;
	public static final double DEFAULT_EPSILON = Math.pow(10, -(PotentialsTablePanelOperations.DEFAULT_MAX_DECIMALS + 2));

	/**
	 * Redistributes probability values so they sum to 1.0, following the priority list order.
	 * Sets the value at {@code editedPosition} first, then adjusts others by priority:
	 * if the sum exceeds 1.0, values are decremented in priority order;
	 * otherwise the remainder is added to the first editable position.
	 *
	 * @param values          the probability array to modify in place
	 * @param editedPosition  the index that was just edited
	 * @param newValue        the new value for the edited position
	 * @param priorityList    positions ordered by editing priority (least recently edited first)
	 * @param isEditable      predicate that returns true for positions eligible for redistribution
	 */
	public static void redistributeProbabilities(
			double[] values, int editedPosition, double newValue,
			List<Integer> priorityList, IntPredicate isEditable) {
		values[editedPosition] = Util.roundAndReduce(newValue, PotentialsTablePanelOperations.DEFAULT_EPSILON, PotentialsTablePanelOperations.DEFAULT_MAX_DECIMALS);

		double sum = 0.0;
		for (int pos : priorityList) {
			if (isEditable.test(pos)) {
				sum = Util.roundAndReduce(sum + values[pos], PotentialsTablePanelOperations.DEFAULT_EPSILON, PotentialsTablePanelOperations.DEFAULT_MAX_DECIMALS);
			}
		}
		
		double rest = Math.abs(Util.roundAndReduce(1 - sum, PotentialsTablePanelOperations.DEFAULT_EPSILON, PotentialsTablePanelOperations.DEFAULT_MAX_DECIMALS));
		if (sum > 1.0) {
			for (int pos : priorityList) {
				if (rest == 0) break;
				if (isEditable.test(pos)) {
					rest = Util.roundAndReduce(rest - values[pos], PotentialsTablePanelOperations.DEFAULT_EPSILON, PotentialsTablePanelOperations.DEFAULT_MAX_DECIMALS);
					if (rest < 0) {
						values[pos] = Math.abs(Util.roundAndReduce(rest, PotentialsTablePanelOperations.DEFAULT_EPSILON, PotentialsTablePanelOperations.DEFAULT_MAX_DECIMALS));
						break;
					}
					values[pos] = 0.0;
				}
			}
		} else {
			for (int pos : priorityList) {
				if (isEditable.test(pos)) {
					values[pos] = Util.roundAndReduce(values[pos] + rest, PotentialsTablePanelOperations.DEFAULT_EPSILON, PotentialsTablePanelOperations.DEFAULT_MAX_DECIMALS);
					break;
				}
			}
		}
		
		
	}

}

