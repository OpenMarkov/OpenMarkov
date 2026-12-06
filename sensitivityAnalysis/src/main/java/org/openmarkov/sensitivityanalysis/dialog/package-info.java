/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Dialogs that set up a sensitivity analysis of the uncertain parameters of a network and show its results.
 *
 * <p>{@link SensitivityAnalysisFrameGenerator} is the entry point: it asks for the inference options and creates a
 * {@link SensitivityAnalysisDialog}, where the user chooses the type of analysis, its parameters, the variation of
 * each axis and the scope. {@link SensitivityAnalysisController} keeps the analysis model, from
 * {@link org.openmarkov.sensitivityanalysis.model}, and opens the dialog of the results: {@link TornadoSpiderDialog},
 * {@link PlotDialog}, {@link MapDialog}, {@link CESpiderDialog} or {@link CEProbabilisticDialog}.
 *
 * <p>{@link CEProbabilisticDialog} shows the
 * {@link org.openmarkov.gui.dialog.costeffectiveness.CEProbabilisticPanel CEProbabilisticPanel} of {@code gui}, which
 * the results of a discrete-event simulation also use.
 */
package org.openmarkov.sensitivityanalysis.dialog;
