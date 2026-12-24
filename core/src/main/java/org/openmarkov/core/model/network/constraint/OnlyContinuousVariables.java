/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.constraint;

import org.openmarkov.core.action.base.ConstraintChecker;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.core.AddNodeEdit;
import org.openmarkov.core.action.core.VariableTypeEdit;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.network.GraphNetwork;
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
	@Override public void checkEdit(PNEdit edit, ConstraintChecker constraintChecker) {
		if (edit instanceof AddNodeEdit addNode && addNode.getVariable().getVariableType() != VariableType.NUMERIC) {
			constraintChecker.addException(new ConstraintViolatedException.OnlyContinuousVariablesAllowed(this, addNode.getVariable()));
		}
		if (edit instanceof VariableTypeEdit typeEdit && typeEdit.getNewType() != VariableType.NUMERIC) {
			constraintChecker.addException(new ConstraintViolatedException.OnlyContinuousVariablesAllowed(this, typeEdit.getNode().getVariable()));
		}
	}
}
