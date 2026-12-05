/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Tables, table models and cell renderers that show and edit the values of potentials and the states of variables,
 * and a few other Swing components used across the windows of OpenMarkov.
 *
 * <p>{@link OMTableModel} and {@link OMJTable} are the base model and table; {@link StickyColumnsTablePane} shows a
 * model in two tables side by side so that its first columns stay in place while the others scroll.
 * {@link ValuesTable}, with {@link ValuesTableModel} and {@link ValuesTableCellRenderer}, shows the table of a
 * potential, with the states of the parents in the header rows; its subclasses do the same for ICI potentials, augmented
 * potentials, link restrictions and potentials with events. {@link DiscretizeTablePanel} edits the states of a
 * variable and the intervals they cover.
 *
 * <p>The potential panels of {@link org.openmarkov.gui.dialog.common} put these tables in the dialogs that edit a
 * node.
 */
package org.openmarkov.gui.component;
