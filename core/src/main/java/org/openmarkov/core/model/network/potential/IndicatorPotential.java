/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.potential;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.inference.InferenceOptions;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;

import java.util.List;

/**
 * Potential for an event variable in a discrete-event simulation (DESnet) that
 * models whether the event occurs and, if so, when. It is characterised by a
 * probability of occurrence and a time-to-event, and is sampled rather than
 * projected to a table.
 */
public class IndicatorPotential extends Potential implements DESSimulablePotential {
    
    /**
     * Time-to-event
     */
    private double tte = 0;
    /**
     * Probability of the event happening
     */
    private double pOccurrence = 1;
    
    /**
     * @throws InvalidArgumentException if {@code tte} or {@code pOccurrence} is not valid; see
     *         {@link #isValidTte} and {@link #isValidPOccurrence}
     */
    public IndicatorPotential(List<Variable> variables, PotentialRole role, double tte, double pOccurrence) {
        this(variables, role);
        setTte(tte);
        setpOccurrence(pOccurrence);
    }
    
    /** Whether {@code tte} is a valid time to the event: a finite number not below 0. */
    public static boolean isValidTte(double tte) {
        return tte >= 0 && tte < Double.POSITIVE_INFINITY;
    }
    
    /** Whether {@code pOccurrence} is a valid probability of occurrence: a number between 0 and 1. */
    public static boolean isValidPOccurrence(double pOccurrence) {
        return pOccurrence >= 0 && pOccurrence <= 1;
    }
    
    public IndicatorPotential(List<Variable> variables, PotentialRole role) {
        super(variables, role);
    }
    
    
    public IndicatorPotential(IndicatorPotential potential) {
        super(potential);
        this.tte = potential.getTte();
        this.pOccurrence = potential.getpOccurrence();
    }

    /**
     * {@inheritDoc} The time and the probability of the event do not depend on the parents, so they are kept with a
     * new one instead of a uniform relation (error 99 of the pending list); a link from the event to itself is a
     * parent too.
     */
    @Override public Potential addVariable(Variable variable) {
        if (variables.subList(1, variables.size()).contains(variable)) {
            return super.addVariable(variable);
        }
        IndicatorPotential newPotential = new IndicatorPotential(this);
        newPotential.variables.add(variable);
        return newPotential;
    }

    @Override public boolean keepsItsValuesWithALinkToItself() {
        return true;
    }

    /** {@inheritDoc} See {@link #addVariable}. */
    @Override public Potential removeVariable(Variable variable) {
        int parent = variables.lastIndexOf(variable);
        if (parent < 1) {
            return super.removeVariable(variable);
        }
        IndicatorPotential newPotential = new IndicatorPotential(this);
        newPotential.variables.remove(parent);
        return newPotential;
    }
    
    /**
     * Returns true if the node is an event node.
     */
    public static boolean validate(Node node, List<Variable> variables, PotentialRole role) {
        return (node.getNodeType() == NodeType.EVENT);
    }
    
    /**
     * Samples whether the event occurs: returns the time-to-event when the random
     * number falls within the probability of occurrence, and {@code Double.NaN}
     * (rather than {@code Double.MAX_VALUE}) when the event does not occur.
     */
    @Override
    public double sampleConditionedVariable(double[] randomNumbers, EvidenceCase parents) {
        if (randomNumbers[0] <= pOccurrence) {
            return tte;
        }
        return Double.NaN;
    }
    
    @Override
    public void resetSimulation() {
    }
    
    
    @Override
    public @NotNull TablePotential tableProject(EvidenceCase evidenceCase, InferenceOptions inferenceOptions, List<TablePotential> alreadyProjectedPotentials) throws NonProjectablePotentialException {
        throw new NonProjectablePotentialException.PotentialCannotBeConvertedToATable(this);
    }
    
    @Override public Potential project(EvidenceCase evidenceCase) throws NonProjectablePotentialException {
        throw new NonProjectablePotentialException.PotentialCannotBeConvertedToATable(this);
    }
    
    @Override public Potential copy() {
        return new IndicatorPotential(this);
    }
    
    @Override public boolean isUncertain() {
        return false;
    }
    
    /**
     * No-op: scaling has no effect on this potential, so it does not throw
     * {@code UnsupportedOperationException} as the base implementation does.
     */
    @Override
    public void scalePotential(double scale) {
    
    }
    
    @Override public String toString() {
        return variables.get(0) + "; probability = " + pOccurrence + "; TTE = " + tte;
    }
    
    @Override public Potential deepCopy(ProbNet copyNet) {
        IndicatorPotential potential = (IndicatorPotential) super.deepCopy(copyNet);
        potential.pOccurrence = this.pOccurrence;
        potential.tte = this.tte;
        return potential;
    }
    
    /**
     * Not implemented: returns {@code null} instead of throwing
     * {@code UnsupportedOperationException} as the base implementation does.
     */
    @Override
    public Potential reorder(List<Variable> newOrderOfVariables) {
        return null;
    }
    
    /** Does not depend on the order of the states of any variable: returns a copy. */
    @Override
    public Potential reorder(Variable variable, State[] newOrder) {
        return copy();
    }

    /** Does not depend on the states of its parents: returns a copy. */
    @Override
    public Potential withTheNewStatesOf(Variable variable, int oldNumStates, int[] oldStateOf) {
        return copy();
    }
    
    /**
     * probability of the event happening
     */
    public double getpOccurrence() {
        return pOccurrence;
    }
    
    /** @throws InvalidArgumentException if {@code pOccurrence} is not valid; see {@link #isValidPOccurrence} */
    public void setpOccurrence(double pOccurrence) {
        // Written so that NaN does not pass either
        if (!isValidPOccurrence(pOccurrence)) {
            throw new InvalidArgumentException(pOccurrence, "probability of occurrence", "must be a number between 0 and 1");
        }
        this.pOccurrence = pOccurrence;
    }
    
    /**
     * Time-to-event
     */
    public double getTte() {
        return tte;
    }
    
    /** @throws InvalidArgumentException if {@code tte} is not valid; see {@link #isValidTte} */
    public void setTte(double tte) {
        // NaN and infinity are refused: a probability 0 says that the event never happens
        if (!isValidTte(tte)) {
            throw new InvalidArgumentException(tte, "time to event", "must be a finite number not below 0");
        }
        this.tte = tte;
    }
    
    
}
