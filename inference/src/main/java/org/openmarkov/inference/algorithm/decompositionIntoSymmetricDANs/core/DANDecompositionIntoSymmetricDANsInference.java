/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.core;

import org.openmarkov.core.exception.*;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNetOperations;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;

import java.util.ArrayList;
import java.util.List;

/**
 * Evaluation of a decision analysis network by decomposition into symmetric decision analysis networks, done in the
 * constructor. A symmetric network is evaluated by {@link DANConditionalSymmetricInference}. An asymmetric one is
 * instantiated to the finding of a decision that could be made first, or of an always-observed variable that
 * restricts others, if one has a finding; otherwise it is split on an always-observed variable that restricts others
 * or, if there is none, on the decision to make first (or on which decision to make first, when several could be).
 * Each part is evaluated in the same way and the results are combined; those of a decision with an imposed policy, as
 * those of a chance variable. What an always-observed variable reveals in all its states is taken as known as soon as
 * it can be. The evidence and the conditioning variables may be {@code null}.
 */
public class DANDecompositionIntoSymmetricDANsInference extends DANInference {
    
    public DANDecompositionIntoSymmetricDANsInference(ProbNet probNet, boolean isCEA) throws NotEvaluableNetworkException.NotApplicableNetwork, NotEvaluableNetworkException.UnsatisfiedConstraints, NonProjectablePotentialException, IncompatibleEvidenceException, PotentialOperationException.DifferentSizesInPotentialsAndStates {
        this(probNet, null, isCEA);
    }
    
    public DANDecompositionIntoSymmetricDANsInference(ProbNet probNet, EvidenceCase evidence, boolean isCEA)
            throws NotEvaluableNetworkException.NotApplicableNetwork, NotEvaluableNetworkException.UnsatisfiedConstraints, NonProjectablePotentialException, IncompatibleEvidenceException, PotentialOperationException.DifferentSizesInPotentialsAndStates {
        this(probNet, null, evidence, isCEA);
    }
    
    public DANDecompositionIntoSymmetricDANsInference(ProbNet dan, List<Variable> conditioningVariablesList,
                                                      EvidenceCase evidenceCase, boolean isCEA) throws NotEvaluableNetworkException.NotApplicableNetwork, NotEvaluableNetworkException.UnsatisfiedConstraints, IncompatibleEvidenceException, NonProjectablePotentialException, PotentialOperationException.DifferentSizesInPotentialsAndStates {
        super(dan, isCEA);
        dan = DANOperations.withWhatTheObservedNodesAlwaysReveal(dan);
        List<Variable> alwaysObservedVariables = getAlwaysObservedVariables(dan, conditioningVariablesList, evidenceCase);
        
        List<Variable> asymmetricObservedVariables = DANOperations.getAsymmetricObservableVariables(dan);
        List<Variable> symmetricObservedVariables = new ArrayList<>(alwaysObservedVariables);
        symmetricObservedVariables.removeAll(asymmetricObservedVariables);
        List<Variable> newConditioningVariablesList = DANOperations
                .join(conditioningVariablesList, symmetricObservedVariables);
        List<Node> nextDecisions = DANOperations.getNextDecisions(dan);
        boolean nothingToDecide = asymmetricObservedVariables.isEmpty() && nextDecisions.isEmpty();
        if (nothingToDecide) {
            asymmetricObservedVariables = DANOperations.getVariablesThatRuleOutHiddenNodes(dan);
        }
        // With nothing left to decide, what each node reveals no longer counts
        boolean onlyRevelationsLeft = nothingToDecide && dan.getLinks().stream().noneMatch(Link::hasTotalRestriction);
        if (DANOperations.isSymmetric(dan, evidenceCase) || onlyRevelationsLeft) {
            DANConditionalSymmetricInference evaluation = new DANConditionalSymmetricInference(dan,
                                                                                               newConditioningVariablesList, evidenceCase, isCEA);
            setProbabilityAndUtilityFromEvaluation(evaluation);
            eliminateObservedVariables(dan, symmetricObservedVariables);
        } else {// The DAN is asymmetric
            Variable knownVariable = variableWhoseStateIsKnown(dan, asymmetricObservedVariables, evidenceCase);
            if (knownVariable != null) { // It is not opened: the network is the one of that state
                State state = knownVariable.getStates()[evidenceCase.getFinding(knownVariable).getStateIndex()];
                setProbabilityAndUtilityFromEvaluation(new DANDecompositionIntoSymmetricDANsInference(
                        DANOperations.instantiateWithPolicy(dan, dan.getNode(knownVariable), state),
                        conditioningVariablesList,
                        evidenceCase, isCEA));
            } else if (!asymmetricObservedVariables
                    .isEmpty()) { // If O_A is not empty, then some always-observed variable introduces asymmetries
                Variable x = DANOperations.selectVariableWithoutAncestorsInVariables(asymmetricObservedVariables, dan);
                for (State state : x.getStates()) {
                    ProbNet dan_x = DANOperations.instantiate(dan, x, state);
                    childEvaluationDecompositionIntoSymmetricDANs(dan_x, conditioningVariablesList, DANOperations.extendEvidenceCase(evidenceCase, x, state));
                }
                conditionEliminateChanceAndSetProbabilityAndUtility(dan, x);
            } else {// If O_A is empty, then some variable introduces asymmetries
                Variable rootDecision;
                boolean hasPolicy = nextDecisions.size() == 1 && nextDecisions.get(0).hasPolicy();
                if (hasPolicy) {
                    rootDecision = nextDecisions.get(0).getVariable();
                    for (State state : rootDecision.getStates()) {
                        childEvaluationDecompositionIntoSymmetricDANs(
                                DANOperations.instantiateWithPolicy(dan, nextDecisions.get(0), state),
                                newConditioningVariablesList,
                                DANOperations.extendEvidenceCase(evidenceCase, rootDecision, state));
                    }
                } else if (nextDecisions.size() == 1) { // If exactly one decision D can be made first
                    rootDecision = nextDecisions.get(0).getVariable();
                    for (State state : rootDecision.getStates()) {
                        ProbNet dan_x = DANOperations.instantiate(dan, rootDecision, state);
                        childEvaluationDecompositionIntoSymmetricDANs(dan_x, newConditioningVariablesList,
                                                                      evidenceCase);
                    }
                } else {// Several decisions can be made first
                    // Prioritize each decision
                    rootDecision = DANOperations.createDummyVariableOfOrder(nextDecisions);
                    for (var decision : nextDecisions) {
                        prioritizeDANAndChildEvaluationDecompositionIntoSymmetricDANs(dan, evidenceCase, newConditioningVariablesList, decision);
                    }
                }
                if (hasPolicy) {
                    conditionEliminateChanceAndSetProbabilityAndUtility(dan, rootDecision);
                } else {
                    conditionMaximizeAndSetProbabilityAndUtility(dan, rootDecision);
                }
                eliminateObservedVariables(dan, symmetricObservedVariables);
            }
        }
    }

