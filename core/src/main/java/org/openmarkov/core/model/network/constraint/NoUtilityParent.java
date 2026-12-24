/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.constraint;

import org.openmarkov.core.action.base.ConstraintChecker;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.linkEdits.AddLinkEdit;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.network.GraphNetwork;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;

import java.util.List;

/**
 * Constraint that forbids a utility node to be a parent of a node that is not a utility node.
 */
public class NoUtilityParent
        extends PNConstraint {
    
    @Override public void checkProbNet(GraphNetwork probNet, ConstraintChecker constraintChecker) {
        List<Node> utilityNodes = probNet.getNodes(NodeType.UTILITY);
        for (Node utilityNode : utilityNodes) {
            List<Node> children = probNet.getChildren(utilityNode);
            for (Node child : children) {
                if (child.getNodeType() != NodeType.UTILITY) {
                    constraintChecker.addException(new ConstraintViolatedException.CannotHaveUtilityParent(this, child, utilityNode));
                }
            }
        }
    }
    
    /** Refuses a directed link from a utility node to a node that is not a utility node. */
    @Override public void checkEdit(PNEdit edit, ConstraintChecker constraintChecker) {
        if (edit instanceof AddLinkEdit addLink && addLink.isDirected()) {
            Node parent = addLink.getNodeFrom();
            Node child = addLink.getNodeTo();
            if (parent.getNodeType() == NodeType.UTILITY && child.getNodeType() != NodeType.UTILITY) {
                constraintChecker.addException(new ConstraintViolatedException.CannotHaveUtilityParent(this, child, parent));
            }
        }
    }
    
}
