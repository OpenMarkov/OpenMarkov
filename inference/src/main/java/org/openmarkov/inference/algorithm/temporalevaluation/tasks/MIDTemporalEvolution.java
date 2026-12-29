/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.algorithm.temporalevaluation.tasks;

import org.openmarkov.core.exception.*;
import org.openmarkov.core.inference.InferenceOptions;
import org.openmarkov.core.inference.MulticriteriaOptions;
import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
import org.openmarkov.core.inference.tasks.TaskUtilities;
import org.openmarkov.core.inference.tasks.TemporalEvolution;
import org.openmarkov.core.model.network.*;
import org.openmarkov.core.model.network.constraint.OnlyAtemporalVariables;
import org.openmarkov.core.model.network.potential.DeltaPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.inference.algorithm.variableElimination.VariableEliminationCore;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEEvaluation;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VariableElimination;

import java.util.*;

/**
 * Performs MID temporal evolution with Jorge Pérez algorithm: computes the evolution along the time slices of a
 * variable, or of the sum of a set of utility nodes, conditioned on at most one decision; every other decision must
 * have a policy. A decision without a policy whose evolution is asked follows its optimal policy.
 * TODO test cycles, units
 *
 * @author cmyago
 * @version 1.1
 */
public class MIDTemporalEvolution extends VariableElimination implements TemporalEvolution {
    /** Name of the variable that keys the results of the aggregated utilities. */
    public static final String AGGREGATED = "Aggregated";
    
    //copied from TemporalEvaluation
    
    /**
     * The value in each time slice of the variable, or of the aggregated utilities: the posterior probability or the
     * expected utility, keyed by the variable of that slice.
     */
    private final HashMap<Variable, TablePotential> posteriorValues = new HashMap<>();
    /**
     * The values of {@code posteriorValues} with the discount of {@code decisionCriterion} applied.
     */
    private final HashMap<Variable, TablePotential> discountedPosteriorValues = new HashMap<>();
    // Classified potentials
    protected List<List<TablePotential>> utilityPotentialBySlice;
    protected List<List<TablePotential>> probabilityPotentialBySlice;
    protected List<TablePotential> utilityPotentialAtemporal;
    protected List<TablePotential> probabilityPotentialAtemporal;
    
    //End copied
    /**
     * The expected utility of the atemporal utility potentials kept in the network; computed only for utilities.
     */
    protected TablePotential atemporalUtility = null;
    /**
     * Whether the analysis is unicriterion: always for a single variable; for aggregated utilities, when the network
     * is {@link MulticriteriaOptions.Type#UNICRITERION} or {@link #forceUnicriterion()} has been called.
     */
    protected boolean isUnicriterion;
    /**
     * Criterion whose discount gives {@code discountedPosteriorValues}.
     */
    private Criterion decisionCriterion = null;
    
    /**
     * Cycles to be calculated; for testing changing the number of analysed cycles without changing .pgmx
     */
    private int numSlices;
    
    
    /**
     * Temporal Variable to be displayed; FS What happens with Numeric variables?
     * TraceTemporalEvolutionDialog and VETemporalEvolution have Variable in ther methods signature instead of nodes.
     */
    private Variable temporalVariable;
    
    /**
     * Nodes with variables whose temporal value is aggregated
     */
    private List<Node> aggregatedUtilities;
    
    
    /**
     * True if the variable is contained in a utility node
     */
    private boolean isUtility = true;
    
    /**
     * Conditioning variable. Decision variable to be used as conditioning variable. Null in global analysis
     * TemporalEvaluation performs the analysis conditioning of all decisions
     */
    private Variable conditioningDecision;
    
    /**
     * First slice in which the temporal variable sequence appears. Not necessary when having aggregated values.
     */
    private int firstSlice = 0;

    /**
     * The last time slice with a finding of the pre-resolution evidence given, not induced; 0 if there is none. The
     * findings induced by the deterministic potentials go from the parents to the children, so they tell nothing
     * about the slices before them.
     */
    private int lastSliceWithAFinding = 0;

    /**
     * For each time slice k before {@code lastSliceWithAFinding}, the factors of the probability of the findings of
     * the slices after k given the variables of slice k, the atemporal ones and the conditioning decision. The forward
     * pass, which has only the findings up to slice k, multiplies by them to evaluate slice k with all the findings.
     */
    private final Map<Integer, List<TablePotential>> evidenceAhead = new HashMap<>();

    /** The partial order of {@code partialOrderOf}, computed once: it copies the whole expanded network. */
    private List<List<Variable>> partialOrder;
    private ProbNet partialOrderOf;


