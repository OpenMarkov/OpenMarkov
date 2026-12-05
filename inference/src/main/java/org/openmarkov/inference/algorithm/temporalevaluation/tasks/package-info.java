/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Inference tasks on temporal networks, slice by slice, by variable elimination.
 *
 * <p>{@link MIDTemporalEvolution} computes the evolution over the time slices of a variable, or of the sum of
 * several utility nodes, in a Markov influence diagram; the temporal evolution dialog of the GUI uses it.
 * {@link TemporalEvaluation} gives the expected utility of each time slice, conditioned on all the decisions.
 */
package org.openmarkov.inference.algorithm.temporalevaluation.tasks;
