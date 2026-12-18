/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.toolplugin;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import javax.swing.JFrame;
import java.util.function.Function;

/**
 * What the main window gives to a tool when the user launches it, so that the tool works with the network it was
 * launched for even if another network comes to the front later.
 *
 * @param window  the main window, which owns the dialogs of the tool
 * @param network editor of the network that was in front, {@code null} if there was none
 * @param opener  opens a network in a new tab of the main window and returns its editor
 * @author Manuel Arias
 */
public record ToolContext(JFrame window, @Nullable NetworkEditorPanel network,
                          Function<ProbNet, NetworkEditorPanel> opener) {

    /** The network that was in front, {@code null} if there was none. */
    public @Nullable ProbNet probNet() {
        return this.network == null ? null : this.network.getProbNet();
    }

    /** Opens the network in a new tab of the main window and returns its editor. */
    public NetworkEditorPanel open(ProbNet probNet) {
        return this.opener.apply(probNet);
    }
}
