package org.openmarkov.gui.exception;

import org.openmarkov.core.exception.IBundledOpenMarkovException;
import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.gui.graphic.VisualNode;

/**
 * Exception thrown when the user tries to change, in inference mode, the finding of a node that has a pre-resolution
 * finding.
 */
public class PreResolutionNodeInInferenceException extends OpenMarkovException {
    
    public PreResolutionNodeInInferenceException(VisualNode node) {
        this.node = node;
    }
    
    @Override public String toString() {
        return IBundledOpenMarkovException.toString(this);
    }
    
    public final VisualNode node;
}
