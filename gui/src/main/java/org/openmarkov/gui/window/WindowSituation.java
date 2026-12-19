/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.window;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.gui.graphic.VisualLink;
import org.openmarkov.gui.graphic.VisualNode;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import java.util.ArrayList;
import java.util.List;

/**
 * What the main window shows at a given moment, as the rules of its commands need it: the editor of the tab in front,
 * or {@code null} when there is no tab, and the nodes and links selected in it.
 *
 * @author Manuel Arias
 */
public record WindowSituation(@Nullable EditorPanel editor, List<VisualNode> selectedNodes,
                              List<VisualLink> selectedLinks) {

    /** The situation of {@code editor} with the nodes and links that are selected in it now. */
    public static WindowSituation of(@Nullable EditorPanel editor) {
        if (editor instanceof NetworkEditorPanel network) {
            return new WindowSituation(editor, List.copyOf(network.getVisualNetwork().getSelectedNodes()),
                                       List.copyOf(network.getVisualNetwork().getSelectedLinks()));
        }
        return new WindowSituation(editor, List.of(), List.of());
    }

    /** The network editor in front, or {@code null} when the tab in front shows something else or there is no tab. */
    public @Nullable NetworkEditorPanel network() {
        return this.editor instanceof NetworkEditorPanel network ? network : null;
    }

    public boolean hasNetwork() {
        return network() != null;
    }

    /** The network in front; only when {@link #hasNetwork()}. */
    public ProbNet probNet() {
        return network().getProbNet();
    }

    /** Whether a network is in front in edition mode. */
    public boolean inEdition() {
        return hasNetwork() && network().getWorkingMode() == NetworkEditorPanel.WorkingMode.EDITION;
    }

    /** Whether a network is in front in inference mode. */
    public boolean inInference() {
        return hasNetwork() && network().getWorkingMode() == NetworkEditorPanel.WorkingMode.INFERENCE;
    }

    /** The working mode of the network in front; edition when there is none. */
    public NetworkEditorPanel.WorkingMode workingMode() {
        return hasNetwork() ? network().getWorkingMode() : NetworkEditorPanel.WorkingMode.EDITION;
    }

    /**
     * This situation as the contextual menu of {@code node} sees it: the node alone or, when it is part of the
     * selection, the selection with the node last.
     */
    public WindowSituation clickedOn(VisualNode node) {
        if (!this.selectedNodes.contains(node)) {
            return new WindowSituation(this.editor, List.of(node), List.of());
        }
        return new WindowSituation(this.editor, withLast(this.selectedNodes, node), this.selectedLinks);
    }
    
    /** This situation as the contextual menu of {@code link} sees it, as {@link #clickedOn(VisualNode)}. */
    public WindowSituation clickedOn(VisualLink link) {
        if (!this.selectedLinks.contains(link)) {
            return new WindowSituation(this.editor, List.of(), List.of(link));
        }
        return new WindowSituation(this.editor, this.selectedNodes, withLast(this.selectedLinks, link));
    }
    
    private static <T> List<T> withLast(List<T> elements, T last) {
        List<T> reordered = new ArrayList<>(elements);
        reordered.remove(last);
        reordered.add(last);
        return List.copyOf(reordered);
    }
    
    /**
     * The node that a command for one node acts on: the last one selected, which is the node whose contextual menu was
     * opened when the command comes from one. {@code null} when no node is selected.
     */
    public @Nullable VisualNode node() {
        return this.selectedNodes.isEmpty() ? null : this.selectedNodes.getLast();
    }
    
    /** The link that a command for one link acts on, as {@link #node()}. */
    public @Nullable VisualLink link() {
        return this.selectedLinks.isEmpty() ? null : this.selectedLinks.getLast();
    }
    
    /** The selected node when the selection is one node and no link; otherwise {@code null}. */
    public @Nullable VisualNode onlyNode() {
        return hasNetwork() && this.selectedLinks.isEmpty() && this.selectedNodes.size() == 1
                ? this.selectedNodes.getFirst() : null;
    }
}
