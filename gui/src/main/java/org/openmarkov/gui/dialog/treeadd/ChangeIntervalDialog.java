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
import org.openmarkov.gui.dialog.common.OkCancelDialog;

import javax.swing.JOptionPane;
import java.awt.*;

/**
 * Dialog for modifying the threshold values of a continuous interval
 * in a TreeADD branch.
 */
@SuppressWarnings("serial") public class ChangeIntervalDialog extends OkCancelDialog {
	private ChangeIntervalPanel changeIntervalPanel;
	/*
	 * Dialog string resource.
	 */
	// private StringResource dialogStringResource;
	// private TreeADDPotential treeADDParent;
	private final TreeADDBranch treeBranch;
	private final TreeADDQuestion parentQuestion;

	public ChangeIntervalDialog(Window owner, TreeADDBranch treeBranch, TreeADDQuestion parentQuestion) {
		super(owner);
		// Named as the entry of the menu that opens it (error 181)
		setTitle(stringDatabase.getString("TreeADD.ChangeInterval"));
		this.treeBranch = treeBranch;
		this.parentQuestion = parentQuestion;
		// add(checkBoxPanel, BorderLayout.NORTH );
		initialize();
		setLocationRelativeTo(owner);
		setMinimumSize(new Dimension(200, 200));
		setResizable(true);
		pack();
	}

	private void initialize() {
		configureComponentsPanel();
		pack();
	}

	/**
	 * Sets up the panel where all components, except the buttons of the buttons
	 * panel, will be appear.
	 */
	private void configureComponentsPanel() {
		/*
		 * dialogStringResource =
		 * StringResourceLoader.getUniqueInstance().getBundleDialogs();
		 * messageStringResource =
		 * StringResourceLoader.getUniqueInstance().getBundleMessages();
		 * setTitle(dialogStringResource
         * .getValuesInAString("NodePotentialDialog.Title));
		 */
		getComponentsPanel().setLayout(new BorderLayout(5, 5));
		// getComponentsPanel().add( getJPanelChangeInterval(),
		// BorderLayout.CENTER );
		getComponentsPanel().add(getChangeIntervalPanel(), BorderLayout.CENTER);
	}

	protected ChangeIntervalPanel getChangeIntervalPanel() {
		if (changeIntervalPanel == null) {
			setName("NodeDomainValuesTablePanel");
			// changeIntervalPanel = new ChangeIntervalPanel(columnNames,
			// treeADDParent);
			changeIntervalPanel = new ChangeIntervalPanel(treeBranch, parentQuestion);
			// changeIntervalPanel.setBorder(new EmptyBorder(0, 0, 0, 0));
			changeIntervalPanel.setLayout(new FlowLayout());
			changeIntervalPanel.setName("jPanelChangeInterval");
		}
		return changeIntervalPanel;
	}
    
    /**
     * Shows the dialog and returns the button the user closed it with.
     */
    public ChosenOption requestValues() {
		setVisible(true);
        return getSelectedOption();
	}

	/**
	 * This method carries out the actions when the user press the Ok button
	 * before hide the dialog: it is closed only if both limits are numbers and the interval holds some value.
	 *
	 * @return true if the dialog box can be closed.
	 */
	@Override protected boolean doOkClickBeforeHide() {
		ChangeIntervalPanel panel = getChangeIntervalPanel();
		if (!SplitIntervalDialog.isANumber(panel.getMin().getText())
		    || !SplitIntervalDialog.isANumber(panel.getMax().getText())) {
			JOptionPane.showMessageDialog(this, "The limits of the interval must be numbers, such as 1.5.",
			                              "Invalid number", JOptionPane.ERROR_MESSAGE);
			return false;
		}
		Threshold lower = new Threshold(Double.parseDouble(panel.getMin().getText()),
		                                "(".equals(panel.minBelongsToLeft().getSelectedItem()));
		Threshold upper = new Threshold(Double.parseDouble(panel.getMax().getText()),
		                                "]".equals(panel.maxBelongsToLeft().getSelectedItem()));
		if (Threshold.leaveNoValueBetween(lower, upper)) {
			JOptionPane.showMessageDialog(this, "The interval holds no value: its lower limit must be below its upper"
			                                    + " limit.", "Invalid interval", JOptionPane.ERROR_MESSAGE);
			return false;
		}
		return true;
	}

	/**
	 * This method carries out the actions when the user press the Cancel button
	 * before hide the dialog.
	 */
	@Override protected void doCancelClickBeforeHide() {
	}
}
