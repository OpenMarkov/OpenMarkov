/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.toolplugin;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.plugin.PluginSearch;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.stream.Stream;

/**
 * Holds one instance of each class of OpenMarkov that implements {@link ToolPlugin}, from which the main menu builds
 * the {@code Tools} menu.
 *
 * <p>There is a single manager, given by {@link #getInstance()}.</p>
 *
 * @author unknown
 * @version 1.1 jrico. Removed the old use of {@code actionCommand}. Simplified class without changing behavior.
 * Adapted to version 1.1 of {@link ToolPlugin}.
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
     * Creates one instance of each class that implements {@link ToolPlugin}, with its constructor without arguments.
     */
    private ToolPluginManager() {
        this.plugins = ToolPluginManager
                .findAllToolPlugins()
                .map(toolPluginClass -> {
                    try {
                        Constructor<? extends ToolPlugin> noArgsConstructors = toolPluginClass.getDeclaredConstructor();
                        noArgsConstructors.setAccessible(true);
                        return noArgsConstructors.newInstance();
                    } catch (InstantiationException | NoSuchMethodException | IllegalAccessException |
                             InvocationTargetException e) {
                        throw new UnreachableException(e);
                    }
                })
                //.sorted(Comparator.comparing(ToolPlugin::menuOptionText))
                .toList();
    }
    
    /**
     * Returns the singleton instance of the plugin manager.
     *
     * @return The unique instance of {@code ToolPluginManager}.
     */
    public static ToolPluginManager getInstance() {
        return ToolPluginManager.INSTANCE;
    }
    
    
    /**
     * Finds the classes that implement {@link ToolPlugin}.
     *
     * @return a stream of those classes.
     */
    private static Stream<Class<? extends ToolPlugin>> findAllToolPlugins() {
        return PluginSearch.init().childrenOf(ToolPlugin.class).stream();
    }
    
    public List<? extends ToolPlugin> getAllToolPlugins() {
        return this.plugins;
    }
    
}
