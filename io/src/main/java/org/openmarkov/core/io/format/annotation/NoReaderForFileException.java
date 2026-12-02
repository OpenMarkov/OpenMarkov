package org.openmarkov.core.io.format.annotation;

import org.openmarkov.core.exception.IBundledOpenMarkovException;
import org.openmarkov.core.exception.UserInputException;

import java.net.URL;

/** Thrown when no reader of network files takes the extension of a file. */
public class NoReaderForFileException extends UserInputException {
    
    public NoReaderForFileException(String fileExtension, String fileVersion, URL url) {
        this.fileExtension = fileExtension;
        this.fileVersion = fileVersion;
        this.url = url;
    }
    
    public final String fileExtension;
    public final String fileVersion;
    public final URL url;
    
    @Override public String toString() {
        return IBundledOpenMarkovException.toString(this);
    }
}
