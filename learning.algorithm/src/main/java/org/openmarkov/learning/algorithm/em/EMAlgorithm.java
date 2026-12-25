/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.algorithm.em;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.exception.CannotNormalizePotentialException;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNetOperations;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UncertaintyCarrier;
import org.openmarkov.core.model.network.potential.UniformPotential;
import org.openmarkov.core.model.network.potential.canonical.ICIPotential;
import org.openmarkov.inference.algorithm.huginPropagation.ClusterPropagation.StorageLevel;
import org.openmarkov.inference.algorithm.huginPropagation.HuginPropagation;
import org.openmarkov.learning.core.algorithm.LearningAlgorithm;
import org.openmarkov.learning.core.exception.CasesWithZeroProbabilityException;
import org.openmarkov.learning.core.util.LearningEditMotivation;
import org.openmarkov.learning.core.util.LearningEditProposal;
import org.openmarkov.learning.core.util.ModelNetUse;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.Callable;

/**
 * Implements the Expectation-Maximization (EM) parametric learning algorithm
 * for Bayesian networks with latent (unobserved) variables.
 * <p>
 * The EM algorithm iteratively performs two steps:
 * <ul>
 * <li><b>E-step (Expectation):</b> Calculate expected sufficient statistics
 * given current parameters and observed data, using Hugin propagation</li>
 * <li><b>M-step (Maximization):</b> Update parameters to maximize the
 * expected log-likelihood</li>
 * </ul>
 * <p>
 * Convergence: the loop runs until no probability changes by more than {@link #MAX_CHANGE} in one iteration or
 * {@link #MAX_ITERATIONS} is reached.
 * <p>
 * Starting point: the tables of the network. If after the first iteration the data do not tell apart the states of a
 * variable without values in the database, the tables of its children are changed at random, always in the same way.
 * <p>
 * The canonical models are learned as such; any other relation that is not a table is replaced by the table learned.
 * <p>
 * Only parametric learning is implemented; structural EM ({@code getBestEdit},
 * {@code getNextEdit}) returns null.
 *
 * @author Iñigo
 * @author Manuel Arias
 * @version 0.3.0
 * @see <a href=
 * "https://en.wikipedia.org/wiki/Expectation%E2%80%93maximization_algorithm">EM
 * Algorithm on Wikipedia</a>
 */
public class EMAlgorithm extends LearningAlgorithm {
    
    private static final Logger logger = LogManager.getLogger(EMAlgorithm.class);
    
    private static final double MAX_CHANGE = 0.0001;
    private static final int MAX_ITERATIONS = 100;
    private static final long RANDOM_SEED = 1;
    
    /**
     * Constructs an EM learning algorithm instance.
     *
     * @param probNet      The probabilistic network to learn parameters for
     * @param caseDatabase The database of cases (with possible missing values)
     * @param alpha        Dirichlet prior strength used by the M-step smoothing
     *                     {@code theta = (count + alpha * prior) / (parentCount + alpha)};
     *                     {@code alpha = 0} gives the maximum-likelihood estimate. The prior
     *                     mean is the table each potential holds when learning starts
     *                     (uniform for a node whose potential is uniform).
     */
    public EMAlgorithm(ProbNet probNet, CaseDatabase caseDatabase, Double alpha) {
        super(probNet, caseDatabase, alpha);
        // TODO: support a prior mean other than the tables the network holds when learning starts.
    }
    
    @Override
    public void init(ModelNetUse modelNetUse) {
        // Nothing here
        
    }
    
