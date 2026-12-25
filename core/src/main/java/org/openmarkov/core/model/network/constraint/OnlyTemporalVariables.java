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

import java.util.List;

/**
 * Constraint that requires every variable to be temporal, that is, to belong to a time slice.
 */
public class OnlyTemporalVariables
		extends PNConstraint {
    
    @Override public void checkProbNet(GraphNetwork probNet, ConstraintChecker constraintChecker) {
		List<Variable> variables = probNet.getVariables();
		for (Variable variable : variables) {
			if (!variable.isTemporal()) {
                constraintChecker.addException(new ConstraintViolatedException.OnlyTemporalVariablesAllowed(this, variable));
			}
		}
	}
	
	/** Refuses a new node with a variable that is not temporal. */
	@Override public void checkChange(ProbNet network, NetworkChange change, ConstraintChecker constraintChecker) {
		if (change instanceof NetworkChange.NodeAdded added && !added.variable().isTemporal()) {
			constraintChecker.addException(new ConstraintViolatedException.OnlyTemporalVariablesAllowed(this, added.variable()));
		}
	}
}
