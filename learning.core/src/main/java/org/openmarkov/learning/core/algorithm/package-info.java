/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * The learning algorithms and how they are found.
 *
 * <p>A {@link LearningAlgorithm} may change the structure of a network one edit at a time, choosing each edit from the
 * case database, and then learns its probability tables. {@link LearningAlgorithmManager} knows the algorithms that
 * the modules declare as services implementing {@link LearningAlgorithmDescription}, which also says what each one can
 * do and creates it with its {@link LearningParameters}; a {@link ConfiguredLearningAlgorithm} holds a description
 * and the parameters chosen for it. The first diagram shows the algorithms of the module {@code learning.algorithm} and how the score-and-search ones use
 * a {@code Metric} of the module {@code learning.metric}.
 *
 * <p><img src="doc-files/learning-algorithms.png" alt="Class diagram of the learning algorithms, their descriptions
 *         and parameters, the manager that finds them, and the metrics" style="max-width:100%">
 *
 * <p>The second diagram shows how {@link org.openmarkov.learning.core.LearningManager} sets up an algorithm and runs
 * it, automatically or one edit at a time.
 *
 * <p><img src="doc-files/learning-run.png" alt="Sequence diagram of setting up a learning algorithm and running it,
 *         automatically or interactively" style="max-width:100%">
 */
package org.openmarkov.learning.core.algorithm;
