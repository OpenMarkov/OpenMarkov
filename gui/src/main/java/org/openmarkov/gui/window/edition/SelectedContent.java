/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.window.edition;

import org.openmarkov.core.localize.ClassLocalizable;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.Node;

import java.util.ArrayList;
import java.util.List;

/**
 * The nodes and links selected in a network editor, as the clipboard keeps them for copy, cut and paste. The record
 * does not copy its lists.
 */
public record SelectedContent(List<Node> nodes, List<Link<Node>> links) implements ClassLocalizable {
 
	/**
	 * Creates a copy of {@code content} with lists of its own; the nodes and links themselves are shared.
	 *
	 * @param content selected nodes and links
	 */
	public SelectedContent(SelectedContent content) {
        this(new ArrayList<>(content.nodes()), new ArrayList<>(content.links()));
	}
    
    /**
	 * returns whether the object is empty
	 * @return true iff the selected content is empty
	 */
	public boolean isEmpty() {
        return this.nodes.isEmpty() && this.links.isEmpty();
	}

}