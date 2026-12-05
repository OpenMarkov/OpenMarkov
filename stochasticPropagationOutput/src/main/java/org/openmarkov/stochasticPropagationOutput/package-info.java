/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Export to an Excel file of the samples that a stochastic propagation algorithm draws from a Bayesian network.
 *
 * <p>{@link StochasticPropagationOutputPlugin} adds the entry to the Tools menu that opens the
 * {@link StochasticPropagationOutputFrame}, where the user chooses the algorithm (logic sampling or likelihood
 * weighting) and the number of samples. {@link XlsxWrite} writes the samples, with the approximate posterior
 * probabilities they give and the exact ones, to an {@code .xlsx} file.
 */
package org.openmarkov.stochasticPropagationOutput;
