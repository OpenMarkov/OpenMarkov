package org.openmarkov.core.exception;

import org.openmarkov.java.exceptionUtils.ThrowableUtils;

/**
 * Wraps an exception that the code cannot recover from. Its cause is the first one in the chain that is not an
 * {@code UnrecoverableException}, and the stack trace is moved to that cause.
 */
public class UnrecoverableException extends RuntimeException {
    
    public UnrecoverableException(Throwable cause) {
        super(extractUnderlyingCause(cause));
        cause = this.getCause();
        ThrowableUtils.transferStackTrace(this, cause);
    }
    
    private static Throwable extractUnderlyingCause(Throwable cause) {
        // Flattens nestings of THIS type, like its sibling UnreachableException
        // flattens its own.
        while (cause instanceof UnrecoverableException) {
            cause = cause.getCause();
        }
        return cause;
    }
}
