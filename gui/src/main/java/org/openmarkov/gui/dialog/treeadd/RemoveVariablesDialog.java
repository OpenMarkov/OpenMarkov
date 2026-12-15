/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.treeadd;

import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDQuestion;
import org.openmarkov.gui.dialog.common.OkCancelDialog;

import javax.swing.*;
import java.awt.*;

/**
 * Dialog for selecting variables to remove from the potential of a leaf of a tree. It does not change the potential:
 * the caller reads the check boxes after {@link #requestValues()}.
 */
@SuppressWarnings("serial") public class RemoveVariablesDialog extends OkCancelDialog {

	private RemoveVariablesCheckBoxPanel removeVariablesCheckBoxPanel;
	private final TreeADDBranch treeADDBranch;
	private final TreeADDQuestion parentQuestion;

	public RemoveVariablesDialog(Window owner, TreeADDBranch treeADDBranch, TreeADDQuestion parentQuestion) {
		super(owner);
		// Named as the entry of the menu that opens it (error 181)
		setTitle(stringDatabase.getString("TreeADD.RemoveVariables"));
		this.treeADDBranch = treeADDBranch;
		this.parentQuestion = parentQuestion;
		initialize();
		setLocationRelativeTo(owner);
		setMinimumSize(new Dimension(100, 100));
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
		/*dialogStringResource =
				StringResourceLoader.getUniqueInstance().getBundleDialogs();
		messageStringResource =
				StringResourceLoader.getUniqueInstance().getBundleMessages();
		setTitle(dialogStringResource
				.getValuesInAString("NodePotentialDialog.Title));*/
		getComponentsPanel().setLayout(new BorderLayout(5, 5));
		getComponentsPanel().add(getJPanelVariables(), BorderLayout.CENTER);

	}

	protected JPanel getJPanelVariables() {

		if (removeVariablesCheckBoxPanel == null) {
			removeVariablesCheckBoxPanel = new RemoveVariablesCheckBoxPanel(treeADDBranch, parentQuestion);
			//removeVariablesCheckBoxPanel.setLayout( new FlowLayout() );
			removeVariablesCheckBoxPanel.setName("jPanelRemoveVariables");

		}
		return removeVariablesCheckBoxPanel;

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
	 * before hide the dialog.
	 *
	 * @return true if the dialog box can be closed.
	 */
	@Override protected boolean doOkClickBeforeHide() {
		return true;
	}

	/**
	 * This method carries out the actions when the user press the Cancel button
	 * before hide the dialog.
	 */
	@Override protected void doCancelClickBeforeHide() {

	}
}
