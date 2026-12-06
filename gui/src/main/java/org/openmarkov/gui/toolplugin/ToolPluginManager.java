/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.toolplugin;

import org.jetbrains.annotations.NotNull;

import org.openmarkov.gui.menutoolbar.common.ActionCommands;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.ServiceLoader;

/**
 * Holds one instance of each class that a module declares as a service implementing {@link ToolPlugin}, from which the
 * main menu builds the {@code Tools} menu.
 *
 * <p>There is a single manager, given by {@link #getInstance()}.</p>
 *
 * @author unknown
 * @version 1.1
 */
public final class ToolPluginManager {
    
    /**
     * Singleton instance of the plugin manager.
     */
    @NotNull
    private static final ToolPluginManager INSTANCE = new ToolPluginManager();
    
    /**
     * List of loaded tool plugins.
     */
    private final List<? extends ToolPlugin> plugins;
    
    /**
     * Creates one instance of each declared tool plugin, with its constructor without arguments.
     */
    private ToolPluginManager() {
        this(ServiceLoader.load(ToolPlugin.class).stream().map(ServiceLoader.Provider::get).toList());
    }
    
    /** The tools that answer a command of the main window, by command. */
    private final Map<ActionCommands, CommandTool> toolsByCommand = new HashMap<>();
    
    /**
     * Holds the given tools.
     *
     * @throws IllegalStateException if two tools answer the same command
     */
    ToolPluginManager(List<? extends ToolPlugin> plugins) {
        this.plugins = plugins;
        for (ToolPlugin plugin : plugins) {
            if (plugin instanceof CommandTool commandTool) {
                CommandTool other = this.toolsByCommand.putIfAbsent(commandTool.command(), commandTool);
                if (other != null) {
                    throw new IllegalStateException("The tools " + other.getClass().getName() + " and "
                                                    + commandTool.getClass().getName() + " answer the same command, "
                                                    + commandTool.command());
                }
            }
        }
    }
    
    /** Returns the tool that answers the command, if any. */
    public Optional<CommandTool> toolFor(ActionCommands command) {
        return Optional.ofNullable(this.toolsByCommand.get(command));
    }
    
    /**
     * Returns the singleton instance of the plugin manager.
     *
     * @return The unique instance of {@code ToolPluginManager}.
     */
    public static ToolPluginManager getInstance() {
        return ToolPluginManager.INSTANCE;
    }
    
    public List<? extends ToolPlugin> getAllToolPlugins() {
        return this.plugins;
    }
    
}
