/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog;

import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.gui.dialog.common.DialogBase;
import org.openmarkov.gui.menutoolbar.toolbar.InferenceToolBar;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

/**
 * Modal dialog where the user chooses between automatic and manual propagation of the evidence in a network editor
 * panel.
 *
 * @author asaez
 * @version 1.0
 */
public class PropagationOptionsDialog extends DialogBase {
	private static final long serialVersionUID = 1912979194800110113L;
	protected final StringDatabase stringDatabase = StringDatabase.getUniqueInstance();
	/**
	 * Group of the two radio buttons, for automatic and for manual propagation.
	 */
    final ButtonGroup buttonGroup = new ButtonGroup();

	/**
	 * Builds the dialog with the current propagation mode of {@code networkEditorPanel} selected; the caller shows it.
	 *
	 * @param owner              window relative to which the dialog is placed.
	 * @param networkEditorPanel the editor panel whose propagation mode the dialog sets.
	 * @param inferenceToolBar   the inference tool bar whose evidence case name is updated when the user accepts in
	 *                           inference mode.
	 */
	public PropagationOptionsDialog(Window owner, NetworkEditorPanel networkEditorPanel, InferenceToolBar inferenceToolBar) {
		super(owner);
		JPanel principalPanel = new JPanel();
		JPanel textPanel = new JPanel();
		JPanel radioButtonsPanel = new JPanel();
		JPanel buttonsPanel = new JPanel();
        JButton okButton = new JButton(stringDatabase.getString("OptionsInferenceDialog.jButtonOK"));
        JButton cancelButton = new JButton(stringDatabase.getString("OptionsInferenceDialog.jButtonCancel"));
        setTitle(stringDatabase.getString("OptionsInferenceDialog.Title"));
		this.getContentPane().setLayout(new BorderLayout());
		this.getContentPane().add(principalPanel, BorderLayout.CENTER);
		principalPanel.setLayout(new BorderLayout());
		textPanel.setLayout(new GridLayout(2, 1));
		principalPanel.add(textPanel, BorderLayout.NORTH);
		radioButtonsPanel.setLayout(new GridLayout(2, 1));
		JRadioButton jRadioButton1 = new JRadioButton(
                stringDatabase.getString("OptionsInferenceDialog.optionAuto"));
        jRadioButton1.setActionCommand(stringDatabase.getString("OptionsInferenceDialog.optionAuto"));
		JRadioButton jRadioButton2 = new JRadioButton(
                stringDatabase.getString("OptionsInferenceDialog.optionManual"));
        jRadioButton2.setActionCommand(stringDatabase.getString("OptionsInferenceDialog.optionManual"));
		radioButtonsPanel.add(jRadioButton1);
		radioButtonsPanel.add(jRadioButton2);
		if (networkEditorPanel.isAutomaticPropagation()) {
			jRadioButton1.setSelected(true);
		} else {
			jRadioButton2.setSelected(true);
		}

		buttonGroup.add(jRadioButton1);
		buttonGroup.add(jRadioButton2);
		principalPanel.add(radioButtonsPanel, BorderLayout.CENTER);
		buttonsPanel.add(okButton);
		buttonsPanel.add(cancelButton);
		principalPanel.add(buttonsPanel, BorderLayout.SOUTH);
		PropagationOptionsDialogListener optionsInferenceDialogListener = new PropagationOptionsDialogListener(this,
																											   networkEditorPanel, inferenceToolBar);
		okButton.addActionListener(optionsInferenceDialogListener);
		cancelButton.addActionListener(optionsInferenceDialogListener);
		setDefaultButton(okButton);
		setCancelButton(cancelButton);
        this.setIconImage(new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB_PRE));
		pack();
		setMinimumSize(new Dimension(300, getHeight()));
		setLocationRelativeTo(owner);
		setModal(true);
	}

	/**
	 * This method returns the button group contained by this dialog.
	 *
	 * @return the button group contained by this dialog.
	 */
	public ButtonGroup getButtonGroup() {
		return buttonGroup;
	}
}
