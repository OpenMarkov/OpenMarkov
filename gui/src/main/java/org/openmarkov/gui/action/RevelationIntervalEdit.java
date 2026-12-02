/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.action;

import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.StateAction;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.PartitionedInterval;

/*****
 * Edit that adds, removes or changes the revealing intervals of a link, supporting undo. ADD appends an interval that
 * starts where the last one ends, REMOVE deletes one, MODIFY_VALUE_INTERVAL sets the lower or upper limit of one, and
 * MODIFY_DELIMITER_INTERVAL switches whether that limit belongs to the interval.
 *
 * @author caroline
 *
 */
@SuppressWarnings("serial") public class RevelationIntervalEdit extends PNEdit {

	/***
	 * The source node of the link whose revealing intervals are edited
	 */
	private final Node from;
	private final Node to;
	private final boolean directed;

	/**
	 * Returns the link of the network, looked up each time because undoing and redoing the drawing of the link replaces
	 * it by another object (error 27 of the pending list).
	 */
	private Link<Node> link() {
		return probNet.getLink(from, to, directed);
	}

	/**
	 * The action to carry out
	 */
	private final StateAction stateAction;

	/****
	 * The new value of the limit
	 */
	private final double newValue;

	/***
	 * The old value of the limit
	 */
	private double oldValue;
	/**
	 * index of the row selected
	 */
	private final int rowSelected;
	/***
	 * Indicates whether the lower limit or upper limit is modified
	 */
	private final boolean isLower;
	/*****
	 * The interval added by ADD or removed by REMOVE, which undo removes or puts back
	 */
	private PartitionedInterval lastInterval;

	/**
	 * Creates an edit that adds, removes or modifies a revealing interval of the link.
	 *
	 * @param link        the link containing the revelation conditions
	 * @param stateAction the action to perform (ADD, REMOVE, MODIFY_VALUE_INTERVAL, MODIFY_DELIMITER_INTERVAL)
	 * @param row         the index of the selected interval row; ADD does not use it
	 * @param newValue    the new limit value (used for value modifications)
	 * @param isLower     whether the modification targets the lower limit ({@code true}) or upper limit ({@code false})
	 */

	public RevelationIntervalEdit(Link<Node> link, StateAction stateAction, int row, double newValue, boolean isLower) {
        super(link.getFrom().getProbNet());
		this.from = link.getFrom();
		this.to = link.getTo();
		this.directed = link.isDirected();
		this.stateAction = stateAction;
		this.rowSelected = row;
		this.newValue = newValue;
		this.isLower = isLower;
	}
	
	@Override protected void doEdit() {

		switch (stateAction) {
		case ADD:
			PartitionedInterval newPartitionedInterval = getNewPartitionedInterval();
			lastInterval = newPartitionedInterval;
			link().addRevealingInterval(newPartitionedInterval);

			break;

		case REMOVE: {
			lastInterval = link().getRevealingIntervals().get(rowSelected);
			link().getRevealingIntervals().remove(rowSelected);
		}
		break;
		case MODIFY_VALUE_INTERVAL: {
			PartitionedInterval currentPartitionedInterval = link().getRevealingIntervals().get(rowSelected);
			int intervalIndex = isLower ? 0 : 1;
			oldValue = currentPartitionedInterval.getLimits()[intervalIndex];
			currentPartitionedInterval.getLimits()[intervalIndex] = newValue;

		}
		break;

		case MODIFY_DELIMITER_INTERVAL: {
			PartitionedInterval currentPartitionedInterval = link().getRevealingIntervals().get(rowSelected);
			int intervalIndex = isLower ? 0 : 1;
			currentPartitionedInterval.getBelongsToLeftSide()[intervalIndex] = !currentPartitionedInterval
					.getBelongsToLeftSide(intervalIndex);
		}
		break;

		}

	}
    
    @Override public void undo() {
		super.undo();
		switch (stateAction) {
		case ADD:
			link().getRevealingIntervals().remove(lastInterval);
			break;
		case REMOVE:
			link().getRevealingIntervals().add(rowSelected, lastInterval);
			break;
		case MODIFY_VALUE_INTERVAL: {
			PartitionedInterval interval = link().getRevealingIntervals().get(rowSelected);
			int intervalIndex = isLower ? 0 : 1;
			interval.getLimits()[intervalIndex] = oldValue;
		}
		break;
		case MODIFY_DELIMITER_INTERVAL: {
			PartitionedInterval interval = link().getRevealingIntervals().get(rowSelected);
			int intervalIndex = isLower ? 0 : 1;
			interval.getBelongsToLeftSide()[intervalIndex] = !interval.getBelongsToLeftSide(intervalIndex);
		}
		break;
		}

	}

	/**
	 * Returns a new interval that starts where the last revealing interval of the link ends and goes up to plus
	 * infinity, or from minus to plus infinity when the link has none. It does not add it to the link.
	 *
	 * @return the new interval
	 */

	private PartitionedInterval getNewPartitionedInterval() {
		if (link().getRevealingIntervals().isEmpty()) {
			return new PartitionedInterval(true, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, false);
        }
        PartitionedInterval interval = link().getRevealingIntervals().get(link().getRevealingIntervals().size() - 1);
        // It starts where the previous one ends: closed if that one leaves the limit out, open if it takes it
        return new PartitionedInterval(!interval.getBelongsToLeftSide(1), interval.getLimit(1),
                                       Double.POSITIVE_INFINITY, false);
    }

}
