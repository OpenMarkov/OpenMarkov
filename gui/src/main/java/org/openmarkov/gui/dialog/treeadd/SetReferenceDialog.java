/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.treeadd;

import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.gui.dialog.common.OkCancelDialog;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.Map;

/**
 * Dialog for selecting a labeled branch to use as a reference in a TreeADD potential. It offers the labels whose
 * potential uses only variables of the tree the branch hangs from; on OK, the branch references the chosen
 * one.
 */
@SuppressWarnings("serial") public class SetReferenceDialog extends OkCancelDialog {

	private final TreeADDBranch branch;
	private final JComboBox<String> labels;
	private final Map<String, TreeADDBranch> labeledBranches;

	/**
	 * @param treeVariables the variables of the tree {@code branch} hangs from
	 */
	public SetReferenceDialog(Window owner, TreeADDBranch branch, List<Variable> treeVariables,
							  TreeADDPotential rootTreeADDPotential) {
		super(owner);
		// Named as the entry of the menu that opens it (error 181)
		setTitle(stringDatabase.getString("TreeADD.SetReference"));
		this.branch = branch;
		labels = new JComboBox<>();
		labels.setSize(new Dimension(150, 25));
		setMinimumSize(new Dimension(200, 100));
		setLocationRelativeTo(owner);
		getComponentsPanel().add(labels, BorderLayout.NORTH);

		labeledBranches = rootTreeADDPotential.getLabeledBranches();
		for (String label : labeledBranches.keySet()) {
			Potential labeledPotential = labeledBranches.get(label).getPotential();
			if (treeVariables.containsAll(labeledPotential.getVariables())) {
				labels.addItem(label);
			}
		}
	}

	@Override protected boolean doOkClickBeforeHide() {
		String selectedLabel = labels.getSelectedItem().toString();
		branch.setReferencedBranch(labeledBranches.get(selectedLabel));
		return true;
	}

}
