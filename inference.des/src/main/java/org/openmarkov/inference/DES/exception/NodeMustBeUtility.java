package org.openmarkov.inference.DES.exception;

import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.core.model.network.Node;

/**
 * Exception saying that {@link #node} is not a utility node.
 */
public class NodeMustBeUtility extends OpenMarkovException {
    
    public final Node node;
    
    public NodeMustBeUtility(Node node) {
        this.node = node;
    }
}
