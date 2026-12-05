/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * The network editor: the panel that draws a network and lets the user edit it and see the results of inference.
 *
 * <p>{@link NetworkEditorPanel} is the entry point. It paints the network through a
 * {@link org.openmarkov.gui.graphic.VisualNetwork} and passes its mouse and keyboard input to
 * {@link EditorCommandHandlerGenerator}. {@link EvidenceManager} keeps the findings of the evidence cases and runs
 * their propagation, whose results are then drawn on the nodes. {@link NodesAlignment} lines up the selected nodes.
 */
package org.openmarkov.gui.window.edition.networkEditorPanel;