    /**
     * Refuses a network that gives probability zero to some case: the E-step cannot distribute that case among the
     * values of the unobserved variables.
     */
    @Override
    public void checkInitialNetwork() throws CasesWithZeroProbabilityException, NotEvaluableNetworkException.NotApplicableNetwork,
            ConstraintViolatedException, IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther,
            NonProjectablePotentialException {
        Map<String, Integer> reasons = new TreeMap<>();
        HuginPropagation propagation = new HuginPropagation(probNet);
        for (Map.Entry<List<Integer>, Integer> entry : timesOfEachCase().entrySet()) {
            EvidenceCase evidence = evidenceOf(entry.getKey(), caseDatabase.getVariables(), probNet);
            if (hasProbabilityZero(evidence, propagation)) {
                for (String reason : ImpossibleCases.reasons(probNet, evidence)) {
                    reasons.merge(reason, entry.getValue(), Integer::sum);
                }
            }
        }
        if (!reasons.isEmpty()) {
            throw new CasesWithZeroProbabilityException(reasons);
        }
    }
    
    private boolean hasProbabilityZero(EvidenceCase evidence, HuginPropagation propagation)
            throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException {
        try {
            new JointProbabilityCalculator(evidence, propagation, probNet).call();
            return false;
        } catch (CannotNormalizePotentialException e) {
            return true;
        }
    }
    
    /** Returns the different cases of the database, each one with the number of times that it appears. */
    private Map<List<Integer>, Integer> timesOfEachCase() {
        Map<List<Integer>, Integer> timesOfEachCase = new LinkedHashMap<>();
        for (int[] dataCase : caseDatabase.getCases()) {
            timesOfEachCase.merge(Arrays.stream(dataCase).boxed().toList(), 1, Integer::sum);
        }
        return timesOfEachCase;
    }
    
    /** Returns the findings of a case in {@code probNet}; a value {@code "?"} is not entered as a finding. */
    private static EvidenceCase evidenceOf(List<Integer> dataCase, List<Variable> variables, ProbNet probNet)
            throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther {
        EvidenceCase evidence = new EvidenceCase();
        for (int j = 0; j < dataCase.size(); ++j) {
            Variable variable = variables.get(j);
            String stateName = variable.getStateName(dataCase.get(j));
            if (!stateName.equals("?")) {
                evidence.addFinding(probNet, variable.getName(), stateName);
            }
        }
        return evidence;
    }
    
    /**
     * Returns the motivation for a given edit.
     * <p>
     * <b>Note:</b> This method is not applicable for EM algorithm as structural
     * learning is not currently implemented. EM only performs parametric learning.
     *
     * @param edit The proposed network edit
     *
     * @return null (structural learning not supported)
     */
    @Override
    public LearningEditMotivation getMotivation(PNEdit edit) {
        // This does not make sense for the time being, as structural learning is not
        // implemented for EM
        return null;
    }
    
