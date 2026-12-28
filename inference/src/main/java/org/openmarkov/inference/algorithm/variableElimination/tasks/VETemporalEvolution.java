/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.algorithm.variableElimination.tasks;

import org.openmarkov.core.exception.*;
import org.openmarkov.core.inference.tasks.TaskUtilities;
import org.openmarkov.core.inference.tasks.TemporalEvolution;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.TemporalNetOperations;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.TablePotential;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

/**
 * Temporal evolution of a variable by variable elimination: the network and the evidence are expanded over the time
 * slices, once, and a {@link VEPropagation} gives the raw value of the variable in each slice, up to the horizon,
 * where it exists. Neither the discounts nor the moment of the transitions are applied to those values: the discount
 * of the criterion of a utility is applied by {@link #getTemporalEvolutionWithDiscount()}, and the moment of the
 * transitions, or any other sum over the cycles, by whoever adds up the values of the cycles.
 * <p>
 * With a decision, each value is conditioned on it: the variable first and the decision last, and the probabilities
 * of each option add up to one, except those of an option with which the evidence is impossible, left at zero.
 *
 * @author jperez-martin
 */
public class VETemporalEvolution extends VariableElimination implements TemporalEvolution {

	private HashMap<Variable, TablePotential> temporalEvolution;

	private Variable temporalVariable;

	private Variable decisionVariable;

	/**
	 * @param network          The network used in the inference
	 * @param temporalVariable the variable whose evolution is computed; its slices are found by its base name
	 */
	public VETemporalEvolution(ProbNet network, Variable temporalVariable) throws NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
		super(network);
		this.temporalVariable = temporalVariable;
	}

	private void resolve() throws NonProjectablePotentialException, IncompatibleEvidenceException, NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException, CannotNormalizePotentialException {
		this.probNet = TaskUtilities.expandNetwork(this.probNet, true);
		replacePreResolutionEvidence(TaskUtilities.extendPreResolutionEvidence(probNet, getPreResolutionEvidence()));

		List<Variable> variablesOfInterest = new ArrayList<>();
		for (int i = 0; i <= probNet.getInferenceOptions().getTemporalOptions().getHorizon(); i++) {
			Variable variableInSlice = this.probNet.getVariable(temporalVariable.getBaseName(), i);
			if (variableInSlice != null) {
				variablesOfInterest.add(variableInSlice);
			}
		}

		VEPropagation propagation = new VEPropagation(this.probNet);
		propagation.shareProgressOf(this);
		propagation.takeTheNetworkAsExpanded();
		if (decisionVariable != null) {
			// its value is the probability of the evidence under each option
			variablesOfInterest.add(decisionVariable);
		}
		propagation.setVariablesOfInterest(variablesOfInterest);
		propagation.setPreResolutionEvidence(getPreResolutionEvidence());
		if (decisionVariable != null) {
			propagation.setConditioningVariables(List.of(decisionVariable));
		}
		temporalEvolution = propagation.getPosteriorValues();
		if (decisionVariable != null) {
			TablePotential ofTheDecision = temporalEvolution.remove(decisionVariable);
			// a constant when the evidence does not depend on the decision: every option is possible
			double[] probabilityOfTheEvidence = ofTheDecision != null
					&& ofTheDecision.getVariables().equals(List.of(decisionVariable)) ? ofTheDecision.getValues() : null;
			temporalEvolution.replaceAll((variable, values) ->
					conditionedOnTheDecision(variable, values, probabilityOfTheEvidence));
		}
	}

	/**
	 * @param probabilityOfTheEvidence the probability of the evidence under each option of the decision, or
	 *                                 {@code null} if it does not depend on the decision
	 * @return the values of {@code variable} with the decision as their last variable, even where they do not depend
	 * on it; for a chance variable, ordered as P(variable | decision), with each option adding up to one. An option
	 * under which the evidence is impossible is left at zero: a variable with a finding, or a utility whose parents
	 * are observed, did not tell it apart from the possible ones
	 */
	private TablePotential conditionedOnTheDecision(Variable variable, TablePotential values,
			double[] probabilityOfTheEvidence) {
		if (!values.getVariables().contains(decisionVariable)) {
			values = values.addVariable(decisionVariable);
		}
		List<Variable> decisionLast = new ArrayList<>(values.getVariables());
		decisionLast.remove(decisionVariable);
		decisionLast.add(decisionVariable);
		values = values.reorder(decisionLast);
		if (probNet.getNode(variable).getNodeType() != NodeType.UTILITY) {
			normalizeEachOption(values, variable.getNumStates());
		}
		int valuesPerOption = values.getValues().length / decisionVariable.getNumStates();
		for (int option = 0; option < decisionVariable.getNumStates(); option++) {
			if (probabilityOfTheEvidence != null && probabilityOfTheEvidence[option] == 0) {
				Arrays.fill(values.getValues(), option * valuesPerOption, (option + 1) * valuesPerOption, 0);
			}
		}
		return values;
	}

	/** Makes the probabilities of each option add up to one; an option whose probabilities are all zero is left so. */
	private static void normalizeEachOption(TablePotential potential, int numStates) {
		double[] values = potential.getValues();
		for (int option = 0; option < values.length; option += numStates) {
			double sum = 0;
			for (int state = 0; state < numStates; state++) {
				sum += values[option + state];
			}
			if (sum > 0) {
				for (int state = 0; state < numStates; state++) {
					values[option + state] /= sum;
				}
			}
		}
	}

	/** @return the raw value of the variable in each slice: without discounts nor the moment of the transitions */
	@Override public HashMap<Variable, TablePotential> getTemporalEvolution()
			throws IncompatibleEvidenceException, ConstraintViolatedException, NonProjectablePotentialException, NotEvaluableNetworkException.NotApplicableNetwork, CannotNormalizePotentialException {
		if (temporalEvolution == null) {
			resolve();
		}
		return temporalEvolution;
	}

	/**
	 * @return for a utility, the value in each slice discounted as its criterion says; for a chance variable, or a
	 * utility without a criterion, the same as {@link #getTemporalEvolution()}
	 */
	@Override public HashMap<Variable, TablePotential> getTemporalEvolutionWithDiscount()
			throws IncompatibleEvidenceException, ConstraintViolatedException, NonProjectablePotentialException, NotEvaluableNetworkException.NotApplicableNetwork, CannotNormalizePotentialException {
		HashMap<Variable, TablePotential> rawValues = getTemporalEvolution();
		Criterion criterion = temporalVariable.getDecisionCriterion();
		if (criterion == null || probNet.getNode(temporalVariable.getName()).getNodeType() != NodeType.UTILITY) {
			return rawValues;
		}
		HashMap<Variable, TablePotential> discounted = new HashMap<>();
		rawValues.forEach((variable, values) -> {
			TablePotential discountedValues = new TablePotential(values);
			discountedValues.scale(TemporalNetOperations.discountRate(probNet, criterion, variable.getTimeSlice()));
			discounted.put(variable, discountedValues);
		});
		return discounted;
	}

	@Override public void setDecisionVariable(Variable decisionVariable) {
		this.decisionVariable = decisionVariable;
	}

	@Override public ProbNet getExpandedNetwork() {
		return probNet;
	}
}
