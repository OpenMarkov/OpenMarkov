/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * The drawing of a network in the editor: its nodes, links, states and selection rectangle.
 *
 * <p>{@link VisualNetwork} holds the drawing of a {@link org.openmarkov.core.model.network.ProbNet}: it builds a
 * {@link VisualNode} for each node and a {@link VisualLink} for each link, rebuilds them after every edit of the
 * network, and keeps track of what is selected, telling its {@link SelectionListener}s. When a node is expanded, its
 * {@link InnerBox} shows a {@link VisualState} for each state of its variable, or a single row for a numeric variable
 * or a utility node.
 *
 * <p>The network editor, {@link org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel}, creates
 * the {@link VisualNetwork} and paints it.
 */
package org.openmarkov.gui.graphic;
