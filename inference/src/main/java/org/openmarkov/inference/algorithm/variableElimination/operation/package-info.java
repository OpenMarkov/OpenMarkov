/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Operations on potentials and networks used by variable elimination, most of them for cost-effectiveness analysis.
 *
 * <p>{@link CEAlgebra} combines cost-effectiveness potentials, {@link CEBaseOperations} maximizes their
 * cost-effectiveness partitions over a decision, and {@link CENetworkBuilder} transforms a network before a
 * cost-effectiveness analysis. {@link VariableEliminationOperations} orders and filters the potentials of an
 * elimination when there are strategy-tree interventions.
 */
package org.openmarkov.inference.algorithm.variableElimination.operation;
