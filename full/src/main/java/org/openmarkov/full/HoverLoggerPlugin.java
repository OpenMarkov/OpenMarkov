package org.openmarkov.full;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.gui.componentBuilder.JMenuItemBuilder;
import org.openmarkov.gui.configuration.UserPreferences;
import org.openmarkov.gui.toolplugin.ToolContext;
import org.openmarkov.gui.toolplugin.ToolPlugin;

import javax.swing.JMenuItem;
import java.awt.AWTEvent;
import java.awt.Component;
import java.awt.Toolkit;
import java.awt.event.ItemEvent;
import java.awt.event.MouseEvent;
import java.util.Collections;

/**
 * Developer tool plugin that, while it is on, prints to standard output the class name and name of the Swing component
 * under the mouse and of each of its parent containers. It is turned on and off from the Tools menu.
 */
public class HoverLoggerPlugin implements ToolPlugin {
    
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
        return new JMenuItemBuilder("Hover GUI logger (Developers' tool)")
                .asCheckbox()
                .selected(UserPreferences.HOVER_LOGGER_ENABLED.get())
                .onItemEvent(e -> UserPreferences.HOVER_LOGGER_ENABLED.set(e.getStateChange() == ItemEvent.SELECTED))
                .build();
    }
    
    private static @Nullable Component HOVERED_COMPONENT = null;
    
    static {
        Toolkit.getDefaultToolkit().addAWTEventListener(event -> {
            if (!(event instanceof MouseEvent mouseEvent)) {
                return;
            }
            if (mouseEvent.getID() != MouseEvent.MOUSE_MOVED) {
                return;
            }
            if (!(mouseEvent.getSource() instanceof Component hoveredComponent)) {
                HOVERED_COMPONENT = null;
                return;
            }
            HoverLoggerPlugin.HOVERED_COMPONENT = hoveredComponent;
            if (!UserPreferences.HOVER_LOGGER_ENABLED.get()) {
                return;
            }
            var componentTree = org.openmarkov.java.swing.ComponentUtilities.parents(hoveredComponent);
            componentTree.add(0, hoveredComponent);
            Collections.reverse(componentTree);
            for (int i = 0; i < componentTree.size(); i++) {
                Component component = componentTree.get(i);
                String name = component.getName() == null ? "" : " with name " + component.getName();
                System.out.println("\t".repeat(i) + "- " + component.getClass().getName() + name);
            }
        }, AWTEvent.MOUSE_MOTION_EVENT_MASK);
    }
}
