/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.io.probmodel.strings;

import java.io.Serializable;

/**
 * Values that some attributes and elements of a ProbModelXML file take, such as {@code left} and {@code right} for the
 * attribute {@code belongsTo} of a threshold. {@link #toString()} returns each value as the file writes it.
 */
public enum XMLValues implements Serializable {
    FALSE("false"),
    TRUE("true"),
    TABLE("table"),  // potential role
    DECISION("decision"),  // potential role
    LEFT("left"), // for intervals (belongsTo = left)
    RIGHT("right"), // for intervals (belongsTo = right)
    MINUS_INFINITY("-Infinity"), // lower limit of a numeric variable that has none
    PLUS_INFINITY("+Infinity"), // upper limit of a numeric variable that has none
    SYMBOL_LT("SymbolLT"), // stands for < in a text
    SYMBOL_GT("SymbolGT"), // stands for > in a text
    TABLE_RELATION("Table"), // type of a relation that is a table
    GENERALIZED_MAX("GeneralizedMax"), // old name of the canonical model of the maximum
    GENERALIZED_MIN("GeneralizedMin"), // old name of the canonical model of the minimum
    EXACT_IN_0_5("exact"), // distribution of a table of values in format 0.5
    TREE_WITH_EXCLUDED_EVENTS_IN_0_5("Tree with Exclued Events"), // type of that tree in format 0.5
    POLICY("Policy"),
    ONLY_DISCRETE("Only discrete"), // <VariableType> of a network with only discrete variables
    ONLY_CONTINUOUS("Only continuous"); // <VariableType> of a network with only continuous variables
    
    private final String value;
    
    XMLValues(String value) {
        this.value = value;
    }
    
    public String toString() {
        return this.value;
	}
	
}