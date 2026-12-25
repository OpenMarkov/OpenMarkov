/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.core;

import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.action.base.PNEdit;

import javax.swing.JOptionPane;
import org.openmarkov.core.model.network.constraint.NetworkChange;
import java.util.List;

/**
 * Edit that changes the purpose of a node.
 *
 * @version 1.0
 * @author Miguel Palacios
 */
@SuppressWarnings("serial")

public class PurposeEdit extends PNEdit {
	/**
	 * The last purpose before the edition
	 */
	private final String lastPurpose;
	/**
	 * The new purpose after the edition
	 */
	private final String newPurpose;
	/**
	 * The edited node
	 */
    private final Node node;

	public PurposeEdit(Node node, String newPurpose) {
		super(node.getProbNet());
		this.lastPurpose = node.getPurpose();
		this.newPurpose = newPurpose;
		this.node = node;
	}
	
	@Override protected List<NetworkChange> changes() {
		return List.of(new NetworkChange.PurposeChanged(node, newPurpose));
	}

	@Override protected void doEdit() {
		node.setPurpose(newPurpose);
	}
    
	public Node getNode() {
		return node;
	}

	/**
	 * Gets the new purpose after the edition
	 *
	 * @return the new purpose
	 */
	public String getNewPurpose() {
		return newPurpose;
	}

	/**
	 * Gets the last purpose before the edition
	 *
	 * @return the last purpose
	 */
	public String getLastPurpose() {
		return lastPurpose;
	}
}

