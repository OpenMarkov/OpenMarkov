/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.constraint;

import org.openmarkov.core.model.network.FileCharacters;
import org.openmarkov.core.action.base.ConstraintChecker;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.core.AddNodeEdit;
import org.openmarkov.core.action.core.NodeBaseNameEdit;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.network.GraphNetwork;
import org.openmarkov.core.model.network.Variable;

/**
 * Constraint that requires every variable to have a name that is not empty and has no character a network file
 * cannot keep.
 */
public class NoEmptyName
		extends PNConstraint {
    
    @Override public void checkProbNet(GraphNetwork probNet, ConstraintChecker constraintChecker) {
		for (Variable variable : probNet.getVariables()) {
			checkName(variable, variable.getName(), constraintChecker);
		}
	}
	
	/** Refuses a new node, or a new base name of a node, whose name is empty or has a character that a network file cannot keep. */
	@Override public void checkEdit(PNEdit edit, ConstraintChecker constraintChecker) {
		if (edit instanceof AddNodeEdit addNode) {
			checkName(addNode.getVariable(), addNode.getVariable().getName(), constraintChecker);
		}
		if (edit instanceof NodeBaseNameEdit rename) {
			checkName(rename.getNode().getVariable(), rename.getNewName(), constraintChecker);
		}
	}
	
	private void checkName(Variable variable, String name, ConstraintChecker constraintChecker) {
		if ((name == null) || (name.contentEquals(""))) {
			constraintChecker.addException(new ConstraintViolatedException.NameOfVariableCannotBeEmpty(this, variable));
		} else if (FileCharacters.firstThatCannotBeKept(name) != null) {
			constraintChecker.addException(new ConstraintViolatedException.NameOfVariableHasACharacterAFileCannotKeep(
					this, name, FileCharacters.firstThatCannotBeKept(name)));
		}
	}
}
