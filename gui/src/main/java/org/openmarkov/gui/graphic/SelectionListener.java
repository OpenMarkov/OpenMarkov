/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.graphic;

import java.util.List;

/**
 * Listener that a {@link VisualNetwork} notifies each time one of its nodes or links is selected or
 * deselected.
 *
 * @author jmendoza
 * @author asaez
 * @version 1.1    Added arrayOfNodes as a new parameter
 * Needed for knowing which nodes are currently selected
 */
public interface SelectionListener {

	/**
	 * Called each time a node or link is selected or deselected, once
	 * {@link VisualNetwork#getSelectedNodes()} and {@link VisualNetwork#getSelectedLinks()} reflect the change.
	 */
	void objectsSelected();

}
