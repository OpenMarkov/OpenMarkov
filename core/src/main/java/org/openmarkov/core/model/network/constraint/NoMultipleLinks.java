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
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.GraphNetwork;
import org.openmarkov.core.model.network.Node;

import java.util.List;

/**
 * Constraint that forbids an undirected link between two nodes that also have a directed link between them, in
 * either direction. Two directed links in opposite directions between the same nodes are allowed.
 *
 * @author ckonig
 */
public class NoMultipleLinks extends PNConstraint {
    
    @Override public void checkProbNet(GraphNetwork probNet, ConstraintChecker constraintChecker) {
        List<Node> nodesGraph = probNet.getNodes();
        for (Node node : nodesGraph) {
            for (Link<Node> link : probNet.getLinks(node)) {
                this.checkLink(probNet, constraintChecker, link.getFrom(), link.getTo(), link.isDirected());
            }
        }
    }
    
    /**
     * Adds to {@code constraintChecker} a violation for each link of the other kind (directed or undirected) that
     * {@code probNet} has between {@code node1} and {@code node2}.
     */
    public void checkLink(GraphNetwork probNet, ConstraintChecker constraintChecker, Node node1, Node node2, boolean directed) {
        if (directed) {
            this.checkDirectedLink(probNet, constraintChecker, node1, node2);
        } else {
            this.checkUndirectedLink(probNet, constraintChecker, node1, node2);
        }
    }
    
    /**
     * Checks if a directed link between {@code node1} and {@code node2} satisfies the restriction of noMultipleLinks
     */
    private void checkDirectedLink(GraphNetwork probNet, ConstraintChecker constraintChecker, Node node1, Node node2) {
        if (probNet.getLink(node1, node2, false) != null) {
            constraintChecker.addException(new ConstraintViolatedException.DirectedLinkCannotMatchAnUndirectedLink(this, node1, node2));
        }
    }
    
    /**
     * Checks if a undirected link between {@code node1} and
     * {@code node2} satisfies the restriction of noMultipleLinks
     */
    private void checkUndirectedLink(GraphNetwork probNet, ConstraintChecker constraintChecker, Node node1, Node node2) {
        // neither a directed link from node1 -> node2 nor node2 -> node1 may exist
        if (probNet.getLink(node1, node2, true) != null) {
            constraintChecker.addException(new ConstraintViolatedException.DirectedLinkCannotMatchAnUndirectedLink(this, node1, node2));
        }
        if (probNet.getLink(node2, node1, true) != null) {
            constraintChecker.addException(new ConstraintViolatedException.DirectedLinkCannotMatchAnUndirectedLink(this, node2, node1));
        }
    }
    
    /** Refuses a new link between two nodes that already have a link of the other kind. */
    @Override public void checkEdit(PNEdit edit, ConstraintChecker constraintChecker) {
        if (edit instanceof AddLinkEdit addLink) {
            checkLink(edit.getProbNet(), constraintChecker, addLink.getNodeFrom(), addLink.getNodeTo(), addLink.isDirected());
        }
    }
    
}
