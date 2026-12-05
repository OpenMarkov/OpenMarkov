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
 *
 * <p>The diagram shows which task each class implements and which classes extend {@link VariableElimination}.
 * {@link VEOptimalIntervention} and the three implementations of
 * {@link org.openmarkov.core.inference.tasks.SensitivityAnalysis} extend nothing and run a {@link VEEvaluation};
 * {@link VECESensAnSpider} implements no task and, like {@link VECEPSA}, runs a {@link VECEAnalysis}.
 *
 * <p><img src="doc-files/ve-tasks.png" alt="Class diagram of the variable elimination tasks and the interfaces they
 * implement" style="max-width:100%">
 */
package org.openmarkov.inference.algorithm.variableElimination.tasks;
