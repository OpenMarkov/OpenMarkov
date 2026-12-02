/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.costEffectiveness;

import org.openmarkov.core.model.network.Node;
import org.openmarkov.gui.dialog.treeadd.TreeADDCellRenderer;
import org.openmarkov.gui.dialog.treeadd.TreeADDEditorPanel;

import java.awt.event.ActionListener;

/**
 * A {@link TreeADDEditorPanel} that starts in read-only mode unless the caller asks otherwise. It shows a copy of
 * the first potential of a node, which must be a tree potential.
 */
@SuppressWarnings("serial") public class InterventionEditorPanel extends TreeADDEditorPanel implements ActionListener {

	/**
	 * Creates an intervention editor panel.
	 *
	 * @param cellRenderer the renderer for tree ADD cells
	 * @param node         the node whose tree potential the panel shows
	 * @param readOnly     whether the panel starts in read-only mode
	 */
	public InterventionEditorPanel(TreeADDCellRenderer cellRenderer, Node node, boolean readOnly) {
		super(cellRenderer, node, readOnly);
	}

	/**
	 * Creates a read-only intervention editor panel.
	 *
	 * @param cellRenderer the renderer for tree ADD cells
	 * @param node         the node whose tree potential the panel shows
	 */
	public InterventionEditorPanel(TreeADDCellRenderer cellRenderer, Node node) {
		super(cellRenderer, node, true);
	}

}
