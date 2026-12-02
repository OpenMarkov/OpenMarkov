/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.component;

/**
 * Model of the table of a {@code TableWithEvents} potential, whose header rows and first column are not editable.
 * Transition class to be merged with the new structure of tables.
 * @author cyago
 * @version 1.0 - 24/03/2019
 * @version 2.0 - 29/08/2023 - cmyago; refactored to TableWithEventsModel (from EventValuesTableModel)
 */
public class TableWithEventsModel extends ValuesTableModel {
	/**
	 * calculated serial ID
	 */
	private static final long serialVersionUID = 7010730473355625101L;
	/***
	 * List of additional not editable positions
	 */
	protected Object[][] notEditablePositions;
	/**
	 * first editable row. By default, all rows are editable (first 0)
	 */
	int firstEditableRow = 0;
	
	public TableWithEventsModel(Object[][] data, String[] columns, int firstEditableRow) {
		super(data, columns, firstEditableRow);
		this.firstEditableRow = firstEditableRow;
		this.notEditablePositions = new Object[0][0];
	}

	/**
	 * This method determines the default renderer/editor for each cell. First
	 * column is a String class type and the others are double type.
	 */
	@Override public Class<?> getColumnClass(int c) {
		return (c == 0) ? String.class : Double.class;
	}

	/**
	 * Returns false for the header rows (those above the first editable row), for the first column, which holds the
	 * names of the parents and of the states, and for the cells marked in {@link #setNotEditablePositions(Object[][])};
	 * true for the others.
	 */
	@Override public boolean isCellEditable(int row, int col) {
		if (row < firstEditableRow) {
			return false;
		}
		if (col < ValuesTable.FIRST_EDITABLE_COLUMN) {
			// states names are not editable
			return false;
		}
		if (notEditablePositions.length > row && notEditablePositions[0].length > col) {
			if ((notEditablePositions[row][col]) != null) {
				return false;
			}
		}
		return true; // all other cells are editable
	}

	public int getFirstEditableRow() {
		return firstEditableRow;
	}

	public void setFirstEditableRow(int firstEditableRow) {
		this.firstEditableRow = firstEditableRow;
	}

	public Object[][] getNotEditablePositions() {
		return notEditablePositions.clone();
	}

	/**
	 * Sets the cells that cannot be edited: those whose entry in the array is not null.
	 */
	public void setNotEditablePositions(Object[][] notEditablePositions) {
		this.notEditablePositions = notEditablePositions;
	}
}
