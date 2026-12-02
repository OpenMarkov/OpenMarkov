package org.openmarkov.gui.exception;

import org.openmarkov.core.exception.IBundledOpenMarkovException;
import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.java.exceptionUtils.ThrowableUtils;

import java.net.URL;

/**
 * Exception thrown when the reader of a network file fails with an unexpected error, so the network cannot be loaded.
 */
public class CorruptNetworkFile extends OpenMarkovException {
    
    /**
     * Creates the exception for {@code fileToRead}, moving the stack trace of {@code ex} into it; {@code ex} is not
     * kept as its cause.
     */
    public CorruptNetworkFile(URL fileToRead, Exception ex) {
        ThrowableUtils.transferStackTrace(ex, this);
        this.fileToRead = fileToRead;
    }
    
    private final URL fileToRead;
    
    @Override public String toString() {
        return IBundledOpenMarkovException.toString(this);
    }
}
