/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.core;

import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.action.base.PNEdit;

/**
 * Edit that changes the relevance of a node.
 *
 * @author Miguel Palacios
 * @version 1.0 21/12/10
 */
@SuppressWarnings("serial") public class RelevanceEdit extends PNEdit {
	/**
	 * The last relevance before the edition
	 */
	private final double lastRelevance;
	/**
	 * The new relevance after the edition
	 */
	private final double newRelevance;
	/**
	 * The edited node
	 */
    private final Node node;

	public RelevanceEdit(Node node, double newRelevance) {
		super(node.getProbNet());
		this.lastRelevance = node.getRelevance();
		this.newRelevance = newRelevance;
		this.node = node;
	}
	
	@Override protected void doEdit() {
		node.setRelevance(newRelevance);
	}
    
    @Override public void undo() {
		super.undo();
		node.setRelevance(lastRelevance);
	}

	public double getNewRelevance() {
		return newRelevance;
	}

	public double getLastRelevance() {
		return lastRelevance;
	}
}