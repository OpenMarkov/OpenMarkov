/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Tasks: the high-level entry points to inference. Each task is an interface for one kind of result, such as the
 * posterior probabilities of the variables or the optimal policy of each decision, and the classes of the
 * {@code inference} module implement them.
 *
 * <p>The diagram shows each task interface and its methods; all of them extend {@link Task}, which receives the
 * pre-resolution evidence and the conditioning variables.
 *
 * <p><img src="doc-files/tasks.png" alt="Class diagram of the task interfaces" style="max-width:100%">
 */
package org.openmarkov.core.inference.tasks;
