package org.openmarkov.gui.exception;

import org.openmarkov.core.exception.OpenMarkovException;

/**
 * Exception thrown when the new interval of a branch of a tree would include an end of the domain of its numeric
 * variable that the domain excludes.
 */
public class ChangeDomainOfTreeADDIsNotAllowedException extends OpenMarkovException {
    
    @Override public String toString() {
        return this.localize();
    }
    
}
