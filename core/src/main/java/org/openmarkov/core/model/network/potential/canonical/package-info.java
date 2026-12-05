/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Potentials of the canonical models of independence of causal influence (ICI): noisy OR and MAX, noisy AND and
 * MIN, and the tuning model.
 *
 * <p>{@link ICIPotential} is the base class: each parent has its own table of noisy parameters, a leak table stands
 * for the causes not in the model, and a deterministic function combines them. {@link MaxPotential} and
 * {@link MinPotential} implement the OR/MAX and AND/MIN families, and {@link TuningPotential} the tuning model.
 * {@link ICIModelType} names each specific model and {@link ICIFamily} the family it belongs to.
 */
package org.openmarkov.core.model.network.potential.canonical;
