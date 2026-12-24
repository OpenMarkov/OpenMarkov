/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.constraint;

import org.openmarkov.core.action.base.ConstraintChecker;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.core.AddNodeEdit;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.network.GraphNetwork;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;

import java.util.List;

/**
 * Constraint that allows only chance nodes.
 */
public class OnlyChanceNodes
		extends PNConstraint {
    
    @Override public void checkProbNet(GraphNetwork probNet, ConstraintChecker constraintChecker) {
		List<Node> nodes = probNet.getNodes();
		for (Node node : nodes) {
			if (node.getNodeType() != NodeType.CHANCE) {
                constraintChecker.addException(new ConstraintViolatedException.OnlyChanceNodesAllowed(this, node.getVariable()));
			}
		}
	}
	
	/** Refuses a new node that is not a chance node. */
	@Override public void checkEdit(PNEdit edit, ConstraintChecker constraintChecker) {
		if (edit instanceof AddNodeEdit addNode && addNode.getNodeType() != NodeType.CHANCE) {
			constraintChecker.addException(new ConstraintViolatedException.OnlyChanceNodesAllowed(this, addNode.getVariable()));
		}
	}
}
