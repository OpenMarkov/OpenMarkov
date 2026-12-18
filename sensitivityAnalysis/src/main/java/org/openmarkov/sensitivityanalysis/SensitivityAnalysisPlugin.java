package org.openmarkov.sensitivityanalysis;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.gui.componentBuilder.JMenuItemBuilder;
import org.openmarkov.sensitivityanalysis.dialog.SensitivityAnalysisFrameGenerator;
import org.openmarkov.gui.menutoolbar.common.ActionCommands;
import org.openmarkov.gui.toolplugin.ToolContext;
import org.openmarkov.gui.toolplugin.CommandTool;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.MainPanel;

import javax.swing.JMenuItem;

/**
 * Tool plugin that adds a "Sensitivity Analysis" entry to the Tools menu, enabling various sensitivity analysis
 * operations on the current network; it also answers the button «Sensitivity analysis» of the toolbar.
 */
public final class SensitivityAnalysisPlugin implements CommandTool {
    
    @Override public @NotNull ToolPluginGroup pluginGroup() {
        return ToolPluginGroup.ANALYSIS;
    }
    
    @Override public int priorityInGroup() {
        return 1;
    }
    
    public boolean enabled() {
        return MainPanel.getCurrentProbNet() != null;
    }
    
    @Override public JMenuItem toMenuItem(ToolContext context) {
        return new JMenuItemBuilder(StringDatabase.getUniqueInstance().getString("Tools.SensitivityAnalysis"))
                .enabled(MainPanel.getCurrentProbNet() != null)
                .onClick(() -> run(context))
                .build();
    }
    
    @Override public ActionCommands command() {
        return ActionCommands.SENSITIVITY_ANALYSIS;
    }
    
    /** Opens the dialog of the sensitivity analysis of the network of the selected tab. */
    @Override public void run(ToolContext context) {
        var dialog = SensitivityAnalysisFrameGenerator.create(MainGUI.INSTANCE.mainPanel.getMainFrame());
        if (dialog != null) {
            dialog.setVisible(true);
        }
    }
}
