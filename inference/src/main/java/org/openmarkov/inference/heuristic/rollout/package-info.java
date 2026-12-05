/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Elimination heuristic based on policy rollout, which chooses each variable to eliminate by simulating how the rest
 * of the elimination would go.
 *
 * <p>{@link RolloutElimination} is the heuristic; {@link RolloutCostFunction} is the greedy cost that completes each
 * simulated order, and {@link RolloutCriterion} the score that compares two complete orders. It is the heuristic
 * that {@link org.openmarkov.inference.algorithm.variableElimination.tasks.VariableElimination} and
 * {@link org.openmarkov.inference.algorithm.huginPropagation.ClusterPropagation} use.
 */
package org.openmarkov.inference.heuristic.rollout;
