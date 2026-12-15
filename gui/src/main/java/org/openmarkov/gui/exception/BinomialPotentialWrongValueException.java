package org.openmarkov.gui.exception;

import org.openmarkov.core.exception.IBundledOpenMarkovException;
import org.openmarkov.core.exception.OpenMarkovException;

/**
 * Exception thrown when the user gives a binomial potential a parameter out of its range.
 */
public abstract sealed class BinomialPotentialWrongValueException extends OpenMarkovException {
    
    /**
     * Exception for an N parameter that is not positive.
     */
    public final static class NValuesIsWrong extends BinomialPotentialWrongValueException {
        
        public NValuesIsWrong(int nValue) {
            this.nValue = nValue;
        }
        
        public final int nValue;
    }
    
    /**
     * Exception for a theta parameter that is not a number from 0 to 1.
     */
    public final static class ThetaValueIsWrong extends BinomialPotentialWrongValueException {
        /** @param thetaValue the text the user wrote as theta */
        public ThetaValueIsWrong(String thetaValue) {
            this.thetaValue = thetaValue;
        }
        
        public final String thetaValue;
    }
    
    @Override public String toString() {
        return IBundledOpenMarkovException.toString(this);
    }
}
