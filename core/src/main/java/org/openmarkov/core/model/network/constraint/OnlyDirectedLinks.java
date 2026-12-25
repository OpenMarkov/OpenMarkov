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
import org.openmarkov.core.model.network.Node;

import java.util.List;

/**
 * Constraint that forbids undirected links.
 */
public class OnlyDirectedLinks
        extends PNConstraint {
    
    @Override public void checkProbNet(GraphNetwork probNet, ConstraintChecker constraintChecker) {
        List<Node> nodes = probNet.getNodes();
        for (Node node : nodes) {
            List<Node> siblings = probNet.getSiblings(node);
            if (!siblings.isEmpty()) {
                constraintChecker.addException(new ConstraintViolatedException.OnlyDirectedLinksAllowed(this, node, siblings));
            }
        }
    }
    
    /** Refuses an undirected link. */
    @Override public void checkChange(ProbNet network, NetworkChange change, ConstraintChecker constraintChecker) {
        if (change instanceof NetworkChange.LinkAdded link && !link.directed()) {
            constraintChecker.addException(new ConstraintViolatedException.OnlyDirectedLinksAllowed(this, link.from(), List.of(link.to())));
        }
    }
    
}
