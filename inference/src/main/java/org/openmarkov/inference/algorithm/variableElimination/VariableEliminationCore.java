/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.algorithm.variableElimination;

import org.openmarkov.core.action.base.PNESupport;
import org.openmarkov.core.action.core.RemoveNodeEdit;
import org.openmarkov.core.exception.*;
import org.openmarkov.core.inference.InferenceProgress;
import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.CEUtilityPotential;
import org.openmarkov.core.model.network.potential.GTablePotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.inference.algorithm.variableElimination.action.CreatePotentialUtility;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Essential variable elimination algorithm for Bayesian networks and influence diagrams. Each constructor eliminates,
 * from the network it is given and in the order its heuristic gives, the variables the heuristic offers; the methods
 * then read the probability, the utility and the optimal policies that remain.
 *
 * @author Manuel Arias
 */
public class VariableEliminationCore {
    
    // Attributes
    /**
     * Minimum threshold by default.
     */
    protected static final double defLambdaMin = 0.0;
    
    /**
     * Higher threshold by default.
     */
    protected static final double defLambdaMax = Double.POSITIVE_INFINITY;
    
    /**
     * Minimum threshold applicable to this case.
     */
    protected double lambdaMin;
    
    /**
     * Higher threshold applicable to this case.
     */
    protected double lambdaMax;
    
    private ProbNet markovDecisionNetwork;
    
    private boolean isUnicriterion;
    
    private EliminationHeuristic heuristic;
    
    /** Where the progress is written and a request to stop is read; null when nobody follows it. */
    private InferenceProgress progress;
    
    private double totalWork;
    
    private double workDone;
    
    /**
     * Decision variables with their policies.
     */
    private Map<Variable, TablePotential> optimalPolicies;
    
    /**
     * Whether the utility potentials have been joined into a single CEP potential,
     * which will be of type {@code GTablePotential}. This operation is performed
     * in the case of cost-effectiveness analysis, just before eliminating the first decision.
     */
    private boolean thereIsCEPPotential;
    
    private PNESupport pneSupport;
    
    // Constructors
    
    /**
     * Initialize data structures and executes the algorithm.
     *
     * @param markovDecisionNetwork the network whose variables are eliminated; the elimination changes it
     * @param heuristic             gives the variables to eliminate, in order; it is made a listener of the edits of
     *                              the network
     * @param isUnicriterion        {@code false} for a cost-effectiveness analysis, in which the utility potentials are
     *                              joined into one of cost-effectiveness partitions before the first decision is
     *                              eliminated
     */
    public VariableEliminationCore(ProbNet markovDecisionNetwork, EliminationHeuristic heuristic,
                                   boolean isUnicriterion) {
        this(markovDecisionNetwork, heuristic, isUnicriterion, defLambdaMin, defLambdaMax);
    }
    
    /**
     * Initialize data structures and executes the algorithm, telling how far it has got.
     *
     * @param progress  where the part of the elimination that is done is written, and where a request to stop
     *                  is read
     * @param totalWork the work of all the eliminations, as {@link EliminationPlan} gives it; 0 if it is not known,
     *                  and then the progress is the part of the variables that are eliminated
     */
    public VariableEliminationCore(ProbNet markovDecisionNetwork, EliminationHeuristic heuristic,
                                   boolean isUnicriterion, InferenceProgress progress, double totalWork) {
        this.lambdaMin = defLambdaMin;
        this.lambdaMax = defLambdaMax;
        this.progress = progress;
        this.totalWork = totalWork;
        initialize(markovDecisionNetwork, heuristic, isUnicriterion);
        try {
            performVariableElimination();
        } catch (DoEditException | IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther |
                 NonProjectablePotentialException e) {
            throw new UnreachableException(e);
        }
    }
    
