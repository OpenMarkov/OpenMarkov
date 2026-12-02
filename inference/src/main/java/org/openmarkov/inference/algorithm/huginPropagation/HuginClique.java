/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.algorithm.huginPropagation;

import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.inference.algorithm.huginPropagation.ClusterPropagation.StorageLevel;

import java.util.ArrayList;
import java.util.List;

/**
 * A clique of a {@link HuginForest}. It differs from {@link ClusterOfVariables} in the way it distributes the
 * evidence to its children.
 *
 * @author Manuel Arias
 * @author fjdiez
 */
public class HuginClique extends ClusterOfVariables {
	// Attributes
	protected static final String clusterNamePrefix = "Clique.";
	// Constructor

	/**
	 * Creates a clique of {@code cliqueVariables}, counted in {@code huginForest} but not added to it.
	 *
     * @param separatorVariables variables of the clique through which it connects to its parent; empty in a root
	 *                           clique
	 */
	public HuginClique(HuginForest huginForest, List<Variable> cliqueVariables, List<Variable> separatorVariables) {
		super(huginForest, cliqueVariables);
		name = clusterNamePrefix + (huginForest.getNumNodes() - 1);
		this.separatorVariables = separatorVariables;
	}

	// Methods

	/**
	 * Multiplies the posterior potential of each child by this clique's posterior potential, marginalized onto the
	 * separator variables of the child and divided by the upgoing message of the child, and then distributes the
	 * evidence from each child.
	 */
	@Override public void distributeEvidence(StorageLevel storageLevel) {
		for (ClusterOfVariables childClique : getChildren()) {
			Potential upgoingChildMessage = childClique.getUpgoingMessage(storageLevel);
			Potential posteriorMarginalized = DiscretePotentialOperations
					.marginalize(posteriorPotential, childClique.getSeparatorVariables());
			TablePotential division = DiscretePotentialOperations.divide(posteriorMarginalized, upgoingChildMessage);
			List<TablePotential> potentials = new ArrayList<TablePotential>();
			potentials.add(division);
			potentials.add(childClique.getPosteriorPotential(storageLevel));
			childClique.setPosteriorPotential(DiscretePotentialOperations.multiply(potentials));
			childClique.distributeEvidence(storageLevel);
		}
	}

	/**
	 * Returns whether all the variables of {@code variablesList} are in the clique.
	 */
	public boolean containsAll(List<Variable> variablesList) {
        return variables.containsAll(variablesList);
    }
}
