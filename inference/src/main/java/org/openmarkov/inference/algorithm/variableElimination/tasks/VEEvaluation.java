/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.algorithm.variableElimination.tasks;

import org.apache.logging.log4j.LogManager;
import org.openmarkov.core.inference.BasicOperations;
import org.openmarkov.core.inference.InferenceProgress;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
import org.openmarkov.core.inference.tasks.Evaluation;
import org.openmarkov.core.inference.tasks.OptimalPolicies;
import org.openmarkov.core.inference.tasks.TaskUtilities;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.StrategyCarrier;
import org.openmarkov.core.model.network.potential.StrategicTablePotential;
import org.openmarkov.core.model.network.potential.StrategyTree;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UniformPotential;
import org.openmarkov.inference.algorithm.variableElimination.EliminationPlan;
import org.openmarkov.inference.algorithm.variableElimination.VariableEliminationCore;

import java.util.*;

/**
 * Task: Evaluation
 * <p>
 * Input: a symmetric network (usually containing decisions and utility nodes)
 * Optional input: pre-resolution evidence (E), imposed policies,
 * and conditioning variables (O)
 * </p>
 * Output: the global expected utility U(E,O), the probability P(E,O),
 * and the optimal policies (a table for each decision)
 *
 * @author mluque
 * @author fjdiez
 * @author Manuel Arias
 * @author jperez-martin
 * @author artasom
 */

public class VEEvaluation extends VariableElimination implements Evaluation, OptimalPolicies {

	private VariableEliminationCore variableEliminationCore = null;
	private Variable decisionVariable;
	private TablePotential utility;
	
	public VEEvaluation(ProbNet network) throws NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
		super(network);
	}

	/**
	 * Preprocess the network and run the algorithm
     */
	private void resolve()
            throws NonProjectablePotentialException, IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther {
		LogManager.getLogger(getClass()).trace("Resolving VEEvaluation");

		generalPreprocessing();
		unicriterionPreprocess();
		exactAlgorithmsPreprocessing();

		ProbNet markovNetworkInference = TaskUtilities
				.projectTablesAndBuildMarkovDecisionNetwork(probNet, getPreResolutionEvidence());

		// Build list of variables to eliminate
		List<Variable> variablesToEliminate = markovNetworkInference.getChanceAndDecisionVariables();

		// If the user sets a decision variable, remove from variables to eliminate
		if (decisionVariable != null) {
			variablesToEliminate.remove(decisionVariable);
		}

		// Create heuristic instance
		// Over the network the elimination runs on, which is also where the list above comes from.
		EliminationHeuristic heuristic = heuristicFactory(markovNetworkInference, new ArrayList<>(),
				getPreResolutionEvidence().getVariables(), getConditioningVariables(), variablesToEliminate);

		// When somebody follows the progress, the work of the eliminations is worked out first, to measure it by
		double totalWork = getProgress().isFollowed() ? EliminationPlan.totalWork(markovNetworkInference,
				copy -> heuristicFactory(copy, new ArrayList<>(), getPreResolutionEvidence().getVariables(),
										 getConditioningVariables(), new ArrayList<>(variablesToEliminate))) : 0;
		getProgress().start(InferenceProgress.Stage.OPTIMAL_STRATEGY);
		variableEliminationCore = new VariableEliminationCore(markovNetworkInference, heuristic, true, getProgress(),
															  totalWork);
		utility = variableEliminationCore.getUtility();
		putStrategiesInOrder();
	}

	/** Puts the decisions of each strategy, and what is observed between them, in the order in which they happen. */
	private void putStrategiesInOrder() {
		if (utility instanceof StrategicTablePotential strategic && strategic.strategyTrees != null) {
			List<List<Variable>> order = BasicOperations.calculatePartialOrder(probNet);
			strategic.strategyTrees = Arrays.stream(strategic.strategyTrees)
					.map(tree -> tree == null ? null : tree.inTheOrderOf(order)).toArray(StrategyTree[]::new);
		}
	}

	@Override public TablePotential getProbability()
            throws NonProjectablePotentialException, IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther {
		if (variableEliminationCore == null) {
			resolve();
		}
		return variableEliminationCore.getProbability();
	}

	@Override public TablePotential getUtility()
            throws NonProjectablePotentialException, IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther {
		if (variableEliminationCore == null) {
			resolve();
		}
		return utility;
	}

	@Override public StrategyTree getOptimalStrategyTree()
            throws NonProjectablePotentialException, IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther {
		if (variableEliminationCore == null) {
			resolve();
		}
		return ((StrategyCarrier) utility).getStrategyTrees()[0];
	}

	/**
	 * Returns the optimal policy of each decision without an imposed policy; a decision that the elimination does not
	 * give a policy, such as a conditioning variable, gets a uniform one.
	 */
	@Override public HashMap<Variable, Potential> getOptimalPolicies()
            throws NonProjectablePotentialException, IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther {
		if (variableEliminationCore == null) {
			resolve();
		}

		//noinspection unchecked
		HashMap<Variable, Potential> optimalPolicies = (HashMap<Variable, Potential>) variableEliminationCore.getOptimalPolicies();
		
		// Set uniform policy to those nodes without policy calculated by the inference algorithm (and without imposed policy)
		for (Variable dec: probNet.getVariables(NodeType.DECISION)) {
			if (!optimalPolicies.containsKey(dec) && !TaskUtilities.hasImposedPolicy(probNet, dec)) {
				Potential pot = new UniformPotential(Collections.singletonList(dec),PotentialRole.CONDITIONAL_PROBABILITY);
				optimalPolicies.put(dec, pot);
			}
		}
		
		return optimalPolicies;
	}

	@Override public Potential getOptimalPolicy(Variable decision)
            throws NonProjectablePotentialException, IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther {
		getOptimalPolicies();
		return variableEliminationCore.getOptimalPolicy(decision);
	}

	/** Keeps {@code decisionVariable} out of the elimination, so that the results are given for each of its options. */
	public void setDecisionVariable(Variable decisionVariable) {
		this.decisionVariable = decisionVariable;
	}

}