    /**
     * Creates a MIDTemporalEvolution object
     *
     * @param probNet network to be evaluated
     *
     * @throws NotEvaluableNetworkException.VariableIsNotTemporal if the network has the constraint that allows only
     *                                                            atemporal variables
     */
    private MIDTemporalEvolution(ProbNet probNet) throws NotEvaluableNetworkException.NotApplicableNetwork, NotEvaluableNetworkException.VariableIsNotTemporal, ConstraintViolatedException {
        //ProbNet is copied in class InferenceAlgorithm
        super(probNet);
        if (probNet.hasConstraintOfClass(OnlyAtemporalVariables.class)) {
            throw new NotEvaluableNetworkException.VariableIsNotTemporal(temporalVariable);
        }
        //copied from TemporalEvaluation
        int numberOfSlices = probNet.getInferenceOptions().getTemporalOptions().getHorizon();
        
        this.utilityPotentialBySlice = new ArrayList<>();
        this.probabilityPotentialBySlice = new ArrayList<>();
        this.utilityPotentialAtemporal = new ArrayList<>();
        this.probabilityPotentialAtemporal = new ArrayList<>();
        
        // Initialize the arrays for temporal utilities and probabilities
        for (int i = 0; i <= numberOfSlices; i++) {
            this.utilityPotentialBySlice.add(new ArrayList<>());
            this.probabilityPotentialBySlice.add(new ArrayList<>());
        }
        
        //end copied
        numSlices = probNet.getInferenceOptions().getTemporalOptions().getHorizon();
    }
    
    /**
     * Prepares the temporal evolution of {@code temporalVariable}, from the first slice in which a variable with its
     * base name appears, as a unicriterion analysis.
     * FIXME - global analysis; node without policies;
     *
     * @param probNet probNet containing temporalVariable
     *
     * @throws NotEvaluableNetworkException.NotApplicableNetwork if the algorithm cannot evaluate networks of this type
     * @throws NotEvaluableNetworkException.VariableIsNotTemporal if the network has the constraint that allows only
     *                                                            atemporal variables
     */
    public MIDTemporalEvolution(ProbNet probNet, Variable temporalVariable) throws NotEvaluableNetworkException.NotApplicableNetwork, NotEvaluableNetworkException.VariableIsNotTemporal, ConstraintViolatedException {
        //ProbNet is copied in class InferenceAlgorithm
        this(probNet);
        
        //Gets the first slice in which temporalVariable sequence is defined
        firstSlice = getFirstSlice(temporalVariable, probNet);
        this.temporalVariable = probNet.getVariable(temporalVariable.getBaseName(), firstSlice);
        //probNet IS COPIED in class InferenceAlgorithm to field probNet
        isUtility = this.probNet.getNode(temporalVariable).getNodeType() == NodeType.UTILITY;
        if (isUtility) this.decisionCriterion = temporalVariable.getDecisionCriterion();
        //One node temporal evolution is made with unicriterion analysis
        forceUnicriterion();
    }
    
    /**
     * Like {@link #MIDTemporalEvolution(ProbNet, Variable)}, but evaluates the time slices up to {@code numSlices},
     * which must not exceed the horizon of the network.
     */
    public MIDTemporalEvolution(ProbNet probNet, Variable temporalVariable, int numSlices) throws NotEvaluableNetworkException.NotApplicableNetwork, NotEvaluableNetworkException.VariableIsNotTemporal, ConstraintViolatedException {
        //ProbNet is copied in class InferenceAlgorithm
        this(probNet, temporalVariable);
        this.numSlices = numSlices;
        
        
    }
    
    /**
     * Prepares the temporal evolution of the sum of the utility nodes of the network that have the names of the
     * nodes in {@code aggregatedUtilities}.
     */
    public MIDTemporalEvolution(ProbNet originalProbNet, List<Node> aggregatedUtilities) throws NotEvaluableNetworkException.NotApplicableNetwork, NotEvaluableNetworkException.VariableIsNotTemporal, ConstraintViolatedException {
        //ProbNet is copied in class InferenceAlgorithm
        this(originalProbNet);
        this.isUnicriterion = probNet.getInferenceOptions()
                                     .getMultiCriteriaOptions()
                                     .getMulticriteriaType() == MulticriteriaOptions.Type.UNICRITERION;
        
        List<String> aggregatedUtilitiesNames = aggregatedUtilities.stream()
                                                                   .map(Node::getName)
                                                                   .toList();
        this.aggregatedUtilities = this.probNet.getNodes(NodeType.UTILITY);
        this.aggregatedUtilities.removeIf(node -> !aggregatedUtilitiesNames.contains(node.getName()));
        this.isUtility = true;
    }
    
    
    /**
     * Like {@link #MIDTemporalEvolution(ProbNet, List)}, but evaluates the time slices up to {@code numSlices},
     * which must not exceed the horizon of the network.
     */
    public MIDTemporalEvolution(ProbNet probNet, List<Node> aggregatedUtilities, int numSlices) throws NotEvaluableNetworkException.NotApplicableNetwork, NotEvaluableNetworkException.VariableIsNotTemporal, ConstraintViolatedException {
        this(probNet, aggregatedUtilities);
        this.numSlices = numSlices;
    }
    
