/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.io.probmodel.strings;

/**
 * Attributes of the elements of a ProbModelXML file. {@link #toString()} returns the name of the attribute as the file
 * writes it.
 */
public enum XMLAttributes {
    BELONGS_TO("belongsTo"),
    DIRECTED("directed"),
    DISTRIBUTION("distribution"),
    FORMAT_VERSION("formatVersion"),
    FUNCTION("function"),
    LABEL("label"),
    NAME("name"),
    NUMERIC_VALUE("numericValue"),
    ORDER("order"),
	//For Univariate
    PARAMETRIZATION("parametrization"),
    REF("ref"),
    ROLE("role"),
    SHOW_WHEN_OPENING_NETWORK("showWhenOpeningNetwork"),
    STATE("state"),
    TIME_SLICE("timeSlice"),
    TYPE("type"),
    VALUE("value"),
    VARIABLE("variable"),
    VAR1("var1"),
    VAR2("var2"),
    X("x"),
    Y("y"),
	//TODO OOBN start
    IS_INPUT("isInput"),
	//TODO OOBN end
    
    UNIT("unit");
    
    private final String name;
    
    XMLAttributes(String name) {
        this.name = name;
    }
    
    public String toString() {
        return this.name;
	}
	
}
