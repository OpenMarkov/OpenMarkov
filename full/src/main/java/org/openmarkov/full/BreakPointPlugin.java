package org.openmarkov.full;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.gui.componentBuilder.JMenuItemBuilder;
import org.openmarkov.gui.toolplugin.ToolContext;
import org.openmarkov.gui.toolplugin.ToolPlugin;
import org.openmarkov.gui.window.MainPanel;

import javax.swing.JMenuItem;

/**
 * Developer tool plugin with a menu item whose action reads the current network into a local variable, where a
 * debugger breakpoint can be set to inspect it, and then throws a {@link RuntimeException}.
 */
public class BreakPointPlugin implements ToolPlugin {
    
    @Override public @NotNull ToolPluginGroup pluginGroup() {
        return ToolPluginGroup.UNCATEGORIZED;
    }
    
    @Override public int priorityInGroup() {
        return 0;
    }
    
    @Override public boolean isDeveloperTool() {
        return true;
    }
    
    @Override public JMenuItem toMenuItem(ToolContext context) {
        return new JMenuItemBuilder("Break-point (Developers' tool)")
                .onClick(() -> {
                    ProbNet currentProbNet = MainPanel.getCurrentProbNet();
                    boolean a = true;
                    throw new RuntimeException("A");
                })
                .build();
    }
}