    /**
     * Checks that every decision of {@code network} other than {@code conditioningDecision} has a policy; does
     * nothing if {@code conditioningDecision} is {@code null}, as in a global analysis.
     *
     * @param network MID to which the variable to be displayed belongs
     * @throws NotAllNodesHavePoliciesException if another decision has no policy
     */
    public static void checkDecision(ProbNet network, Node conditioningDecision) throws NotAllNodesHavePoliciesException {
        //Only one decision node without policy;
        if (conditioningDecision == null) {
            return;
        }
        List<Node> nodesWithoutPolicy = network.getNodes(NodeType.DECISION);
        nodesWithoutPolicy.remove(conditioningDecision);
        //FIXME What happens when the exception is raised?
        nodesWithoutPolicy.removeIf(Node::hasPolicy);
        if (!nodesWithoutPolicy.isEmpty()) {
            throw new NotAllNodesHavePoliciesException(conditioningDecision, nodesWithoutPolicy);
        }
    }
    
    //Methods from TemporalEvolution interface
    @Override
    public HashMap<Variable, TablePotential> getTemporalEvolution() {
        if (posteriorValues.isEmpty()) {
            resolve();
        }
        return posteriorValues;
    }
    
    /**
     * Returns the temporal evolution with the discount of the decision criterion applied. The criterion must not be
     * {@code null}: it is the criterion of the utility variable, or the one set with
     * {@link #setDecisionCriterion(Criterion)}.
     */
    @Override
    public HashMap<Variable, TablePotential> getTemporalEvolutionWithDiscount() {
        getTemporalEvolution();
        posteriorValues.forEach((key, value) ->
                discountedPosteriorValues.put(key, applyDiscount(key, value)));
        return discountedPosteriorValues;
    }
    
    @Override
    public HashMap<Variable, TablePotential> getTemporalEvolutionWithDiscount(Criterion criterion) {
        this.decisionCriterion = criterion;
        return getTemporalEvolutionWithDiscount();
    }
    
    @Override
    public void setDecisionVariable(Variable decisionSelected) {
        this.conditioningDecision = decisionSelected;
    }
    
    //End TemporalEvolution interface
    
    @Override
    public ProbNet getExpandedNetwork() {
        return probNet;
    }
    
    //end copied
    
    //copied from TemporalEvaluation
    @Override
    public TablePotential getAtemporalUtility() {
        if (atemporalUtility == null) {
            resolve();
        }
        return atemporalUtility;
    }
    
    private void resolve() {
        try {
            commonPreprocessing();
            tableProjectAndClassifyPotentials(probNet, getPreResolutionEvidence());
            evaluate();
        } catch (NotAllNodesHavePoliciesException | NonProjectablePotentialException |
                 IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther | CannotNormalizePotentialException e) {
            throw new UnrecoverableException(e);
        }
    }
    
    /**
     * The evolution of a decision without a policy is the one under the optimal strategy.
     *
     * @return the optimal policy of each decision of the expanded network, by the name of the decision, when the
     * variable asked is such a decision; otherwise, nothing
     */
    private Map<String, Potential> optimalPoliciesIfADecisionWithoutPolicyIsAsked()
            throws NonProjectablePotentialException {
        Node asked = aggregatedUtilities == null && temporalVariable != null ? probNet.getNode(temporalVariable) : null;
        if (asked == null || asked.getNodeType() != NodeType.DECISION || asked.hasPolicy()) {
            return Collections.emptyMap();
        }
        Map<String, Potential> byName = new HashMap<>();
        try {
            VEEvaluation evaluation = new VEEvaluation(probNet);
            evaluation.setPreResolutionEvidence(getPreResolutionEvidence());
            evaluation.getOptimalPolicies().forEach((decision, policy) -> byName.put(decision.getName(), policy));
        } catch (NotEvaluableNetworkException.NotApplicableNetwork | ConstraintViolatedException
                 | IncompatibleEvidenceException e) {
            throw new UnrecoverableException(e);
        }
        return byName;
    }
    
    //copied from TemporalEvaluation (tableProjectAndClassifyPotentials method)
    
