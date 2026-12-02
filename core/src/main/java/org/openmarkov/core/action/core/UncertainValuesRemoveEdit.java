/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.core;

import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.modelUncertainty.UncertainValue;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.action.base.PNEdit;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Edit that removes, from the first potential of a node, the uncertain values of the column of one
 * configuration of the parents. If no uncertain value is left in the table, its array of uncertain values is set
 * to {@code null}.
 *
 * @author mluque
 * @version 1 23/06/11
 */

@SuppressWarnings("serial") public class UncertainValuesRemoveEdit extends PNEdit {

	private final List<UncertainValue> oldUncertainColumn;

	private final int basePosition;

	private final Node node;

	private final boolean wasNullOldUncertainColumn;

	/**
	 * @param configuration a finding for each parent of the node, and no other, which selects the column
	 * @throws NonProjectablePotentialException if the first potential of the node cannot be projected to a table
	 */
    public UncertainValuesRemoveEdit(Node node, EvidenceCase configuration) throws NonProjectablePotentialException {
		super(node.getProbNet());

		this.node = node;

		Potential potential = getPotential();
        
        TablePotential auxProjected = potential.tableProject(configuration, null);

		UncertainValue[] auxUncertainTable = auxProjected.getUncertainValues();

		wasNullOldUncertainColumn = !hasUncertainValues(auxUncertainTable);

		UncertainValue[] oldUncertainColumnArray = (wasNullOldUncertainColumn ? null : auxUncertainTable);

		oldUncertainColumn = new ArrayList<>();
        Collections.addAll(oldUncertainColumn, oldUncertainColumnArray);
		TablePotential auxPotential = getTablePotential(potential);
		this.basePosition = getBasePosition(auxPotential,configuration,potential instanceof ExactDistrPotential);

	}
	
	
	/**
	 * Returns the first position in the table of the consecutive cells where all the values corresponding to a certain
	 * configuration are stored. {@code configuration} must have a finding for each parent of the variable associated
	 * to the table, and no other.
	 *
	 * @param isInAnExactDistrPotential with {@code true}, every variable of {@code potential} takes its coordinate
	 *                                  from {@code configuration}; with {@code false}, the first variable takes its
	 *                                  first state and the others take their coordinates from {@code configuration}
	 */
    public static int getBasePosition(TablePotential potential, EvidenceCase configuration, boolean isInAnExactDistrPotential) {
        int sizeEvi = configuration.getFindings().size();
        int sizeCoordinates = sizeEvi + (isInAnExactDistrPotential ? 0 : 1);
        int[] coordinates = new int[sizeCoordinates];
		List<Variable> varsTable = potential.getVariables();
        int startLoop = isInAnExactDistrPotential ? 0 : 1;
		if (!isInAnExactDistrPotential) {
			// It is a typical probability potential of a chance variable
			coordinates[0] = 0;
		}
		for (int i = startLoop; i < sizeCoordinates; i++) {
			coordinates[i] = configuration.getFinding(varsTable.get(i)).getStateIndex();
		}
        int pos = potential.getPosition(coordinates);
		return pos;
	}
    
    
    static TablePotential getTablePotential(Potential potential) {
		return (potential instanceof TablePotential)?(TablePotential)potential:((ExactDistrPotential)potential).getTablePotential();
	}

	private Potential getPotential() {
		return node.getPotentials().get(0);
	}

	public Variable getVariable() {
		return node.getVariable();
	}
	
	@Override protected void doEdit() {

		TablePotential tablePotential = getTablePotential();
		

		//Remove the column of uncertain values
		if (!wasNullOldUncertainColumn) {
			tablePotential.placeUncertainColumn(null,getVariable(), basePosition);
		}
		//If all the elements are null then the uncertain value object is set to null
		if (!hasUncertainValues(tablePotential.getUncertainValues())) {
			tablePotential.setUncertainValues(null);
		}

	}
    
    public TablePotential getTablePotential() {
		return getTablePotential(getPotential());
	}
	
	@Override public void undo() {
		super.undo();

		TablePotential potential = getTablePotential();

		UncertainValue[] table = potential.getUncertainValues();
		if (table == null) {
        }
		//Restore the elements of the uncertain column
		potential.placeUncertainColumn(oldUncertainColumn,getVariable(),basePosition);
	}
    
    private static boolean hasUncertainValues(UncertainValue[] auxUncertainTable) {
		boolean hasUncertainValues;
		if ((auxUncertainTable == null) || (auxUncertainTable.length == 0)) {
			hasUncertainValues = false;
		} else {
			hasUncertainValues = false;
			for (int i = 0; (i < auxUncertainTable.length) && !hasUncertainValues; i++) {
				hasUncertainValues = (auxUncertainTable[i] != null);
			}
		}
		return hasUncertainValues;
	}

}