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
import org.openmarkov.core.model.network.Variable;

/**
 * Constraint that forbids temporal variables, those that belong to a time slice.
 */
public class OnlyAtemporalVariables
		extends PNConstraint {
    
    @Override public void checkProbNet(GraphNetwork probNet, ConstraintChecker constraintChecker) {
        for (Variable variable : probNet.getVariables()) {
			if (variable.isTemporal()) {
                constraintChecker.addException(new ConstraintViolatedException.OnlyAtemporalVariablesAllowed(this, variable));
			}
		}
	}
	
	/** Refuses a new node with a temporal variable. */
	@Override public void checkChange(ProbNet network, NetworkChange change, ConstraintChecker constraintChecker) {
		if (change instanceof NetworkChange.NodeAdded added && added.variable().isTemporal()) {
			constraintChecker.addException(new ConstraintViolatedException.OnlyAtemporalVariablesAllowed(this, added.variable()));
		}
	}
}