    /**
     * Learns with EM the conditional probabilities of the network, including the noisy and leak
     * parameters of its ICI potentials, stores them in the network and returns the same network.
     * With an empty database the network is left untouched.
     */
    @Override
    public ProbNet parametricLearning() throws NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException, IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException, CannotNormalizePotentialException {
        List<Variable> variables = caseDatabase.getVariables();
        Map<List<Integer>, Integer> timesOfEachCase = timesOfEachCase();
        
        if (timesOfEachCase.isEmpty()) {
            // No data: there is nothing to learn, so leave the network untouched.
            return probNet;
        }
        
        // Init sigma
        List<TablePotential> potentials = new ArrayList<>();
        Map<ICIPotential, List<TablePotential>> iciSubpotentials = new IdentityHashMap<>();
        Map<ICIPotential, TablePotential> leakyPotentials = new IdentityHashMap<>();
        List<TablePotential> tablesOfOtherRelations = new ArrayList<>();
        ProbNet expandedNet = adaptNetwork(probNet, potentials, iciSubpotentials, leakyPotentials,
                                           tablesOfOtherRelations);
        
        // Keyed by identity: potentials hash the way they compare, and two potentials holding the
        // same numbers must still be told apart as two sets of parameters to learn.
        Map<Potential, TablePotential> expertKnowledge = new IdentityHashMap<>();
        for (TablePotential potential : potentials) {
            expertKnowledge.put(potential, new TablePotential(potential));
        }
        
        double largestChange;
        int iterations = 0;
        
        do {
            Map<Potential, double[]> expectedCountsMap = new IdentityHashMap<>();
            for (TablePotential potential : potentials) {
                expectedCountsMap.put(potential, new double[potential.getValues().length]);
            }
            
            // E-step: compute expected sufficient statistics for each different case. The propagation multiplies the
            // tables when it is built, so each iteration needs a new one.
            HuginPropagation inferenceAlgorithm = new HuginPropagation(expandedNet);
            inferenceAlgorithm.setStorageLevel(StorageLevel.FULL);
            for (Map.Entry<List<Integer>, Integer> entry : timesOfEachCase.entrySet()) {
                checkNotStopped();
                // Compute the joint of every conditional potential once for this case (keyed by
                // its conditioned variable). Calling this once per potential instead would repeat
                // the whole inference O(P) times per potential, i.e. O(P^2) per case.
                Map<Variable, TablePotential> caseJointProbabilities =
                        new JointProbabilityCalculator(evidenceOf(entry.getKey(), variables, expandedNet),
                                                       inferenceAlgorithm, expandedNet).call();
                for (Potential potential : potentials) {
                    double[] expectedCounts = expectedCountsMap.get(potential);
                    double[] jointProbability = caseJointProbabilities.get(potential.getVariable(0)).getValues();
                    for (int i = 0; i < expectedCounts.length; ++i) {
                        expectedCounts[i] += entry.getValue() * jointProbability[i];
                    }
                }
            }
            
            // M-step: update parameters to maximize expected log-likelihood
            largestChange = 0;
            for (TablePotential potential : potentials) {
                Variable childVariable = potential.getVariables().get(0);
                int childNumStates = childVariable.getNumStates();
                double[] theta = potential.getValues();
                double[] p_ijk = expertKnowledge.get(potential).getValues();
                double[] expectedCounts = expectedCountsMap.get(potential);
                double[] expectedCountsParents = new double[expectedCounts.length / childNumStates];
                
                // Marginalize child variable: M[x,u] -> M[u]
                for (int i = 0; i < expectedCounts.length; ++i) {
                    expectedCountsParents[i / childNumStates] += expectedCounts[i];
                }
                
                // Calculate new theta (Madsen 2003)
                for (int i = 0; i < theta.length; ++i) {
                    double denominator = expectedCountsParents[i / childNumStates] + alpha;
                    // A parent configuration never seen in the data (and with no Dirichlet prior,
                    // alpha=0) has denominator 0. There is nothing to estimate for it, so it has the
                    // parameters of the network that learning starts from: dividing 0/0 would write NaN
                    // and the next iteration's inference would then propagate NaN across the whole CPT.
                    double newTheta = denominator == 0.0 ? p_ijk[i]
                            : (expectedCounts[i] + alpha * p_ijk[i]) / denominator;
                    largestChange = Math.max(largestChange, Math.abs(newTheta - theta[i]));
                    theta[i] = newTheta;
                }
            }
            
            ++iterations;
            if (iterations == 1 && tellApartTheStatesOfHiddenVariables(expandedNet, potentials, expectedCountsMap)) {
                largestChange = Double.POSITIVE_INFINITY;
            }
            logger.debug("EM iteration {}: largest change of a probability = {}", iterations, largestChange);
            
        } while (largestChange > MAX_CHANGE && iterations < MAX_ITERATIONS);
        
        logger.info("EM finished after {} iterations (converged={}, largest change of a probability={})",
                    iterations, largestChange <= MAX_CHANGE, largestChange);
        
        iciSubpotentials.forEach(ICIPotential::setNoisyPotentials);
        leakyPotentials.forEach((iciPotential, leakyPotential) ->
                                        iciPotential.setLeakyParameters(leakyPotential.getValues().clone()));
        // The distributions of the uncertain values described the numbers that learning has replaced
        for (TablePotential table : potentials) {
            if (table instanceof UncertaintyCarrier uncertainTable) {
                uncertainTable.setUncertainValues(null);
            }
        }
        // The tables learned for the relations that were not tables exist only in the copy: give them to the network returned
        for (TablePotential table : tablesOfOtherRelations) {
            probNet.getNode(table.getVariable(0)).setPotential(table);
        }
        
        return probNet;
    }
    
