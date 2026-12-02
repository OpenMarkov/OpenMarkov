/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.constraint;

import org.openmarkov.core.model.network.FileCharacters;
import org.openmarkov.core.action.base.ConstraintChecker;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.network.GraphNetwork;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.annotation.Constraint;

import java.util.List;

/**
 * Constraint that requires every variable to have a name that is not empty and has no character a network file
 * cannot keep.
 */
@Constraint(name = "NoEmptyName", defaultBehavior = ConstraintBehavior.YES) public class NoEmptyName
		extends PNConstraint {
    
    @Override public void checkProbNet(GraphNetwork probNet, ConstraintChecker constraintChecker) {
		List<Variable> variables = probNet.getVariables();
		for (Variable variable : variables) {
			String name = variable.getName();
			if ((name == null) || (name.contentEquals(""))) {
                constraintChecker.addException(new ConstraintViolatedException.NameOfVariableCannotBeEmpty(this, variable));
			} else if (FileCharacters.firstThatCannotBeKept(name) != null) {
                constraintChecker.addException(new ConstraintViolatedException.NameOfVariableHasACharacterAFileCannotKeep(
                        this, name, FileCharacters.firstThatCannotBeKept(name)));
			}
		}
	}
 
}
