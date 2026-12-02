package org.openmarkov.core.exception;

import org.openmarkov.core.exception.IBundledOpenMarkovException;

import java.util.Arrays;
import java.util.List;

/**
 * Values whose number of subintervals is not a multiple of three, as the half-cycle correction by Simpson's
 * three-eighths rule needs.
 */
public class IntervalsAreNotMultipleOf3Exception extends OpenMarkovException {
    
    public final List<Double> values;
    public final int lenghtOfCycle;
    
    //TODO: Does this really happen in the GUI? It might be a RuntimeException.
    public IntervalsAreNotMultipleOf3Exception(double[] values, int lenghtOfCycle) {
        this.values = Arrays.stream(values).boxed().toList();
        this.lenghtOfCycle = lenghtOfCycle;
    }
    
    @Override public String toString() {
        return IBundledOpenMarkovException.toString(this);
    }
    
}
