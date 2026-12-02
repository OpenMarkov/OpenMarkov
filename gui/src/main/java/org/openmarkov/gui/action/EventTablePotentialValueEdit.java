package org.openmarkov.gui.action;

import net.sourceforge.jeval.EvaluationException;
import net.sourceforge.jeval.Evaluator;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.Util;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.TableWithEvents;
import org.openmarkov.core.model.network.potential.TableWithFunctions;
import org.openmarkov.gui.component.PotentialsTablePanelOperations;

import java.util.Iterator;
import java.util.List;



/**
 * Edit that changes, in place, the value of one cell of a {@link TableWithEvents}. For an event or numeric variable it
 * writes the number in the {@link TablePotential} of the table or, when the table holds functions, the function in its
 * {@link TableWithFunctions}. For any other variable it writes the number and adjusts the other values of the column,
 * in the order of the priority list, so that the column sums to 1. Undoing it changes nothing.
 *
 * @author cmyago - copied/adapted from TablePotentialValueEdit;
 * 04/10/2023 FIXME check if it complies with OM wiki
 * @version 1.1 18/05/2022 - Changed to be used with numeric variables
 */
@SuppressWarnings("serial") public class EventTablePotentialValueEdit extends PNEdit {
	/**
	 * The column of the edited cell in the table
	 */
	private int col;
	/**
	 * The row of the edited cell in the table
	 */
	private int row;

	/**
	 * The new value, when the table holds numbers
	 */
	private double newDoubleValue;

	/**
	 * The new value, when the table holds functions
	 */
	private String newFunctionValue;




	/**
	 * The positions of the values of the edited column in the order they were edited, the last edited one last
	 */
	private List<Integer> priorityList;

	/**
	 * The index of the state of the node whose value is edited
	 */
	private int indexSelected;
	private int potentialSelected;

	private TablePotential tablePotential;
	private TableWithFunctions tableWithFunctions;

	private TableWithEvents tableWithEvents;

	/**
	 * The position, in the values of the table, of the value of the first state in the edited column
	 */
	private int increment;

	/**
	 * Pseudo-util class with common operations used  in eventTablePotential tables
	 */
	private PotentialsTablePanelOperations tablePotentialsPanelOperations;

	/**
	 * The values of the table potential, which the edit changes in place; null when the table holds functions
	 */
	private double[] newDoubleTable;

	/**
	 * The functions of the table, which the edit changes in place; null when the table holds numbers
	 */
	private String[] newFunctionTable;

	private Node node;

	// Constructor

	/**
	 * Creates an edit that writes {@code newValue} in the cell at {@code row} and {@code col} of the table.
	 *
	 * @param node                 the node to be edited
	 * @param tableWithEvents      the table to change
	 * @param newValue             the new value: a {@code Double}, or a string with an expression that gives the
	 *                             number (0 if it cannot be evaluated) or, when the table holds functions, the function
	 * @param col                  the column in the edited table
	 * @param row                  the row in the edited table
	 * @param priorityList         the positions edited before in the same column, or an empty list for a new
	 *                             column; for a variable that is neither an event nor numeric the edit updates it in
	 *                             place
	 */
	public EventTablePotentialValueEdit(Node node, TableWithEvents tableWithEvents, Object newValue, int row, int col, List<Integer> priorityList) {
		super(node.getProbNet());
		this.node = node;
			this.tableWithEvents = tableWithEvents;
			this.tablePotential = tableWithEvents.getTablePotential();
			this.tableWithFunctions = tableWithEvents.getTableWithFunctions();
		this.row = row;
		this.col = col;
		this.tablePotentialsPanelOperations = new PotentialsTablePanelOperations();
		if (tableWithFunctions == null) {
			try {
				this.newDoubleValue = ((Double) newValue).doubleValue();
			}catch (Exception e){
				Evaluator evaluator = new Evaluator();
				try {
					this.newDoubleValue = evaluator.getNumberResult((String)newValue);
				} catch (EvaluationException ex) {
					ex.printStackTrace();
				}
			}
			this.newDoubleTable = this.tablePotential.getValues();
		} else {
			try{
				this.newFunctionValue =(String) newValue;
			}catch(Exception e){
				this.newFunctionValue = newValue.toString();
			}
			this.newFunctionTable = tableWithFunctions.getFunctionValues();
		}
		this.priorityList = priorityList;
		this.indexSelected = PotentialsTablePanelOperations.calculateLastEditableRow(tablePotential) - row;
		this.increment = PotentialsTablePanelOperations.getPotentialStartIndexOfColumn(col, tablePotential);

		// Get the eventTablePotential index
		this.setPotentialSelected(PotentialsTablePanelOperations.getPotentialIndex(row, col, tablePotential));

	}

