/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Hugin propagation for Bayesian networks whose variables are all discrete.
 * {@link org.openmarkov.inference.algorithm.huginPropagation.ClusterPropagation} turns the network into a forest of
 * clusters of variables and computes the posterior probabilities by sending messages up and down each tree;
 * {@link org.openmarkov.inference.algorithm.huginPropagation.HuginPropagation} builds that forest with the cliques of a
 * {@link org.openmarkov.inference.algorithm.huginPropagation.HuginForest}.
 *
 * <p>The diagram shows the classes of the package, what they extend and what each one holds.
 *
 * <p><img src="doc-files/hugin.png" alt="Class diagram of org.openmarkov.inference.algorithm.huginPropagation"
 *         style="max-width:100%">
 */
package org.openmarkov.inference.algorithm.huginPropagation;
