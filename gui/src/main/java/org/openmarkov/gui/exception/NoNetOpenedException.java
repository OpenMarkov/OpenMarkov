package org.openmarkov.gui.exception;

import org.openmarkov.core.exception.IBundledOpenMarkovException;
import org.openmarkov.core.exception.OpenMarkovException;

/**
 * Exception that tells that an operation needs an open network and there is none.
 */
public class NoNetOpenedException extends OpenMarkovException {
    @Override public String toString() {
        return IBundledOpenMarkovException.toString(this);
    }
}
