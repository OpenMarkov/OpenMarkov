package org.openmarkov.gui.exception;

import org.openmarkov.core.exception.OpenMarkovException;

/**
 * Exception that tells that an object is not of the class the code expected.
 */
public class WrongClassException extends OpenMarkovException {
    public WrongClassException(Class<?> expectedClass, Class<?> foundClass) {
        super();
        this.expectedClass = expectedClass;
        this.foundClass = foundClass;
    }
    
    public final Class<?> expectedClass;
    public final Class<?> foundClass;
    
    @Override public String toString() {
        return this.localize();
    }
    
}
