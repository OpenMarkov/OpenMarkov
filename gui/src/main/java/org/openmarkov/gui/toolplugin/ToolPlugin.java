/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.toolplugin;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.developmentStaticAnalysis.requirements.ImplementationRequirements;
import org.openmarkov.core.developmentStaticAnalysis.requirements.RequiredConstructor;

import javax.swing.JFrame;
import javax.swing.JMenuItem;

/**
 * A tool offered in the {@code Tools} menu of OpenMarkov. {@link ToolPluginManager} creates each tool with its public
 * constructor without arguments; the menu shows the item given by {@link #toMenuItem}, in the place given by
 * {@link #pluginGroup()} and {@link #priorityInGroup()}.
 * <p>
 * A new tool is declared in two places of its module: in {@code module-info.java}, with
 * {@code provides org.openmarkov.gui.toolplugin.ToolPlugin with ...}, read when the program runs as modules (tests,
 * the IDE); and in {@code src/main/resources/META-INF/services/org.openmarkov.gui.toolplugin.ToolPlugin}, one class
 * per line, read when it runs from the single jar {@code OpenMarkov.jar}. The program does not search for tools, it
 * knows only those declared. A test fails if one of the two places is missing.
 *
 * @author unknown
 * @version 1.1
 */
@ImplementationRequirements(requiresOneOfTheseConstructors = @RequiredConstructor({}))
public interface ToolPlugin {
    
    /**
     * Returns the menu item of this tool. The {@code Tools} menu calls it each time it is opened, so the item can be
     * enabled or not from the network in front at that moment, which is the one the tool works with.
     *
     * @param context the main window and the network in front when the menu is opened
     */
    JMenuItem toMenuItem(ToolContext context);
    
    /** Returns the group of the {@code Tools} menu where the item of this tool goes. */
    @NotNull ToolPluginGroup pluginGroup();
    
    /** Returns the position of the item of this tool within its group: lower values go first. */
    int priorityInGroup();
    
    /**
     * Whether this tool is meant for the developers of OpenMarkov. The {@code Tools} menu offers it only when the
     * user asks for the developer tools in the settings.
     */
    default boolean isDeveloperTool() {
        return false;
    }
    
    /** Groups of the {@code Tools} menu, in the order the menu shows them, separated by a line. */
    enum ToolPluginGroup {
        ANALYSIS,
        PROCESSING,
        EXPORT,
        USER_EXPERIENCE,
        UNCATEGORIZED;
    }
    
    /** An operation on a value that may throw an exception of type {@code E}. */
    @FunctionalInterface
    interface ThrowingConsumer<T, E extends Exception> {
        void accept(T t) throws E;
    }
}
