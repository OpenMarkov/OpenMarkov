/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.sensitivityanalysis.dialog;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.inference.MulticriteriaOptions;
import org.openmarkov.gui.dialog.common.OkCancelDialog;
import org.openmarkov.gui.dialog.inference.common.InferenceOptionsDialog;
import org.openmarkov.gui.toolplugin.ToolContext;

import javax.swing.JFrame;

/**
 * Factory of the sensitivity analysis dialog, which first asks for the inference options.
 *
 * @author jperez-martin
 */
public class SensitivityAnalysisFrameGenerator {
    
    /**
     * Shows the inference options dialog for the network of the context, when that network has options to
     * choose, and builds the sensitivity analysis dialog for it. The analysis is unicriterion when the multicriteria
     * type of those options is unicriterion or when the network has exactly one decision criterion.
     *
     * @param context the main window, which owns the dialog, and the network to analyse
     * @return a new dialog, not yet visible, or {@code null} if the user cancelled the inference options
     */
    public static @Nullable SensitivityAnalysisDialog create(ToolContext context) {
        JFrame owner = context.window();
        SensitivityAnalysisController controller = new SensitivityAnalysisController(owner, context.network());
        InferenceOptionsDialog inferenceOptionsDialog = new InferenceOptionsDialog(controller.getProbNet(), owner,
                                                                                   null);
        inferenceOptionsDialog.showIfNeccesary();
        if (inferenceOptionsDialog.getSelectedOption() == OkCancelDialog.ChosenOption.Ok) {
            controller.getConfiguration().setIsUnicriterion(
                    inferenceOptionsDialog.getMulticriteriaOptions()
                                          .getMulticriteriaType() == MulticriteriaOptions.Type.UNICRITERION
                            || controller.getProbNet()
                                         .getDecisionCriteria() != null
                            && controller.getProbNet().getDecisionCriteria().size() == 1);
            SensitivityAnalysisDialog sensitivityAnalysisDialog = new SensitivityAnalysisDialog(owner, controller);
            return sensitivityAnalysisDialog;
        }
        return null;
    }
}
