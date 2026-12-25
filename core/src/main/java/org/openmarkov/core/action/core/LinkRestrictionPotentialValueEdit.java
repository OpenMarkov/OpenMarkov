/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.core;

import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.LinkOperations;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.LinkRestrictionPotentialOperations;
import org.openmarkov.core.model.network.constraint.NetworkChange;
import java.util.List;

/**
 * Edit that modifies a single cell value in a link restriction potential table.
 * <p>
 * Marking a pair of states as incompatible also puts at zero the cells of the table of the child for that pair and,
 * in a chance node, spreads the probability of each column changed among the states still allowed.
 */
public class LinkRestrictionPotentialValueEdit extends PNEdit {

	/**
	 * The column of the edited cell in the table
	 */
	private final int col;
	/**
	 * The row of the edited cell in the table
	 */
	private final int row;
	/**
	 * The new value of the cell: 1 for compatible, 0 for incompatible
	 */
	private final Integer newValue;

	/****
	 * The parent node of the link.
	 */
	private final Node node1;
	/****
	 * The child node of the link.
	 */
	private final Node node2;

	/**
	 * The value of the cell before the edit
	 */
	private final int oldValue;

	/**
	 * Creates a new edit for modifying a link restriction value. The link must already have a restriction potential.
	 *
	 * @param link     the link whose restriction potential is being edited
	 * @param newValue the new compatibility value (0 or 1)
	 * @param row      the row in the restriction table; row {@code r} stands for the state of index
	 *                 {@code numStates - r} of the child
	 * @param col      the column in the restriction table; column {@code c} stands for the state of index {@code c - 1}
	 *                 of the parent
	 */
	public LinkRestrictionPotentialValueEdit(Link<Node> link, Integer newValue, int row, int col) {
        super(link.getFrom().getProbNet());
        this.node1 = link.getFrom();
        this.node2 = link.getTo();
		this.col = col;
		this.row = row;
		this.newValue = newValue;
		TablePotential restrictions = link.getRestrictionsPotential();
		int[] offsets = restrictions.getOffsets();
		this.oldValue = (int) restrictions.getValues()[stateIndex1() * offsets[0] + stateIndex2() * offsets[1]];
	}

	public Node getFrom() {
		return node1;
	}

	public Node getTo() {
		return node2;
	}

	/** @return the link of the network, which may be another object than the one this edit was made with */
	private Link<Node> link() {
		return probNet.getLink(node1, node2, true);
	}

	private int stateIndex1() {
		return col - 1;
	}

	private int stateIndex2() {
		return node2.getVariable().getNumStates() - row;
	}

	@Override protected List<NetworkChange> changes() {
		if (newValue != 0) {
			return List.of();
		}
		return List.of(new NetworkChange.LinkRestrictionAdded(node1, node2));
	}

	@Override protected void doEdit() {
		Link<Node> link = link();
		State state1 = node1.getVariable().getStates()[stateIndex1()];
		State state2 = node2.getVariable().getStates()[stateIndex2()];
        LinkOperations.setCompatibilityValue(link, state1, state2, this.newValue);
		if (newValue == 0 && !node2.getPotentials().isEmpty()
				&& node2.getPotentials().getFirst() instanceof TablePotential table) {
			// On a copy, which the method changes in place
			node2.setPotential(table.copy());
			LinkRestrictionPotentialOperations.updatePotentialByAddLinkRestriction(
					node2, link.getRestrictionsPotential(), stateIndex1(), stateIndex2());
		}
	}

	/**
	 * Returns the link restriction potential.
	 *
	 * @return the restriction potential of the link, or {@code null} if the link has none
	 */
	public TablePotential getPotential() {
		return link().getRestrictionsPotential();
	}

	/**
	 * Returns the row position of the edited cell.
	 *
	 * @return the row index
	 */
	public int getRowPosition() {
		return row;
	}

	/**
	 * Returns the column position of the edited cell.
	 *
	 * @return the column index
	 */
	public int getColumnPosition() {
		return col;
	}

	/**
	 * Returns the new value that was set in this edit.
	 *
	 * @return the new compatibility value
	 */
	public Integer getNewValue() {
		return newValue;
	}

	/** @return the value that the cell had before this edit */
	public Integer getOldValue() {
		return oldValue;
	}
}
