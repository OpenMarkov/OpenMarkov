/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Dialogs and panels to edit a node: its properties, in the tabs of {@link NodePropertiesDialog}; its relation, in a
 * {@link PotentialEditPanel}, which is also shown alone in a {@link PotentialEditDialog}; a finding; an imposed
 * policy; and the order of the variables of its table.
 *
 * <p>{@link NodePropertiesDialog} opens a sub-history of edits in the
 * {@link org.openmarkov.core.action.base.PNESupport} of the network when it is created. The edits made in its tabs are
 * recorded there; OK turns them into a single edit, which one Undo reverts, and Cancel undoes them.
 * {@link PotentialEditPanel} opens a second sub-history inside the first; when its changes are accepted, it drops that
 * sub-history and records the change of the potential, if any, as a single
 * {@link org.openmarkov.core.action.core.SetPotentialEdit}. The diagram shows these calls; how an edit is done and
 * undone is drawn in {@link org.openmarkov.core.action.base}.
 *
 * <p>{@link AddFindingDialog} opens a sub-history in the same way; on OK it sets the finding, with an
 * {@link org.openmarkov.gui.action.AddFindingEdit} in edition mode, and closes the sub-history, and Cancel cancels it.
 * {@link ReorderVariablesDialog} opens one too and closes it on OK, but no edit runs inside it: the panel that opened
 * it applies the new order afterwards.
 *
 * <p><img src="doc-files/properties-dialog-undo.png"
 *         alt="Sequence diagram of the sub-histories of edits opened by the node properties dialog"
 *         style="max-width:100%">
 */
package org.openmarkov.gui.dialog.node;
