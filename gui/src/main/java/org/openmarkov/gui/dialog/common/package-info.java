/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Base dialogs, key tables and potential panels shared by the dialogs of OpenMarkov.
 *
 * <p>{@link DialogBase} gives a dialog a default button, pressed with ENTER, and a cancel button, pressed with ESC;
 * {@link BottomPanelButtonDialog} and {@link OkCancelDialog} build on it, and {@link OptionDialog} and
 * {@link RequestDialogger} ask the user for a choice or a value.
 *
 * <p>{@link KeyTablePanel} is a table with a hidden key column and the buttons Add, Delete, Up and Down; its
 * subclasses list the parents, the states or the additional properties of a node.
 *
 * <p>A {@link PotentialPanel} edits the potential of a node, and there is one subclass for each kind of potential,
 * listed in {@link PotentialPanelManager}, which creates the one for a given node; {@link org.openmarkov.gui.dialog.node.PotentialEditPanel} is the caller. The panels that
 * show the potential as a table, such as {@link TablePotentialPanel}, put in it a table of
 * {@link org.openmarkov.gui.component}.
 *
 * <p>{@link LongTask} runs a long computation in another thread and, when it takes long, shows a dialog with its
 * progress and a button to stop it.
 */
package org.openmarkov.gui.dialog.common;
