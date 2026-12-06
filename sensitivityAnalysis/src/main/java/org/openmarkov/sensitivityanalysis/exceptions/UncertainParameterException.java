package org.openmarkov.sensitivityanalysis.exceptions;

import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.core.exception.IBundledOpenMarkovException;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Sealed exception hierarchy for errors related to uncertain parameters in
 * sensitivity analysis (e.g. insufficient number of named parameters).
 */
public abstract sealed class UncertainParameterException extends OpenMarkovException {
    
    /** Thrown when the network has fewer named uncertain parameters than required. */
    public static final class FewUncertainParameters extends UncertainParameterException {
        public FewUncertainParameters(int required, int actual) {
            this.required = required;
            this.actual = actual;
        }
        
        public final int required;
        public final int actual;
    }
    
    /** Thrown when the interval that the analysis gives a probability parameter goes above 1. */
    public static final class ProbabilityAboveOne extends UncertainParameterException {
        public ProbabilityAboveOne(String parameter, double maximum) {
            this.parameter = parameter;
            this.maximum = new DecimalFormat("0.####", DecimalFormatSymbols.getInstance(Locale.US)).format(maximum);
        }
        
        public final String parameter;
        /** The upper end of the interval, as the message writes it. */
        public final String maximum;
    }
    
    @Override public String toString() {
        return IBundledOpenMarkovException.toString(this);
    }
}
