/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.menutoolbar.toolbar;

import org.openmarkov.gui.menutoolbar.common.ActionCommands;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;

/**
 * Combo box of the expansion threshold, the whole numbers from 10 down to 0: in inference mode, the nodes whose
 * relevance is at least the threshold are shown expanded. A change of value is sent to the listener as the action
 * {@link ActionCommands#SET_NEW_EXPANSION_THRESHOLD}, whose source is the new value.
 *
 * @author asaez
 * @version 1.0
 */
public class ExpansionThresholdComboBox extends JComboBox implements ItemListener {

	/**
	 * Static field for serializable class.
	 */
	private static final long serialVersionUID = 5380008890004340036L;

	/**
	 * Elements of the comboBox.
	 */
	private static final double[] EXPANSION_THRESHOLD_VALUES = { 10, 9, 8, 7, 6, 5, 4, 3, 2, 1, 0 };

	/**
	 * Data model for the comboBox.
	 */
	private DefaultComboBoxModel comboModel = null;

	/**
	 * Current value of the expansion threshold.
	 */
	private double currentValue;

	/**
	 * Object that listen to the user's actions.
	 */
	private final ActionListener listener;

	/**
	 * Constructor that fills and initialize the comboBox.
	 *
	 * @param newListener object that listens for changes in threshold values.
	 */
	public ExpansionThresholdComboBox(ActionListener newListener) {
		super();
		fillModel();
		setModel(comboModel);
		listener = newListener;
		initialize();
	}

	private void fillModel() {
		comboModel = new DefaultComboBoxModel();
		for (int i = 0; i < EXPANSION_THRESHOLD_VALUES.length; i++) {
			comboModel.addElement(EXPANSION_THRESHOLD_VALUES[i]);
		}
	}

	/**
	 * This method initialises this instance.
	 */
	private void initialize() {
		setEditable(false);
		setExpansionThreshold(5.0);
		addItemListener(this);
	}

	/**
	 * The size its text needs, so that the toolbar neither stretches nor shrinks it.
	 */
	@Override public Dimension getMinimumSize() {
		return getPreferredSize();
	}

	/**
	 * The size its text needs, so that the toolbar neither stretches nor shrinks it.
	 */
	@Override public Dimension getMaximumSize() {
		return getPreferredSize();
	}

	/**
	 * When the selected value differs from the current one, makes it the current value and sends
	 * {@link ActionCommands#SET_NEW_EXPANSION_THRESHOLD} to the listener, with the new value as the source.
	 *
	 * @param e event information.
	 */
	@Override public void itemStateChanged(ItemEvent e) {
		double newValue = (Double) e.getItem();
        if (newValue != currentValue) {
			setExpansionThreshold(newValue);
            listener.actionPerformed(new ActionEvent(newValue, 0, ActionCommands.SET_NEW_EXPANSION_THRESHOLD.getCommandName()));
		}
	}

	/**
	 * This method returns the current expansion threshold value.
	 *
	 * @return the current expansion threshold value.
	 */
	public double getExpansionThreshold() {
		return currentValue;
	}

	/**
	 * Selects the value rounded down, if it is between 0 and 10; otherwise nothing changes. Once the combo box is
	 * built, a change of value is also sent to the listener, as {@link #itemStateChanged} does.
	 *
	 * @param value new value for the Expansion Threshold.
	 */
	public void setExpansionThreshold(double value) {
		if ((value >= 0.0) && (value <= 10.0)) {
			comboModel.setSelectedItem(Math.floor(value));
			currentValue = (Double) comboModel.getSelectedItem();
		}
	}

}
