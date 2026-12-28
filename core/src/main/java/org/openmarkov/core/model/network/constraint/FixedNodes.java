/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.constraint;

import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.network.GraphNetwork;
import org.openmarkov.core.model.network.ProbNet;

/**
 * Refuses to add a node to the network or to remove one from it, while it is being learned. {@link #checkChange}
 * checks it; {@link #checkProbNet} checks nothing. The learning adds it and removes it.
 *
 * @author Manuel Arias
 */
public class FixedNodes extends PNConstraint {

    @Override public void checkProbNet(GraphNetwork probNet, ConstraintChecker constraintChecker) {
    }

    @Override public void checkChange(ProbNet network, NetworkChange change, ConstraintChecker constraintChecker) {
        if (change instanceof NetworkChange.NodeAdded added) {
            constraintChecker.addException(
                    new ConstraintViolatedException.CannotAddNodeWhileLearning(this, added.variable()));
        }
        if (change instanceof NetworkChange.NodeRemoved removed) {
            constraintChecker.addException(
                    new ConstraintViolatedException.CannotRemoveNodeWhileLearning(this, removed.node()));
        }
    }
}
