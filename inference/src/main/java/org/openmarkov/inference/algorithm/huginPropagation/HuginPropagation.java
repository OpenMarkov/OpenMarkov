/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.algorithm.huginPropagation;

import org.openmarkov.core.exception.*;
import org.openmarkov.core.inference.annotation.InferenceAnnotation;
import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.OnlyDiscreteVariables;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.potential.StrategyTree;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.model.network.type.NetworkType;

import java.util.ArrayList;
import java.util.List;

/**
 * Hugin propagation for Bayesian networks whose variables are all discrete. It is a {@link ClusterPropagation} whose
 * clusters are the {@link HuginClique}s of a {@link HuginForest}; those classes hold the algorithm.
 *
 * @author Manuel Arias
 * @author fjdiez
 * @version 1.0
 * @since OpenMarkov 1.0
 */
@InferenceAnnotation(name = "HuginPropagation") public class HuginPropagation extends ClusterPropagation {
	// Constructor

	/**
	 * @throws NotEvaluableNetworkException.NotApplicableNetwork if the network is not a Bayesian network
	 * @throws ConstraintViolatedException if a variable is not discrete or the network breaks its own constraints
	 */
    public HuginPropagation(ProbNet probNet) throws NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
		super(probNet);
	}

	// Is it deprecated?
	/*
	public static void checkEvaluability(ProbNet probNet) throws NotEvaluableNetworkException {
		if (!probNet.getNetworkType().equals(BayesianNetworkType.getUniqueInstance()))
			throw new NotEvaluableNetworkException("Hugin propagation can currently only evaluate Bayesian networks.");
	}
	*/

	// Why doesn't HuginPropagation needs to implement setPostResolutionEvidence from Propagation

	// Proposal of implementation
	@Override protected List<NetworkType> getPossibleNetworkTypes() {
		ArrayList<NetworkType> possibleNetworkTypes = new ArrayList<>();
		possibleNetworkTypes.add(BayesianNetworkType.getUniqueInstance());
		return possibleNetworkTypes;
	}


	/** Requires every variable to be discrete: a numeric chance variable has no states to make a table with. */
	@Override protected List<PNConstraint> getAdditionalConstraints() {
		return List.of(new OnlyDiscreteVariables());
	}

	// Methods from clusterPropagation
	@Override

	protected ClusterForest createForest(ProbNet markovNet,
			EliminationHeuristic heuristic, List<Node> queryNodes) // [Iago] maybe name queryNodes as variablesOfInterest
    {
		return new HuginForest(markovNet, heuristic, queryNodes);
	}

	@Override
	protected ClusterForest createForest(ProbNet markovNet, EliminationHeuristic heuristic) {
		return new HuginForest(markovNet, heuristic);
	}

	/**
	 * Creates a {@link HuginForest} for {@code markovNet} with the elimination heuristic of this propagation, which
	 * is {@code null} until the network has been compiled.
	 *
     * @param markovNet Markov network; the forest removes its nodes as it eliminates their variables.
     */
    protected ClusterForest createForest(ProbNet markovNet) {
		return new HuginForest(markovNet, heuristic);
	}

	/// Always throws an `UnsupportedOperationException`: Hugin propagation only applies to Bayesian networks,
	/// which have no decision strategy.
    public static StrategyTree getOptimalStrategy() {
		throw new UnsupportedOperationException(
				"getOptimalStrategy not applicable to Hugin propagation (Bayesian networks only)");
	}

	/** Does nothing: {@link #getPosteriorValues()} returns the posterior probability of every variable. */
	@Override
	public void setVariablesOfInterest(List<Variable> variablesOfInterest) {

	}
}
