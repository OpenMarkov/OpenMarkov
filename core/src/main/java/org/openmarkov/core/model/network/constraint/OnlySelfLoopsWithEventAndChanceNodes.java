package org.openmarkov.core.model.network.constraint;

import org.openmarkov.core.action.base.ConstraintChecker;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.network.GraphNetwork;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;

/**
 * Constraint that allows a directed link from a node to itself only in event and chance nodes.
 *
 * @author cmyago - cmyago adapted it from NoSelfLoop - 31/12/2019 - this constraint is only used in DESNets.
 * 04/10/2023 FI
 * @version 1.1
 */
public class OnlySelfLoopsWithEventAndChanceNodes extends PNConstraint {
    
    @Override public void checkProbNet(GraphNetwork probNet, ConstraintChecker constraintChecker) {
        for (Node node : probNet.getNodes()) {
            if (probNet.isChild(node, node) && !((node.getNodeType() == NodeType.EVENT) || (node.getNodeType() == NodeType.CHANCE))) {
                constraintChecker.addException(new ConstraintViolatedException.OnlySelfLoopsWithEventAndChanceNodesException(this, node));
            }
        }
    }
    
    /** Refuses a directed link from a node to itself, unless it is an event or a chance node. */
    @Override public void checkChange(ProbNet network, NetworkChange change, ConstraintChecker constraintChecker) {
        if (change instanceof NetworkChange.LinkAdded link && link.directed() && link.from() == link.to()) {
            Node node = link.from();
            if (node.getNodeType() != NodeType.EVENT && node.getNodeType() != NodeType.CHANCE) {
                constraintChecker.addException(new ConstraintViolatedException.OnlySelfLoopsWithEventAndChanceNodesException(this, node));
            }
        }
    }
    
}
