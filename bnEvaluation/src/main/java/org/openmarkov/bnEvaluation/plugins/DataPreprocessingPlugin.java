package org.openmarkov.bnEvaluation.plugins;

import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.NotNull;
import org.openmarkov.bnEvaluation.dialog.DataPreprocessingDialog;
import org.openmarkov.gui.componentBuilder.JMenuItemBuilder;
import org.openmarkov.gui.toolplugin.ToolContext;
import org.openmarkov.gui.toolplugin.ToolPlugin;
import org.openmarkov.java.swing.ComponentUtilities;

import javax.swing.JMenuItem;

/**
 * Tool plugin that adds a "Data preprocessing" entry to the Tools menu for
 * filtering, discretizing, and handling missing values in case databases.
 *
 * @author mvillar
 */
public class DataPreprocessingPlugin implements ToolPlugin {
    
    private static @Nullable DataPreprocessingDialog dialog;

    /** The dialog of this tool, which is built the first time it is asked for and keeps its values afterwards. */
    private static DataPreprocessingDialog dialog(ToolContext context) {
        if (dialog == null) {
            dialog = new DataPreprocessingDialog(context.window());
        }
        return dialog;
    }
    
    @Override public @NotNull ToolPluginGroup pluginGroup() {
        return ToolPluginGroup.PROCESSING;
    }
    
    @Override public int priorityInGroup() {
        return 0;
    }
    
    @Override public JMenuItem toMenuItem(ToolContext context) {
        return new JMenuItemBuilder("Data preprocessing")
                .onClick(() -> ComponentUtilities.showDialog(dialog(context)))
                .build();
    }
}
