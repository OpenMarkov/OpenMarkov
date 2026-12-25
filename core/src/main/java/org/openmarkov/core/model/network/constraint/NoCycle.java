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

import java.util.Collections;
import java.util.List;

/**
 * Constraint that forbids directed cycles.
 */
public class NoCycle extends PNConstraint {
    
    @Override public void checkProbNet(GraphNetwork probNet, ConstraintChecker constraintChecker) {
		for (Node parent : probNet.getNodes()) {
			List<Node> children = probNet.getChildren(parent);
			for (Node child : children) {
				if (probNet.existsPath(child, parent, true, Collections.emptyList())) {
                    constraintChecker.addException(new ConstraintViolatedException.ThereIsACycle(this, parent, child));
				}
			}
		}
	}
    
    /**
     * Refuses a directed link when there is already a directed path from its destination to its origin, and the
     * inversion of a link when another directed path joins its nodes in the same direction.
     */
    @Override public void checkChange(ProbNet network, NetworkChange change, ConstraintChecker constraintChecker) {
        if (change instanceof NetworkChange.LinkAdded link && link.directed()
                && network.existsPath(link.to(), link.from(), true, Collections.emptyList())) {
            constraintChecker.addException(new ConstraintViolatedException.ThereIsACycle(this, link.from(), link.to()));
        }
        if (change instanceof NetworkChange.LinkInverted link
                && network.existsPath(link.from(), link.to(), true,
                                      Collections.singletonList(network.getLink(link.from(), link.to(), true)))) {
            constraintChecker.addException(new ConstraintViolatedException.ThereIsACycle(this, link.to(), link.from()));
        }
    }
    
}
