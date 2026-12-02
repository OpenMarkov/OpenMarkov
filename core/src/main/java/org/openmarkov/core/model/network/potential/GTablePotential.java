/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.potential;

import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Variable;

import java.util.ArrayList;
import java.util.List;

/**
 * A table potential whose cells hold objects of type {@code E} instead of numbers, one per
 * configuration of its variables.
 */
public class GTablePotential<E> extends AbstractIndexedPotential implements CEUtilityPotential {

	// Attributes
	/**
	 * The list into which the elements of the
	 * {@code GTablePotential} are stored, one per configuration. This attribute is
	 * public for the sake of efficiency. The constructors that take no elements leave it empty.
	 */
	public final List<E> elementTable;

	// Constructors

	/**
	 * Creates a potential with no role.
	 */
	public GTablePotential(List<Variable> variables) {
		super(variables, null);
		elementTable = new ArrayList<>(tableSize);
	}

	public GTablePotential(List<Variable> variables, PotentialRole role) {
		super(variables, role);
		elementTable = new ArrayList<>(tableSize);
	}

	/**
	 * @param elementTable List of elements, one per configuration; it is kept, not copied
	 */
	public GTablePotential(List<Variable> variables, PotentialRole role, List<E> elementTable) {
		super(variables, role);
		this.elementTable = elementTable;
	}

	// Methods
	/** Creates a potential with the variables and the role of {@code potential} and no elements. */
	public GTablePotential(Potential potential) {
		this(potential.getVariables(), potential.getPotentialRole());
	}

	/**
	 * Copy constructor; {@code Potential.deepCopy} finds it by reflection. The new potential has its
	 * own list, with the same elements.
	 */
	public GTablePotential(GTablePotential<E> potential) {
		super(potential);
		this.elementTable = new ArrayList<>(potential.elementTable);
	}

	/**
	 * Always throws {@link NonProjectablePotentialException} because a generalized
	 * table of arbitrary elements cannot be projected to a table.
	 */
	@Override
	public Potential project(EvidenceCase evidenceCase) throws NonProjectablePotentialException {
		throw new NonProjectablePotentialException.PotentialCannotBeConvertedToATable(this);
	}

	@Override
	public Potential copy() {
		return new GTablePotential<>(this);
	}

	/**
	 * Overrides {@code toString} method. Mainly for test purposes
	 */
	public String toString() {
		String out = "";
		int numVariables = (variables != null) ? variables.size() : 0;
		int numElementsTable = elementTable.size();
		if (numVariables > 0) {
			// writes each configuration and its value
			int[] configuration = null;
			if (numElementsTable == 0) {
				out += "Empty potential.\n";
			} else {
				out += "Number of elements : " + numElementsTable + "\n";
			}
			for (int i = 0; i < numElementsTable; i++) {
				out += "If ";
				if (dimensions != null) {
					configuration = getConfiguration(i);
				}
				for (int j = 0; configuration != null && j < configuration.length; j++) {
					Variable variable = variables.get(j);
					out += variable.getName() + " = " + variable.getStateName(configuration[j]) + ", ";
					if (j == configuration.length - 1) {
						out += "then\n";
					}
				}
				out += elementTable.get(i).toString();
			}
		} else {
			out += "No variables.\nNumber of elements in table: " + numElementsTable + "\n";
			for (int i = 0; i < numElementsTable; i++) {
				out += elementTable.get(i).toString();
			}
		}
		return out.toString();
	}

}
