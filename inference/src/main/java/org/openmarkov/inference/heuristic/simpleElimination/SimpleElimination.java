/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.heuristic.simpleElimination;

import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;

import java.util.List;

/**
 * Elimination heuristic that chooses, among the variables of the last group still to eliminate, the one whose node
 * has the fewest siblings (neighbors through undirected links).
 *
 * @author manuel
 * @author fjdiez
 */
public class SimpleElimination extends EliminationHeuristic {

	/**
	 * @param queryVariables the variables to eliminate, in groups that are eliminated from the last to the first
	 */
	public SimpleElimination(ProbNet probNet, List<List<Variable>> queryVariables) {
		super(probNet, queryVariables);
	}

	@Override
    public Variable getVariableToDelete() {
		Node bestNode = null;
		int numNeighborsBestNode = Integer.MAX_VALUE;
		for (int i = nodesToEliminate.size() - 1; i >= 0 && bestNode == null; i--) {
			for (Node node : nodesToEliminate.get(i)) {
				if (node != null) {
					int numSiblings = node.getNumSiblings();
					if (numSiblings < numNeighborsBestNode) {
						bestNode = node;
						numNeighborsBestNode = numSiblings;
					}
				}
			}
		}
		return (bestNode != null) ? bestNode.getVariable() : null;
	}

}