    /**
     * Prepares the network for the evaluation. It conditions on the decision set and checks that every other decision
     * has a policy or, when the variable asked is a decision without a policy, gives every decision without a policy
     * its optimal policy and conditions on none. Then it removes the utility nodes not asked for, expands the network
     * over the time slices, imposes the policies, extends the pre-resolution evidence, applies discounts and
     * cost-effectiveness scaling to the utilities in a cost-effectiveness analysis, and discretizes and absorbs the
     * numeric variables.
     */
    private void commonPreprocessing() throws NotAllNodesHavePoliciesException, IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException {
        Map<String, Potential> optimalPolicies = optimalPoliciesIfADecisionWithoutPolicyIsAsked();
        if (optimalPolicies.isEmpty()) {
            checkDecision(probNet, probNet.getNode(conditioningDecision));
            setConditioningVariables(Collections.singletonList(conditioningDecision));
        } else {
            // every decision gets a policy: none is left to condition on
            conditioningDecision = null;
            setConditioningVariables(Collections.emptyList());
        }
        
        //Removing not needed utility nodes
        List<Node> utilityNodesToDelete = probNet.getNodes(NodeType.UTILITY);
        if (isUtility) {
            List<Node> nodesToKeep = aggregatedUtilities;
            if (nodesToKeep == null) {
                nodesToKeep = Collections.singletonList(probNet.getNode(temporalVariable));
            }
            // A utility node that adds or multiplies others needs them, and they need theirs
            Deque<Node> pending = new ArrayDeque<>(nodesToKeep);
            while (!pending.isEmpty()) {
                Node kept = pending.pop();
                if (utilityNodesToDelete.remove(kept)) {
                    pending.addAll(kept.getUtilityParents());
                }
            }
        }
        utilityNodesToDelete.forEach(utilityNode -> probNet.removeNode(utilityNode));
        this.probNet = TaskUtilities.expandNetwork(this.probNet, true);
        for (Node decision : probNet.getNodes(NodeType.DECISION)) {
            Potential optimalPolicy = optimalPolicies.get(decision.getName());
            if (optimalPolicy != null && !decision.hasPolicy()) {
                decision.setPotential(optimalPolicy.deepCopy(probNet));
            }
        }
        //FIXME Informational predecessors ==null? Is this correct?
        //Replaces decision nodes with policies or informationalPredecessors with chance nodes
        //Not done in TemporalEvaluation
        TaskUtilities.imposePolicies(probNet);

        lastSliceWithAFinding = Math.min(getPreResolutionEvidence().getVariables().stream()
                                                                   .filter(Variable::isTemporal)
                                                                   .mapToInt(Variable::getTimeSlice)
                                                                   .max().orElse(0),
                                         probNet.getInferenceOptions().getTemporalOptions().getHorizon());
        replacePreResolutionEvidence(TaskUtilities.extendPreResolutionEvidence(probNet, getPreResolutionEvidence()));
//        if (isUtility) {
//            probNet = TaskUtilities.applyDiscounts(probNet, isTemporal);
//            //13/10/2022 only unicriterion and scale not applied
//            if (isUnicriterion) {
//                 //
////                probNet = TaskUtilities.scaleUtilitiesUnicriterion(probNet);
//            } else {
//                //Useful when evaluating the complete network. For testing.
//                probNet = TaskUtilities.scaleUtilitiesCostEffectiveness(probNet);
//            }
//        }
        //This is for testing; when we can only test temporal evolution by doing a complete analysis
        if ((isUtility) && (!isUnicriterion)) {
            probNet = TaskUtilities.applyDiscounts(probNet, true);
            //Useful when evaluating the complete network. For testing.
            probNet = TaskUtilities.scaleUtilitiesCostEffectiveness(probNet);
        }


//		LogManager.getLogger().debug("Discretizing non-observerd numeric variables");
        // Discretize non-observed numeric variables
        probNet = TaskUtilities.discretizeNonObservedNumericVariables(probNet, getPreResolutionEvidence());

//		LogManager.getLogger().debug("Absorb intermediate numeric nodes");
        // Absorb intermediate numeric nodes
        probNet = TaskUtilities.absorbAllIntermediateNumericNodes(probNet, getPreResolutionEvidence());
//		LogManager.getLogger().debug("Projecting and classifying");
    
    }
    //end copied
    
