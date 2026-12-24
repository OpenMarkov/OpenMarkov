/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.constraint;

import org.openmarkov.core.action.base.ConstraintChecker;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.StateAction;
import org.openmarkov.core.action.core.AddNodeEdit;
import org.openmarkov.core.action.core.NetworkAgentEdit;
import org.openmarkov.core.action.core.NodeAgentEdit;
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
	@Override public void checkEdit(PNEdit edit, ConstraintChecker constraintChecker) {
		if (edit instanceof AddNodeEdit addNode && addNode.getVariable().getAgent() != null) {
			constraintChecker.addException(new ConstraintViolatedException.OnlyOneAgentAllowed(this, addNode.getVariable()));
		}
		if (edit instanceof NodeAgentEdit nodeAgent && nodeAgent.getNewAgent() != null) {
			constraintChecker.addException(new ConstraintViolatedException.OnlyOneAgentAllowed(this, nodeAgent.getNode().getVariable()));
		}
		if (edit instanceof NetworkAgentEdit networkAgent && networkAgent.getStateAction() != StateAction.REMOVE
				&& networkAgent.leavesAgents()) {
			constraintChecker.addException(new ConstraintViolatedException.OnlyOneAgentAllowedInNetwork(this, edit.getProbNet()));
		}
	}
}
