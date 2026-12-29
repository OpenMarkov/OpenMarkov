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
import org.openmarkov.core.inference.BasicOperations;
import org.openmarkov.core.inference.InferenceAlgorithm;
import org.openmarkov.core.inference.InferenceProgress;
import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
import org.openmarkov.core.inference.heuristic.HeuristicFactory;
import org.openmarkov.core.inference.tasks.TaskUtilities;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.NoMixedParents;
import org.openmarkov.core.model.network.constraint.OnlyAtemporalVariables;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.model.network.type.DESNetworkType;
import org.openmarkov.core.model.network.type.DecisionAnalysisNetworkType;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.core.model.network.type.NetworkType;
import org.openmarkov.inference.heuristic.rollout.RolloutElimination;

import java.util.ArrayList;
import java.util.List;

/**
 * Abstract base class for all inference tasks that use the variable elimination algorithm.
 * Provides common preprocessing steps (network expansion, evidence extension, discretization,
 * policy imposition) and a heuristic factory for determining variable elimination order.
 */
public abstract class VariableElimination extends InferenceAlgorithm {

	/**
	 * Elimination heuristic factory
	 **/
	private HeuristicFactory heuristicFactory;

	/** How far the task has got, for whoever shows it, and whether it has been asked to stop. */
	private InferenceProgress progress = new InferenceProgress();

	public InferenceProgress getProgress() {
		return progress;
	}

	/** Makes this task write its progress where another one does. */
	void shareProgressOf(VariableElimination task) {
		this.progress = task.progress;
	}

	/*
	 * Policies set by the user. The optimal policy would only be calculated for the decisions
	 * without imposed policies.
	 * Each policy is stochastic, which implies it is a probability potential whose domain
	 * contains the decision.
	 */
	//private List<TablePotential> imposedPolicies;

	/**
	 * @param network The network used in the inference
	 */
	public VariableElimination(ProbNet network) throws NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
		super(network);
        