    /**
     * This method project the potentials of the network and classifies the projected potentials by two criteria:
     * Temporal or atemporal potentials and if they are utility or probability potentials. A potential is classified
     * by its first variable. Constant utility potentials equal to zero and constant probability potentials equal to
     * one are left out.
     *
     * @param evidenceCase Evidence in that the potentials will be projected
     *
     * @throws NonProjectablePotentialException if a potential cannot be projected on the evidence
     */
    public void tableProjectAndClassifyPotentials(ProbNet probNet, EvidenceCase evidenceCase)
            throws NonProjectablePotentialException {
        List<Potential> originalPotentials = probNet.getSortedPotentials();
        List<TablePotential> projectedPotentials = new ArrayList<>();
        // each original potential may yield several projected potentials;
        
        for (Potential potential : originalPotentials) {
            InferenceOptions inferenceOptions = new InferenceOptions(probNet, null);
            List<TablePotential> potentials;
            TablePotential projectedPotential = potential.tableProject(evidenceCase, inferenceOptions, projectedPotentials);
            
            // Get the main variable of the potential to know if it is of utility or probability
            Variable potentialVariable = potential.getVariable(0);
            
            if (probNet.getNode(potentialVariable).getNodeType() == NodeType.UTILITY) {
                // If the utility potential is a constant potential and it's value it is equals to zero we don't needs it
                if (!projectedPotential.getVariables().isEmpty() || projectedPotential.getValues()[0] != 0) {
                    // We need to distinguish between atemporal and temporal potentials
                    if (potentialVariable.isTemporal()) {
                        // Add the potential to the potentials by slice array
                        utilityPotentialBySlice.get(potentialVariable.getTimeSlice()).add(projectedPotential);
                    } else {
                        // Add the potential to the atemporal array
                        utilityPotentialAtemporal.add(projectedPotential);
                    }
                }
            } else {
                // If the probability potential is a constant potential and it's value it is equals to one we don't needs it
                if (!projectedPotential.getVariables().isEmpty() || projectedPotential.getValues()[0] != 1) {
                    // Same logic as for utility potentials
                    if (potentialVariable.isTemporal()) {
                        probabilityPotentialBySlice.get(potentialVariable.getTimeSlice()).add(projectedPotential);
                    } else {
                        probabilityPotentialAtemporal.add(projectedPotential);
                        
                    }
                }
            }
        }
    }
    
    /**
     * First step of the evaluation algorithm: building the Markov network of the probability potentials of the
     * first slice and the atemporal ones.
     *
     * @return the Markov network with the atemporal and first slice potentials to be evaluated
     */
    private ProbNet buildAtemporalAndFirstSlice() {
        // We build a markov network to analyse the first slice (slice zero)
        List<TablePotential> atemporalAndFirstSlicePotentials = new ArrayList<>();
        atemporalAndFirstSlicePotentials.addAll(probabilityPotentialBySlice.getFirst());
        // We add and keep all atemporal probability potentials because they could affect all the network
        atemporalAndFirstSlicePotentials.addAll(probabilityPotentialAtemporal);
        return probNet.buildMarkovDecisionNetwork(atemporalAndFirstSlicePotentials);
        
    }
    
    
    /**
     * Computes {@code atemporalUtility}: the expected utility of the atemporal utility potentials, added to a copy of
     * {@code markovToEvaluate}.
     *
     * @param markovToEvaluate Markov ProbNet to be evaluated
     */
    private void evaluateAtemporalNetwork(ProbNet markovToEvaluate) {
        ProbNet markovForInference = markovToEvaluate.copy();
        for (TablePotential utilityPotential : utilityPotentialAtemporal) {
            markovForInference.addPotential(utilityPotential);
        }
        addTheEvidenceAhead(markovForInference, 0);
        // Create heuristic instance
        EliminationHeuristic heuristic = heuristicFactory(markovForInference, new ArrayList<>(),
                                                          getPreResolutionEvidence().getVariables(), getConditioningVariables(),
                                                          markovForInference.getChanceAndDecisionVariables());
        VariableEliminationCore variableEliminationCore = new VariableEliminationCore(markovForInference, heuristic, isUnicriterion);
        atemporalUtility = variableEliminationCore.getUtility();
    }
    
    
    /**
     * Computes the value of time slice {@code slice} on a copy of {@code markovToEvaluate} with the utility
     * potentials of that slice, and stores it in {@code posteriorValues}: the expected utility, or the posterior
     * probability of the variable, a deterministic one if the variable has a finding. Nothing is stored for a slice
     * before the first slice of the variable.
     *
     * @param slice            slice to be evaluated
     * @param markovToEvaluate Markov ProbNet to be evaluated
     */
    private void evaluateSlice(int slice, ProbNet markovToEvaluate) throws CannotNormalizePotentialException, NonProjectablePotentialException {
        ProbNet markovForInference = markovToEvaluate.copy();
        //Do variables change? I want to say a variable is removed and another added or it is only changed?. Supposing they not change.
        List<Variable> variablesToEliminate = markovForInference.getChanceAndDecisionVariables();
        Variable temporalVariableSlice = null;
        if ((aggregatedUtilities != null)) {
            temporalVariableSlice = new Variable(AGGREGATED);
            temporalVariableSlice.setTimeSlice(slice);
            
        } else if (firstSlice <= slice) {
            temporalVariableSlice = probNet.getVariable(temporalVariable.getBaseName(), slice);
        }
        //If temporalVariable is a probability variable it does nothing
//        utilityPotentialBySlice.get(slice).forEach(markovForInference::addPotential);
        for (TablePotential tablePotential : utilityPotentialBySlice.get(slice)) {
            markovForInference.addPotential(tablePotential, probNet);
        }
        addTheEvidenceAhead(markovForInference, slice);
//        utilityPotentialBySlice.get(slice).stream().map(tablePotential ->  markovForInference.addPotential(tablePotential,probNet));
        if (!isUtility)
            variablesToEliminate.remove(temporalVariableSlice);
        
        EliminationHeuristic heuristic = heuristicFactory(markovForInference, new ArrayList<>(),
                                                          getPreResolutionEvidence().getVariables(), getConditioningVariables(),
                                                          variablesToEliminate);
        //Only unicriterion
        VariableEliminationCore variableEliminationCore = new VariableEliminationCore(markovForInference, heuristic, isUnicriterion);
        //What happens when slice <=firstSlice? It is ok for temporalVariable; but ByCriterion?
        if (firstSlice <= slice) {
            if (isUtility) {
                TablePotential posteriorUtility = variableEliminationCore.getUtility();
                posteriorValues.put(temporalVariableSlice, withTheImpossibleOptionsAtZero(
                        posteriorUtility, variableEliminationCore.getProbability()));
            } else {
                if (getPreResolutionEvidence().contains(temporalVariableSlice)) {
                    posteriorValues.put(temporalVariableSlice, withTheImpossibleOptionsAtZero(
                            createDeterministicPotential(temporalVariableSlice),
                            variableEliminationCore.getProbability()));
                } else {
                    posteriorValues.put(temporalVariableSlice, computePosteriorProbability(variableEliminationCore, temporalVariableSlice));
                }
            }
        }
        
    }
    
    
    /**
     * Eliminates the variables corresponding to {@code previousSlice}  from {@code markovToEvaluate}
     *
     * @param markovToEvaluate Markov ProbNet whose variables are to be eliminated
     * @param previousSlice    slice whose probability variables are eliminated
     *
     * @return the Markov ProbNet without the previous slice variables
     */
    private ProbNet removePreviousSlice(ProbNet markovToEvaluate, int previousSlice) {
        return eliminate(markovToEvaluate, variablesOfSlice(markovToEvaluate, previousSlice));
    }

