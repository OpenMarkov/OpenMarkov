/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.common;

import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.localize.StringDatabase;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.List;

/**
 * Base class of the potential panels that show a potential as a table. The rows before the first editable row hold
 * the states of the parents; the editable rows, up to the last editable one, hold the values of the potential. This
 * class keeps the column names, the cell data, the variables shown and the range of editable rows; the subclasses
 * build the table itself.
 *
 * @author jlgozalo
 * @author maryebra
 * @version 1.0 jlgozalo
 */
public abstract class ProbabilityTablePanel extends PotentialPanel implements ActionListener {

	/**
	 * Static field for serializable class.
	 */
	private static final long serialVersionUID = 6257314234781632512L;
	/**
	 * Name of the columns of the table.
	 */
    protected String[] columns;

	/**
	 * Data of the cells.
	 */
    protected Object[][] data;
	/**
	 * number of positions in this table
	 */
    protected long position = -1;
	/**
	 * list of variables that are shown in this table
	 */
	protected List<Variable> variables = null;
	
	/**
	 * first editable row (only for temporal storage)
	 */
	protected int firstEditableRow = -1;
	/**
	 * last editable row (only for temporal storage)
	 */
	protected int lastEditableRow = -1;
	/**
	 * Properties for options to display in the table
	 */
	protected boolean showAllParameters = true;
	protected boolean showNetValues = true;
	
	// private Node node;
	protected EvidenceCase evidenceCase;
	/**
	 * index of the column selected in valuesTable
	 */
	protected int selectedColumn = -1;
	protected StringDatabase stringDatabase = StringDatabase.getUniqueInstance();
	
	/**
	 * this is a default constructor with no construction parameters
	 *
	 *
	 */
	public ProbabilityTablePanel() {
		this(new String[] { "id", "states", "values" }, new Object[][] { new Object[] { 0, null, 0 } }); // default init
	}

	/**
	 * Creates a panel that keeps the given column names and cell data.
	 *
	 * @param newColumns array of texts that appear in the header of the columns.
	 * @param newData    content of the cells.
	 */
	public ProbabilityTablePanel(String[] newColumns, Object[][] newData) {
		columns = newColumns.clone();
		data = newData.clone();
		repaint();
	}
	
	/**
	 * gets the first row on edition
	 *
	 * @return first row for edition
	 */
	protected int getFirstEditableRow() {
		return this.firstEditableRow;
	}

	/**
	 * sets the first row for edition
	 *
	 * @param firstEditableRow position of the first row that is available for edition
	 */
	protected void setFirstEditableRow(int firstEditableRow) {
		this.firstEditableRow = firstEditableRow;
	}

	/**
	 * @return the lastEditableRow
	 */
	protected int getLastEditableRow() {
		return lastEditableRow;
	}

	/**
	 * @param lastEditableRow the lastEditableRow to set
	 */
	protected void setLastEditableRow(int lastEditableRow) {

		this.lastEditableRow = lastEditableRow;
	}
	
	/**
	 * @param position the position to set
	 */
    protected void setPosition(long position) {
		this.position = position;
	}

	/**
	 * @return the variables
	 */
	protected List<Variable> getVariables() {
		return variables;
	}
	
	/**
	 * Does nothing.
	 *
	 * @param value - the new base index for coordinates in the table
	 */
	protected void setBaseIndexForCoordinates(int value) {
    }
	
	// @Override
	@Override public void actionPerformed(ActionEvent e) {

	}

	public Object[][] getData() {
		return this.data;
	}

}
