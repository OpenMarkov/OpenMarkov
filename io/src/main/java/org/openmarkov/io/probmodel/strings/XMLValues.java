/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.io.probmodel.strings;

import org.openmarkov.java.enumUtils.EnumUtils;

import java.io.Serializable;

/**
 * Values that some attributes and elements of a ProbModelXML file take, such as {@code left} and {@code right} for the
 * attribute {@code belongsTo} of a threshold. {@link #toString()} returns each value as the file writes it.
 */
public enum XMLValues implements Serializable {
    FALSE,
    TRUE,
    TABLE,  // potential role
    DECISION,  // potential role
    UTILITY,  // potential role
    LEFT, // for intervals (belongsTo = left)
    RIGHT, // for intervals (belongsTo = right)
    POLICY,
    ONLY_DISCRETE, // <VariableType> of a network with only discrete variables
    ONLY_CONTINUOUS; // <VariableType> of a network with only continuous variables
    
    public String toString() {
        return switch (this) {
            case POLICY -> "Policy";
            case ONLY_DISCRETE -> "Only discrete";
            case ONLY_CONTINUOUS -> "Only continuous";
            default -> EnumUtils.toCamelCase(this);
        };
	}
	
}