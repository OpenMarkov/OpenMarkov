package org.openmarkov.inference.DES.exception;

import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.core.model.network.Node;

/**
 * Exception saying that {@link #node} is not an event node.
 */
public class NodeMustBeEvent extends OpenMarkovException {
    
    public final Node node;
    
    public NodeMustBeEvent(Node node) {
        this.node = node;
    }
}
