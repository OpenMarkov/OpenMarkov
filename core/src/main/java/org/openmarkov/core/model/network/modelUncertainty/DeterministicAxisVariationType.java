/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.modelUncertainty;

/**
 * Enumerated class with deterministic axis variation types
 */
public enum DeterministicAxisVariationType {
    
    /** Central interval that holds a percentage of the probability of the parameter's distribution */
    POPP,
    /** Same variation as the X axis */
    PREV,
    /** Percentage over reference value */
    PORV,
    /** Ratio over reference value */
    RORV,
    /** User defined interval */
    UDIN;
    
    /** Returns the key, in the string database, of the name of this type. */
    @Override public String toString() {
        return "SensitivityAnalysis.Axis.Variation." + this.name();
    }
    
    /** Returns the key, in the string database, of the name of this type in the legend of a spider diagram. */
    public String toStringSpiderLegend() {
        return "SensitivityAnalysis.Axis.VariationSpiderLegend." + this.name();
    }
}

