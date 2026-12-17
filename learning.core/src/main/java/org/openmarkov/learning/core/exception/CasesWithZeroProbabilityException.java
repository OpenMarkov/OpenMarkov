/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.core.exception;

import org.openmarkov.core.exception.IBundledOpenMarkovException;
import org.openmarkov.core.exception.OpenMarkovException;

import java.util.Collections;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Thrown when the database has cases whose probability is zero in the network that learning starts from.
 *
 * @author Manuel Arias
 */
public class CasesWithZeroProbabilityException extends OpenMarkovException {

    private static final int MAX_REASONS_SHOWN = 5;

    /**
     * @param reasons what the network makes impossible, with the number of cases in which it happens
     */
    public CasesWithZeroProbabilityException(Map<String, Integer> reasons) {
        this.reasons = reasons.entrySet().stream()
                .sorted(Collections.reverseOrder(Map.Entry.comparingByValue()))
                .limit(MAX_REASONS_SHOWN)
                .map(entry -> entry.getKey() + " (" + entry.getValue() + (entry.getValue() == 1 ? " case)" : " cases)"))
                .collect(Collectors.joining("\n"))
                + (reasons.size() > MAX_REASONS_SHOWN ? "\n..." : "");
    }

    /** What the network makes impossible, one reason per line, the most frequent first. */
    public final String reasons;

    @Override public String toString() {
        return IBundledOpenMarkovException.toString(this);
    }
}
