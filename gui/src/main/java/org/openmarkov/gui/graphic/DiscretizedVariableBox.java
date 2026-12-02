/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.graphic;

/**
 * Inner box of a node whose variable is discretized. It is drawn exactly as a {@link FSVariableBox}.
 */
public class DiscretizedVariableBox extends FSVariableBox {

	/**
	 * Creates a new discretized variable inner box.
	 *
	 * @param vNode the visual node to which this inner box is associated
	 */
	public DiscretizedVariableBox(VisualNode vNode) {
		super(vNode);
	}

}
