/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.algorithm.huginPropagation;

import org.openmarkov.core.exception.*;
import org.openmarkov.core.inference.InferenceAlgorithm;
import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
import org.openmarkov.core.inference.tasks.Propagation;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.EvidencePotentials;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.inference.heuristic.rollout.RolloutElimination;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * Propagation by clustering in a Bayesian network: it builds a {@link ClusterForest} from the network, introduces the
 * evidence in its clusters and propagates it to obtain the posterior probability of each variable, or the joint
 * probability of variables that share a cluster. Subclasses choose the kind of forest.
 * <p>
 * The evidence must be set before the first result is asked for: later evidence is added to the findings already in
 * the clusters, and the messages stored by the earlier propagation are reused.
 *
 * @author Manuel Arias
 * @author fjdiez
 * @version 1.0
 * @since OpenMarkov 1.0
 */
public abstract class ClusterPropagation extends InferenceAlgorithm implements Propagation {
    // Attributes
    protected ClusterForest clusterForest;
    /**
     * Indicates next node to eliminate when compiling the net.
     */
    protected EliminationHeuristic heuristic;
    protected boolean netCompiled;
    protected boolean isEvidencePropagated;
    protected EvidenceCase evidence = new EvidenceCase();
    /**
     * Indicates the amount of intermediate results stored by the propagation
     * algorithm
     */
    protected StorageLevel storageLevel = StorageLevel.MEDIUM;
    private EvidenceCase postResolutionEvidence = new EvidenceCase();
    
