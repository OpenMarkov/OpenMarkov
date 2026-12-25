/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.core;

import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.StateAction;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.constraint.NetworkChange;
import java.util.List;

/**
 * Edit that adds, removes, renames or reorders the agents of a network.
 *
 * @author myebra
 */
@SuppressWarnings("serial") public class NetworkAgentEdit extends PNEdit {

	private final String agentName;
	private final StateAction stateAction;
	private final Object[][] dataTable;


	/**
	 * Creates a new edit that modifies the agents of a network.
	 *
	 * @param probnet     the network whose agents will be modified
	 * @param stateAction the action to perform: ADD, REMOVE, RENAME, UP or DOWN
	 * @param agentName   the name of the agent to add or remove
	 * @param dataTable   for RENAME, UP and DOWN, the new list of agents, one row per agent with its name in the first
	 *                    column; ADD and REMOVE do not use it
	 */
	public NetworkAgentEdit(ProbNet probnet, StateAction stateAction, String agentName,
							Object[][] dataTable) {
		super(probnet);
		this.agentName = agentName;
		this.stateAction = stateAction;
		this.dataTable = dataTable;
	}
	
	public StateAction getStateAction() {
		return stateAction;
	}

	/** Returns whether the network will have some agent once this edit is done. */
	public boolean leavesAgents() {
		return switch (stateAction) {
			case ADD -> true;
			case REMOVE -> probNet.getAgents() != null && probNet.getAgents().stream()
					.anyMatch(agent -> !agent.getString().equals(agentName));
			default -> dataTable.length > 0;
		};
	}

	@Override protected List<NetworkChange> changes() {
		if (stateAction == StateAction.REMOVE) {
			return List.of();
		}
		return List.of(new NetworkChange.NetworkAgentsChanged(leavesAgents()));
	}

	@Override protected void doEdit() {
		probNet.modifyAgent(stateAction,agentName,dataTable);

	}
}
