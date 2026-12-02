/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network;

import org.openmarkov.core.localize.ClassLocalizable;

/**
 * A finding is a variable and the value associated to it. The variable can be
 * discrete, continuous or hybrid
 * ({@link VariableType#DISCRETIZED}), or an event.
 *
 * @author Manuel
 * @author fjdiez
 * @version 1.0
 * @see Variable
 * @see EvidenceCase
 * @since OpenMarkov 1.0
 */
public class Finding implements ClassLocalizable {
    
    // Attributes
    /**
     * The variable stored in this object.
     */
    protected final Variable variable;
    
    /**
     * This attribute is used only when the associated variable is discrete or
     * hybrid.
     */
    protected int stateIndex;
    
    /**
     * This attribute is used only when the associated variable is continuous
     * or hybrid.
     */
    protected double numericalValue;
    
    // Constructors
    
    /**
     * Creates a {@code Finding} associated to a discrete variable
     */
    public Finding(Variable fsVariable, State state) {
        this(fsVariable, fsVariable.getStateIndex(state));
    }
    
    /**
     * Creates a {@code Finding} associated to a discrete variable. For a discretized variable, the numerical value is
     * the midpoint of the interval of the state.
     *
     * @param state      index of the state
     */
    public Finding(Variable fsVariable, int state) {
        variable = fsVariable;
        this.stateIndex = state;
        if (variable.getVariableType() == VariableType.DISCRETIZED) {
            numericalValue = (
                    variable.getPartitionedInterval().getLimit(state) + variable.getPartitionedInterval()
                                                                                .getLimit(state + 1)
            ) / 2;
        } else {
            numericalValue = Double.NaN; // Default value
        }
    }
    
    /**
     * Creates a {@code Finding} associated to a numerical or discretized
     * variable. For a discretized variable, the state is the one whose interval contains {@code numericalValue}.
     */
    public Finding(Variable variable, double numericalValue) {
        // TODO Throw exception if numerical values is outside the domain of variable
        this.variable = variable;
        this.numericalValue = numericalValue;
        if (variable.getVariableType() == VariableType.DISCRETIZED) {
            stateIndex = this.variable.getStateIndex(this.numericalValue);
        } else {
            this.stateIndex = Integer.MAX_VALUE;
        }
    }
    
    // Methods
    
    /**
     * @return {@code true} if the name of the variable matches {@code name}, which is read as a regular
     * expression
     */
    public boolean match(String name) {
        return variable.getName().matches(name);
    }
    
    public Variable getVariable() {
        return variable;
    }
    
    public int getStateIndex() {
        return stateIndex;
    }
    
    /**
     * Sets the index of the state; the numerical value is not changed.
     */
    public void setStateIndex(int stateIndex) {
        this.stateIndex = stateIndex;
    }
    
    /**
     * @return the name of the state.
     */
    public String getState() {
        return variable.getStateName(stateIndex);
    }
    
    /**
     * @return the value of the finding as the user names it: the state of a variable with states, or the number of a
     * numeric one (error 186 of the pending list)
     */
    public String getValueName() {
        if (variable.getVariableType() == VariableType.NUMERIC) {
            return Double.toString(numericalValue);
        }
        return getState();
    }
    
    /**
     * @return the numerical value of the finding or, if it has none, the index of its state
     */
    public double getNumericalValue() {
        return Double.isNaN(numericalValue) ? stateIndex : numericalValue;
    }
    
    /**
     * Sets the numerical value and recomputes from it the index of the state, as
     * {@link Variable#getStateIndex(double)} does.
     */
    public void setNumericalValue(double numericalValue) {
        this.numericalValue = numericalValue;
        stateIndex = variable.getStateIndex(numericalValue);
    }
    
    /**
     * Overrides {@code toString} method. Mainly for test purposes.
     */
    public String toString() {
        String string = variable.getName() + ":";
        if (variable.getVariableType() == VariableType.FINITE_STATES) {
            string = string + variable.getStateName(stateIndex) + "(" + Integer.toString(stateIndex) + ")";
        } else {
            string = string + "(" + Double.toString(numericalValue) + ")";
        }
        return string;
    }
    
}