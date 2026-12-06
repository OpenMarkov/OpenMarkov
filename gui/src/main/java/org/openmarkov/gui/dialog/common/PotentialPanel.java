/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.common;

import org.openmarkov.core.developmentStaticAnalysis.requirements.ImplementationRequirements;
import org.openmarkov.core.developmentStaticAnalysis.requirements.RequiredConstructor;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.ThereIsNoPotentialInNodeException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.gui.exception.BinomialPotentialWrongValueException;

import javax.swing.*;
import java.util.ArrayList;
import java.util.List;


/**
 * Abstract base class for panels that edit a node's {@link org.openmarkov.core.model.network.potential.Potential}.
 * Concrete implementations are instantiated by {@link PotentialPanelManager}; each must have a constructor that takes
 * the {@link Node}, alone or followed by the owner component.
 * <p>
 * A new panel is annotated with {@link PotentialPanelPlugin} and added to the list
 * {@link PotentialPanelManager#PANEL_CLASSES}: the program does not search for panels, it knows only those in that
 * list. A test fails if an annotated class is missing from it.
 */
@ImplementationRequirements(requiresOneOfTheseConstructors = @RequiredConstructor(Node.class))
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

	public void setReadOnly(boolean readOnly) {
		this.readOnly = readOnly;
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
