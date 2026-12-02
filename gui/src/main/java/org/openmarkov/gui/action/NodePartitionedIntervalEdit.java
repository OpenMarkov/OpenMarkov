/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.action;

import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.StateAction;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.PartitionedInterval;

/**
 * Edit that changes, in place, one limit of the partitioned interval of a node's variable. With
 * {@code MODIFY_DELIMITER_INTERVAL} it switches whether the limit belongs to the interval on its left or on its right;
 * with {@code MODIFY_VALUE_INTERVAL} it sets the limit to {@link #getNewValue()}, which nothing assigns, so it is 0.
 *
 * @author Miguel Palacios
 * @version 1.0 21/12/10
 */
public class NodePartitionedIntervalEdit extends PNEdit {

	private static final long serialVersionUID = 1L;
	/**
	 * The predefined increment for new intervals
	 */
    private static final int increment = 2;
	/**
	 * The state index that partitioned interval belongs to.
	 */
	private final int indexState;
	/**
	 * The node edited
	 */
    private final Node node;
	/**
	 * Action to do with the partitioned interval
	 */
	private final StateAction stateAction;
	/**
	 * The current partitioned interval
	 */
	private final PartitionedInterval currentPartitionedInterval;

	/**
	 * A boolean that specify if the edition is in the lower limit
	 * (value or symbol)
	 */
	private final boolean lower;
	/**
	 * The new limit value
	 */
	private double newValue;

	/**
	 * The last value contained in PartitionedInterval
	 */
	private double lastValue;

	/**
     * Creates the edit for the lower or upper limit of one subinterval.
	 *
	 * @param node        The node whose variable has the partitioned interval to be edited.
	 * @param stateAction The action to do in this edit: {@code MODIFY_DELIMITER_INTERVAL} or
	 *                    {@code MODIFY_VALUE_INTERVAL}; any other does nothing.
	 * @param indexState  The index of the subinterval: its lower limit has index {@code indexState} and its upper
	 *                    limit {@code indexState + 1}.
	 * @param lower       true to edit the lower limit of the subinterval, false to edit the upper one
	 */
	public NodePartitionedIntervalEdit(Node node, StateAction stateAction, int indexState, boolean lower) {
		super(node.getProbNet());
		this.node = node;
		this.indexState = indexState;
		this.stateAction = stateAction;
		this.lower = lower;
		this.currentPartitionedInterval = node.getVariable().
				getPartitionedInterval();

	}

	
	@Override protected void doEdit() {

		switch (stateAction) {
		case MODIFY_DELIMITER_INTERVAL:
			if (lower) {
				currentPartitionedInterval.changeLimit(indexState, currentPartitionedInterval.getLimit(indexState),
						!currentPartitionedInterval.getBelongsToLeftSide(indexState));
			} else {
				currentPartitionedInterval
						.changeLimit(indexState + 1, currentPartitionedInterval.getLimit(indexState + 1),
								!currentPartitionedInterval.getBelongsToLeftSide(indexState + 1));
			}
			break;
		case MODIFY_VALUE_INTERVAL:
			if (lower)
				currentPartitionedInterval
						.changeLimit(indexState, newValue, currentPartitionedInterval.getBelongsToLeftSide(indexState));
			else

				currentPartitionedInterval.changeLimit(indexState + 1, newValue, currentPartitionedInterval.
						getBelongsToLeftSide(indexState + 1));
			break;

		}

	}
    
    @Override public void undo() {
		super.undo();
		switch (stateAction) {
		case MODIFY_DELIMITER_INTERVAL:
			if (lower) {
				currentPartitionedInterval.changeLimit(indexState, currentPartitionedInterval.getLimit(indexState),
						!currentPartitionedInterval.getBelongsToLeftSide(indexState));
			} else {
				currentPartitionedInterval
						.changeLimit(indexState + 1, currentPartitionedInterval.getLimit(indexState + 1),
								!currentPartitionedInterval.getBelongsToLeftSide(indexState + 1));
			}
			break;
		case MODIFY_VALUE_INTERVAL:
			if (lower)
				currentPartitionedInterval.changeLimit(indexState, lastValue,
						currentPartitionedInterval.getBelongsToLeftSide(indexState));
			else
				currentPartitionedInterval.changeLimit(indexState + 1, lastValue, currentPartitionedInterval.
						getBelongsToLeftSide(indexState + 1));
			break;

		}

	}

	public Node getNode() {
		return node;
	}

	/**
	 * Returns true if the edit changes the lower limit of the subinterval, false if it changes the upper one.
	 */
	public boolean getLower() {
		return lower;
	}

	/**
	 * Returns the value that {@code MODIFY_VALUE_INTERVAL} gives the limit.
	 */
	public Double getNewValue() {
		return newValue;
	}

}
