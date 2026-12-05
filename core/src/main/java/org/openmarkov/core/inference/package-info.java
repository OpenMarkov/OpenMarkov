/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Base class of the inference algorithms and the options, progress and results they share.
 *
 * <p>{@link InferenceAlgorithm} accepts a network only if the algorithm can evaluate it; the algorithms themselves
 * are in the {@code inference} module, and callers should start from the tasks of
 * {@link org.openmarkov.core.inference.tasks}. {@link InferenceOptions} groups the multicriteria, temporal and Monte
 * Carlo options of an evaluation, {@link InferenceProgress} reports how far an inference has got, and
 * {@link Strategy} holds a policy for each decision.
 */
package org.openmarkov.core.inference;
