/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.common;

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.ThereIsNoPotentialInNodeException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.gui.component.ValuesTable;

import javax.swing.JComponent;

/**
 * This class extends from {@code TablePotentialPanel}, is a panel used by
 * {@code ICIOptionListenerAssistant} to show the conditional probability table
 * computed from an ICI potential. Its cells cannot be edited unless
 * {@code setReadOnly(false)} is called.
 *
 * @author myebra
 */
@SuppressWarnings("serial") public class CPTablePanel extends TablePotentialPanel {
	/**
	 * Indicates if the data of the table is modifiable.
	 */
	private boolean modifiable;
	
	public CPTablePanel(Node node, JComponent owner) throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, ThereIsNoPotentialInNodeException {
		super(node, owner);
		modifiable = false;
	}

	/**
	 * Returns the values table, creating it as not modifiable if there is none.
	 */
	@Override public ValuesTable getValuesTable() {
		if (valuesTable == null) {
			valuesTable = new ValuesTable(node, getTableModel(), modifiable);
			valuesTable.setName("PotentialsTablePanel.valuesTable");
		}
		return valuesTable;
	}
	
	@Override public void close() {
		getValuesTable().close();
	}
}
