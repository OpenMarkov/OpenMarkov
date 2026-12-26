/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.action.base.StateAction;
import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.localize.ClassLocalizable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.java.cloneUtils.CloneUtils;
import org.openmarkov.java.nullUtils.NullUtils;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * A variable (for instance, a random variable or a decision). Each
 * {@code Node} in a {@code ProbNet}work represents a
 * {@code Variable}. A name that ends in a time slice, such as
 * {@code "X [3]"}, makes the variable temporal.
 *
 * @author Manuel Arias
 * @author fjdiez
 * @version 1.0
 * @see Node
 * @see ProbNet
 */
public class Variable implements Cloneable, Comparable<Variable>, ClassLocalizable {
    
    // Constant
    /**
     * Time slice value when the variable is not temporal.
     */
    public static final int noTemporalTimeSlice = Integer.MIN_VALUE;
    
    // Attributes
    private static final String STATE_BASE_NAME = "state";
    /** Name of the only state of an event variable. */
    public static final String EVENT_STATE = "event";
    /**
     * A string (usually in English) that identifies this variable.
     */
    protected String name;
    /**
     * States that this variable can take on.
     */
    private State[] states;
    /**
     * Variable role: discrete, continuous, discretized, ...
     */
    private VariableType variableType;
    /**
     * Interval sets where this variable is defined in the case of continuous or
     * discretized variable type.
     */
    protected PartitionedInterval partitionedInterval;
    private Map<String, String> additionalProperties = new HashMap<>();
    protected HashMap<String, HashMap<String, String>> statesAdditionalProperties = new HashMap<>();
    /**
     * The time Slice of the node. The default value is no temporal.
     */
    private int timeSlice = noTemporalTimeSlice;
    // Name without the time slice index. For example, if the name is "X [0]",
    // the baseName is "X"
    private String baseName;
    private @Nullable StringWithProperties unit = new StringWithProperties("");
    /**
     * Max error.
     */
    private double precision = 0.01;
    /**
     * Agent for decision nodes
     */
    private @Nullable StringWithProperties agent;
    /**
     * Decision criterion for utility nodes
     */
    private Criterion decisionCriterion;
    
    // Constructors
    
    /**
     * Constructor for discrete variables: creates a finite-states variable
     * that keeps the array {@code states} itself, not a copy.
     * Condition: All the states must be different
     */
    public Variable(String name, State[] states) {
        this.states = states;
        this.variableType = VariableType.FINITE_STATES;
        this.partitionedInterval = null;
        parseNameIntoParts(name);
    }
    
    /**
     * Constructor for discrete variables: creates a finite-states variable
     * whose states have the names {@code stateNames}.
     */
    public Variable(String nameVariable, String... stateNames) {
        int numStates = stateNames.length;
        states = new State[numStates];
        for (int i = 0; i < numStates; i++) {
            states[i] = new State(stateNames[i]);
        }
        this.variableType = VariableType.FINITE_STATES;
        this.partitionedInterval = null;
        parseNameIntoParts(nameVariable);
    }
    
    /**
     * Constructor for discrete variables.
     * <p>
     * Creates a finite-states variable with {@code numStates} states. The
     * i-th state is named as "i", counting from 0.
     */
    public Variable(String name, int numStates) {
        this.states = new State[numStates];
        for (int i = 0; i < numStates; i++) {
            states[i] = new State("" + i);
        }
        this.variableType = VariableType.FINITE_STATES;
        this.partitionedInterval = null;
        parseNameIntoParts(name);
    }
    
    /** Copy constructor: the copy has its own states, with the same names and properties. */
    public Variable(Variable variable) {
        this.states = Arrays.stream(variable.states).map(State::new).toArray(State[]::new);
        this.variableType = variable.variableType;
        this.partitionedInterval = CloneUtils.safeClone(variable.partitionedInterval);
        this.additionalProperties = variable.additionalProperties != null
                ? new HashMap<>(variable.additionalProperties) : new HashMap<>();
        this.statesAdditionalProperties = CloneUtils.safeClone(variable.statesAdditionalProperties);
        this.precision = variable.precision;
        this.unit = CloneUtils.safeClone(variable.unit);
        this.agent = CloneUtils.safeClone(variable.agent);
        this.decisionCriterion = CloneUtils.safeClone(variable.decisionCriterion);
        parseNameIntoParts(variable.name);
    }
    
