package org.openmarkov.gui.exception;

import org.openmarkov.core.exception.IBundledOpenMarkovException;
import org.openmarkov.core.exception.OpenMarkovException;

/**
 * Exception thrown when the user includes or excludes a limit of an interval of the domain of a variable and the change
 * would make an interval wrong.
 */
public sealed abstract class WrongIntervalException extends OpenMarkovException {
    
    /**
     * Exception for including an infinite limit in its interval.
     */
    static final public class InfinityInIntervalNotAllowed extends WrongIntervalException {
    }
    
    /**
     * Exception for a change that would leave an interval with no values.
     */
    static final public class LimitsValuesAreWrong extends WrongIntervalException {
    }
    
    @Override public String toString() {
        return IBundledOpenMarkovException.toString(this);
    }
    
}
