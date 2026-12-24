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

/**
 * Constraint that forbids a link, directed or undirected, from a node to itself.
 */
public class NoSelfLoop
		extends PNConstraint {
    
    @Override public void checkProbNet(GraphNetwork probNet, ConstraintChecker constraintChecker) {
		for (Node node : probNet.getNodes()) {
			if (probNet.isChild(node, node) || probNet.isSibling(node, node)) {
                constraintChecker.addException(new ConstraintViolatedException.CannotSelfLink(this, node));
			}
		}
	}
	
	/** Refuses a link from a node to itself. */
	@Override public void checkEdit(PNEdit edit, ConstraintChecker constraintChecker) {
		if (edit instanceof AddLinkEdit addLink && addLink.getNodeFrom() == addLink.getNodeTo()) {
			constraintChecker.addException(new ConstraintViolatedException.CannotSelfLink(this, addLink.getNodeFrom()));
		}
	}
	
}
