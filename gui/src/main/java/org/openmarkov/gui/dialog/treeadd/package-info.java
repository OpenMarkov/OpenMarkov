/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Editor of tree potentials, which shows a
 * {@link org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential} as a tree and lets the user change it.
 *
 * <p>{@link TreeADDPanel}, {@link TreeWithEventsPanel} and {@link TreeWithExcludedEventsPanel} are the panels that the
 * potential editor of a node shows for the three kinds of tree potential. Each of them holds one or more
 * {@link TreeADDEditorPanel}s, which draw the tree through {@link TreeADDModel} and {@link TreeADDCellRenderer} and
 * offer its changes in context menus. The small dialogs of the package ask for the details of one change, such as the
 * states to add to a branch or the point at which an interval is split.
 */
package org.openmarkov.gui.dialog.treeadd;
