package org.openmarkov.dbgenerator;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.dbgenerator.gui.DBGeneratorGUI;
import org.openmarkov.gui.componentBuilder.JMenuItemBuilder;
import org.openmarkov.gui.toolplugin.ToolContext;
import org.openmarkov.gui.toolplugin.ToolPlugin;
import org.openmarkov.gui.window.MainGUI;

import javax.swing.JMenuItem;

/**
 * Tool plugin that adds to the Tools menu the item that opens {@link DBGeneratorGUI}, where the user generates a
 * database of cases by sampling a Bayesian network.
 */
public final class DBGeneratorPlugin implements ToolPlugin {
    
    public @Nullable Character mnemonic() {
        var mnemonic = StringDatabase.getUniqueInstance().getString("Tools.DBGenerator.Mnemonic");
        if (mnemonic == null || mnemonic.isEmpty()) return null;
        return mnemonic.charAt(0);
    }
    
    @Override public @NotNull ToolPluginGroup pluginGroup() {
        return ToolPluginGroup.EXPORT;
    }
    
    @Override public int priorityInGroup() {
        return 0;
    }
    
    @Override public JMenuItem toMenuItem(ToolContext context) {
        return new JMenuItemBuilder(StringDatabase.getUniqueInstance().getString("Tools.DBGenerator"))
                .onClick(() -> new DBGeneratorGUI(MainGUI.INSTANCE.mainPanel.getMainFrame()).setVisible(true))
                .build();
    }
}