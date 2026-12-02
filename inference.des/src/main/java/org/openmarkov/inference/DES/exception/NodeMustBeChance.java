package org.openmarkov.inference.DES.exception;

import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.core.model.network.Node;

/**
 * Exception saying that {@link #node} is not a chance node, or that its variable is neither numeric nor of finite
 * states.
 */
public class NodeMustBeChance extends OpenMarkovException {
    
    public final Node node;
    
    public NodeMustBeChance(Node node) {
        this.node = node;
    }
}
