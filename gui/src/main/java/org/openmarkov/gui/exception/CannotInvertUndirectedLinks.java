package org.openmarkov.gui.exception;

import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.Node;

/**
 * Exception thrown when the user asks to invert a link that is not directed.
 */
public class CannotInvertUndirectedLinks extends OpenMarkovException {
    
    public final Link<Node> link;
    
    public CannotInvertUndirectedLinks(Link<Node> link) {
        super();
        this.link = link;
    }
}
