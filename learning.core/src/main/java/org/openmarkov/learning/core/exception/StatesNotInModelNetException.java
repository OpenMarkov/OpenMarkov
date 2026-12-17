/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.core.exception;

import org.openmarkov.core.exception.IBundledOpenMarkovException;
import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;

import java.util.Arrays;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Thrown when learning starts from a model network and the database has values that are not states of its variables.
 *
 * @author Manuel Arias
 */
public class StatesNotInModelNetException extends OpenMarkovException {

    private static final int MAX_STATES_SHOWN = 10;

    /**
     * @param unknownStates for each variable of the model network, the values of the database that it does not have
     */
    public StatesNotInModelNetException(Map<Variable, Set<String>> unknownStates) {
        this.unknownStates = unknownStates.entrySet().stream()
                .map(entry -> list(entry.getValue()) + " of " + entry.getKey().getName() + " (its states are "
                        + list(Arrays.stream(entry.getKey().getStates()).map(State::getName).toList()) + ")")
                .collect(Collectors.joining("\n"));
    }

    /** The unknown values of each variable, with the states that the variable has, one variable per line. */
    public final String unknownStates;

    private static String list(Collection<String> names) {
        return names.stream().limit(MAX_STATES_SHOWN).collect(Collectors.joining(", "))
                + (names.size() > MAX_STATES_SHOWN ? ", ..." : "");
    }

    @Override public String toString() {
        return IBundledOpenMarkovException.toString(this);
    }
}