    /**
     * The partial order of the expanded network, computed the first time: each slice asks for it twice, and computing
     * it copies the whole expanded network, which made the evaluation quadratic in the number of slices.
     */
    @Override protected List<List<Variable>> partialOrder() {
        if (partialOrderOf != probNet) {
            partialOrder = super.partialOrder();
            partialOrderOf = probNet;
        }
        return partialOrder;
    }

    /** Eliminates {@code variables} from {@code markov}, and returns the network that remains. */
    private ProbNet eliminate(ProbNet markov, List<Variable> variables) {
        EliminationHeuristic heuristic = heuristicFactory(markov, new ArrayList<>(),
                                                          getPreResolutionEvidence().getVariables(), conditioningVariables, variables);
        return new VariableEliminationCore(markov, heuristic, isUnicriterion).getMarkovDecisionNetwork();
    }

    /**
     * The variables of {@code markov} in time slice {@code slice} but the conditioning decision. A variable with a
     * finding is not among them: its potentials are projected on its finding.
     */
    private List<Variable> variablesOfSlice(ProbNet markov, int slice) {
        return markov.getChanceAndDecisionVariables().stream()
                     .filter(variable -> variable.isTemporal() && variable.getTimeSlice() == slice
                             && !conditioningVariables.contains(variable))
                     .toList();
    }

    /**
     * Backward pass: computes {@code evidenceAhead} from {@code lastSliceWithAFinding} down to slice 0. The factors of
     * slice k-1 come from eliminating the variables of slice k from its probability potentials and the factors of
     * slice k; so the network is built slice by slice also backwards, and only those factors are kept.
     */
    private void computeTheEvidenceAhead() {
        List<TablePotential> ahead = Collections.emptyList();
        for (int slice = lastSliceWithAFinding; slice > 0; slice--) {
            getProgress().checkNotStopped();
            List<TablePotential> potentials = new ArrayList<>(probabilityPotentialBySlice.get(slice));
            potentials.addAll(ahead);
            ProbNet markov = probNet.buildMarkovDecisionNetwork(potentials);
            ahead = eliminate(markov, variablesOfSlice(markov, slice)).getPotentials().stream()
                                                                      .map(TablePotential.class::cast)
                                                                      .toList();
            evidenceAhead.put(slice - 1, ahead);
        }
    }

