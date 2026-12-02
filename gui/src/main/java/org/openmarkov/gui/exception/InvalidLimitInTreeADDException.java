package org.openmarkov.gui.exception;

import org.openmarkov.core.exception.IBundledOpenMarkovException;
import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.core.model.network.potential.treeadd.Threshold;

/**
 * Exception thrown when the threshold chosen to split the interval of a branch of a tree equals a bound of that
 * interval and falls on the same side as it.
 */
public class InvalidLimitInTreeADDException extends OpenMarkovException {
    
    @Override public String toString() {
        return IBundledOpenMarkovException.toString(this);
    }
    
    public InvalidLimitInTreeADDException(Threshold interval, double introducedLimit) {
        this.interval = interval;
        this.introducedLimit = introducedLimit;
    }
    
    public final Threshold interval;
    public final double introducedLimit;
}
