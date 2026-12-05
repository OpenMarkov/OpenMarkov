/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * The dialog to learn a network from a database of cases, and the framework of the dialogs that set the parameters
 * of each learning algorithm.
 *
 * <p>{@link LearningPlugin} adds the entry to the Tools menu that opens the {@link LearningDialog}, whose work is
 * done by {@link LearningController}. Each algorithm has a subclass of {@link AlgorithmParametersDialog} annotated
 * with {@link AlgorithmConfiguration}, which {@link AlgorithmConfigurationManager} finds and opens. Interactive
 * learning continues in {@link org.openmarkov.learning.gui.interactive}.
 */
package org.openmarkov.learning.gui;
