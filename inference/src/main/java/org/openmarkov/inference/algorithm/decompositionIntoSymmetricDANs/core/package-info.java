/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Evaluations of decision analysis networks and influence diagrams that split the network into subnetworks, either
 * by decomposition into symmetric networks or by expansion as a decision tree.
 *
 * <p>{@link DANInference} is the base: it keeps the probability and the utility of each part and combines them.
 * {@link DANDecompositionIntoSymmetricDANsInference} splits an asymmetric network until each part is symmetric, and
 * {@link DANConditionalSymmetricInference} evaluates a symmetric part by variable elimination.
 * {@link DANDecisionTreeInference} and {@link IDDecisionTreeInference} expand a decision analysis network or an
 * influence diagram as a decision tree. The evaluation and cost-effectiveness tasks that use these classes are in
 * {@link org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.evaluation} and
 * {@link org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.ceanalysis}.
 */
package org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.core;
