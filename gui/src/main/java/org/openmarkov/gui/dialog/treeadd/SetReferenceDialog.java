/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.treeadd;

import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.gui.dialog.common.OkCancelDialog;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Dialog for selecting a labeled branch to use as a reference in a TreeADD potential. It offers the labels that the
 * branch can reference, as {@link #labelsThatCanBeReferencedBy} says; on OK, the branch references the chosen one.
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
		for (String label : labelsThatCanBeReferencedBy(branch, treeVariables, rootTreeADDPotential)) {
			labels.addItem(label);
		}
	}

	/**
	 * @return the labels of {@code tree} that {@code branch} can reference: the end of the labeled branch uses only
	 * {@code treeVariables}, and following it does not lead back to {@code branch}
	 */
	static List<String> labelsThatCanBeReferencedBy(TreeADDBranch branch, List<Variable> treeVariables,
													TreeADDPotential tree) {
		List<String> labels = new ArrayList<>();
		tree.getLabeledBranches().forEach((label, labeledBranch) -> {
			if (branch.canReference(labeledBranch)
					&& treeVariables.containsAll(TreeADDEditorPanel.variablesOfTheEndOf(labeledBranch, tree))) {
				labels.add(label);
			}
		});
		return labels;
	}

	@Override protected boolean doOkClickBeforeHide() {
		String selectedLabel = labels.getSelectedItem().toString();
		branch.setReferencedBranch(labeledBranches.get(selectedLabel));
		return true;
	}

}
