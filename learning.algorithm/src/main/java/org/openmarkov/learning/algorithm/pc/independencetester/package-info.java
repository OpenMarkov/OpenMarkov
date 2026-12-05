/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Statistical tests of conditional independence, and of the causal direction of a link, used by the PC algorithm.
 *
 * <p>Each {@link IndependenceTester} tests whether two variables of a database are independent given a set of
 * others: {@link CrossEntropyIndependenceTester} and {@link G2IndependenceTester} with the chi-square distribution,
 * {@link FisherTester} with Fisher's exact test, {@link MonteCarloTester} with a permutation test, and
 * {@link AdaptativeTester} choosing the cross-entropy, Fisher or G² test from the counts of the data. A
 * {@link CausalDirectionTester}, such as {@link ANMCausalDirectionTester}, scores the direction of a link that the
 * orientation rules leave undetermined.
 */
package org.openmarkov.learning.algorithm.pc.independencetester;
