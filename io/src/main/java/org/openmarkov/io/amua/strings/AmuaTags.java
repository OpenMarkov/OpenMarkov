/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.io.amua.strings;

/**
 * The names of the elements of the files of Amua that the exporter writes.
 *
 * @author Manuel Arias
 */
public enum AmuaTags {
    ANALYSIS_TYPE("analysisType"),
    BASE_SCENARIO("baseScenario"),
    CHILD_INDICES("childIndices"),
    COLLAPSED("collapsed"),
    COST("cost"),
    COST_DIM("costDim"),
    DECIMALS("decimals"),
    DIM_INFO("DimInfo"),
    DIM_NAMES("dimNames"),
    DIM_SYMBOLS("dimSymbols"),
    EFFECT_DIM("effectDim"),
    EXTENDED_DIM("extendedDim"),
    HAS_COST("hasCost"),
    HAS_VAR_UPDATES("hasVarUpdates"),
    HEIGHT("height"),
    LEVEL("level"),
    METADATA("Metadata"),
    MODEL("Model"),
    NAME("name"),
    NODE("Node"),
    OBJECTIVE("objective"),
    OBJECTIVE_DIM("objectiveDim"),
    PARENT_TYPE("parentType"),
    PARENT_X("parentX"),
    PARENT_Y("parentY"),
    PAYOFF("payoff"),
    PROB("prob"),
    TREE("tree"),
    TYPE("type"),
    VISIBLE("visible"),
    WIDTH("width"),
    WTP("WTP"),
    X_POS("xPos"),
    Y_POS("yPos");

    private final String name;

    AmuaTags(String name) {
        this.name = name;
    }

    @Override public String toString() {
        return this.name;
    }
}
