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
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.constraint.annotation.Constraint;

/**
 * Only discrete variables constraint: the one the user switches on with «Only discrete» in the
 * properties of a network. It accepts the variables for which {@link #isDiscrete} holds.
 */
@Constraint(name = "OnlyDiscreteVariables", defaultBehavior = ConstraintBehavior.ADDED_BY_CALLER) public class OnlyDiscreteVariables
		extends PNConstraint {

	@Override public void checkProbNet(GraphNetwork probNet, ConstraintChecker constraintChecker) {
		for (Variable variable : probNet.getVariables()) {
			Node node = probNet.getNode(variable);
			if (!OnlyDiscreteVariables.isDiscrete(node.getNodeType(), variable.getVariableType())) {
				constraintChecker.addException(
						new ConstraintViolatedException.OnlyDiscreteVariablesAllowed(this, variable));
			}
		}
	}

	/**
	 * Whether a variable counts as discrete: one that takes a finite set of values, be it a symbolic
	 * finite-states variable or a continuous one already cut into intervals.
	 * <p>
	 * The variable of a node that is neither chance nor decision is left alone: the variable of a
	 * utility node is a number by construction — {@code VariableType.getVariableTypesFor(UTILITY)} allows it nothing else — so
	 * demanding that it be discrete would ask for the impossible and leave this constraint unusable in
	 * any influence diagram.
	 *
	 * @param nodeType     the kind of node the variable belongs to
	 * @param variableType the type of the variable
	 *
	 * @return {@code true} if such a variable is acceptable under this constraint
	 */
	public static boolean isDiscrete(NodeType nodeType, VariableType variableType) {
		if (nodeType != NodeType.CHANCE && nodeType != NodeType.DECISION) {
			return true;
		}
		return variableType == VariableType.FINITE_STATES || variableType == VariableType.DISCRETIZED;
	}

}
