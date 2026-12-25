/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.network;

import java.awt.Component;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import org.openmarkov.core.action.core.CycleLengthEdit;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.core.model.network.CycleLength;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.CycleLength.Unit;
import org.openmarkov.core.model.network.constraint.OnlyAtemporalVariables;
import org.openmarkov.core.model.network.type.DESNetworkType;
import org.openmarkov.core.localize.StringDatabase;

/**
 * Tab of {@link NetworkPropertiesDialog} that shows and sets the cycle length of a network: a number and a unit of
 * time. For a network of events it only shows and sets the unit of time. The panel is empty for a network restricted
 * to atemporal variables.
 */
public class NetworkTemporalOptionsPanel extends JPanel {
	
	private static final long serialVersionUID = -7384917480313414961L;
	
	protected final StringDatabase stringDatabase = StringDatabase.getUniqueInstance();
	
	private ProbNet probNet;
	private JComboBox<String> temporalUnits; 
	private JTextField unitScale;
	private Unit probNetUnit;
	private double probNetScale;
    
    
    /**
	 * Constructor. If the probNet is not constrained to atemporal
	 * variables only, the panel is activated
	 *
	 * @param probNet    the network whose cycle length is shown
	 */
	public NetworkTemporalOptionsPanel(ProbNet probNet) {
		this.setName("NetworkTemporalOptionsPanel");
		this.probNet = probNet;
        if (!probNet.hasConstraintOfClass(OnlyAtemporalVariables.class)) {
			initialize();
		}
	}
	
	/**
	 * Initialises temporal units and its scales 
	 */
	private void initialize() {
		if (hasOnlyTimeUnit()) {
			add(new JLabel(stringDatabase.getString("NetworkTemporalOptionsPanel.TemporalOptions.TimeUnit")));
		} else {
			add(getUnitScale());
		}
		add(getTemporalUnits());
		
		// Opening the tab does not change the network: a network without a cycle length shows the default one
		CycleLength temporalUnit = probNet.getCycleLength() != null ? probNet.getCycleLength() : new CycleLength();
		probNetUnit = temporalUnit.getUnit();
		probNetScale = temporalUnit.getValue();

		temporalUnits.setSelectedIndex(probNetUnit.ordinal());
		temporalUnits.addActionListener(_ -> applyCycleLength());
		if (unitScale != null) {
			unitScale.setText(String.valueOf(probNetScale));
			unitScale.addFocusListener(new FocusAdapter() {
				@Override public void focusLost(FocusEvent e) {
					applyCycleLength();
				}
			});
		}
	}
	
	/** @return whether the network is one of events, which has a unit of time but no cycles */
	private boolean hasOnlyTimeUnit() {
		return probNet.getNetworkType() instanceof DESNetworkType;
	}
	
	private void reset(){
		removeAll();
		temporalUnits = null;
		unitScale = null;
	}
	
	private Component getTemporalUnits() {
		if (temporalUnits == null) {
			temporalUnits = new JComboBox<String>();
			temporalUnits.setName("cycleLengthUnit");
			String texts = hasOnlyTimeUnit() ? "NetworkTemporalOptionsPanel.TemporalOptions.TimeUnit."
					: "NetworkTemporalOptionsPanel.TemporalOptions.Unit.";
			for (Unit unit : Unit.values()) {
				temporalUnits.addItem(stringDatabase.getString(texts + unit));
			}
		}
		return temporalUnits;
	}

	private Component getUnitScale() {
		if (unitScale == null) {
			unitScale = new JTextField();
			unitScale.setName("cycleLengthValue");
		}
		return unitScale;
	}

	/**
	 * Gives the network the cycle length written in the panel, if it is a different one, through an edit that can be
	 * undone. A length that nobody has changed is not checked: the one that a file brings is kept, whatever it is.
	 * The panel calls it when the user leaves the box of the length or chooses another unit.
	 *
	 * @return false, without changing the network, if the length is not a positive number
	 */
	public boolean applyCycleLength() {
		if (temporalUnits == null || probNet.hasConstraintOfClass(OnlyAtemporalVariables.class)) {
			return true;
		}
		String written = unitScale == null ? String.valueOf(probNetScale) : unitScale.getText().trim();
		if (written.equals(String.valueOf(probNetScale))
				&& Unit.values()[temporalUnits.getSelectedIndex()] == probNetUnit) {
			return true;
		}
		double value;
		try {
			value = Double.parseDouble(written);
		} catch (NumberFormatException e) {
			value = Double.NaN;
		}
		if (!(value > 0) || Double.isInfinite(value)) {
			return false;
		}
		Unit unit = Unit.values()[temporalUnits.getSelectedIndex()];
		CycleLength current = probNet.getCycleLength();
		if (current == null || current.getUnit() != unit || current.getValue() != value) {
			try {
				new CycleLengthEdit(probNet, new CycleLength(unit, value)).executeEdit();
			} catch (DoEditException e) {
				throw new UnreachableException(e);
			}
		}
		probNetUnit = unit;
		probNetScale = value;
		return true;
	}

	/**
	 * Empties the panel and, if {@code probNet} is not restricted to atemporal variables, fills it again for that
	 * network. The dialog calls it to know whether to show this tab.
	 *
	 * @return whether the panel applies to {@code probNet}, that is, whether the network is not restricted to
	 * atemporal variables
	 */
	public boolean update(ProbNet probNet) {
		this.probNet = probNet;
		reset();
		boolean isUsable = !probNet.hasConstraintOfClass(OnlyAtemporalVariables.class);
		if (isUsable) {
			initialize();
		}
		return isUsable;
	}
}
