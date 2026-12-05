/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Dialogs and panels shared by several inference windows: the inference options, the choice of the scope of an
 * analysis, and the progress of a propagation.
 *
 * <p>{@link InferenceOptionsDialog} sets the inference options of a network, with a {@link MonteCarloOptionsPanel}
 * for a discrete-event simulation network. {@link ScopeSelectorPanel} chooses between a global analysis and one for a
 * decision and a scenario, which {@link PossibleScenario} keeps possible given the findings; the cost-effectiveness
 * and temporal evolution dialogs use it. {@link PropagationProgressDialog} runs a propagation and lets the user stop
 * it when it takes long.
 */
package org.openmarkov.gui.dialog.inference.common;
