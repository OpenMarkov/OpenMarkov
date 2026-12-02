/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.component;

import javax.swing.table.DefaultTableModel;

/**
 * Model of the table of the states of a variable and their intervals. Its columns hold the hidden key of the row, the
 * name of the state, the symbol and the value of the lower bound, the separator, and the value and the symbol of the
 * upper bound.
 *
 * @author jlgozalo
 * @version 1.0
 */
public class DiscretizeTableModel extends OMTableModel {

	/**
	 * internal serial ID
	 */
	private static final long serialVersionUID = 1L;

	/**
	 * constant definition of the columns
	 */
	private static final int COLUMN_ID = 0;
	//private static final int COLUMN_INTERVAL_NAME = 1;
	private static final int COLUMN_LOWER_LIMIT_SYMBOL = 2;
	private static final int COLUMN_LOWER_LIMIT_VALUE = 3;
	private static final int COLUMN_SEPARATOR = 4;
	private static final int COLUMN_UPPER_LIMIT_VALUE = 5;
	private static final int COLUMN_UPPER_LIMIT_SYMBOL = 6;

	/**
	 * constructor for the model
	 *
	 * @param data    - values to set in the table
	 * @param columns - name of the colums of the table
	 */
	public DiscretizeTableModel(Object[][] data, String[] columns) {
		super(data, columns, true);
	}

	/**
	 * Returns {@code Double} for the columns of the values of the bounds and {@code String} for the others.
	 */
	@Override public Class<?> getColumnClass(int columnId) {
		Class<?> value = String.class;
		switch (columnId) {
            case COLUMN_LOWER_LIMIT_VALUE, COLUMN_UPPER_LIMIT_VALUE:
			value = Double.class;
			break;
            default:
			//value = String.class;
			break;
		}
		return value;
	}

	/**
	 * Returns true for the name of the state and the values of the bounds, and false for the key, the symbols and the
	 * separator.
	 */
	@Override public boolean isCellEditable(int row, int column) {
        return column != COLUMN_ID && column != COLUMN_LOWER_LIMIT_SYMBOL && column != COLUMN_SEPARATOR
                && column != COLUMN_UPPER_LIMIT_SYMBOL;
    }

}