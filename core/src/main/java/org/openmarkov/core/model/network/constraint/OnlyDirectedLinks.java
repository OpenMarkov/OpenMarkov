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
    @Override public void checkEdit(PNEdit edit, ConstraintChecker constraintChecker) {
        if (edit instanceof AddLinkEdit addLink && !addLink.isDirected()) {
            constraintChecker.addException(new ConstraintViolatedException.OnlyDirectedLinksAllowed(this, addLink.getNodeFrom(), List.of(addLink.getNodeTo())));
        }
    }
    
}
