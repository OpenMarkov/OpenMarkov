/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.treeadd;

import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDQuestion;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Panel with checkboxes for selecting which states to remove (dissociate) from a TreeADD branch.
 */
@SuppressWarnings("serial") public class RemoveStatesCheckBoxPanel extends JPanel {
	private final List<JCheckBox> checkBoxes = new ArrayList<JCheckBox>();
	private final TreeADDBranch branch;
	private final TreeADDQuestion parentQuestion;

	public RemoveStatesCheckBoxPanel(TreeADDBranch branch, TreeADDQuestion parentQuestion) {
		this.branch = branch;
		this.parentQuestion = parentQuestion;
		initialize();
		repaint();
	}

	/**
	 * Adds a check box for each state of the branch; the constructor calls it.
	 */
	public void initialize() {
		setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
		List<State> states = branch.getBranchStates();

		for (State state : states) {

			JCheckBox checkBox = new JCheckBox(state.getName());
			checkBoxes.add(checkBox);
			//checkBox.setAlignmentX((float) 0.5);
			add(checkBox, BorderLayout.CENTER);

		}
	}

	public TreeADDBranch getBranch() {
		return this.branch;
	}

	public TreeADDQuestion getParentQuestion() {
		return this.parentQuestion;
	}

	public List<JCheckBox> getCheckBoxes() {
		return this.checkBoxes;
	}
}
