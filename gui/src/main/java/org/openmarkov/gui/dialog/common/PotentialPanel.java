/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.common;

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.ThereIsNoPotentialInNodeException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.gui.exception.BinomialPotentialWrongValueException;

import javax.swing.*;
import javax.swing.text.JTextComponent;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;


/**
 * Abstract base class for panels that edit a node's {@link org.openmarkov.core.model.network.potential.Potential}.
 * Concrete implementations are created by {@link PotentialPanelManager}.
 * <p>
 * A new panel is added, with its constructor and the potentials it edits, to the list
 * {@link PotentialPanelManager#PANELS}: the program does not search for panels, it knows only those in that list. A
 * test fails if a panel of the program is missing from it.
 */
@SuppressWarnings("serial") public abstract class PotentialPanel extends JPanel {
	private final List<PanelResizeEventListener> listeners;
	/**
	 * If true, values inside the panel will not be editable
	 */
	private boolean readOnly;

	public PotentialPanel() {
		listeners = new ArrayList<>();
	}

	/**
	 * Fills the panel with the data from the node.
	 *
	 * @param node the node whose potential data should be displayed
	 */
    public abstract void setData(Node node) throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, ThereIsNoPotentialInNodeException;

	/**
	 * Modifies the node according to the changes entered by the user in the panel. This implementation only calls
	 * {@link #close()} and returns {@code true}.
	 */
    public boolean saveChanges() throws BinomialPotentialWrongValueException.ThetaValueIsWrong, BinomialPotentialWrongValueException.NValuesIsWrong, org.openmarkov.core.exception.DoEditException {
		close();
		return true;
	}

	/**
	 * Releases resources or performs cleanup when the panel is closed.
	 */
	public abstract void close();

	public boolean isReadOnly() {
		return readOnly;
	}

	/** Sets whether the relation can only be seen; if so, the controls of the panel are turned off for good. */
	public void setReadOnly(boolean readOnly) {
		this.readOnly = readOnly;
		if (readOnly) {
			turnOffTheControls();
		}
	}

	/** Turns off everything with which the user can change the relation. */
	protected void turnOffTheControls() {
		turnOffTheControlsOf(this);
	}

	private static void turnOffTheControlsOf(Container container) {
		for (Component component : container.getComponents()) {
			switch (component) {
				case AbstractButton _, JComboBox<?> _, JSpinner _, JTable _ -> component.setEnabled(false);
				case JTextComponent text -> text.setEditable(false);
				case JScrollBar _ -> { }
				case Container inner -> turnOffTheControlsOf(inner);
				default -> { }
			}
		}
	}

	/**
	 * Registers a listener to be notified when this panel is resized.
	 *
	 * @param listener the listener to register
	 */
	public void suscribePanelResizeEventListener(PanelResizeEventListener listener) {
		listeners.add(listener);
	}

	/**
	 * Removes a previously registered resize listener.
	 *
	 * @param listener the listener to remove
	 * @return {@code true} if the listener was found and removed
	 */
	public boolean unsuscribePanelResizeEventListener(PanelResizeEventListener listener) {
		return listeners.remove(listener);
	}

	/**
	 * Notifies all registered listeners, with the current size of this panel, that the size it needs has changed.
	 */
	public void notifyPanelResizeEventListeners() {
		PanelResizeEvent event = new PanelResizeEvent(this, getSize());
		for (PanelResizeEventListener listener : listeners) {
			listener.panelSizeChanged(event);
		}
	}

}
