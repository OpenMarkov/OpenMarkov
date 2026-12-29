/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.heuristic.timeSliceElimination;

import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.operation.AuxiliaryOperations;

import java.util.List;

/**
 * This heuristic is meant for dynamic/temporal models and it eliminates variables starting
 * from the last slice and towards the first. In each group of variables to eliminate, it eliminates all
 * variables of a slice before proceeding to the previous one, and the variables that are not temporal after
 * those of every slice. Amongst the variables of each slice, it chooses the one that would create the smallest
 * potential.
 *
 * @author inigo
 */
public class TimeSliceElimination extends EliminationHeuristic {

	public TimeSliceElimination(ProbNet probNet, List<List<Variable>> variablesToEliminate) {
		super(probNet, variablesToEliminate);
	}

	@Override public Variable getVariableToDelete() {
		if (variablesToEliminate.isEmpty()) {
			return null;
		}
		List<Variable> group = variablesToEliminate.getLast();
		// A variable that is not temporal has the lowest slice
		int lastSlice = group.stream().mapToInt(Variable::getTimeSlice).max().orElseThrow();
		Variable best = null;
		double bestSize = 0;
		for (Variable variable : group) {
			if (variable.getTimeSlice() == lastSlice) {
				double size = sizeOfThePotentialCreatedBy(variable);
				if (best == null || size < bestSize) {
					best = variable;
					bestSize = size;
				}
			}
		}
		return best;
	}

	/** As a double: a candidate that is not chosen may create a potential too large for an int. */
	private double sizeOfThePotentialCreatedBy(Variable variable) {
		double size = 1;
		for (Variable joined : AuxiliaryOperations.getUnionVariables(probNet.getProbPotentials(variable))) {
			size *= joined.getNumStates();
		}
		return size;
	}

}