    /**
     * Default constructor for continuous variables.
     * <p>
     * A continuous variable is defined in an interval. In this case the
     * interval is (-infinity, +infinity)
     */
    public Variable(String name) {
        
        // Closed at -infinity; no number reaches an infinite end
        this(name, new State[]{new State("0")},
             new PartitionedInterval(true, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, false), 0.0);
        this.variableType = VariableType.NUMERIC;
    }
    
    /**
     * Constructor for continuous variables.
     * <p>
     * A continuous variable is defined in an interval.
     */
    public Variable(String name, boolean leftClosed, double min, double max, boolean rightClosed, double precision) {
        
        this(name, new State[]{new State("Only one state")},
             new PartitionedInterval(leftClosed, min, max, rightClosed), precision);
        this.variableType = VariableType.NUMERIC;
    }
    
    /**
     * Constructor for hybrid variables (discrete and continuous): creates a
     * discretized variable, whose states correspond to the subintervals of
     * {@code partitionedInterval}.
     * <p>
     * The interval in with is defined the continuous variable is the addition
     * of the set of intervals.
     * Condition: states.length = partitionedInterval.getNumSubintervals()
     */
    public Variable(String name, State[] states, PartitionedInterval partitionedInterval, double precision) {
        
        this(name, states);
        this.partitionedInterval = partitionedInterval;
        this.precision = precision;
        this.variableType = VariableType.DISCRETIZED;
    }
    
    // Methods
    
    @Override public Variable clone() {
        return new Variable(this);
    }
    
    
    // Methods
    
    /**
     * Returns an unmodifiable view of the additional properties map.
     *
     * @return unmodifiable map; never {@code null}
     */
    public Map<String, String> getAdditionalProperties() {
        return Collections.unmodifiableMap(additionalProperties);
    }

    /**
     * Replaces all additional properties with the entries from the given map.
     *
     * @param additionalProperties new properties; {@code null} is treated as empty
     */
    public void setAdditionalProperties(Map<String, String> additionalProperties) {
        this.additionalProperties.clear();
        if (additionalProperties != null) {
            this.additionalProperties.putAll(additionalProperties);
        }
    }
    
    /**
     * @return property value if exists, otherwise {@code null}
     */
    public String getAdditionalProperty(String propertyName) {
        String property = null;
        if (additionalProperties != null) {
            property = additionalProperties.get(propertyName);
        }
        return property;
    }
    
    public void setAdditionalProperty(String propertyName, String propertyValue) {
        additionalProperties.put(propertyName, propertyValue);
    }
    
    public void setStateAdditionalProperties(String stateName, HashMap<String, String> stateAdditionalProperties) {
        statesAdditionalProperties.put(stateName, stateAdditionalProperties);
    }

    public HashMap<String, String> getStateAdditionalProperties(String stateName) {
        return statesAdditionalProperties.get(stateName);
    }
    
    public boolean isTemporal() {
        
        return timeSlice != Integer.MIN_VALUE;
    }
    
    public void setStateAdditionalProperty(String stateName, String propertyName, String propertyValue) {
        statesAdditionalProperties
                .computeIfAbsent(stateName, k -> new HashMap<>())
                .put(propertyName, propertyValue);
    }

    public String getStateAdditionalProperty(String stateName, String propertyName) {
        HashMap<String, String> stateProperties = statesAdditionalProperties.get(stateName);
        return stateProperties != null ? stateProperties.get(propertyName) : null;
    }
    
    /** @return whether the states of this variable have names: the only state of a numeric variable has none */
    public boolean hasNamedStates() {
        return variableType == VariableType.FINITE_STATES || variableType == VariableType.DISCRETIZED;
    }

    /** @return whether a state of this variable other than {@code except} is named {@code name}, as {@link State#sameName} compares */
    public boolean isStateNameTaken(String name, @Nullable State except) {
        return Arrays.stream(states).anyMatch(s -> s != except && State.sameName(s.getName(), name));
    }

