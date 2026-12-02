/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.treeadd;

import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Panel with a check box for each state of the root variable of a branch of a tree that the branch does not have,
 * for choosing the states to add to it.
 */
@SuppressWarnings("serial") public class AddStatesCheckBoxPanel extends JPanel {
	private final List<JCheckBox> checkBoxes = new ArrayList<JCheckBox>();
	private final TreeADDBranch branch;
	private final TreeADDPotential treeADD;

	public AddStatesCheckBoxPanel(TreeADDBranch branch, TreeADDPotential treeADD) {
		this.branch = branch;
		this.treeADD = treeADD;
		initialize();
		repaint();
	}

	/**
	 * Adds a check box for each state of the root variable of the branch that the branch does not have; the constructor
	 * calls it.
	 */
	public void initialize() {
		setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
		// setLayout(new BorderLayout());
		Variable topVariable = branch.getRootVariable();
		State[] states = topVariable.getStates();

		for (State state : states) {
			if (branch.getBranchStates().contains(state)) {
				continue;
			}
			JCheckBox checkBox = new JCheckBox(state.getName());
			// checkBox.setLayout(new BorderLayout());
			checkBoxes.add(checkBox);
			// checkBox.setAlignmentY((float) 0.0);
			// checkBox.setAlignmentX((float) 0.5);
			add(checkBox, BorderLayout.CENTER);

		}

	}

	public TreeADDBranch getBranch() {
		return this.branch;
	}

	public TreeADDPotential getTreeADDPotential() {
		return this.treeADD;
	}

	public List<JCheckBox> getCheckBoxes() {
		return this.checkBoxes;
	}

}