    /**
     * Adds to {@code markovForInference} copies of the factors of the findings after {@code slice}, if there is any;
     * copies, because the inference may change the potentials it multiplies in place.
     */
    private void addTheEvidenceAhead(ProbNet markovForInference, int slice) {
        for (TablePotential factor : evidenceAhead.getOrDefault(slice, Collections.emptyList())) {
            markovForInference.addPotential(new TablePotential(factor), probNet);
        }
    }
    
    /**
     * Computes the values of every time slice from 0 to {@code numSlices}, after the atemporal utility for utilities,
     * adding the probability potentials of each slice and then eliminating the variables of the previous one. The
     * findings of the slices after the one evaluated come in through {@code evidenceAhead}, computed first by a pass
     * backwards from the last slice with a finding: without them each slice had only the findings up to it. After
     * each slice it notifies the threads waiting on {@code MIDTemporalEvolution.class}, and it stops if the current
     * thread has been interrupted.
     */
    private void evaluate() throws CannotNormalizePotentialException, NonProjectablePotentialException {
        
        // First we evaluate the no temporal part of the network, for that we build a Markov network with atemporal
        // probability potentials.
        //Network containing the probabilistic part of the processed extended network evaluated in slice I
        ProbNet markovToEvaluate = buildAtemporalAndFirstSlice();
        computeTheEvidenceAhead();

        //Evaluate no temporal utilities corresponding to upfront values
        if (isUtility) {
            evaluateAtemporalNetwork(markovToEvaluate);
        }
        
        evaluateSlice(0, markovToEvaluate);
        
        for (int slice = 1; slice <= numSlices; slice++) {
            // Add probabilities of the new slice
            probabilityPotentialBySlice.get(slice).forEach(markovToEvaluate::addPotential);
            evaluateSlice(slice, markovToEvaluate);
            // Delete slice slice-1 part of the network;
            // Remove the probability variables of the previous slice (keeping always atemporal probabilities)
            markovToEvaluate = removePreviousSlice(markovToEvaluate, slice - 1);
            getProgress().checkNotStopped();
            getProgress().advanceTo((double) slice / numSlices);
            // Progress monitor of the window by criterion
            synchronized (MIDTemporalEvolution.class) {
                MIDTemporalEvolution.class.notifyAll();
            }
            if (Thread.currentThread().isInterrupted())
                return;
            // end
        }
    }
    
    
    /**
     * Forces unicriterion analysis, also in the inference options of the copy of the network, whatever the
     * multicriteria type.
     */
    public void forceUnicriterion() {
        this.isUnicriterion = true;
        probNet.getInferenceOptions()
               .getMultiCriteriaOptions()
               .setMulticriteriaType(MulticriteriaOptions.Type.UNICRITERION);
        
    }
    
    /** The first slice in which the network has a variable with the base name of this one. */
    private static int getFirstSlice(Variable temporalVariable, ProbNet probNet) {
        return probNet.getVariables().stream()
                      .filter(variable -> variable.isTemporal()
                              && variable.getBaseName().equals(temporalVariable.getBaseName()))
                      .mapToInt(Variable::getTimeSlice)
                      .min()
                      .orElse(temporalVariable.getTimeSlice());
    }
    
    /**
     * Creates the posterior probability of {@code variableOfInterest} when it is in the pre-resolution evidence: 1 for
     * the state of the finding and 0 for the others, with the conditioning decision added if there is one.
     *
     * @param variableOfInterest {@link Variable} whose temporal evolution is displayed.
     *
     * @return a deterministic {@link TablePotential} with "1" value for the State belonging to pre-resolution evidence.
     */
    private TablePotential createDeterministicPotential(Variable variableOfInterest) throws NonProjectablePotentialException {
        // We have to create a potential for each variable of interest that belongs to the evidence
        
        DeltaPotential deltaPotential = new DeltaPotential(Collections.singletonList(variableOfInterest),
                                                           PotentialRole.CONDITIONAL_PROBABILITY, new State(getPreResolutionEvidence().getFinding(variableOfInterest)
                                                                                                                                      .getState()));
        //It can be induced evidence from parents
        TablePotential probPotential = (deltaPotential.tableProject(new EvidenceCase(), null));
        if (conditioningDecision != null) {
            probPotential = probPotential.addVariable(conditioningDecision);
        }
        return probPotential;
    }