    /**
     * Refuses {@code name} for a state of this variable, other than {@code except}, if another state already has it
     * or, for a variable with named states, if it is empty.
     *
     * @throws InvalidArgumentException if the name is refused
     */
    public void checkStateName(String name, @Nullable State except) {
        if (hasNamedStates() && (name == null || name.isBlank())) {
            throw new InvalidArgumentException(name, "new name", "the name of a state cannot be empty");
        }
        if (isStateNameTaken(name, except)) {
            throw new InvalidArgumentException(name, "new name", "that name already belongs to another state");
        }
    }

    public void renameState(State state, String newName) {
        checkStateName(newName, state);
        String oldName = state.getName();
        // Move additional properties from old key to new key if they exist
        HashMap<String, String> additionalPropertiesOldName = statesAdditionalProperties.remove(oldName);
        if (additionalPropertiesOldName != null) {
            statesAdditionalProperties.put(newName, additionalPropertiesOldName);
        }
        state.setName(newName);
    }
    
    /** @return the index of the state named {@code stateName}, or -1 if there is none */
    public int getStateIndex(String stateName) {
        return IntStream.range(0, states.length)
                        .filter(i -> states[i].getName().contentEquals(stateName))
                        .findFirst()
                        .orElse(-1);
    }
    
    public boolean containsState(String stateName) {
        return getStateIndex(stateName) != -1;
    }
    
    /**
     * @return the index of the first state of this variable equal to {@code state} (states compare by name), or -1
     * if there is none
     */
    public int getStateIndex(State state) {
        for (int i = 0; i < states.length; i++) {
            if (NullUtils.equals(states[i], state)) {
                return i;
            }
        }
        return -1;
    }

    /** Returns whether the two variables have the same type, the same names of states in the same order, and the same intervals. */
    public boolean hasTheSameStatesAs(Variable other) {
        return this.variableType == other.variableType && Arrays.equals(this.states, other.states)
                && Objects.equals(this.partitionedInterval, other.partitionedInterval);
    }
    
    /**
     * @return the state of this variable with the name of {@code state}, or {@code state} itself if this variable has
     * none; renaming a state changes the object, so whatever names a state of this variable must hold its own one
     */
    public State ownState(State state) {
        int index = getStateIndex(state);
        return index < 0 ? state : states[index];
    }

    /** @return {@link #ownState} of each of {@code states}, in a new list */
    public List<State> ownStates(List<State> states) {
        return states.stream().map(this::ownState).collect(Collectors.toCollection(ArrayList::new));
    }

    /**
     * @return The state index corresponding to value: for a finite-states variable, the index of the state named as
     * the value rounded to the precision (-1 if there is none); otherwise, the index of the subinterval that contains
     * the value.
     */
    public int getStateIndex(double value) {
        if (variableType == VariableType.FINITE_STATES) {
            return getStateIndex(String.valueOf(round(value)));
        }
        int indexOfSubinterval = partitionedInterval.indexOfSubinterval(value);
        return indexOfSubinterval;
    }
    
    public VariableType getVariableType() {
        
        return variableType;
    }
    
    /**
     * Sets the variable type and adapts the states and the partitioned interval to it: a numeric variable gets a
     * single state with an empty name and an interval from minus to plus infinity; a discretized one, a default
     * interval with one subinterval per state; an event variable, a single state named "event" and the interval
     * from 0 to plus infinity. A finite-states variable keeps both.
     */
    public void setVariableType(VariableType variableType) {
        
        this.variableType = variableType;
        // TODO this method assume that the states exists a priori
        // when Node is created, Variable is created, then when node
        // is changed from continuous to discrete, the edit has to
        // assign the default state indicated in probNet.
        switch (variableType) {
            case NUMERIC:
                this.setStates(new State[]{new State("")});
                setPartitionedInterval(new PartitionedInterval(getDefaultInterval(1), getDefaultBelongs(1)));
                break;
            case DISCRETIZED:
                setPartitionedInterval(
                        new PartitionedInterval(getDefaultInterval(getNumStates()), getDefaultBelongs(getNumStates())));
                break;
            case EVENT:
                //FIXME 13/01/2023; check partitioned interval; this is set because DeltaPotentialPanel uses it. Not needed for EVENT variables
                this.setStates(new State[] { new State(EVENT_STATE) });
                setPartitionedInterval(
                        new PartitionedInterval(new double[]{0.0,Double.POSITIVE_INFINITY}, getDefaultBelongs(getNumStates())));
                break;
            //
            default:
                break;
        }
        
    }
    