    /**
     * Initialize data structures and executes the algorithm.
     * The bounds of the threshold only matter in a cost-effectiveness analysis.
     *
     * @param lambdaMin             lower bound of the threshold of the cost-effectiveness partitions built
     * @param lambdaMax             upper bound of the threshold of the cost-effectiveness partitions built
     */
    public VariableEliminationCore(ProbNet markovDecisionNetwork, EliminationHeuristic heuristic,
                                   boolean isUnicriterion, double lambdaMin, double lambdaMax) {
        
        this.lambdaMin = lambdaMin;
        this.lambdaMax = lambdaMax;
        initialize(markovDecisionNetwork, heuristic, isUnicriterion);
        try {
            performVariableElimination();
        } catch (DoEditException | IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther |
                 NonProjectablePotentialException e) {
            throw new UnreachableException(e);
        }
    }
    
    // Methods
    
    /**
     * Executes the variable elimination loop, repeatedly asking the heuristic for
     * the next variable to eliminate until none remain.
     */
    private void performVariableElimination() throws DoEditException, IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException {
        int toEliminate = markovDecisionNetwork.getChanceAndDecisionVariables().size();
        int eliminated = 0;
        while (true) {
            if (progress != null) {
                progress.checkNotStopped();
            }
            Variable variableToDelete = heuristic.getVariableToDelete();
            if (variableToDelete == null) break;
            if (totalWork > 0) {
                workDone += EliminationPlan.workOf(
                        markovDecisionNetwork.getProbPotentials(variableToDelete).stream()
                                             .map(Potential::getVariables).toList(),
                        markovDecisionNetwork.getUtilityPotentials(variableToDelete).stream()
                                             .map(Potential::getVariables).toList());
            }
            eliminateVariable(variableToDelete);
            eliminated++;
            if (progress != null) {
                progress.advanceTo(totalWork > 0 ? workDone / totalWork : (double) eliminated / toEliminate);
            }
        }
        // The network may be eliminated again, with other variables that this heuristic does not know
        pneSupport.removeListener(heuristic);
    }
    
    /**
     * Eliminates a single variable from the Markov decision network. For chance variables,
     * performs marginalization (sum out); for decision variables, performs maximization.
     *
     * @param variableToDelete the variable to eliminate
     *
     * @throws DoEditException if the node removal edit fails
     */
    @SuppressWarnings("rawtypes") private void eliminateVariable(Variable variableToDelete)
            throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException, DoEditException {
        NodeType nodeType = markovDecisionNetwork.getNode(variableToDelete).getNodeType();
        
        if (!isUnicriterion && nodeType == NodeType.DECISION && !thereIsCEPPotential) {
            createCEPPotential();
        }
        
        // Extract the potentials that depend on the variable
        List<TablePotential> probPotentials = new ArrayList<>();
        for (Potential potential : markovDecisionNetwork.getProbPotentials(variableToDelete)) {
            probPotentials.add((TablePotential) potential);
            markovDecisionNetwork.removePotential(potential);
        }
        List<Potential> utilityPotentials = new ArrayList<>();
        for (Potential potential : markovDecisionNetwork.getUtilityPotentials(variableToDelete)) {
            utilityPotentials.add(potential);
            markovDecisionNetwork.removePotential(potential);
        }
        RemoveNodeEdit removeNodeEdit = new RemoveNodeEdit(markovDecisionNetwork, variableToDelete);
        removeNodeEdit.executeEdit();
        if (nodeType == NodeType.CHANCE) {
            ChanceVariableElimination elimination = new ChanceVariableElimination(variableToDelete, probPotentials,
                                                                                  utilityPotentials);
            markovDecisionNetwork.addPotential(elimination.getMarginalProbability());
            for (Potential potential : elimination.getUtilityPotentials()) {
                markovDecisionNetwork.addPotential(potential);
            }
            
        } else {
            DecisionVariableElimination elimination = !isUnicriterion && utilityPotentials.isEmpty()
                    ? new DecisionVariableElimination(variableToDelete, probPotentials)
                    : new DecisionVariableElimination(variableToDelete, probPotentials, utilityPotentials);
            markovDecisionNetwork.addPotential(elimination.getProjectedProbability());
            if (elimination.getUtility() != null) {
                markovDecisionNetwork.addPotential(elimination.getUtility());
            }
            optimalPolicies.put(variableToDelete, elimination.getOptimalPolicy());
        }
    }
    
