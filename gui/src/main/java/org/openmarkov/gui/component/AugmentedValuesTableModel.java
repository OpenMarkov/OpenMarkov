/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.component;

/**
 * Model of the table of an augmented potential, an {@code AugmentedProbTablePotential} or the table of a
 * {@code UnivariateDistrPotential}, whose cells hold expressions.
 *
 * @author carmenyago
 * @version 1.0 Apr 2017
 */
public class AugmentedValuesTableModel extends ValuesTableModel {
	/**
	 * calculated serial ID
	 */
	private static final long serialVersionUID = 7010730473355625101L;

	public AugmentedValuesTableModel(Object[][] data, String[] columns, int firstEditableRow) {
		super(data, columns, firstEditableRow);
	}

	/**
	 * Returns {@code String} for every column, so that every cell gets the renderer and the editor of text.
	 */
	@Override public Class<?> getColumnClass(int c) {
		return String.class;
	}

	@Override public boolean isCellEditable(int row, int col) {
		return false;
	}
}