    /**
     * Changes at random the tables of the children of each hidden variable whose states are interchangeable, because
     * none of those children depends on it in the expected counts: EM would never tell its states apart. Leaves alone
     * the children that neither have data nor lead to any, and the hidden variables with no other link to the data,
     * because there is nothing to learn about them.
     *
     * @return whether it has changed some table
     */
    private boolean tellApartTheStatesOfHiddenVariables(ProbNet expandedNet, List<TablePotential> potentials,
                                                        Map<Potential, double[]> expectedCountsMap) {
        Set<Node> observedNodes = observedNodes(expandedNet);
        Set<Node> nodesWithData = new HashSet<>(observedNodes);
        observedNodes.forEach(node -> nodesWithData.addAll(ProbNetOperations.getNodeAncestors(node)));
        Set<TablePotential> tablesToChange = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Node hidden : expandedNet.getNodes()) {
            if (observedNodes.contains(hidden) || hidden.getChildren().stream().map(Node::getPotential).anyMatch(
                    potential -> !expectedCountsMap.containsKey(potential) || dependsOn(
                            expectedCountsMap.get(potential), (TablePotential) potential, hidden.getVariable()))) {
                continue;
            }
            for (Node child : hidden.getChildren()) {
                if (nodesWithData.contains(child) && hidden.getNeighbors().stream().anyMatch(
                        other -> other != child && isLinkedToData(other, hidden, observedNodes))) {
                    tablesToChange.add((TablePotential) child.getPotential());
                }
            }
        }
        // Sorted by name, so that the numbers do not depend on the order of the nodes
        Random random = new Random(RANDOM_SEED);
        tablesToChange.stream().sorted(Comparator.comparing(table -> table.getVariable(0).getName()))
                      .forEach(table -> changeAtRandom(table, random));
        return !tablesToChange.isEmpty();
    }
    
    /** Returns the nodes of the variables that have a value in some case. */
    private Set<Node> observedNodes(ProbNet expandedNet) {
        Set<Node> observedNodes = new HashSet<>();
        for (int j = 0; j < caseDatabase.getVariables().size(); ++j) {
            Variable variable = caseDatabase.getVariables().get(j);
            int column = j;
            if (Arrays.stream(caseDatabase.getCases())
                      .anyMatch(dataCase -> !variable.getStateName(dataCase[column]).equals("?"))) {
                observedNodes.add(expandedNet.getNode(variable.getName()));
            }
        }
        return observedNodes;
    }
    
    /** Returns whether some path of links goes from {@code start} to an observed node without passing by {@code avoided}. */
    private static boolean isLinkedToData(Node start, Node avoided, Set<Node> observedNodes) {
        Set<Node> visited = new HashSet<>(Set.of(start, avoided));
        List<Node> pending = new ArrayList<>(List.of(start));
        while (!pending.isEmpty()) {
            Node node = pending.removeLast();
            if (observedNodes.contains(node)) {
                return true;
            }
            node.getNeighbors().stream().filter(visited::add).forEach(pending::add);
        }
        return false;
    }
    
    /**
     * Returns whether the proportions of the states of the first variable of {@code table}, in its expected counts,
     * change with the state of {@code parent}.
     */
    private static boolean dependsOn(double[] expectedCounts, TablePotential table, Variable parent) {
        int numStates = table.getVariable(0).getNumStates();
        int offset = table.getOffsets()[table.getVariables().indexOf(parent)];
        double[] columnSums = new double[expectedCounts.length / numStates];
        for (int i = 0; i < expectedCounts.length; ++i) {
            columnSums[i / numStates] += expectedCounts[i];
        }
        for (int i = 0; i < expectedCounts.length; ++i) {
            int parentState = i / offset % parent.getNumStates();
            for (int j = i - offset; j >= i - parentState * offset; j -= offset) {
                double sumI = columnSums[i / numStates];
                double sumJ = columnSums[j / numStates];
                if (Math.abs(expectedCounts[i] * sumJ - expectedCounts[j] * sumI) > 1e-9 * sumI * sumJ) {
                    return true;
                }
            }
        }
        return false;
    }
    
    /** Multiplies each number of the table by a random one, and makes each column add up to 1 again. */
    private static void changeAtRandom(TablePotential table, Random random) {
        double[] values = table.getValues();
        int numStates = table.getVariable(0).getNumStates();
        for (int column = 0; column < values.length; column += numStates) {
            double sum = 0;
            for (int i = column; i < column + numStates; ++i) {
                values[i] *= 0.1 + random.nextDouble();
                sum += values[i];
            }
            for (int i = column; i < column + numStates; ++i) {
                values[i] /= sum;
            }
        }
    }
    
    /**
     * Returns a copy of the network, sharing its potentials, in which each ICI potential is expanded into one
     * node per noisy table (plus the leaky node, if any), and any other potential that is not a table, such as
     * a uniform one or a tree, is replaced by its table. Fills {@code potentials} with the tables to learn, {@code iciSubpotentials} with the
     * noisy tables of each ICI potential, {@code leakyPotentials} with its leak table, if any, and
     * {@code tablesOfOtherRelations} with the tables that replace other potentials.
     */
    private static ProbNet adaptNetwork(ProbNet probNet, List<TablePotential> potentials,
                                        Map<ICIPotential, List<TablePotential>> iciSubpotentials,
                                        Map<ICIPotential, TablePotential> leakyPotentials,
                                        List<TablePotential> tablesOfOtherRelations)
            throws NonProjectablePotentialException {
        ProbNet expandedNet = probNet.copy();
        for (Potential potential : expandedNet.getPotentials()) {
            if (potential.getPotentialRole() == PotentialRole.CONDITIONAL_PROBABILITY) {
                switch (potential) {
                    case UniformPotential uniformPotential -> {
                        // A UniformPotential is not a TablePotential (sibling types), so it cannot be
                        // copied by casting. Build an explicit table from its variables/role: the
                        // TablePotential constructor initialises it to a uniform distribution
                        // (setUniform()), which is exactly the EM starting point we want.
                        TablePotential newPotential = new TablePotential(uniformPotential.getVariables(),
                                                                         uniformPotential.getPotentialRole());
                        replaceRelation(expandedNet, newPotential, potentials, tablesOfOtherRelations);
                    }
                    case ICIPotential iciPotential -> {
                        List<TablePotential> noisyPotentials = iciPotential.getNoisyPotentials();
                        iciSubpotentials.put(iciPotential, noisyPotentials);
                        potentials.addAll(noisyPotentials);
                        
                        Variable conditioningVariable = potential.getVariable(0);
                        for (TablePotential noisyPotential : noisyPotentials) {
                            Variable zVariable = noisyPotential.getVariable(0);
                            Variable parentVariable = noisyPotential.getVariable(1);
                            expandedNet.addNode(zVariable, NodeType.CHANCE);
                            expandedNet.removeLink(parentVariable, conditioningVariable, true);
                            expandedNet.addLink(parentVariable, zVariable, true);
                            expandedNet.addLink(zVariable, conditioningVariable, true);
                            expandedNet.getNode(zVariable).setPotential(noisyPotential);
                        }
                        TablePotential leakyPotential = iciPotential.getLeakyPotential();
                        if (leakyPotential != null) {
                            leakyPotentials.put(iciPotential, leakyPotential);
                            potentials.add(leakyPotential);
                            Variable leakyVariable = leakyPotential.getVariable(0);
                            expandedNet.addNode(leakyVariable, NodeType.CHANCE);
                            expandedNet.getNode(leakyVariable).setPotential(leakyPotential);
                            expandedNet.addLink(leakyVariable, conditioningVariable, true);
                        }
                        expandedNet.getNode(conditioningVariable).setPotential(iciPotential.getFFunctionPotential());
                    }
                    case TablePotential tablePotential -> potentials.add(tablePotential);
                    default -> replaceRelation(expandedNet, new TablePotential(potential.getVariables(),
                                                       potential.getPotentialRole(), potential.getCPT().getValues()),
                                               potentials, tablesOfOtherRelations);
                }
            }
        }
        return expandedNet;
    }
    
    private static void replaceRelation(ProbNet expandedNet, TablePotential table, List<TablePotential> potentials,
                                        List<TablePotential> tablesOfOtherRelations) {
        potentials.add(table);
        tablesOfOtherRelations.add(table);
        expandedNet.getNode(table.getVariable(0)).setPotential(table);
    }
    
    /**
     * Returns the best structural edit proposal.
     * <p>
     * <b>Not Implemented:</b> EM algorithm currently only supports parametric
     * learning.
     * Structural EM would require implementing this method to propose structure
     * changes.
     *
     * @param onlyAllowedEdits  If true, only return edits that satisfy constraints
     * @param onlyPositiveEdits If true, only return edits with positive score
     *
     * @return null (structural learning not implemented)
     */
    @Override
    public LearningEditProposal getBestEdit(boolean onlyAllowedEdits, boolean onlyPositiveEdits) {
        // TODO: Implement structural EM if needed
        return null;
    }
    
    /**
     * Returns the next best structural edit proposal.
     * <p>
     * <b>Not Implemented:</b> EM algorithm currently only supports parametric
     * learning.
     *
     * @param onlyAllowedEdits  If true, only return edits that satisfy constraints
     * @param onlyPositiveEdits If true, only return edits with positive score
     *
     * @return null (structural learning not implemented)
     */
    @Override
    public LearningEditProposal getNextEdit(boolean onlyAllowedEdits, boolean onlyPositiveEdits) {
        // TODO: Implement structural EM if needed
        return null;
    }
    
    /**
     * Computes, for one case of the database, the joint probability of the variables of each conditional
     * probability potential of the network given the values observed in the case, keyed by the first
     * variable of the potential.
     */
    private static class JointProbabilityCalculator implements Callable<Map<Variable, TablePotential>> {
        private final EvidenceCase caseEvidence;
        private final HuginPropagation inferenceAlgorithm;
        private final ProbNet probNet;
        
        public JointProbabilityCalculator(EvidenceCase caseEvidence, HuginPropagation inferenceAlgorithm,
                                          ProbNet probNet) {
            this.caseEvidence = caseEvidence;
            this.inferenceAlgorithm = inferenceAlgorithm;
            this.probNet = probNet;
        }
        
        @Override
        public Map<Variable, TablePotential> call() throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException, CannotNormalizePotentialException {
            Map<Variable, TablePotential> jointProbabilities = new HashMap<>();
            inferenceAlgorithm.setPostResolutionEvidence(caseEvidence);
            for (Potential potential : probNet.getPotentials()) {
                if (potential.getPotentialRole() == PotentialRole.CONDITIONAL_PROBABILITY) {
                    Variable conditioningVariable = potential.getVariable(0);
                    // getJointProbability returns the joint in the junction-tree cluster's variable
                    // order, which need not match the CPT's [child, parents] order. Realign it so the
                    // M-step (which marginalises the child assuming it is the fastest-varying index)
                    // sums and updates the right cells.
                    TablePotential jointProbability = inferenceAlgorithm.getJointProbability(potential.getVariables())
                                                                        .reorder(potential.getVariables());
                    jointProbabilities.put(conditioningVariable, jointProbability);
                }
            }
            return jointProbabilities;
        }
        
    }
    
}
