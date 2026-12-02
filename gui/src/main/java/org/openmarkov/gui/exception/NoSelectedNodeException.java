package org.openmarkov.gui.exception;

import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.gui.graphic.VisualNetwork;

/**
 * Exception that tells that an operation on the network editor needs a selected node and there is none.
 */
public class NoSelectedNodeException extends OpenMarkovException {
    
    public final VisualNetwork visualNetwork;
    
    public NoSelectedNodeException(VisualNetwork visualNetwork) {
        this.visualNetwork = visualNetwork;
    }
    
    @Override public String toString() {
        return this.localize();
    }
    
}
