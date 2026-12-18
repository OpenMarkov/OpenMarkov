package org.openmarkov.bnEvaluation.plugins;

import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.NotNull;
import org.openmarkov.bnEvaluation.dialog.SplitDatasetDialog;
import org.openmarkov.gui.componentBuilder.JMenuItemBuilder;
import org.openmarkov.gui.toolplugin.ToolContext;
import org.openmarkov.gui.toolplugin.ToolPlugin;
import org.openmarkov.java.swing.ComponentUtilities;

import javax.swing.JMenuItem;

/**
 * Tool plugin that adds a "Split Dataset" entry to the Tools menu for dividing
 * a case database into training and test subsets.
 *
 * @author mvillar
 */
public class SplitDatasetPlugin implements ToolPlugin {
    
    private static @Nullable SplitDatasetDialog dialog;

    /** The dialog of this tool, which is built the first time it is asked for and keeps its values afterwards. */
    private static SplitDatasetDialog dialog(ToolContext context) {
        if (dialog == null) {
            dialog = new SplitDatasetDialog(context.window());
        }
        return dialog;
    }
    
    @Override public @NotNull ToolPluginGroup pluginGroup() {
        return ToolPluginGroup.PROCESSING;
    }
    
    @Override public int priorityInGroup() {
        return 1;
    }
    
    @Override public JMenuItem toMenuItem(ToolContext context) {
        return new JMenuItemBuilder("Split Dataset")
                .onClick(() -> ComponentUtilities.showDialog(dialog(context)))
                .build();
    }
}
