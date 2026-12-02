/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.core;

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.PotentialOperationException;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.AbstractIndexedPotential;
import org.openmarkov.core.model.network.potential.GTablePotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.inference.algorithm.variableElimination.ChanceVariableElimination;
import org.openmarkov.inference.algorithm.variableElimination.DecisionVariableElimination;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Base of the evaluations of a decision analysis network, or of an influence diagram, that split the network into
 * subnetworks. It keeps the probability and the utility that result, and those of the evaluations of the
 * subnetworks, which it combines by eliminating a chance variable or by maximizing over a decision.
 */
public abstract class DANInference {
    
    
    final boolean isCEAnalysis;
    
    /**
     * The probability that results from the evaluation.
     */
    protected TablePotential probability;
    
    protected final ProbNet probNet;
    
    /**
     * The utility that results from the evaluation.
     */
    protected Potential utility;


    /**
     * These two attributes are used for storing the results of evaluating the children in a decomposition scheme
     * The i-th element of each list corresponds to the result of the evaluation of the i-th child
     */
    protected final List<TablePotential> childrenProbability;
    protected final List<Potential> childrenUtility;
    
    /**
     * Keeps a copy of {@code network} in {@link #probNet}.
     */
    public DANInference(ProbNet network, boolean isCEAnalysis2) {
        this.probNet = network.copy();
        childrenProbability = new ArrayList<>();
        childrenUtility = new ArrayList<>();
        isCEAnalysis = isCEAnalysis2;
    }
    
    /**
     * Sets the probability; {@code null} is replaced by a constant potential of value 1.
     */
    public void setProbability(TablePotential probability) {
        if (probability == null) {
            probability = DiscretePotentialOperations.createUnityProbabilityPotential();
        }
        this.probability = probability;
    }
    
    /**
     * Sets the utility, first giving it the first decision criterion of the network if it has no criterion.
     */
    protected void setUtility(Potential util) {
        if (util.getCriterion() == null) {
            util.setCriterion(this.probNet.getDecisionCriteria().get(0));
        }
        this.utility = util;
    }
    
    /**
     * Merges the results of the evaluations of the subnetworks, one for each state of {@code x}, into a probability
     * and a utility that depend on {@code x}, eliminates the chance variable {@code x} from them and stores the
     * resulting probability and utility.
     *
     * @throws PotentialOperationException.DifferentSizesInPotentialsAndStates if the number of results differs from
     *                                                                         the number of states of {@code x}
     */
    @SuppressWarnings("unchecked")
    protected void conditionEliminateChanceAndSetProbabilityAndUtility(ProbNet dan, Variable x) throws PotentialOperationException.DifferentSizesInPotentialsAndStates {
        TablePotential conditionedProbabilityPotential = (TablePotential) DiscretePotentialOperations.merge(x, childrenProbability);
        Potential conditionedUtilityPotential = (Potential) DiscretePotentialOperations.merge(x, (List<? extends AbstractIndexedPotential>)(List<?>) childrenUtility);
        eliminateChanceVariable(dan, x, conditionedProbabilityPotential, conditionedUtilityPotential);
    }
    
    /**
     * Eliminates the chance variable {@code x} from {@code probabilityPotential} and {@code utilityPotential}, as
     * variable elimination does, and stores the resulting probability and utility in {@link #probability} and
     * {@link #utility}.
     */
    protected void eliminateChanceVariable(ProbNet dan, Variable x, TablePotential probabilityPotential,
                                           Potential utilityPotential) {
        ChanceVariableElimination elimination =
                new ChanceVariableElimination(x, Arrays.asList(probabilityPotential),
                                              Arrays.asList(utilityPotential));
        setProbability(elimination.getMarginalProbability());
        List<Potential> eliminatedUtilityPotentials = elimination.getUtilityPotentials();
        if (eliminatedUtilityPotentials.size() == 1 && eliminatedUtilityPotentials.get(0) instanceof GTablePotential) {
            setUtility(eliminatedUtilityPotentials.get(0));
        } else {
            @SuppressWarnings("unchecked")
            List<TablePotential> utilityTablePotentials = (List<TablePotential>)(List<?>) eliminatedUtilityPotentials;
            setUtility(DiscretePotentialOperations.sum(utilityTablePotentials));
        }
    }
    
    /**
     * Maximizes the utility over the decision {@code rootDecision}, as variable elimination does, and stores the
     * resulting probability and utility; the utility is a constant 0 if the elimination leaves none.
     */
    protected void maximizeAndSetUtility(ProbNet dan, Variable rootDecision, TablePotential probability,
                                         Potential conditionedUtilityPotential) throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException {
        DecisionVariableElimination elimination = new DecisionVariableElimination(rootDecision, Arrays.asList(probability),
                                                                                  Arrays.asList(conditionedUtilityPotential));
        
        Potential newUtilityPotential = elimination.getUtility();
        if (newUtilityPotential == null) {
            newUtilityPotential = (Potential) DiscretePotentialOperations.createZeroUtilityPotential(dan);
        }
        setProbability(elimination.getProjectedProbability());
        setUtility(newUtilityPotential);
    }
    
    /**
     * Merges the results of the evaluations of the subnetworks, one for each state of the decision {@code d}, into a
     * probability and a utility that depend on {@code d}, maximizes over {@code d} and stores the resulting
     * probability and utility.
     *
     * @throws PotentialOperationException.DifferentSizesInPotentialsAndStates if the number of results differs from
     *                                                                         the number of states of {@code d}
     */
    @SuppressWarnings("unchecked")
    protected void conditionMaximizeAndSetProbabilityAndUtility(ProbNet dan, Variable d) throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException, PotentialOperationException.DifferentSizesInPotentialsAndStates {
        // The probability of a finding can depend on the option (error 290). Merged over 'd', the elimination
        // leaves out the options that rule it out and keeps the probability of the option chosen. Where the variable
        // of the finding does not exist, its probability is 1: the finding does not count there (error 224).
        TablePotential conditionedProbabilityPotential =
                (TablePotential) DiscretePotentialOperations.merge(d, childrenProbability);
        Potential conditionedUtilityPotential = (Potential) DiscretePotentialOperations.merge(d, (List<? extends AbstractIndexedPotential>)(List<?>) childrenUtility);
        maximizeAndSetUtility(dan, d, conditionedProbabilityPotential, conditionedUtilityPotential);
    }
    
    protected void addResultsOfChildEvaluation(DANInference auxEval) {
        
        childrenProbability.add(auxEval.getProbability());
        childrenUtility.add(auxEval.getUtility());
    }
    
    /*
     * private TablePotential getDANInferenceProcessProbability() { return
     * probability; }
     */
    
    public void setProbabilityAndUtilityFromEvaluation(DANInference eval) {
        setProbability(eval.getProbability());
        setUtility(eval.getUtility());
        
    }
    
    /*
     * private TablePotential getDANInferenceProcessUtility() { return utility; }
     */
    
    /**
     * Returns the always-observed variables of {@code dan} that are not in {@code conditioningVariablesList} and
     * have no finding in {@code evidenceCase}; both may be {@code null}.
     */
    protected List<Variable> getAlwaysObservedVariables(ProbNet dan, List<Variable> conditioningVariablesList,
                                                        EvidenceCase evidenceCase) {
        return DANOperations.getVariablesObservedFromTheBegginning(dan, conditioningVariablesList, evidenceCase, true);
    }
    
    
    public TablePotential getProbability() {
        return probability;
    }
    
    public Potential getUtility() {
        return utility;
    }
    
    
}
