/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.treeadd;

import org.openmarkov.core.model.network.potential.treeadd.Threshold;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDQuestion;

import javax.swing.*;

/**
 * Panel for editing the lower and upper bounds (thresholds) of a continuous
 * interval in a TreeADD branch.
 */
@SuppressWarnings("serial") public class ChangeIntervalPanel extends JPanel {
	final String[] intervalLowerSymbols = new String[] { "[", "(" };
	final String[] intervalUpperSymbols = new String[] { "]", ")" };
	private final JTextField minText;
	private final JTextField maxText;
	private final Threshold min;
	private final Threshold max;
	private final JComboBox<String> jComboBoxUpperSymbol;
	private final JComboBox<String> jComboBoxLowerSymbol;

	/**
	 * Fills the fields with the bounds of the interval of {@code treeBranch}, a branch of {@code parentQuestion}. A bound
	 * equal to the matching end of the domain of the variable it asks for, included or left out as in the domain,
	 * cannot be edited.
	 */
	public ChangeIntervalPanel(TreeADDBranch treeBranch, TreeADDQuestion parentQuestion) {
		min = treeBranch.getLowerBound();
		max = treeBranch.getUpperBound();
        
        float minDomainLimit = (float) parentQuestion.getVariable().getPartitionedInterval().getMin();
        float maxDomainLimit = (float) parentQuestion.getVariable().getPartitionedInterval().getMax();

		boolean isLeftClosed = parentQuestion.getVariable().getPartitionedInterval().isLeftClosed(); // true -> [) 
		boolean isRightClosed = parentQuestion.getVariable().getPartitionedInterval().isRightClosed();
		boolean minBelongsToLeftDomain = !isLeftClosed;
		boolean maxBelongsToLeftDomain = isRightClosed;

		minText = new JTextField(String.valueOf(min.getLimit()));
		minText.setBounds(68, 64, 86, 20);
		minText.setColumns(10);

		maxText = new JTextField(String.valueOf(max.getLimit()));
		maxText.setBounds(189, 64, 86, 20);
		maxText.setColumns(10);

		jComboBoxLowerSymbol = new JComboBox<String>(intervalLowerSymbols);
		if (min.belongsToLeft()) {// "(" intervalLowerSymbols [1]
			jComboBoxLowerSymbol.setSelectedItem(intervalLowerSymbols[1]);
		} else if (!min.belongsToLeft()) {// "[" intervalLowerSymbols [0]
			jComboBoxLowerSymbol.setSelectedItem(intervalLowerSymbols[0]);
		}
		jComboBoxLowerSymbol.setBounds(10, 64, 48, 20);

		jComboBoxUpperSymbol = new JComboBox<String>(intervalUpperSymbols);
		if (max.belongsToLeft()) {// "]" intervalUpperSymbols [0]
			jComboBoxUpperSymbol.setSelectedItem(intervalUpperSymbols[0]);
		} else if (!max.belongsToLeft()) {// ")" intervalUpperSymbols [1]
			jComboBoxUpperSymbol.setSelectedItem(intervalUpperSymbols[1]);
		}
		jComboBoxUpperSymbol.setBounds(285, 64, 48, 20);
		setLayout(null);

		if (min.getLimit() == minDomainLimit && min.belongsToLeft() == minBelongsToLeftDomain) {
			minText.setEditable(false);
			jComboBoxLowerSymbol.setEnabled(false);
		}
		if (max.getLimit() == maxDomainLimit && max.belongsToLeft() == maxBelongsToLeftDomain) {
			maxText.setEditable(false);
			jComboBoxUpperSymbol.setEnabled(false);
		}

		JLabel lblNewLabel = new JLabel("   ,   ");
		lblNewLabel.setBounds(160, 64, 22, 20);
		//add(lblNewLabel);
		add(jComboBoxLowerSymbol);
		add(minText);
		add(lblNewLabel);
		add(maxText);
		add(jComboBoxUpperSymbol);
	}

	public JTextField getMin() {
		return minText;
	}

	public JTextField getMax() {
		return maxText;
	}

	/**
	 * Returns the combo box with the symbol of the lower bound: {@code (} when the bound value is left out of the
	 * interval, {@code [} when it is included.
	 */
	public JComboBox<String> minBelongsToLeft() {
		return jComboBoxLowerSymbol;
	}

	/**
	 * Returns the combo box with the symbol of the upper bound: {@code ]} when the bound value is included in the
	 * interval, {@code )} when it is left out.
	 */
	public JComboBox<String> maxBelongsToLeft() {
		return jComboBoxUpperSymbol;
	}
}
