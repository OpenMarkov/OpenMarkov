/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * The variable elimination algorithm for Bayesian networks and influence diagrams.
 *
 * <p>{@link VariableEliminationCore} eliminates the variables of a network in the order a heuristic gives and then
 * returns the probability, the utility and the optimal policies that remain. It eliminates each chance variable with
 * a {@link ChanceVariableElimination} and each decision with a {@link DecisionVariableElimination}.
 * {@link EliminationPlan} estimates beforehand the work that an elimination will take, without computing any number.
 * The inference tasks built on this algorithm are in
 * {@link org.openmarkov.inference.algorithm.variableElimination.tasks}.
 */
package org.openmarkov.inference.algorithm.variableElimination;