    public String getName() {
        return name;
    }
    
    /**
     * Sets the name, and with it the base name and the time slice: a name such as {@code "X [3]"} makes the variable
     * temporal, in slice 3, and a name without a time slice makes it not temporal.
     */
    public void setName(String newName) {
        parseNameIntoParts(newName);
    }

    /**
     * @return base name without time slice suffix; never {@code null}
     */
    public String getBaseName() {
        return baseName;
    }

    /**
     * Sets the base name and rebuilds the name with it, keeping the time slice.
     */
    public void setBaseName(String newBaseName) {
        this.baseName = newBaseName;
        rebuildFullName();
    }
    
    /**
     * @return Number of states.
     */
    public int getNumStates() {
        
        return states.length;
    }
    
    /**
     * Returns a defensive copy of the states array so that callers cannot
     * modify the internal state of this variable.
     *
     * @return copy of the states array; never {@code null}
     */
    public State[] getStates() {
        return states.clone();
    }

    /**
     * Replaces the states with a defensive copy of the given array.
     *
     * @param states new states; must not be {@code null}
     */
    public void setStates(State[] states) {
        this.states = states.clone();
    }
    
    /**
     * Replaces the states of the variable of {@code node}, which should be this one; if their number changes, the
     * potentials of {@code node} and of its children are reset. Delegates to
     * {@link VariableStateOperations#replaceStates}.
     */
    public void replaceStates(Node node, State[] newStates) {
        VariableStateOperations.replaceStates(this, node, newStates);
    }
    
    /**
     * Dispatches a state modification action. {@code stateIndex} is the insertion position for
     * {@link StateAction#ADD} and, for the other actions, the position counted from the last state. Delegates to
     * {@link VariableStateOperations#modifyState}.
     */
    public void modifyState(Node node, StateAction stateAction, int stateIndex, String newName) {
        VariableStateOperations.modifyState(this, node, stateAction, stateIndex, newName);
    }
    
    /**
     * @return Name of states[index].
     * Condition: index must be a number between 0 and (number-of-states -
     * 1).
     */
    public String getStateName(int index) {
        
        return states[index].getName();
    }
    
    /**
     * @return The state whose name is 'name', or {@code null} if there is none
     */
    public @Nullable State getState(String name) {
        int index = getStateIndex(name);
        if (index == -1) {
            return null;
        }
        return states[index];
    }
    
    public PartitionedInterval getPartitionedInterval() {
        
        return partitionedInterval;
    }
    
    public void setPartitionedInterval(PartitionedInterval partitionedInterval) {
        
        this.partitionedInterval = partitionedInterval;
    }
    
    public double getPrecision() {
        
        return precision;
    }
    
    public void setPrecision(double precision) {
        
        this.precision = precision;
    }
    
    public TablePotential deltaTablePotential(String stateName) {
        return createDeltaTablePotential(getStateIndex(stateName));
    }

    public TablePotential deltaTablePotential(State state) {
        return createDeltaTablePotential(getStateIndex(state));
    }

    /**
     * Creates a delta potential (spike at 1.0) for the state at the given index.
     * All other values are set to 0.0.
     */
    public TablePotential createDeltaTablePotential(int stateIndex) {
        TablePotential potential = new TablePotential(List.of(this), PotentialRole.CONDITIONAL_PROBABILITY);
        Arrays.fill(potential.getValues(), 0.0);
        potential.getValues()[stateIndex] = 1.0;
        return potential;
    }
    
    /**
     * Returns the {@code numStates + 1} limits of {@code numStates} subintervals: minus infinity, then the multiples
     * of the precision starting at 0, and plus infinity.
     */
    public double[] getDefaultInterval(int numStates) {
        double[] interval = new double[numStates + 1];
        interval[0] = Double.NEGATIVE_INFINITY;
        interval[numStates] = Double.POSITIVE_INFINITY;
        double count = 0;
        for (int i = 1; i <= numStates - 1; i++) {
            interval[i] = count;
            double precision = getPrecision();
            count += precision;
        }
        return interval;
    }
    
