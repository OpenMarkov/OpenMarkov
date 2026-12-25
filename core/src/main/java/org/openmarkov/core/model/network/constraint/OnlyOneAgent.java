/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.constraint;

import org.openmarkov.core.action.base.ConstraintChecker;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.network.GraphNetwork;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;

import java.util.List;

/**
 * Constraint that forbids agents: neither the network nor any of its variables may have one. A network without
 * this constraint is multiagent.
 *
 * @author myebra
 */
public class OnlyOneAgent
		extends PNConstraint {
    
    @Override public void checkProbNet(GraphNetwork probNet, ConstraintChecker constraintChecker) {
		List<Variable> variables = probNet.getVariables();
		for (Variable variable : variables) {
			if (variable.getAgent() != null) {
                constraintChecker.addException(new ConstraintViolatedException.OnlyOneAgentAllowed(this, variable));
			}
		}
		ProbNet pn = (ProbNet) probNet;
		// Removing every agent leaves an empty list, not a null one: a network without agents.
		if (pn.getAgents() != null && !pn.getAgents().isEmpty()) {
            constraintChecker.addException(new ConstraintViolatedException.OnlyOneAgentAllowedInNetwork(this, pn));
		}
	}
	
	/** Refuses a new node whose variable has an agent, giving an agent to a node and adding an agent to the network. */
	@Override public void checkChange(ProbNet network, NetworkChange change, ConstraintChecker constraintChecker) {
		if (change instanceof NetworkChange.NodeAdded added && added.variable().getAgent() != null) {
			constraintChecker.addException(new ConstraintViolatedException.OnlyOneAgentAllowed(this, added.variable()));
		}
		if (change instanceof NetworkChange.AgentAssigned assigned && assigned.agent() != null) {
			constraintChecker.addException(new ConstraintViolatedException.OnlyOneAgentAllowed(this, assigned.node().getVariable()));
		}
		if (change instanceof NetworkChange.NetworkAgentsChanged agents && agents.leavesAgents()) {
			constraintChecker.addException(new ConstraintViolatedException.OnlyOneAgentAllowedInNetwork(this, network));
		}
	}
}
