/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.inference.heuristic;

import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;

import java.util.List;

/**
 * Builds the elimination heuristic for a network and the variables to eliminate, given in groups that are eliminated
 * from the last to the first.
 */
public interface HeuristicFactory {

	EliminationHeuristic getHeuristic(ProbNet probNet, List<List<Variable>> variables);
}
