/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.inference;

import org.openmarkov.core.action.base.PNESupport;
import org.openmarkov.core.developmentStaticAnalysis.requirements.ImplementationRequirements;
import org.openmarkov.core.developmentStaticAnalysis.requirements.RequiredConstructor;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.inference.tasks.Task;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.potential.ColumnsThatDoNotAddUpToOne;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.type.NetworkType;

import java.util.ArrayList;
import java.util.List;

/**
 * Base class of the inference algorithms. It accepts a network only if the algorithm can evaluate its type and the
 * network meets its constraints and those the algorithm adds, and then works on a copy of it.
 * <p>
 * An algorithm is offered in the inference manager through an {@link InferenceAlgorithmFactory}.
 *
 * @author mluque
 * @author Manuel Arias
 * @author fjdiez
 */
@ImplementationRequirements(requiresOneOfTheseConstructors = @RequiredConstructor(ProbNet.class))
public abstract class InferenceAlgorithm implements Task {
    
    /**
     * This is a copy of the {@code ProbNet} received.
     */
    protected ProbNet probNet;
    /**
     * For undo/redo operations.
     * TODO - Check if this is necessary
     */
    protected PNESupport pNESupport;
    /**
     * Variables that will not be eliminated during the inference, and therefore all the results
     * contain these variables in the domain.
     */
    protected List<Variable> conditioningVariables;
    /**
     * Evidence introduced before the network is resolved.
     * In influence diagrams this is Ezawa's evidence.
     */
    private EvidenceCase preResolutionEvidence;

    /**
     * Replaces the pre-resolution evidence with one derived from it during preprocessing - extending
     * it with the findings the deterministic potentials force, for instance.
     *
     * <p>Unlike {@link #setPreResolutionEvidence}, it keeps the evidence it is given, not a copy, and
     * does not run what subclasses add to that method.
     *
     * @param evidence the evidence to hold from now on
     */
    protected void replacePreResolutionEvidence(EvidenceCase evidence) {
        this.preResolutionEvidence = evidence;
    }

    /**
     * Checks that the algorithm can evaluate the network and keeps a copy of it, in which the probability
     * potentials whose columns add up to one only within rounding are normalized.
     *
     * @param network The network used in the inference
     *
     * @throws NotEvaluableNetworkException.NotApplicableNetwork if the algorithm cannot evaluate networks of its type
     * @throws ConstraintViolatedException if the network breaks its own constraints or those the algorithm adds
     */
    public InferenceAlgorithm(ProbNet network) throws NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
        // Accept or refuse the network before paying for its copy. The checks only read the
        // network type and the algorithm's own constraints, so they can run on the caller's
        // network.
        this.probNet = network;
        this.preResolutionEvidence = new EvidenceCase();
        this.conditioningVariables = new ArrayList<>();
        checkEvaluability();
        checkConsistency();
        this.probNet = network.copy();
        // Rounding in the file must not make sampling and exact inference disagree
        ColumnsThatDoNotAddUpToOne.normalizeWithinTolerance(this.probNet);
    }
    
    /**
     * Checks that the algorithm can evaluate the network: its type, the constraints the algorithm adds, and the
     * constraints of the network itself.
     *
     * @throws NotEvaluableNetworkException.NotApplicableNetwork if the algorithm cannot evaluate networks of its type
     * @throws ConstraintViolatedException if the network breaks its own constraints or those the algorithm adds
     */
    public void checkEvaluability() throws NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
        checkApplicability();
        checkConstraintsApplicability();
        // A network read from a file may break the constraints of its type, a cycle in a Bayesian network say: it
        // opens, so that it can be corrected, but it is not evaluated until then (error 37 of the pending list)
        probNet.checkConstraints();
    }
    
    /**
     * Runs the consistency checks of the network and of the evidence, which do nothing yet.
     */
    private void checkConsistency() {
        checkNetworkConsistency();
        checkEvidenceConsistency();
    }
    
    /**
     * Does nothing yet.
     */
    private void checkNetworkConsistency() {
        //TODO: Implement
    }
    
    /**
     * Does nothing yet.
     */
    private void checkEvidenceConsistency() {
        //TODO: Implement
    }
    
    /**
     * Checks that the network type is one of those the algorithm can evaluate.
     *
     * @throws NotEvaluableNetworkException.NotApplicableNetwork if it is not
     */
    private void checkApplicability() throws NotEvaluableNetworkException.NotApplicableNetwork {
        List<NetworkType> networkTypes = getPossibleNetworkTypes();
        boolean isApplicable = false;
        NetworkType networkType = probNet.getNetworkType();
        // Check that there is a network type applicable equal to type of probNet
        for (int i = 0; (i < networkTypes.size()) && !isApplicable; i++) {
            isApplicable = networkType == networkTypes.get(i);
        }
        if (!isApplicable) {
            throw new NotEvaluableNetworkException.NotApplicableNetwork(probNet, getPossibleNetworkTypes());
        }
    }
    
    /**
     * Returns the types of network that the algorithm can evaluate.
     */
    protected abstract List<NetworkType> getPossibleNetworkTypes();
    
    /**
     * Checks that the network satisfies the constraints that the algorithm adds.
     *
     * @throws ConstraintViolatedException if it does not
     */
    private void checkConstraintsApplicability() throws ConstraintViolatedException {
        // Check that the probNet satisfies the specific constraints of the algorithm
        List<PNConstraint> additionalConstraints = getAdditionalConstraints();
        
        // getAdditionalConstraints() may return null or an empty list: then there is nothing to check.
        if (additionalConstraints == null || additionalConstraints.isEmpty()) {
            return;
        }
        probNet.checkConstraints(additionalConstraints);
    }
    
    /**
     * Returns the constraints, besides those of the network, that a network must satisfy to be evaluated by the
     * algorithm; null or an empty list if there are none.
     */
    protected abstract List<PNConstraint> getAdditionalConstraints();
    
    public EvidenceCase getPreResolutionEvidence() {
        return this.preResolutionEvidence;
    }
    
    /**
     * Keeps a copy of the evidence; null leaves the current evidence unchanged.
     */
    @Override
    public void setPreResolutionEvidence(EvidenceCase preResolutionEvidence) throws IncompatibleEvidenceException, NonProjectablePotentialException {
        if (preResolutionEvidence != null) {
            this.preResolutionEvidence = new EvidenceCase(preResolutionEvidence);
        }
    }
    
    public List<Variable> getConditioningVariables() {
        return conditioningVariables;
    }
    
    /**
     * Keeps the list itself, not a copy; null leaves the current variables unchanged.
     */
    @Override public void setConditioningVariables(List<Variable> conditioningVariables) {
        if (conditioningVariables != null) {
            this.conditioningVariables = conditioningVariables;
        }
    }
}