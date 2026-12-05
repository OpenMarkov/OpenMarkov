/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Operations on potentials: multiplication, marginalization, maximization, normalization and the elimination of
 * variables.
 *
 * <p>{@link PotentialOperations} is the entry point: it checks that the potentials are
 * {@link org.openmarkov.core.model.network.potential.TablePotential}s and the variables discrete, and then calls
 * {@link DiscretePotentialOperations}, which delegates the work to the package-private classes of this package.
 * {@link MaxOutVariable} and {@link SumOutVariable} eliminate one variable from a set of probability and utility
 * potentials, and {@link LinkRestrictionPotentialOperations} applies the link restrictions of a node to its table.
 */
package org.openmarkov.core.model.network.potential.operation;
