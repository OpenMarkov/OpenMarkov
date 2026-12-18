/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.toolplugin;

import org.openmarkov.gui.menutoolbar.common.ActionCommands;

/**
 * A tool that also carries out a command of the main window, such as a button of the toolbar: when the command is
 * given, the main window runs the tool that answers it, and disables the command if no tool does. At most one tool
 * answers each command.
 *
 * @author Manuel Arias
 */
public interface CommandTool extends ToolPlugin {

    /** The command of the main window that this tool carries out. */
    ActionCommands command();

    /** Carries out the command on the network of the context. */
    void run(ToolContext context) throws Exception;
}
