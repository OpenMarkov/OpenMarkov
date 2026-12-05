/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Inference tasks done by variable elimination: propagation, evaluation, cost-effectiveness analysis, temporal
 * evolution and sensitivity analysis.
 *
 * <p>Most classes implement one of the tasks of {@link org.openmarkov.core.inference.tasks} and extend
 * {@link VariableElimination}, which prepares a copy of the network (expansion, evidence, discretization, imposed
 * policies) and chooses the elimination order with
 * {@link org.openmarkov.inference.heuristic.rollout.RolloutElimination}. {@link VEPropagation} gives the posterior
 * probabilities and utilities, {@link VEEvaluation} the expected utility and the optimal policies, and
 * {@link VECEAnalysis} the cost-effectiveness analysis; the sensitivity analyses repeat these for several values of
 * the uncertain parameters. The elimination itself is done by
 * {@link org.openmarkov.inference.algorithm.variableElimination.VariableEliminationCore}.
 */
package org.openmarkov.inference.algorithm.variableElimination.tasks;
