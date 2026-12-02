/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.graph;

/**
 * A link that carries a label: an object of any kind, or {@code null}.
 *
 * @author fjdiez
 * @author manuel
 * @version 1.0
 * @see Link
 * @since OpenMarkov 1.0
 */
public class LabelledLink<T> extends Link<T> {

	// Attributes
	protected Object label;

	// Constructor

	public LabelledLink(T node1, T node2, boolean directed, Object label) {
		super(node1, node2, directed);
		this.label = label;
	}

	// Methods

	public Object getLabel() {
		return label;
	}

	public void setLabel(Object label) {
		this.label = label;
	}

}
