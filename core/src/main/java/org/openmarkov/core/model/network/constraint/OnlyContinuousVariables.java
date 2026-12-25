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
import org.openmarkov.core.model.network.VariableType;

import java.util.List;

/**
 * Constraint that allows only numeric (continuous) variables.
 *
 * @author mpalacios based in OnlyDiscreteVariables class.
 * @version 1.0
 */

public class OnlyContinuousVariables
		extends PNConstraint {
    
    @Override public void checkProbNet(GraphNetwork probNet, ConstraintChecker constraintChecker) {
		List<Variable> variables = probNet.getVariables();
		for (Variable variable : variables) {
			if (variable.getVariableType() != VariableType.NUMERIC) {
                constraintChecker.addException(new ConstraintViolatedException.OnlyContinuousVariablesAllowed(this, variable));
			}
		}
	}
	
	/** Refuses a new node with a variable that is not numeric, and giving a variable a type that is not numeric. */
	@Override public void checkChange(ProbNet network, NetworkChange change, ConstraintChecker constraintChecker) {
		if (change instanceof NetworkChange.NodeAdded added
				&& added.variable().getVariableType() != VariableType.NUMERIC) {
			constraintChecker.addException(new ConstraintViolatedException.OnlyContinuousVariablesAllowed(this, added.variable()));
		}
		if (change instanceof NetworkChange.VariableTypeChanged type && type.newType() != VariableType.NUMERIC) {
			constraintChecker.addException(new ConstraintViolatedException.OnlyContinuousVariablesAllowed(this, type.node().getVariable()));
		}
	}
}