    /**
     * Prepares the propagation on a copy of {@code probNet}; the cluster forest is built when the evidence is set or
     * the first result is asked for.
     *
     * @throws NotEvaluableNetworkException.NotApplicableNetwork if the algorithm cannot evaluate networks of this type
     * @throws ConstraintViolatedException if the network breaks its own constraints or those the algorithm adds
     */
    public ClusterPropagation(ProbNet probNet) throws NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
        super(probNet);
        this.probNet = probNet.copy();
        this.pNESupport = probNet.getPNESupport();
        netCompiled = false;
        isEvidencePropagated = false;
    }
    
    /**
     * Projects the potentials of {@code network} on {@code evidence} and builds the Markov decision network of the
     * projections, leaving out the constant ones that change nothing: utilities equal to 0 and probabilities equal
     * to 1.
     */
    public static ProbNet projectTablesAndBuildMarkovDecisionNetwork(ProbNet network, EvidenceCase evidence)
            throws NonProjectablePotentialException {
        List<TablePotential> returnedProjectedPotentials = network.tableProjectPotentials(evidence);
        List<TablePotential> projectedPotentials = new ArrayList<>();
        
        for (TablePotential potential : returnedProjectedPotentials) {
            
            if (!potential.getVariables().isEmpty()) {
                projectedPotentials.add(potential);
            } else if (potential.isAdditive()) {
                // It is a utility potential
                if (potential.getValues()[0] != 0) {
                    projectedPotentials.add(potential);
                }
            } else {
                // It is a probability potential
                if (potential.getValues()[0] != 1) {
                    projectedPotentials.add(potential);
                }
            }
            
        }

        return network.buildMarkovDecisionNetwork(projectedPotentials);
    }
    
    public EvidenceCase getPostResolutionEvidence() {
        return postResolutionEvidence;
    }
    
    // Methods
    
    @Override
    public void setPostResolutionEvidence(EvidenceCase postResolutionEvidence) throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException {
        this.postResolutionEvidence = postResolutionEvidence;
            updateEvidence();
    }
    
    
    /**
     * Creates a ClusterForest given a Markov network and a query (a set of
     * nodes of interest), eliminating the variables in the order {@code heuristic} gives.
     */
    protected abstract ClusterForest createForest(ProbNet markovNet, EliminationHeuristic heuristic,
                                                  List<Node> queryNodes)
    ;
    
    /**
     * Creates a {@code ClusterForest} given a Markov network, eliminating its variables in the order
     * {@code heuristic} gives.
     */
    protected abstract ClusterForest createForest(ProbNet markovNet, EliminationHeuristic heuristic);
    
    public static boolean isEvaluable(ProbNet probNet) {
        return probNet.getNetworkType().equals(BayesianNetworkType.getUniqueInstance());
    }
    
    /** Always throws {@link UnsupportedOperationException}. */
    public static TablePotential getGlobalUtility() {
        throw new UnsupportedOperationException(
                "getGlobalUtility not implemented for ClusterPropagation");
    }
    
    @Override
    public HashMap<Variable, TablePotential> getPosteriorValues() throws CannotNormalizePotentialException, NonProjectablePotentialException {
        return getPosteriorValues(probNet.getVariables());
    }
    
    /**
     * Returns the posterior probability of each of the {@code variablesOfInterest}, compiling the network and
     * propagating the evidence first if needed. A variable with a finding gets a potential that gives probability 1
     * to the state of the finding.
     *
     * @return a potential for each variable of interest, keyed by the variable
     */
    public HashMap<Variable, TablePotential> getPosteriorValues(List<Variable> variablesOfInterest) throws NonProjectablePotentialException, CannotNormalizePotentialException {
        // to be returned
        HashMap<Variable, TablePotential> individualProbabilities = new HashMap<>();
        
        if (!netCompiled) {
            compilePriorPotentials();
        }
        if (!isEvidencePropagated) {
            // propagates evidence
            propagateProbabilities();
        }
        // gets the posterior probability of each variable
        List<Variable> variablesNoEvidence = new ArrayList<>(variablesOfInterest);
        variablesNoEvidence.removeAll(evidence.getVariables());
        for (Variable variable : variablesOfInterest) {
            ClusterOfVariables cluster = clusterForest.getCluster(variable);
            List<Variable> variablesToKeep = new ArrayList<>(1);
            variablesToKeep.add(variable);
            individualProbabilities.put(variable, DiscretePotentialOperations
                    .marginalize(cluster.getPosteriorPotential(storageLevel), variablesToKeep));
        }
        // Normalize potentials in individualProbabilities
        for (Variable variable : variablesNoEvidence) {
            individualProbabilities
                    .put(variable, DiscretePotentialOperations.normalize(individualProbabilities.get(variable)));
        }
        return EvidencePotentials.addEvidencePotentials(individualProbabilities, variablesOfInterest, evidence);
    }
    
    @Override
    public void setPreResolutionEvidence(EvidenceCase preResolutionEvidence) throws IncompatibleEvidenceException, NonProjectablePotentialException {
        super.setPreResolutionEvidence(preResolutionEvidence);
        updateEvidence();
    }
    
    /**
     * Returns the normalized joint probability of {@code variables}, compiling the network and propagating the
     * evidence first if needed. The variables must all be in one cluster.
     */
    public TablePotential getJointProbability(List<Variable> variables) throws NonProjectablePotentialException, CannotNormalizePotentialException {
        if (!netCompiled) {
            compilePriorPotentials();
        }
        if (!isEvidencePropagated) {
            propagateProbabilities();
        }
        ClusterOfVariables queryCluster = getQueryCluster(clusterForest, variables);
        TablePotential jointProbability = DiscretePotentialOperations
                .marginalize(queryCluster.getPosteriorPotential(storageLevel), variables);
        // TODO Investigate why at this point the potential's role is CONDITIONAL PROBABILITY
        jointProbability.setPotentialRole(PotentialRole.JOINT_PROBABILITY);
        jointProbability = DiscretePotentialOperations.normalize(jointProbability);
        return jointProbability;
    }
    
    /**
     * Returns the first cluster of {@code clusterForest} that contains all the {@code queryVariables}, or
     * {@code null} if none does.
     */
    protected static ClusterOfVariables getQueryCluster(ClusterForest clusterForest, List<Variable> queryVariables) {
        // Brute force algorithm
        int numQueryVariables = queryVariables.size();
        for (ClusterOfVariables cluster : clusterForest.getNodes()) {
            List<Variable> clusterVariables = cluster.getVariables();
            if ((clusterVariables.size() >= numQueryVariables) && (clusterVariables.containsAll(queryVariables))) {
                return cluster;
            }
        }
        return null;
    }
    
    private void updateEvidence() throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException {
        evidence = joinPreAndPostResolutionEvidence();
        
        if (!netCompiled) {
            compilePriorPotentials();
        }
        introduceEvidence(evidence);
        isEvidencePropagated = false;
    }
    
    private void propagateProbabilities() {
        for (ClusterOfVariables cluster : clusterForest.getRootClusters()) {
            // collects the evidence and assigns the resulting potential
            // as the posterior potential of this root cluster
            TablePotential collectedEvidence = cluster.collectEvidence(storageLevel);
            cluster.setPosteriorPotential(collectedEvidence);
            cluster.distributeEvidence(storageLevel);
        }
        isEvidencePropagated = true;
    }
    
    private EvidenceCase joinPreAndPostResolutionEvidence() throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther {
        EvidenceCase evidence = new EvidenceCase(getPreResolutionEvidence());
        evidence.addFindings(getPostResolutionEvidence().getFindings());
        return evidence;
    }
    
    /**
     * Adds to the cluster of the variable of each finding a potential that gives probability 1 to the state of the
     * finding, keeping the evidence potentials already in the clusters. A finding whose variable has no cluster is
     * ignored.
     */
    private void introduceEvidence(EvidenceCase evidenceCase) {
        // gets the evidence in an ArrayList<Potential>
        List<Finding> findings = null;
        if (evidenceCase != null) {
            findings = evidenceCase.getFindings();
        }
        if ((findings != null) && (!findings.isEmpty())) {
            ArrayList<TablePotential> evidencePotentials = new ArrayList<TablePotential>();
            for (Finding finding : findings) {
                // Role = JOIN_PROBABILITY only for Bayesian Networks
                evidencePotentials.add(finding.getVariable().deltaTablePotential(finding.getState()));
            }
            // inserts the evidence
            for (TablePotential potential : evidencePotentials) {
                // each potential has only one variable in the 0 position
                Variable variable = potential.getVariables().get(0);
                // selects a cluster containing the variable
                ClusterOfVariables cluster = clusterForest.getCluster(variable);
                if (cluster == null) {
                    // Variable has no cluster — it has no potential in the compiled network
                    // (e.g. it is absent from the Markov network after projection).
                    // Skip this evidence finding; inference proceeds on the remaining variables.
                    continue;
                }
                cluster.addEvidencePotential(potential);
            }
        }
    }
    
    public StorageLevel getStorageLevel() {
        return storageLevel;
    }
    
    public void setStorageLevel(StorageLevel storageLevel) {
        this.storageLevel = storageLevel;
    }
    
    /**
     * Creates a {@code ClusterForest}, with no evidence, from the potentials of the network projected without
     * evidence, and multiplies the prior potentials of each cluster.
     */
    public void compilePriorPotentials() throws NonProjectablePotentialException {
        //            ProbNet markovNet = probNet.getMarkovDecisionNetwork();
        // TODO -FIX!!!
        ProbNet markovNet = projectTablesAndBuildMarkovDecisionNetwork(probNet, null);
        heuristic = heuristicFactory(markovNet);
        clusterForest = createForest(markovNet, heuristic);
        // Multiply prior potentials in each clique to form one prior potential
        for (ClusterOfVariables rootCluster : clusterForest.getRootClusters()) {
            rootCluster.compilePriorPotentials();
        }
        netCompiled = true;
    }
    
    /**
     * Creates a {@link RolloutElimination} heuristic that eliminates the chance and decision variables of
     * {@code markovNetwork}.
     */
    private static EliminationHeuristic heuristicFactory(ProbNet markovNetwork) {
        List<List<Variable>> variables = new ArrayList<>();
        variables.add(markovNetwork.getChanceAndDecisionVariables());
        return new RolloutElimination(markovNetwork, variables);
    }
    
    public String toString() {
        return this.getClass()
                   .getSimpleName() + "\n" + "Storage level: " + storageLevel + "\n" + (netCompiled ? "Net compiled." : "Net not compiled.");
    }
    
    /**
     * Indicates the amount of intermediate results stored by the propagation
     * algorithm
     */
    public enum StorageLevel {
        NO_STORAGE, // No storage
        MEDIUM, // Medium storage = up going messages
        FULL // Maximum storage = up going messages and posterior potentials.
    }
}
