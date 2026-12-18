package org.openmarkov.bnEvaluation.plugins;

import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.NotNull;
import org.openmarkov.bnEvaluation.dialog.CrossValidationDialog;
import org.openmarkov.gui.componentBuilder.JMenuItemBuilder;
import org.openmarkov.gui.toolplugin.ToolContext;
import org.openmarkov.gui.toolplugin.ToolPlugin;
import org.openmarkov.java.swing.ComponentUtilities;

import javax.swing.JMenuItem;

/**
 * Tool plugin that adds a "Cross-validation" entry to the Tools menu for
 * evaluating learning algorithms via cross-validation or multiple sampling.
 *
 * @author mvillar
 */
public class CrossValidationPlugin implements ToolPlugin {
    
    private static @Nullable CrossValidationDialog dialog;

    /** The dialog of this tool, which is built the first time it is asked for and keeps its values afterwards. */
    private static CrossValidationDialog dialog(ToolContext context) {
        if (dialog == null) {
            dialog = new CrossValidationDialog(context.window());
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
        return new JMenuItemBuilder("Cross-validation")
                .onClick(() -> ComponentUtilities.showDialog(dialog(context)))
                .build();
    }
    
}
