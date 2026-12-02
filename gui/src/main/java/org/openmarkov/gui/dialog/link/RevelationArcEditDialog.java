
/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.link;

import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.gui.dialog.common.OkCancelDialog;

import java.awt.*;
import java.text.MessageFormat;

/**
 * Dialog that edits the revealing conditions of a link: the states of the parent, or the intervals of its values when
 * it is numeric, that reveal the child. The changes are recorded in a sub-history of edits of the network, which OK
 * keeps and Cancel undoes.
 */
@SuppressWarnings("serial") public class RevelationArcEditDialog extends OkCancelDialog {
	private final Link<Node> link;
	/***
	 * Jpanel showing the values table of the first node
	 */
	private RevelationArcPanel revelationArcPanel;

	/**
	 * Creates the dialog for {@code link} and opens a sub-history of edits in its network.
	 */
	public RevelationArcEditDialog(Window owner, Link<Node> link) {
		super(owner);
		this.link = link;
        link.getFrom().getProbNet().getPNESupport().openNewSubEditHistory();
		initialize();
		setLocationRelativeTo(owner);
		setMinimumSize(new Dimension(750, 450));
		setResizable(true);
	}

	/**
	 * This method configures the dialog box.
	 */
	private void initialize() {
        Node node2 = link.getTo();
		String title = "";
		if (link != null) {
            MessageFormat messageForm = new MessageFormat(stringDatabase.getString("RevelationArcDialog.Title"));
			Object[] labelArgs = new Object[] { node2.getName() };
			title = messageForm.format(labelArgs);
		}
		setTitle(title);
		configureComponentsPanel();
		pack();
	}

	/**
	 * Sets up the panel where all components, except the buttons of the buttons
	 * panel, will be appear.
	 */
	private void configureComponentsPanel() {
		getComponentsPanel().setLayout(new BorderLayout(5, 5));
		getComponentsPanel().add(getRevelationArcPanel(), BorderLayout.CENTER);
	}

	private RevelationArcPanel getRevelationArcPanel() {
		if (this.revelationArcPanel == null) {
			this.revelationArcPanel = new RevelationArcPanel(link);
		}
		return revelationArcPanel;
	}

	/**
	 * Fills the panel with the revealing conditions of the link, shows the dialog and returns the button the user
	 * pressed to close it.
	 */
    public ChosenOption requestValues() {
		revelationArcPanel.setFieldsFromProperties(link);
		setVisible(true);
        return getSelectedOption();
	}

	/**
	 * Closes the sub-history of edits, keeping the changes made in the panel.
	 *
	 * @return always true, so the dialog closes
	 */
	@Override protected boolean doOkClickBeforeHide() {
		getRevelationArcPanel().saveChanges();
        link.getFrom().getProbNet().getPNESupport().closeSubEditHistory();
		return true;
	}

	/**
	 * Undoes the changes made in the panel.
	 */
	@Override protected void doCancelClickBeforeHide() {
        link.getFrom().getProbNet().getPNESupport().cancelLastSubEditHistory();
	}
}
