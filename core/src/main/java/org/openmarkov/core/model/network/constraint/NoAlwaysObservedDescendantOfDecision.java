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
import org.openmarkov.core.action.core.NodeAlwaysObservedEdit;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.network.GraphNetwork;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;

import java.util.Collections;
import java.util.List;

/**
 * Constraint that forbids a node marked as always observed to be a descendant of a decision node.
 */
public class NoAlwaysObservedDescendantOfDecision
        extends PNConstraint {
    
    @Override public void checkProbNet(GraphNetwork probNet, ConstraintChecker constraintChecker) {
        List<Node> decisionNodes = probNet.getNodes(NodeType.DECISION);
        List<Node> alwaysObservedNodes = probNet.getNodes().stream().filter(Node::isAlwaysObserved).toList();
        for (Node alwaysObservedNode : alwaysObservedNodes) {
            for (Node ancestorDecisionNode : NoAlwaysObservedDescendantOfDecision.ancestorInList(probNet, alwaysObservedNode, decisionNodes)) {
                constraintChecker.addException(new ConstraintViolatedException.AlwaysObservedVariableIsDescendantOfDecisionNode(this, alwaysObservedNode, ancestorDecisionNode));
            }
        }
    }
    
    /**
     * Returns the nodes of {@code nodes} from which there is a directed path to {@code node}.
     */
    public static List<Node> ancestorInList(GraphNetwork network, Node node, List<Node> nodes) {
        return nodes.stream().filter(networkNode -> isReachable(network, networkNode, node)).toList();
    }
    
    /**
     * Adds to {@code constraintChecker} each always observed node that a directed link from {@code from} to
     * {@code to} would put below a decision it is not below now.
     */
    public void checkLink(GraphNetwork network, ConstraintChecker constraintChecker, Node from, Node to) {
        List<Node> decisions = ancestorInList(network, from, network.getNodes(NodeType.DECISION));
        if (decisions.isEmpty()) {
            return;
        }
        for (Node node : network.getNodes()) {
            if (node.isAlwaysObserved() && isReachable(network, to, node)) {
                for (Node decision : decisions) {
                    if (!isReachable(network, decision, node)) {
                        constraintChecker.addException(new ConstraintViolatedException.AlwaysObservedVariableIsDescendantOfDecisionNode(this, node, decision));
                    }
                }
            }
        }
    }
    
    private static boolean isReachable(GraphNetwork network, Node node1, Node node2) {
        return network.existsPath(node1, node2, true, Collections.emptyList());
    }
    
    /**
     * Refuses a new directed link that would put an always observed node below a decision, and marking as always
     * observed a node that is below one.
     */
    @Override public void checkEdit(PNEdit edit, ConstraintChecker constraintChecker) {
        if (edit instanceof AddLinkEdit addLink && addLink.isDirected()) {
            checkLink(edit.getProbNet(), constraintChecker, addLink.getNodeFrom(), addLink.getNodeTo());
        }
        if (edit instanceof NodeAlwaysObservedEdit observedEdit && observedEdit.getNewAlwaysObserved()) {
            Node node = observedEdit.getNode();
            for (Node decision : ancestorInList(edit.getProbNet(), node, edit.getProbNet().getNodes(NodeType.DECISION))) {
                constraintChecker.addException(new ConstraintViolatedException.AlwaysObservedVariableIsDescendantOfDecisionNode(this, node, decision));
            }
        }
    }
    
}
