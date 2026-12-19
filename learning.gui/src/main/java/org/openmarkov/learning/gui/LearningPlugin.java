package org.openmarkov.learning.gui;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.gui.componentBuilder.JMenuItemBuilder;
import org.openmarkov.gui.toolplugin.ToolContext;
import org.openmarkov.gui.toolplugin.ToolPlugin;
import org.openmarkov.java.swing.ComponentUtilities;

import javax.swing.JMenuItem;

/**
 * Tool plugin that adds a "Learning" entry to the Tools menu, launching
 * the multi-tab learning dialog for structure and parameter learning.
 */
public final class LearningPlugin implements ToolPlugin {
    
    private static @Nullable LearningDialog dialog;

    /** The dialog of this tool, which keeps its values between uses, told the network that is in front now. */
    private static LearningDialog dialog(ToolContext context) {
        if (dialog == null) {
            dialog = new LearningDialog(context);
        } else {
            dialog.setContext(context);
        }
        return dialog;
    }
    
    public @Nullable Character mnemonic() {
        var mnemonic = StringDatabase.getUniqueInstance().getString("Tools.Learning.Mnemonic");
        if (mnemonic == null || mnemonic.isEmpty()) return null;
        return mnemonic.charAt(0);
    }
    
    @Override public @NotNull ToolPluginGroup pluginGroup() {
        return ToolPluginGroup.PROCESSING;
    }
    
    @Override public int priorityInGroup() {
        return 2;
    }
    
    @Override public JMenuItem toMenuItem(ToolContext context) {
        return new JMenuItemBuilder(StringDatabase.getUniqueInstance().getString("Tools.Learning"))
                .onClick(() -> ComponentUtilities.showDialog(dialog(context)))
                .build();
    }
}