        setHeuristicFactory((probNet, variables) -> new RolloutElimination(probNet, variables));
	}

	/**
	 * Transforms the network into another of the same type that the algorithm can evaluate: expands it over its
	 * time slices if it is temporal, imposes the policies of the decisions that have one, extends the pre-resolution
	 * evidence and, if it is temporal, applies the discounts and, when the task adds up the utilities of the cycles,
	 * the moment of the transitions.
	 */
	void generalPreprocessing() throws IncompatibleEvidenceException.FindingIsNotTheFixedValue {
        boolean isTemporal = expandsTheCycles() && !probNet.hasConstraintOfClass(OnlyAtemporalVariables.class);

		// 2. If the network has temporal nodes, expand the network to the specified horizon.
		if (isTemporal) {
			probNet = TaskUtilities.expandNetwork(probNet, true);
		}

		//TODO - Check 3. Convert the decision nodes with imposed policies into chance nodes
		TaskUtilities.imposePolicies(probNet);

		// 4. Extend the pre-resolution evidence (the post-resolution evidence is not taken into account). Some potentials may generate pre-resolution findings; for example, a delta potential or a table in which the probability of one of the values (states) of the variables is 1.
		// Keep what comes back: the extension does not change the evidence it is given.
		replacePreResolutionEvidence(TaskUtilities.extendPreResolutionEvidence(probNet, getPreResolutionEvidence()));

		// 5. If the network has temporal nodes, apply discounts.
		if (isTemporal) {
			probNet = TaskUtilities.applyDiscounts(probNet, true);
			if (accumulatesOverTheCycles()) {
				probNet = TaskUtilities.applyTransitionTime(probNet, true);
			}
		}
	}

	/**
	 * @return whether the task adds up the utilities of the cycles, which is what the moment of the transitions
	 * (beginning, half or end of the cycle) applies to
	 */
	boolean accumulatesOverTheCycles() {
		return true;
	}

	/**
	 * @return whether the preprocessing of a temporal network expands it over its time slices and applies the
	 * discounts and the moment of the transitions; not when the task is given the network already expanded
	 */
	boolean expandsTheCycles() {
		return true;
	}

	/**
	 * Discretizes the numeric variables that are not observed and then absorbs the intermediate numeric nodes,
	 * recursively, when possible.
	 */
    void exactAlgorithmsPreprocessing() throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException {
		probNet = TaskUtilities.discretizeNonObservedNumericVariables(probNet, getPreResolutionEvidence());
		probNet = TaskUtilities.absorbAllIntermediateNumericNodes(probNet, getPreResolutionEvidence());
		// TODO - Implement: Extend ALL the evidence for the new potentials.

	}

	/**
	 * When the network has more than one criterion, multiply each criterion by its transformation factor
	 * (at the end all variables will have the same measuring units)
	 */
	void unicriterionPreprocess() {
		probNet = TaskUtilities.scaleUtilitiesUnicriterion(probNet);
	}

	/**
	 * Multiply each criterion by its cost or effectiveness scale, at the end all utilities will have only two
	 * measuring units (one for the costs and the other for the effectiveness)
	 */
	void bicriteriaPreprocess() {
		probNet = TaskUtilities.scaleUtilitiesCostEffectiveness(probNet);
	}

	@Override protected List<NetworkType> getPossibleNetworkTypes() {
		List<NetworkType> possibleNetworkTypes = new ArrayList<>();
		possibleNetworkTypes.add(BayesianNetworkType.getUniqueInstance());
		possibleNetworkTypes.add(InfluenceDiagramType.getUniqueInstance());
		possibleNetworkTypes.add(MIDType.getUniqueInstance());
		possibleNetworkTypes.add(DecisionAnalysisNetworkType.getUniqueInstance());
        possibleNetworkTypes.add(DESNetworkType.getUniqueInstance());
		return possibleNetworkTypes;
	}

	@Override protected List<PNConstraint> getAdditionalConstraints() {
		List<PNConstraint> constraints = new ArrayList<>();
		constraints.add(new NoMixedParents());
		return constraints;
	}

	private void setHeuristicFactory(HeuristicFactory heuristicFactory) {
		this.heuristicFactory = heuristicFactory;
	}

	/** The partial order of the decisions and chance variables of {@code probNet}, from which each elimination
	 * order is projected. */
	protected List<List<Variable>> partialOrder() {
		return BasicOperations.calculatePartialOrder(this.probNet);
	}

	/**
	 * Creates an elimination heuristic instance by projecting the partial order of variables
	 * and delegating to the configured heuristic factory. The variables to eliminate that the network of the task
	 * does not have are added to the last set of the projected order, or make up its only set when it is empty.
	 *
	 * @param markovNetworkInference the Markov network used for inference
	 * @param queryVariables         variables of interest (not to be eliminated)
	 * @param evidenceVariables      observed variables from evidence
	 * @param conditioningVariables  variables to condition on (kept in results)
	 * @param variablesToEliminate   variables that should be eliminated
	 * @return a configured elimination heuristic
	 */
	protected EliminationHeuristic heuristicFactory(ProbNet markovNetworkInference, List<Variable> queryVariables,
			List<Variable> evidenceVariables, List<Variable> conditioningVariables,
			List<Variable> variablesToEliminate) {
		List<List<Variable>> projectedOrderVariables = BasicOperations
				.projectPartialOrder(partialOrder(), queryVariables, evidenceVariables, conditioningVariables,
						variablesToEliminate);
		// The projection only returns variables of the original network. A potential may contribute
		// factors written on a variable of its own - a factorized canonical model does - and that
		// variable must be eliminated with the rest, or it survives into the posteriors.
		List<Variable> unknownToTheNetwork = new ArrayList<>();
		for (Variable variable : variablesToEliminate) {
			if (this.probNet.getVariable(variable.getName()) == null) {
				unknownToTheNetwork.add(variable);
			}
		}
		if (!unknownToTheNetwork.isEmpty()) {
			if (projectedOrderVariables.isEmpty()) {
				projectedOrderVariables.add(unknownToTheNetwork);
			} else {
				projectedOrderVariables.getLast().addAll(unknownToTheNetwork);
			}
		}
		return heuristicFactory.getHeuristic(markovNetworkInference, projectedOrderVariables);
	}

}
