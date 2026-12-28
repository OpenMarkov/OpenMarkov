/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.action;

import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.PartitionedInterval;
import org.openmarkov.core.model.network.TemporalNetOperations;

import java.util.List;

/**
 * Edit that replaces the partitioned interval of a node's variable, also in the other time slices, where it leaves as
 * it is an interval with another number of parts.
 */
@SuppressWarnings("serial") public class PartitionedIntervalEdit extends PNEdit {

	private final PartitionedInterval currentPartitionedInterval;

	private final PartitionedInterval newPartitionedInterval;

    private final Node node;

	/**
	 * Creates a new edit that sets the partitioned interval of the given node.
	 *
	 * @param node                     the node whose partitioned interval will be changed
	 * @param newPartitionedInterval   the new partitioned interval to assign
	 */
	public PartitionedIntervalEdit(Node node, PartitionedInterval newPartitionedInterval) {
		super(node.getProbNet());
		this.node = node;
		this.newPartitionedInterval = newPartitionedInterval;
		this.currentPartitionedInterval = node.getVariable().getPartitionedInterval();
	}
	
	@Override protected void doEdit() {
		node.getVariable().setPartitionedInterval(newPartitionedInterval);
		List<Node> otherSlices = TemporalNetOperations.getRelatedNodesOtherTimeSlices(node);
		if (otherSlices == null) {
			return;
		}
		for (Node other : otherSlices) {
			PartitionedInterval replaced = other.getVariable().getPartitionedInterval();
			if (replaced != null && replaced.getNumSubintervals() == newPartitionedInterval.getNumSubintervals()) {
				other.getVariable().setPartitionedInterval(newPartitionedInterval.clone());
			}
		}
	}
}
