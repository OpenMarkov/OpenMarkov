/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.gui;

import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.learning.core.algorithm.ConfiguredLearningAlgorithm;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmDescription;
import org.openmarkov.learning.core.algorithm.LearningParameters;

import javax.swing.BorderFactory;
import javax.swing.GroupLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.WindowConstants;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/**
 * Base class for the dialogs that edit the parameters of a learning algorithm. It starts with the default parameters
 * of the algorithm and keeps those the user accepts; {@link #configured()} gives the algorithm with them. It provides
 * a standard layout with an alpha (Laplace correction) field and an Accept button, and subclasses add their own fields.
 * <p>
 * A new dialog is annotated with {@link AlgorithmConfiguration} and added to the list
 * {@link AlgorithmConfigurationManager#DIALOG_CLASSES}: the program does not search for dialogs, it knows only those in
 * that list. A test fails if an annotated class is missing from it.
 *
 * @author joliva
 * @author ibermejo
 * @author Manuel Arias
 */
public abstract class AlgorithmParametersDialog<P extends LearningParameters> extends JDialog {

	protected final StringDatabase stringDatabase = StringDatabase.getUniqueInstance();

	/** The algorithm with the parameters accepted last. */
	private ConfiguredLearningAlgorithm<P> configured;

	/**
	 * Text field for the alpha parameter, created by {@link #initStandardLayout}.
	 */
	protected JTextField alphaText;
    
    protected JLabel alphaLabel;
	
	/**
	 * The main panel containing the algorithm fields, created by {@link #initStandardLayout}.
	 */
	protected JPanel mainPanel;

	/**
	 * Creates the dialog with the alpha label and field, without laying them out: the subclass
	 * constructor must call {@link #initStandardLayout}.
	 *
	 * @param parent      the parent frame
	 * @param modal       whether the dialog is modal
	 * @param description the algorithm whose parameters the dialog edits
	 */
	protected AlgorithmParametersDialog(Frame parent, boolean modal, LearningAlgorithmDescription<P> description) {
		super(parent, modal);
        this.configured = ConfiguredLearningAlgorithm.withDefaults(description);
        alphaText = new JTextField(5);
        alphaText.setText(Double.toString(parameters().alpha()));
        alphaLabel = new JLabel(stringDatabase.getString("Learning.Alpha") + ":");
        alphaLabel.setToolTipText(stringDatabase.getString("Learning.Alpha.Tooltip"));
	}

	/**
	 * A label-field pair to be added to the dialog above the alpha row.
	 */
	public record FieldRow(JLabel label, JComponent field) {}

	/**
	 * Builds the standard dialog layout: a titled panel containing the given custom fields,
	 * an alpha parameter row, and an Accept button. The alpha row is left out when a subclass has
	 * already placed {@link #alphaLabel} and {@link #alphaText} among its custom fields.
	 * Subclasses should call this from their constructor after creating any custom fields they need.
	 *
	 * @param titleKey       localization key for the dialog title and panel border
	 * @param customFieldRows label-field pairs to place above the alpha row (may be empty)
	 */
	protected void initStandardLayout(String titleKey, FieldRow... customFieldRows) {
		setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
		setTitle(stringDatabase.getString(titleKey));
		setLocationRelativeTo(getParent());

		mainPanel = new JPanel(new GridBagLayout());
		JPanel panel = mainPanel;
		panel.setBorder(BorderFactory.createTitledBorder(stringDatabase.getString(titleKey)));
        
        JButton acceptButton = new JButton(stringDatabase.getString("Learning.Ok"));
		acceptButton.addActionListener(evt -> {
			try {
				this.configured = this.configured.with(readParameters(readAlpha()));
				setVisible(false);
			} catch (InvalidArgumentException e) {
				throw new UnrecoverableException(e);
			}
		});

		GridBagConstraints lc = new GridBagConstraints();
		lc.anchor = GridBagConstraints.WEST;
		lc.insets = new Insets(6, 8, 6, 6);

		GridBagConstraints fc = new GridBagConstraints();
		fc.gridx = 1;
		fc.anchor = GridBagConstraints.WEST;
		fc.fill = GridBagConstraints.HORIZONTAL;
		fc.weightx = 1.0;
		fc.insets = new Insets(6, 0, 6, 8);

		int row = 0;
		for (FieldRow fr : customFieldRows) {
			lc.gridy = row;
			fc.gridy = row;
			panel.add(fr.label(), lc);
			panel.add(fr.field(), fc);
			row++;
		}
        
        if (alphaLabel.getParent() == null && alphaText.getParent() == null) {
            lc.gridy = row;
            fc.gridy = row;
            panel.add(alphaLabel, lc);
            panel.add(alphaText, fc);
            row++;
        }

		GridBagConstraints bc = new GridBagConstraints();
		bc.gridy = row;
		bc.gridwidth = 2;
		bc.anchor = GridBagConstraints.CENTER;
		bc.insets = new Insets(12, 8, 8, 8);
		panel.add(acceptButton, bc);

		GroupLayout layout = new GroupLayout(getContentPane());
		getContentPane().setLayout(layout);
		layout.setHorizontalGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
				.addGroup(layout.createSequentialGroup().addContainerGap()
						.addComponent(panel, GroupLayout.PREFERRED_SIZE,
								GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
						.addContainerGap(GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)));
		layout.setVerticalGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
				.addGroup(layout.createSequentialGroup().addContainerGap()
						.addComponent(panel, GroupLayout.PREFERRED_SIZE,
								GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
						.addContainerGap(GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)));
		pack();
	}

	/**
	 * Returns the parameters written in the fields, with {@code alpha}; called when Accept is clicked. If it throws
	 * {@link InvalidArgumentException}, the parameters accepted before are kept.
	 */
	protected abstract P readParameters(double alpha);

	/**
	 * Returns the alpha written in its field.
	 *
	 * @throws InvalidArgumentException if it is not a number
	 */
	private double readAlpha() {
		try {
			return Double.parseDouble(alphaText.getText());
		} catch (NumberFormatException e) {
			throw new InvalidArgumentException(null, "alpha", "must be between 0 and 1");
		}
	}

	/** The parameters accepted last, or the default ones. */
	protected P parameters() {
		return this.configured.parameters();
	}

	/** The algorithm with the parameters accepted last, or with the default ones. */
	public ConfiguredLearningAlgorithm<P> configured() {
		return this.configured;
	}

	/** Returns the names of the metrics of the algorithm, as its description gives them. */
	protected String[] algorithmMetrics() {
		return this.configured.description().metrics().toArray(String[]::new);
	}

	/**
	 * Returns a text with the parameters of the algorithm, shown in the learning dialog below the
	 * algorithm.
	 */
	public abstract String getDescription();
}
