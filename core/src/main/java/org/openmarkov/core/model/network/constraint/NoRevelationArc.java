/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.constraint;

import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.StateAction;
import org.openmarkov.core.action.core.RevelationIntervalEdit;
import org.openmarkov.core.action.core.RevelationStateEdit;
import org.openmarkov.core.action.base.ConstraintChecker;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.GraphNetwork;
import org.openmarkov.core.model.network.LinkOperations;
import org.openmarkov.core.model.network.Node;

/**
 * No link of the network may carry revealing conditions. Revelation arcs
 * belong to the network types that model asymmetric observation — decision
 * analysis networks and their relatives, which override this constraint to
 * {@code NO} — and mean nothing to the algorithms of the other types, which
 * would silently ignore them.
 */
public class NoRevelationArc
		extends PNConstraint {

    @Override public void checkProbNet(GraphNetwork probNet, ConstraintChecker constraintChecker) {
        for (Link<Node> link : probNet.getLinks()) {
            if (LinkOperations.hasRevealingConditions(link)) {
                constraintChecker.addException(new ConstraintViolatedException.NetworkCannotHaveRevelationArcs(this,
                        link.getFrom().getVariable(), link.getTo().getVariable()));
            }
        }
	}

    /** Refuses adding a state or an interval to those with which a link reveals. */
    @Override public void checkEdit(PNEdit edit, ConstraintChecker constraintChecker) {
        if (edit instanceof RevelationStateEdit state && state.addsTheState()) {
            constraintChecker.addException(new ConstraintViolatedException.NetworkCannotHaveRevelationArcs(this,
                    state.getFrom().getVariable(), state.getTo().getVariable()));
        }
        if (edit instanceof RevelationIntervalEdit interval && interval.getStateAction() == StateAction.ADD) {
            constraintChecker.addException(new ConstraintViolatedException.NetworkCannotHaveRevelationArcs(this,
                    interval.getFrom().getVariable(), interval.getTo().getVariable()));
        }
    }

}