    //TODO Revisar quitar (Manolo)
	/*private void addNewUtilityPotentialToMarkovDecisionNetwork(
			TablePotential utilityPotential,
			Potential newPotential) {
		newPotential.setCriterion(utilityPotential.getCriterion()); // Set as utility potential
		markovDecisionNetwork.addPotential(newPotential);
	}
*/
    
    /**
     * Collects all the utility potentials, removes them from the network, and joins them
     * into a GTablePotential of {@code CEP}s, which is added to the network and returned.
     *
     * @return a {@code GTablePotential} of {@code CEP}s
     */
    @SuppressWarnings("rawtypes")
    public GTablePotential createCEPPotential() {
        // Join all the utility potentials into a GTablePotential of CEPs
        ArrayList<TablePotential> costPotentials = new ArrayList<TablePotential>();
        ArrayList<TablePotential> effectivenessPotentials = new ArrayList<TablePotential>();
        
        for (Potential potential : markovDecisionNetwork.getAdditivePotentials()) {
            markovDecisionNetwork.removePotential(potential);
            if (potential.getCriterion().getCECriterion() == Criterion.CECriterion.Cost) {
                costPotentials.add((TablePotential) potential);
            } else {
                effectivenessPotentials.add((TablePotential) potential);
            }
        }
        
        TablePotential costPotential = DiscretePotentialOperations.sum(costPotentials);
        TablePotential effectivenessPotential = DiscretePotentialOperations.sum(effectivenessPotentials);
        
        GTablePotential cepUtilityPotential;
        cepUtilityPotential = CreatePotentialUtility
                .createCEPotential(costPotential, effectivenessPotential, lambdaMin, lambdaMax);
        cepUtilityPotential.setCriterion(new Criterion("#{COST-EFFECTIVENESS}#")); // Set as utility potential
        markovDecisionNetwork.addPotential(cepUtilityPotential);
        
        thereIsCEPPotential = true;
        return cepUtilityPotential;
    }
    
    /**
     * Returns the optimal policies computed during variable elimination, one per decision variable.
     * The map is the one this object keeps, not a copy; in a cost-effectiveness analysis the policies are
     * {@code null}.
     *
     * @return map from decision variable to its optimal policy potential
     */
    public Map<? extends Variable, ? extends Potential> getOptimalPolicies() {
        return optimalPolicies;
    }
    
