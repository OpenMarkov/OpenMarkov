package org.openmarkov.inference.DES.exception;

import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.core.model.network.ProbNet;

/**
 * Exception saying that {@link #probNet} is not a network for discrete-event simulation, the only kind that the
 * simulation evaluates.
 */
public class OnlyDESNetsAllowedException extends OpenMarkovException {
    
    public final ProbNet probNet;
    
    public OnlyDESNetsAllowedException(ProbNet probNet) {
        this.probNet = probNet;
    }
}