	/**
	 * Writes the new value in the table; for a variable that is neither an event nor numeric, it also adjusts the other
	 * values of the column so that they sum to 1.
	 */
	@Override public void doEdit() throws DoEditException {
		VariableType variableType = node.getVariable().getVariableType();
		if ((variableType == VariableType.EVENT) || (variableType == VariableType.NUMERIC)){
			try {
				newDoubleTable[getPotentialSelected()] = newDoubleValue;
			} catch(Exception e){

					newFunctionTable[getPotentialSelected()] = (String) newFunctionValue;

			}
		}else {
			if (priorityList.isEmpty()) {
				// User is editing a new column of potentials //node
				priorityList = getPriorityListInitialization();
			} else {
				// the user is editing a the same column of potentials that last
				// time
				priorityList.remove((Integer) getPotentialSelected());
				priorityList.add(getPotentialSelected());
			}
			Iterator<Integer> listIterator = priorityList.listIterator();
			Double sum = 0.0;
			Double rest;
			int position;
			int maxDecimals = 10;
			double epsilon;
			epsilon = Math.pow(10, -(maxDecimals + 2));
			newDoubleTable[getPotentialSelected()] = Util.roundAndReduce(newDoubleValue, epsilon, maxDecimals);
			while (listIterator.hasNext()) {
				position = listIterator.next();
					sum = Util.roundAndReduce(sum + newDoubleTable[position], epsilon, maxDecimals);
			}
			rest = Math.abs(Util.roundAndReduce(1 - sum, epsilon, maxDecimals));
			if (sum > 1.0) {
				listIterator = priorityList.listIterator();
				while (listIterator.hasNext() && rest != 0) {
					position = listIterator.next();
						rest = Util.roundAndReduce(rest - newDoubleTable[position], epsilon, maxDecimals);
						if (rest < 0) {// it is because the value of the table
							// is bigger than the rest
							// and now there's nothing left to reach
							// one
							newDoubleTable[position] = Math.abs(Util.roundAndReduce(rest, epsilon, maxDecimals));
							break;
						} else
							newDoubleTable[position] = 0.0;
//					}
				}
			} else {// =< 1
				boolean updated = false;
				listIterator = priorityList.listIterator();
				while (listIterator.hasNext() && !updated) {
					position = listIterator.next();
						newDoubleTable[position] = Util.roundAndReduce(newDoubleTable[position] + rest, epsilon, maxDecimals);
						updated = true;
				}
			}

		}


	}

	/**
	 * Returns the {@link TablePotential} of the edited table.
	 */
	public TablePotential getTablePotential() {
		return tablePotential;
	}


	public TableWithEvents getTableWithEvents() {
		return tableWithEvents;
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
	private List<Integer> getPriorityListInitialization() {
		for (int i = 0; i < node.getVariable().getNumStates(); i++) {
			if (i != indexSelected)
				priorityList.add(i + increment);
		}
		priorityList.add(indexSelected + increment);
		return priorityList;
	}

	public List<Integer> getPriorityList() {
		return priorityList;
	}


	/**
	 * Returns the row of the table that shows the value at {@code position} in the values of the table potential.
	 *
	 * @param position position of the value in the array of values
	 * @return the row in the table
	 */
	public int getRowPosition(int position) {
		int lastRow = PotentialsTablePanelOperations.calculateLastEditableRow(tablePotential);
		return lastRow - position % tablePotential.getDimensions()[0];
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
     * Returns the position of the edited value in the values (or the functions) of the table.
     */
    public int getPotentialSelected() {
        return potentialSelected;
    }

    public void setPotentialSelected(int potentialSelected) {
        this.potentialSelected = potentialSelected;
    }
}