    /*
     * private double[] getDefaultInterval(int numStates) { double [] interval =
     * new double[numStates+1]; interval[0] = 0; int count = 2; for (int i=1;i
     * <= numStates; i++){ interval[i] = count; count += 2; } return interval; }
     */
    /**
     * Returns, for the {@code numStates + 1} limits of {@code numStates} subintervals, whether each limit belongs to
     * the subinterval on its left, as {@link PartitionedInterval} reads it: only the first does, which leaves every
     * subinterval closed on the left except the first one.
     */
    public static boolean[] getDefaultBelongs(int numStates) {
        boolean[] limits = new boolean[numStates + 1];
        limits[0] = true;
        for (int i = 1; i < numStates; i++) {
            limits[i] = false;
        }
        return limits;
    }
    
    @Override public String toString() {
        return this.localize();
    }
    
    public int getTimeSlice() {
        return timeSlice;
    }

    /**
     * Changes or sets for the first time the time slice. Modifies the variable
     * name adding or changing [timeSlice]. If the variable is not temporal
     * change to temporal.
     */
    public void setTimeSlice(int timeSlice) {
        this.timeSlice = timeSlice;
        rebuildFullName();
    }

    // -----------------------------------------------------------------------
    // Name / baseName / timeSlice synchronization
    // -----------------------------------------------------------------------

    /**
     * Parses a full variable name (e.g. "X [3]") into {@code baseName} and
     * {@code timeSlice}, then rebuilds {@code name} from those parts.
     * This is the single entry point for decomposing a name string.
     */
    private void parseNameIntoParts(String variableName) {
        int parsedTimeSlice = noTemporalTimeSlice;
        String parsedBaseName = variableName;

        if (variableName.contains(" [")) {
            int lastOpenBracket = variableName.lastIndexOf(" [");
            int lastClosedBracket = variableName.lastIndexOf(']');
            if (lastClosedBracket > lastOpenBracket) {
                try {
                    parsedTimeSlice = Integer.parseInt(
                            variableName.substring(lastOpenBracket + 2, lastClosedBracket));
                    parsedBaseName = variableName.substring(0, lastOpenBracket);
                } catch (NumberFormatException e) {
                    // Not a valid time slice — treat entire string as base name
                }
            }
        }

        this.baseName = parsedBaseName;
        this.timeSlice = parsedTimeSlice;
        rebuildFullName();
    }

    /**
     * The full name this variable has with the base name {@code baseName}: the base name followed by
     * the time slice, if it has one. This is the single place where the full name is composed.
     */
    public String nameWithBaseName(String baseName) {
        return timeSlice != noTemporalTimeSlice ? baseName + " [" + timeSlice + "]" : baseName;
    }

    /**
     * Rebuilds {@code name} from the current {@code baseName} and {@code timeSlice}.
     */
    private void rebuildFullName() {
        this.name = nameWithBaseName(baseName);
    }
    
    public @Nullable StringWithProperties getUnit() {
        return unit;
    }
    
    public void setUnit(@Nullable StringWithProperties unit) {
        this.unit = unit;
    }
    
    public @Nullable StringWithProperties getAgent() {
        return agent;
    }
    
    public void setAgent(@Nullable StringWithProperties agent) {
        this.agent = agent;
    }
    
    public Criterion getDecisionCriterion() {
        return decisionCriterion;
    }
    
    public void setDecisionCriterion(Criterion decisionCriterion) {
        this.decisionCriterion = decisionCriterion;
    }
    
    /** @return the value rounded to the precision; unchanged if the precision is zero */
    public double round(double value) {
        return precision > 0 ? Math.round(value / precision) * precision : value;
    }
    
    @Override public int compareTo(Variable o) {
        return this.name.compareTo(o.name);
    }
    
    public VariableExpression asVariableExpression() {
        return new VariableExpression(List.of(this), "{" + this.getName() + "}");
    }
    
    /**
     * Returns the first of the names "state0", "state1", "state2"... that no
     * state of this variable has.
     *
     * @return a new valid name for a state
     */
    public String getNewValidName() {
        String newValidName;
        int actualState = 0;
        boolean validName;
        do {
            validName = true;
            newValidName = STATE_BASE_NAME + actualState;
            for (State state : states) {
                if (state.getName().equals(newValidName)) {
                    validName = false;
                    break;
                }
            }
            actualState++;
        } while (!validName);
        
        return newValidName;
    }
    
    // TODO Ver si este código resuelve el problema que se puede dar en
    // Elvira con los dos nombres de las variables que tiene.
    
}
