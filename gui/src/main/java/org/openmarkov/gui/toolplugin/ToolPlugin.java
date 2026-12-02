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
 * A tool offered in the {@code Tools} menu of OpenMarkov. {@link ToolPluginManager} finds every class that implements
 * this interface and creates it with its constructor without arguments; the menu shows the item given by
 * {@link #toMenuItem()}, in the place given by {@link #pluginGroup()} and {@link #priorityInGroup()}.
 *
 * @author unknown
 * @version 1.1 jrico Simplified interface by removing the old of Localization. Added documentation.
 */
@ImplementationRequirements(requiresOneOfTheseConstructors = @RequiredConstructor({}))
public interface ToolPlugin {
    
    /**
     * Returns the menu item of this tool. The {@code Tools} menu calls it each time it is opened, so the item can be
     * enabled or not from the network open at that moment.
     */
    JMenuItem toMenuItem();
    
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
