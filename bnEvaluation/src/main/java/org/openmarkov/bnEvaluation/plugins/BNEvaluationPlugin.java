/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.bnEvaluation.plugins;

import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.NotNull;
import org.openmarkov.bnEvaluation.dialog.BNEvaluationDialog;
import org.openmarkov.gui.componentBuilder.JMenuItemBuilder;
import org.openmarkov.gui.toolplugin.ToolContext;
import org.openmarkov.gui.toolplugin.ToolPlugin;
import org.openmarkov.java.swing.ComponentUtilities;

import javax.swing.JMenuItem;

/**
 * Tool plugin that adds a "Bayesian network evaluation" entry to the Tools menu; it opens a
 * {@link BNEvaluationDialog}, first updated for the network open in the main window.
 *
 * @author evillar
 */

public class BNEvaluationPlugin implements ToolPlugin {
    
    private static @Nullable BNEvaluationDialog dialog;

    /** The dialog of this tool, which is built the first time it is asked for and keeps its values afterwards. */
    private static BNEvaluationDialog dialog(ToolContext context) {
        if (dialog == null) {
            dialog = new BNEvaluationDialog(context.window());
        }
        return dialog;
    }
    
    @Override public @NotNull ToolPluginGroup pluginGroup() {
        return ToolPluginGroup.PROCESSING;
    }
    
    @Override public int priorityInGroup() {
        return 4;
    }
    
    @Override public JMenuItem toMenuItem(ToolContext context) {
        return new JMenuItemBuilder("Bayesian network evaluation")
                .onClick(() -> {
                    dialog(context).reload(context.probNet());
                    ComponentUtilities.showDialog(dialog(context));
                })
                .build();
    }
    
}