    /** Eliminates the {@code variables} that are in the result; one whose state is certain is not. */
    private void eliminateObservedVariables(ProbNet dan, List<Variable> variables) {
        for (Variable variable : variables) {
            if (getProbability().contains(variable) || getUtility().contains(variable)) {
                eliminateChanceVariable(dan, variable, getProbability(), getUtility());
            }
        }
    }
    
    /**
     * Returns a decision that could be made now, or a variable observed now that restricts others, that has a
     * finding; or null if there is none.
     */
    private static Variable variableWhoseStateIsKnown(ProbNet dan, List<Variable> asymmetricObservedVariables,
                                                      EvidenceCase evidenceCase) {
        if (evidenceCase != null) {
            for (Node decision : ProbNetOperations.getParentlessDecisions(dan)) {
                if (evidenceCase.contains(decision.getVariable())) {
                    return decision.getVariable();
                }
            }
            for (Variable variable : asymmetricObservedVariables) {
                if (evidenceCase.contains(variable)) {
                    return variable;
                }
            }
        }
        return null;
    }

    private void prioritizeDANAndChildEvaluationDecompositionIntoSymmetricDANs(ProbNet dan, EvidenceCase evidenceCase,
                                                                               List<Variable> newConditioningVariablesList, Node decision) throws NonProjectablePotentialException, IncompatibleEvidenceException, PotentialOperationException.DifferentSizesInPotentialsAndStates, NotEvaluableNetworkException.NotApplicableNetwork, NotEvaluableNetworkException.UnsatisfiedConstraints {
        ProbNet prioritizedDAN = DANOperations.prioritize(dan, decision);
        childEvaluationDecompositionIntoSymmetricDANs(prioritizedDAN, newConditioningVariablesList,
                                                      evidenceCase);
    }
    
    /** Returns whether {@code list} is {@code null} or empty. */
    public static boolean isEmpty(List<Variable> list) {
        return ((list == null) || (list.isEmpty()));
    }
    
    /**
     * Evaluates the subnetwork {@code dan} in the same way and adds its probability and utility to
     * {@link #childrenProbability} and {@link #childrenUtility}.
     */
    private void childEvaluationDecompositionIntoSymmetricDANs(ProbNet dan, List<Variable> conditioningVariables,
                                                               EvidenceCase evidenceCase) throws IncompatibleEvidenceException, NonProjectablePotentialException, PotentialOperationException.DifferentSizesInPotentialsAndStates, NotEvaluableNetworkException.NotApplicableNetwork, NotEvaluableNetworkException.UnsatisfiedConstraints {
        addResultsOfChildEvaluation(new DANDecompositionIntoSymmetricDANsInference(dan, conditioningVariables, evidenceCase, isCEAnalysis));
        
    }
    
    /*
     * @Override public StrategyTree getOptimalStrategyTree() throws
     * UnexpectedInferenceException, IncompatibleEvidenceException,
     * NotEvaluableNetworkException { return null; }
     *
     * @Override public void setPreResolutionEvidence(EvidenceCase
     * preresolutionEvidence) {
     *
     * }
     *
     * @Override public void setConditioningVariables(List<Variable>
     * conditioningVariables) {
     *
     * }
     */
}

