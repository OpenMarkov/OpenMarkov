/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.core;

import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.action.base.PNEdit;

import java.util.ArrayList;
import java.util.List;

/**
 * Edit that puts the variables of the first potential of a node in a given order (issue #562).
 */
public class SetPotentialVariablesEdit extends PNEdit {

	private final List<Variable> oldVariables;
	private final List<Variable> newVariables;
	private final Node node;
	/** Reference to the potential that existed before doEdit(); used for undo. */
	private final Potential oldPotential;

	public SetPotentialVariablesEdit(Node node, List<Variable> newVariables) {
		super(node.getProbNet());
		this.node = node;
		this.oldPotential = node.getPotentials().getFirst();
		this.oldVariables = new ArrayList<>(oldPotential.getVariables());
		this.newVariables = newVariables;
	}

	/**
	 * Replaces the potentials of the node with the copy of the first one returned by
	 * {@link Potential#reorder(List)}. If {@code reorder()}
	 * returns {@code null}, changes the order of the variables of the potential itself, without reordering its
	 * values, which are then in the wrong order.
	 */
	@Override protected void doEdit() {
		Potential reordered = oldPotential.reorder(newVariables);
		if (reordered != null) {
			node.setPotential(reordered);
		} else {
			oldPotential.setVariables(newVariables); // fallback: broken but doesn't crash
		}
	}

	@Override public void undo() {
		super.undo();
		Potential current = node.getPotentials().getFirst();
		if (current == oldPotential) {
			// doEdit() used the fallback setVariables() path — restore old variable list
			oldPotential.setVariables(oldVariables);
		} else {
			// doEdit() created a new reordered potential — restore the original
			node.setPotential(oldPotential);
		}
	}
}