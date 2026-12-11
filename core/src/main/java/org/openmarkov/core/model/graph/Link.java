/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.graph;

import org.openmarkov.core.localize.ClassLocalizable;
import org.openmarkov.core.localize.ConsiderAutoLocalizationIsValid;
import org.openmarkov.core.model.network.PartitionedInterval;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.java.cloneUtils.CloneUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * This class implements the links of a {@link Graph}, of whatever kind its nodes are.
 * <p>
 * A link joins two ends, knows whether it is directed, and holds whatever hangs from it: a
 * restrictions potential and the revealing conditions. The operations that have to look
 * <em>inside</em> the ends — the ones that read the variable of a node — do not live here, because
 * the ends of a link are not necessarily nodes; they live in {@code LinkOperations}, which works on
 * a {@code Link<Node>}.
 *
 * @author manuel
 * @author fjdiez
 * @version 1.0
 * @see Graph
 */
@ConsiderAutoLocalizationIsValid
public class Link<T> implements ClassLocalizable, Cloneable {
    
    // Attributes
    /**
     * The first node. If the link is directed, this node is the parent.
     */
    private final T from;
    
    /**
     * The second node. If the link is directed, this node is the child.
     */
    private final T to;
    
    /**
     * If true, the link is directed. Otherwise, it is an undirected link.
     */
    private final boolean directed;
    
    /****
     * Potential that contains the value of compatibility for the combinations
     * of the variables of {@code from} and {@code to}; {@code null} when the link has no restrictions.
     */
    private TablePotential restrictionsPotential;
    
    /*****
     * List of revealing values of type state
     */
    private List<State> revealingStates;
    
    /*****
     * List of revealing values of type interval
     */
    private List<PartitionedInterval> revealingIntervals;
    
    /**
     * Midpoint used to read a compatibility value. The restrictions potential holds, by
     * construction, exactly 0 (incompatible) or 1 (compatible) — see
     * {@code LinkOperations.initializesRestrictionsPotential} and
     * {@code LinkOperations.setCompatibilityValue}. Restrictions can also be read from a file, so a
     * value that is not exactly 0 or 1 is read as the nearer of the two: the reader of ProbModelXML
     * turns it into that one with {@link #compatibilityValueOf(double)}, so that every part of the
     * program reads the table alike (error 510 of the pending list).
     */
    private static final double COMPATIBILITY_MIDPOINT = 0.5;
    
    // Constructors
    
    /**
     * Creates a link with no restrictions and no revealing conditions. It does not add the link to
     * any graph: {@link Graph#addLink(Object, Object, boolean)} does that.
     *
     * @param from     the first end of the link; its parent, if the link is directed.
     * @param to       the second end of the link; its child, if the link is directed.
     *
     */
    public Link(T from, T to, boolean directed) {
        this.from = from;
        this.to = to;
        this.directed = directed;
        revealingStates = new ArrayList<>();
        revealingIntervals = new ArrayList<>();
        
    }
    
    // Methods
    
    /**
     * @return The parent (if the link is directed) or the first node (if the
     * link is undirected).
     */
    public T getFrom() {
        return from;
    }
    
    /**
     * @return The child (if the link is directed) or the second node (if the
     * link is undirected).
     */
    public T getTo() {
        return to;
    }
    
    /**
     * @param node the node to look for.
     *
     * @return {@code true} if {@code node} is one of the two ends of the link. Ends are compared with
     * {@code equals}, as {@link Graph} does everywhere else.
     */
    public boolean contains(T node) {
        return from.equals(node) || to.equals(node);
    }
    
    /**
     * @return {@code true} if the link is directed, false if it is
     * undirected
     */
    public boolean isDirected() {
        return directed;
    }
    
    /******
     * @return {@code true} if the link has a restrictions potential, false otherwise
     */
    public boolean hasRestrictions() {
        return restrictionsPotential != null;
    }
    
    /****
     * @return {@code true} if a value of the first variable makes all
     *                          values of the second variable impossible.
     *
     */
    public boolean hasTotalRestriction() {
        boolean totalRestriction = false;
        if (hasRestrictions()) {
            int numStates = restrictionsPotential.getVariables().getFirst().getNumStates();
            int valuesSize = restrictionsPotential.getValues().length;
            
            for (int index = 0; index < numStates && !totalRestriction; index++) {
                boolean valueRestrictsVariable = true;
                int i = index;
                while (i < valuesSize && valueRestrictsVariable) {
                    if (isCompatible(restrictionsPotential.getValues()[i])) {
                        valueRestrictsVariable = false;
                        
                    }
                    i += numStates;
                }
                
                if (valueRestrictsVariable) {
                    totalRestriction = true;
                }
            }
        }
        
        return totalRestriction;
        
    }
    
    /****
     * @return the states of the variable of {@code from} that make every state of the variable of
     * {@code to} incompatible; an empty set if the link has no restrictions.
     *
     */
    public Set<State> getStatesRestrictTotally() {
        
        Set<State> statesRestrictTotally = new HashSet<>();
        
        if (hasRestrictions()) {
            Variable parentVariable = restrictionsPotential.getVariables().getFirst();
            int numStates = parentVariable.getNumStates();
            int valuesSize = restrictionsPotential.getValues().length;
            
            for (int index = 0; index < numStates; index++) {
                boolean totalRestriction = true;
                int i = index;
                while (i < valuesSize && totalRestriction) {
                    totalRestriction = !isCompatible(restrictionsPotential.getValues()[i]);
                    i += numStates;
                }
                
                if (totalRestriction) {
                    statesRestrictTotally.add(parentVariable.getStates()[index]);
                }
            }
        }
        
        return statesRestrictTotally;
        
    }
    
