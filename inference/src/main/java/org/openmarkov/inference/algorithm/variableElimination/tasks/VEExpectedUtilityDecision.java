/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.algorithm.variableElimination.tasks;

import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.inference.tasks.ExpectedUtilityDecision;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNetOperations;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.TablePotential;

import java.util.ArrayList;
import java.util.List;

/**
 * Task: expected utility of a decision
 * <p>
 * Input: a symmetric network (usually containing decisions and utility nodes) and one of its decisions
 * Optional input: pre-resolution evidence (E) and imposed policies
 * <p>
 * Output: the expected utility of each option of the decision for each configuration of its informational
 * predecessors, computed by a {@link VEEvaluation}: a table whose first variable is the decision
 *
 * @author mluque
 * @author fjdiez
 * @author Manuel Arias
 * @author jperez-martin
 * @author artasom
 */

public class VEExpectedUtilityDecision extends VariableElimination implements ExpectedUtilityDecision {

	private Variable decision;

	private TablePotential result;

	/**
	 * @param network  Probabilistic network to be resolved
	 * @param decision The variable for which the expected utility is required
	 */
	public VEExpectedUtilityDecision(ProbNet network, Variable decision) throws NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
		super(network);
		this.decision = decision;
	}

	private void resolve()
			throws NonProjectablePotentialException, NotEvaluableNetworkException.NotApplicableNetwork, IncompatibleEvidenceException, ConstraintViolatedException {
		List<Variable> informationalPredecesors = ProbNetOperations.getInformationalPredecessors(probNet, decision);
		List<Variable> orderedVariables = new ArrayList<>(informationalPredecesors);
		orderedVariables.remove(decision);
		orderedVariables.add(0, decision);

		VEEvaluation veEvaluation = new VEEvaluation(probNet);
		veEvaluation.setConditioningVariables(informationalPredecesors);
		veEvaluation.setPreResolutionEvidence(getPreResolutionEvidence());

		TablePotential utility = veEvaluation.getUtility();
		// The utility has the same value for every state of a variable that it does not depend on
		for (Variable variable : orderedVariables) {
			if (!utility.contains(variable)) {
				TablePotential extended = utility.addVariable(variable);
				if (utility.isAdditive()) {
					extended.setCriterion(utility.getCriterion());
				}
				utility = extended;
			}
		}
		result = utility.reorder(orderedVariables);
	}

	@Override public TablePotential getExpectedUtility()
			throws NonProjectablePotentialException, NotEvaluableNetworkException.NotApplicableNetwork, IncompatibleEvidenceException, ConstraintViolatedException {
		if (result == null) {
			resolve();
		}

		return result;
	}
}