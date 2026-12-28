/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.core.exception;

import org.openmarkov.core.exception.IBundledOpenMarkovException;
import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.core.model.network.PartitionedInterval;
import org.openmarkov.core.model.network.Variable;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Thrown when a database is discretized with the intervals of a model network and some values are outside them.
 *
 * @author Manuel Arias
 */
public class ValuesOutsideTheIntervalsException extends OpenMarkovException {

    /** The values outside the intervals of each variable, with what the intervals cover, one variable per line. */
    public final String valuesOutside;

    /**
     * @param valuesOutside for each variable with the intervals of the model network, the values outside them
     */
    public ValuesOutsideTheIntervalsException(Map<Variable, Set<Double>> valuesOutside) {
        this.valuesOutside = valuesOutside.entrySet().stream()
                .map(entry -> StatesNotInModelNetException.list(entry.getValue().stream().map(String::valueOf).toList())
                        + " of " + entry.getKey().getName() + ", whose intervals cover "
                        + covered(entry.getKey().getPartitionedInterval()))
                .collect(Collectors.joining("\n"));
    }

    private static String covered(PartitionedInterval intervals) {
        return (intervals.isLeftClosed() ? "[" : "(") + intervals.getMin() + ", " + intervals.getMax()
                + (intervals.isRightClosed() ? "]" : ")");
    }

    @Override public String toString() {
        return IBundledOpenMarkovException.toString(this);
    }
}