    /**
     * @param compatibilityValue a value of the restrictions potential
     *
     * @return {@code true} if the value means "compatible" — see {@link #COMPATIBILITY_MIDPOINT}
     */
    private static boolean isCompatible(double compatibilityValue) {
        return compatibilityValue >= COMPATIBILITY_MIDPOINT;
    }

    /**
     * @param compatibilityValue a value of a restrictions potential, such as one read from a file
     *
     * @return the value of the restrictions potential that means the same: 1 (compatible) or 0
     * (incompatible) — see {@link #COMPATIBILITY_MIDPOINT}
     */
    public static double compatibilityValueOf(double compatibilityValue) {
        return isCompatible(compatibilityValue) ? 1 : 0;
    }
    
    /*****
     * Assigns a null value to the restrictionsPotential if none of its values is exactly 0, that
     * is, if it does not contain restrictions.
     *
     */
    public void tryResetRestrictionsPotential() {
        if (restrictionsPotential == null) {
            return;   // nothing to reset; consistent with setCompatibilityValue/areCompatible
        }
        double[] restrictions = this.restrictionsPotential.getValues();
        for (double restriction : restrictions) {
            if (restriction == 0) {
                return;
            }
        }
        restrictionsPotential = null;
    }
    
    /******
     * Returns the compatibility value of the combination of state1 and state2.
     *
     * @param state1 a state of the variable of {@code from}.
     * @param state2 a state of the variable of {@code to}.
     * @return the value 1 for compatibility and 0 for incompatibility; 1 if the link has no
     * restrictions.
     */
    
    public int areCompatible(State state1, State state2) {
        if (this.restrictionsPotential == null) {
            return 1;
        }
        int[] indexes = new int[2];
        indexes[0] = restrictionsPotential.getVariable(0).getStateIndex(state1);
        indexes[1] = restrictionsPotential.getVariable(1).getStateIndex(state2);
        List<Variable> variables = restrictionsPotential.getVariables();
        
        return isCompatible(restrictionsPotential.getValue(variables, indexes)) ? 1 : 0;
        
    }
    
    /****
     *
     * @return the restrictions potential of the link, or {@code null} if it has no restrictions.
     */
    public TablePotential getRestrictionsPotential() {
        return restrictionsPotential;
    }
    
    /****
     * Assigns the potential to the restrictionPotential of the link
     *
     * @param potential the restrictions potential, or {@code null} to remove the restrictions
     */
    
    public void setRestrictionsPotential(TablePotential potential) {
        this.restrictionsPotential = potential;
    }
    
    public String toString() {
        if (!directed) {
            return from.toString() + " --- " + to.toString();
        }
        return from.toString() + " --> " + to.toString();
    }
    
    /**
     * Returns the link's <em>live</em> list of revealing states (not a copy): a change to the list
     * changes the link.
     */
    public List<State> getRevealingStates() {
        return revealingStates;
    }
    
    /**
     * Stores a defensive copy, so the link neither shares nor is later mutated through the caller's
     * list (S4).
     */
    public void setRevealingStates(List<State> revealingStates) {
        this.revealingStates = new ArrayList<>(revealingStates);
    }
    
    /**
     * Returns the link's <em>live</em> list of revealing intervals (not a copy): some callers, such
     * as {@code RevelationIntervalEdit}, edit them in place through it.
     */
    public List<PartitionedInterval> getRevealingIntervals() {
        return revealingIntervals;
    }
    
    /**
     * Stores a defensive copy, so the link does not share the caller's list (S4).
     */
    public void setRevealingIntervals(List<PartitionedInterval> revealingIntervals) {
        this.revealingIntervals = new ArrayList<>(revealingIntervals);
    }
    
    /*****
     * Adds the state to the revealing condition list.
     */
    public void addRevealingState(State state) {
        
        revealingStates.add(state);
    }
    
    /*****
     * Removes the revealing state from the revealing condition list.
     */
    public void removeRevealingState(State state) {
        revealingStates.remove(state);
        
    }
    
    /*****
     * Adds the interval to the revealing condition list.
     */
    public void addRevealingInterval(PartitionedInterval interval) {
        this.revealingIntervals.add(interval);
    }
    
    /********
     * Removes the interval from the revealing condition list.
     */
    public void removeRevealingInterval(PartitionedInterval interval) {
        this.revealingIntervals.remove(interval);
    }
    
    @Override protected Object clone() throws CloneNotSupportedException {
        var cloned = new Link<>(this.from, this.to, this.directed);
        cloned.restrictionsPotential = Optional.ofNullable(this.restrictionsPotential)
                                               .map(TablePotential::copy)
                                               .orElse(null);
        cloned.revealingStates = new ArrayList<>(this.revealingStates.stream().map(CloneUtils::safeClone).toList());
        cloned.revealingIntervals = new ArrayList<>(this.revealingIntervals.stream()
                                                                           .map(CloneUtils::safeClone)
                                                                           .toList());
        return super.clone();
    }
    
    /**
     * Two links are equal when they join the same ends in the same order, with the same direction,
     * and have equal restrictions potentials and revealing conditions.
     */
    @Override public boolean equals(Object o) {
        if (!(o instanceof Link<?> link)) return false;
        return this.directed == link.directed
                && Objects.equals(this.from, link.from)
                && Objects.equals(this.to, link.to)
                && Objects.equals(this.restrictionsPotential, link.restrictionsPotential)
                && Objects.equals(this.revealingStates, link.revealingStates)
                && Objects.equals(this.revealingIntervals, link.revealingIntervals);
    }
    
}
