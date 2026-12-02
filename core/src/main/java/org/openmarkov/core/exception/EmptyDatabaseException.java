package org.openmarkov.core.exception;

import org.openmarkov.core.exception.IBundledOpenMarkovException;

/**
 * A dataset read from a file that has no cases; thrown as such when the file, or its sheet, is empty.
 */
public class EmptyDatabaseException extends UserInputException {
    public final String source;
    
    public EmptyDatabaseException(String source) {
        this.source = source;
    }
    
    @Override public String toString() {
        return IBundledOpenMarkovException.toString(this);
    }
    
}
