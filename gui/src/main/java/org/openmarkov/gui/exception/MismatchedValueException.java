package org.openmarkov.gui.exception;

import org.openmarkov.core.exception.IBundledOpenMarkovException;
import org.openmarkov.core.exception.OpenMarkovException;

/**
 * Exception thrown when a value typed in a table of values is not of the kind expected, such as a negative number where
 * only positive ones are allowed.
 */
public class MismatchedValueException extends OpenMarkovException {
    
    private final String expected;
    private final Object found;
    private final String foundAsString;
    
    public MismatchedValueException(String expected, Object found) {
        this.expected = expected;
        this.found = found;
        this.foundAsString = this.found.toString();
    }
    
    @Override public String toString() {
        return IBundledOpenMarkovException.toString(this);
    }
}
