package org.openmarkov.core.io.exception;

import org.openmarkov.core.exception.IBundledOpenMarkovException;
import org.openmarkov.core.exception.UserInputException;

/** Thrown when no writer of case databases takes the extension of a file. */
public class NoWriterForExtensionException extends UserInputException {
    public NoWriterForExtensionException(String extension) {
        this.extension = extension;
    }
    
    public final String extension;
    
    @Override public String toString() {
        return IBundledOpenMarkovException.toString(this);
    }
}
