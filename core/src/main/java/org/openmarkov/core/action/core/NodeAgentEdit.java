/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.action.core;

import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.StringWithProperties;
import org.openmarkov.core.model.network.constraint.NetworkChange;
import java.util.List;

/**
 * Edit that changes the agent assigned to a node's variable.
 *
 * @author myebra
 */
@SuppressWarnings("serial") public class NodeAgentEdit extends PNEdit {

	private final StringWithProperties currentAgent;
	private final StringWithProperties newAgent;
	private final Node node;

	/**
	 * Creates a new edit that sets the agent of the given node.
	 *
	 * @param node  the node whose agent will be changed
	 * @param agent the new agent to assign
	 */
	public NodeAgentEdit(Node node, StringWithProperties agent) {
		super(node.getProbNet());
		this.node = node;
		this.currentAgent = node.getVariable().getAgent();
		this.newAgent = agent;
	}
	
	public Node getNode() {
		return node;
	}

	/** Returns the agent the node will have; {@code null} if it is left without one. */
	public StringWithProperties getNewAgent() {
		return newAgent;
	}

	@Override protected List<NetworkChange> changes() {
		return List.of(new NetworkChange.AgentAssigned(node, newAgent));
	}

	@Override protected void doEdit() {
		node.getVariable().setAgent(newAgent);
	}
}