    /**
     * Returns the optimal policy for a specific decision variable.
     *
     * @param decisionVariable the decision variable whose policy is requested
     *
     * @return the optimal policy potential, or {@code null} if not computed
     */
    public Potential getOptimalPolicy(Variable decisionVariable) {
        return optimalPolicies.get(decisionVariable);
    }
    
    
    /**
     * Returns the global expected utility after variable elimination. In unicriterion mode,
     * sums all remaining utility potentials, and returns a constant {@link TablePotential} of value 0
     * with the default criterion when none remains; in bicriteria mode, returns a
     * {@link GTablePotential} of cost-effectiveness partitions, joining into it the remaining utility
     * potentials if they have not been joined yet.
     *
     * @param <P> the type the caller takes the result as; it must be {@link TablePotential} in unicriterion
     *            mode and {@link GTablePotential} in bicriteria mode
     *
     * @return the global utility potential
     */
    @SuppressWarnings("unchecked")
    public <P extends Potential & CEUtilityPotential> P getUtility() {
        List<Potential> utilityPotentials = markovDecisionNetwork.getAdditivePotentials();
        int numUtilityPotentials = utilityPotentials.size();
        if (!isUnicriterion) {
            if (numUtilityPotentials == 1) {
                Potential firstPotential = utilityPotentials.get(0);
                return (P) (firstPotential instanceof GTablePotential ? firstPotential : createCEPPotential());
            }
            return (P) createCEPPotential();
        }
        if (numUtilityPotentials == 0) {
            TablePotential utility = new TablePotential(null, PotentialRole.UNSPECIFIED);
            utility.setCriterion(new Criterion()); // Set this potential as additive with the "Default" criterion type.
            return (P) utility;
        }
        if (numUtilityPotentials == 1) {
            return (P) utilityPotentials.get(0);
        }
        List<TablePotential> utilityTablePotentials = new ArrayList<>();
        for (Potential potential : utilityPotentials) {
            utilityTablePotentials.add((TablePotential) potential);
        }
        return (P) DiscretePotentialOperations.sum(utilityTablePotentials);
    }
    
    
    /**
     * Returns the global expected utility after variable elimination: in unicriterion mode, the sum of the
     * remaining utility potentials (a constant potential of value 0 when none remains); in bicriteria mode, a
     * {@link GTablePotential} of cost-effectiveness partitions.
     *
     * @return the global utility potential
     *
     * @deprecated use {@link #getUtility()} instead
     */
    public Potential getUtilityOld() {
        List<Potential> utilityPotentials = markovDecisionNetwork.getAdditivePotentials();
        
        Potential utility;
        if (utilityPotentials.isEmpty()) {
            utility = isUnicriterion ? new TablePotential(null, PotentialRole.UNSPECIFIED) : createCEPPotential();
            utility.setCriterion(new Criterion()); // Set this potential as additive with the "Default" criterion type.
        } else {
            if (isUnicriterion) {
                // sum the utility potentials
                List<TablePotential> utilityTablePotentials = new ArrayList<>();
                for (Potential potential : utilityPotentials) {
                    utilityTablePotentials.add((TablePotential) potential);
                }
                utility = DiscretePotentialOperations.sum(utilityTablePotentials);
            } else {
                utility = thereIsCEPPotential ? utilityPotentials.get(0) : createCEPPotential();
            }
        }
        return utility;
    }
    
    /**
     * @return A {@code TablePotential} that is the result of the multiplication
     * of all the probability potentials that remain in the network; a constant potential of value 1 when
     * none remains.
     */
    public TablePotential getProbability() {
        List<TablePotential> probPotentials = new ArrayList<>();
        List<Potential> allPotentials = markovDecisionNetwork.getPotentials();
        for (Potential potential : allPotentials) {
            if (!potential.isAdditive()) {
                probPotentials.add((TablePotential) potential);
            }
        }
        TablePotential probability = DiscretePotentialOperations.multiply(probPotentials);
        if (probability == null) {
            probability = new TablePotential(null, PotentialRole.CONDITIONAL_PROBABILITY);
        }
        return probability;
    }
    
    /**
     * Common code of the constructors. Keeps the network and the heuristic, makes the heuristic a listener
     * of the edits of the network, and creates the optimal-policies map; the lambda bounds are set by the
     * constructors.
     *
     * @param markovDecisionNetwork the Markov decision network to solve
     * @param heuristic             the elimination heuristic to determine variable order
     * @param isUnicriterion        {@code true} for single-criterion analysis, {@code false} for cost-effectiveness
     */
    private void initialize(ProbNet markovDecisionNetwork, EliminationHeuristic heuristic, boolean isUnicriterion) {
        
        thereIsCEPPotential = false;
        this.markovDecisionNetwork = markovDecisionNetwork;
        this.heuristic = heuristic;
        
        pneSupport = markovDecisionNetwork.getPNESupport();
        pneSupport.addListener(heuristic);
        
        this.isUnicriterion = isUnicriterion;

        // The bounds are NOT set here: they arrive as arguments of the constructors.
        optimalPolicies = new LinkedHashMap<Variable, TablePotential>();
        // The iterators through LinkedHashMap follows the insertion order, which can be useful later
    }
    
    public ProbNet getMarkovDecisionNetwork() {
        return this.markovDecisionNetwork;
    }
    
}
