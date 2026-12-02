package org.openmarkov.gui.exception;

import org.openmarkov.core.exception.IBundledOpenMarkovException;
import org.openmarkov.core.exception.OpenMarkovException;

/**
 * Exception thrown when the user asks to add a row to a table that takes its rows from a fixed set, and the table has
 * not been given that set.
 */
public class ThereIsNoNodeInDataException extends OpenMarkovException {
    
    @Override public String toString() {
        return IBundledOpenMarkovException.toString(this);
    }
}