    /**
     * Leaves at zero the values of each option of the conditioning decision under which the evidence is impossible;
     * a value that does not depend on the decision, such as the utility of a slice whose parents are observed or a
     * variable with a finding, did not tell them apart from the possible ones.
     *
     * @param values                   the value of a slice
     * @param probabilityOfTheEvidence the probability of the evidence, up to a constant, for each option of the
     *                                 conditioning decision, or a constant if it does not depend on it
     *
     * @return {@code values}, with the conditioning decision as its last variable if some option is impossible
     */
    private TablePotential withTheImpossibleOptionsAtZero(TablePotential values,
                                                          TablePotential probabilityOfTheEvidence) {
        if (conditioningDecision == null
                || !probabilityOfTheEvidence.getVariables().equals(List.of(conditioningDecision))
                || Arrays.stream(probabilityOfTheEvidence.getValues()).noneMatch(probability -> probability == 0)) {
            return values;
        }
        if (!values.getVariables().contains(conditioningDecision)) {
            values = values.addVariable(conditioningDecision);
        }
        List<Variable> decisionLast = new ArrayList<>(values.getVariables());
        decisionLast.remove(conditioningDecision);
        decisionLast.add(conditioningDecision);
        values = values.reorder(decisionLast);
        int valuesPerOption = values.getValues().length / conditioningDecision.getNumStates();
        for (int option = 0; option < conditioningDecision.getNumStates(); option++) {
            if (probabilityOfTheEvidence.getValues()[option] == 0) {
                Arrays.fill(values.getValues(), option * valuesPerOption, (option + 1) * valuesPerOption, 0);
            }
        }
        return values;
    }
    
    
    /**
     * Reorder variables to get P(TV|D) instead of P(D|TV), and makes each column add up to one. TV is a probability
     * variable and D the conditioning decision.
     * TODO check this code, adapted from {@code VEPropagation}
     *
     * @param variableEliminationCore performs the variable elimination algorithm
     * @param probabilityVariable     variable whose temporal sequence values we want
     *
     * @return P(TV | D)
     */
    private TablePotential computePosteriorProbability(VariableEliminationCore variableEliminationCore, Variable
            probabilityVariable) throws CannotNormalizePotentialException {
        // only one conditioning decision variable
        TablePotential posteriorValue = variableEliminationCore.getProbability();
        //copied from VEPropagation
        if (posteriorValue.getVariables().getFirst() != probabilityVariable) {
            // TODO - Comprobar este código
            List<Variable> orderedVariables = new ArrayList<>(Arrays.asList(probabilityVariable, conditioningDecision));
            posteriorValue = posteriorValue.reorder(orderedVariables);
        }
        //end copied
        normalizeEachColumn(posteriorValue, probabilityVariable.getNumStates());
        return posteriorValue;
    }
    
    
    /**
     * Makes each column, one per option of the conditioning decision, add up to one. A column of zeros, which is
     * an option under which the evidence is impossible, is left as it is.
     */
    private static void normalizeEachColumn(TablePotential potential, int numStates) {
        double[] values = potential.getValues();
        for (int column = 0; column < values.length; column += numStates) {
            double sum = 0;
            for (int state = 0; state < numStates; state++) {
                sum += values[column + state];
            }
            if (sum > 0) {
                for (int state = 0; state < numStates; state++) {
                    values[column + state] /= sum;
                }
            }
        }
    }
    
    /**
     * Returns a copy of {@code utilityPotential} divided by (1 + d)^t, where d is the discount of
     * {@code decisionCriterion} adjusted to the cycle length of the network and t the time slice of
     * {@code temporalUtility}.
     *
     * @param temporalUtility  Variable whose time slice gives the number of cycles discounted
     * @param utilityPotential TablePotential with the values to be discounted
     *
     * @return {@link TablePotential} with the discounted values
     */
    private TablePotential applyDiscount(Variable temporalUtility, TablePotential utilityPotential) {
        
        double discount = CycleLength.getTemporalAdjustedDiscount(probNet.getCycleLength().getUnit(),
                                                                  probNet.getCycleLength()
                                                                         .getValue(), decisionCriterion.getDiscountUnit(),
                                                                  decisionCriterion.getDiscount());
        // Get the discount rate
        double discountRate = 1.0 / (Math.pow((1.0 + discount), temporalUtility.getTimeSlice()));
        TablePotential discountedPotential = new TablePotential(utilityPotential);
        discountedPotential.scale(discountRate);
        return discountedPotential;
    }
    
    /**
     * Returns the criterion whose discount {@link #getTemporalEvolutionWithDiscount()} applies, or {@code null} if
     * none has been set.
     */
    public Criterion getDecisionCriterion() {
        return decisionCriterion;
    }
    
    /**
     * Sets the decision criterion for computing the temporal evolution
     *
     * @param decisionCriterion for computing the discounted values of the temporal evolution
     */
    public void setDecisionCriterion(Criterion decisionCriterion) {
        this.decisionCriterion = decisionCriterion;
    }
    
    
}
