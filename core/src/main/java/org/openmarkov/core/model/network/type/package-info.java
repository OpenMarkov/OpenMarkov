/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * The types of probabilistic network: Bayesian network, influence diagram, decision analysis network, Markov
 * network and the others.
 *
 * <p>Each type is a single instance of a subclass of {@link NetworkType}. A type decides which constraints its
 * networks have: those that are on by default, plus those it adds, minus those it removes, as
 * {@link org.openmarkov.core.model.network.constraint.ConstraintManager#buildConstraintList} puts them together.
 * The diagram shows the constraints on by default and what each type adds and removes.
 *
 * <p><img src="doc-files/network-type-constraints.png" alt="Table of the constraints that each network type adds
 *         and removes" style="max-width:100%">
 */
package org.openmarkov.core.model.network.type;
