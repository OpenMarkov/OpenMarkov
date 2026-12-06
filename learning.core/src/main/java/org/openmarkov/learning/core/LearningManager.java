/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.core;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.exception.*;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.learning.core.algorithm.LearningAlgorithm;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmManager;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmDescription;
import org.openmarkov.core.model.network.constraint.ModelNetworkConstraint;
import org.openmarkov.learning.core.exception.EmptyModelNetException;
import org.openmarkov.learning.core.exception.NodesWithoutProbabilityException;
import org.openmarkov.learning.core.exception.UnobservedVariablesException;
import org.openmarkov.learning.core.util.ModelNetUse;

import java.util.*;

/**
 * Entry point of learning: builds the network to be learned from a case database (and, if asked, a model
 * network) and runs a learning algorithm on it.
 *
 * @author joliva
 * @author manuel
 * @author fjdiez
 * @version 1.0
 */
public class LearningManager {
    
    /**
     * Learning algorithm
     */
    private LearningAlgorithm learningAlgorithm = null;
    
    /**
     * ProbNet to learn.
     */
    private final ProbNet learnedNet;
    
    /**
     * Structure that specifies use of model net
     */
    private final ModelNetUse modelNetUse;
    
    /**
     * Case database
     */
    private final CaseDatabase caseDatabase;
    
    // Constructor
    
    /**
     * Builds the network to be learned. If {@code modelNetUse} asks to use the model network, the network is built
     * from {@code modelNet}; otherwise (also when {@code modelNetUse} is {@code null}) it has one chance node per
     * variable of the database and no links.
     *
     * @param caseDatabase  the case database to learn from
     * @param algorithmName the class of the algorithm selected by the user
     * @param modelNet      network from which to take the nodes and links
     * @param modelNetUse   how to use the model network: node positions, initial links, and which link changes are
     *                      allowed
     *
     * @throws EmptyModelNetException if {@code modelNetUse} asks to use the model network and {@code modelNet} is
     *                                {@code null}
     * @throws UnobservedVariablesException if the algorithm does not support unobserved variables and the model
     *                                      network has variables that are not in the database
     * @throws NodesWithoutProbabilityException if the algorithm does not learn links and a node has no table
     */
    public LearningManager(CaseDatabase caseDatabase, Class<? extends LearningAlgorithm> algorithmName, ProbNet modelNet, ModelNetUse modelNetUse)
            throws EmptyModelNetException, UnobservedVariablesException, NodesWithoutProbabilityException {
        this(caseDatabase, LearningAlgorithmManager.info(algorithmName), modelNet, modelNetUse);
    }

    /**
     * Builds the network to be learned by the algorithm described, as
     * {@link #LearningManager(CaseDatabase, Class, ProbNet, ModelNetUse)} does. With no description, the network is not
     * checked against what the algorithm can do, and a model network cannot be used.
     */
    public LearningManager(CaseDatabase caseDatabase, @Nullable LearningAlgorithmDescription<?> algorithm, ProbNet modelNet,
                           ModelNetUse modelNetUse)
            throws EmptyModelNetException, UnobservedVariablesException, NodesWithoutProbabilityException {
        
        this.caseDatabase = caseDatabase;
        /* Check ModelNet is not null */
        if (modelNetUse != null && modelNetUse.isUseModelNet()) {
            if (modelNet == null) {
                throw new EmptyModelNetException();
            }
            this.learnedNet = applyModelNet(algorithm, caseDatabase, modelNet,                                            modelNetUse);
        } else {
            this.learnedNet = new ProbNet();
            for (Variable variable : caseDatabase.getVariables()) {
                learnedNet.addNode(variable, NodeType.CHANCE);
            }
        }
        checkEachNodeHasATable(algorithm, learnedNet);
        
        this.modelNetUse = modelNetUse;
    }
    
    /** Refuses an algorithm that does not learn links when a node of the network it starts from has no table. */
    private static void checkEachNodeHasATable(@Nullable LearningAlgorithmDescription<?> algorithm, ProbNet probNet)
            throws NodesWithoutProbabilityException {
        if (algorithm == null || algorithm.learnsStructure()) {
            return;
        }
        List<Node> nodesWithoutTable = probNet.getNodes().stream().filter(node -> node.getNumPotentials() == 0).toList();
        if (!nodesWithoutTable.isEmpty()) {
            throw new NodesWithoutProbabilityException(algorithm, nodesWithoutTable);
        }
    }
    
    /**
     * Sets the learning algorithm and initializes it with the model network use given to the constructor.
     */
    public void init(LearningAlgorithm learningAlgorithm) {
        
        this.learningAlgorithm = learningAlgorithm;
        learningAlgorithm.init(modelNetUse);
    }
    
    /**
     * Main method to launch the learning process.
     */
    public void learn() throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException, CannotNormalizePotentialException, NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
        learningAlgorithm.run(modelNetUse);
    }
    
    /**
     * Goes on learning from the network as it is, as the «Finish» button of the interactive learning does.
     */
    public void learnFromTheCurrentState() throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException, CannotNormalizePotentialException, NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
        learningAlgorithm.runFromTheCurrentState();
    }
    
    /**
     * Returns learned net
     *
     * @return {@code ProbNet} containing learned net
     */
    public ProbNet getLearnedNet() {
        
        return this.learnedNet;
    }
    
    /**
     * Returns the learningAlgorithm.
     *
     * @return the learningAlgorithm.
     */
    public LearningAlgorithm getLearningAlgorithm() {
        
        return learningAlgorithm;
    }
    
    /**
     * Applies the edit passed to the learnedNet and updates parameters
     *
     * @param edit the edit to apply
     *
     * @throws DoEditException if the edit cannot be executed
     */
    public void applyEdit(PNEdit edit)
            throws DoEditException, NonProjectablePotentialException, NotEvaluableNetworkException.NotApplicableNetwork, IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, CannotNormalizePotentialException, ConstraintViolatedException {
        edit.executeEdit();
        learningAlgorithm.parametricLearning();
    }

    /**
     * Runs parametric learning on the current learned network structure.
     * Useful after interactive learning to ensure all nodes have potentials.
     */
    public ProbNet runParametricLearning() throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException, CannotNormalizePotentialException, NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
        return learningAlgorithm.parametricLearning();
    }
    
    /**
     * Builds the network to be learned from the model network. If node positions are to be used, it has one chance
     * node per variable of the database, placed where the model network places it. If learning starts from the model
     * network, it is a copy of it plus a chance node for each database variable it lacks, with a
     * {@link ModelNetworkConstraint} that limits the link changes; the database is then adapted to the variables of
     * the model network.
     *
     * @param algorithm      the learning algorithm
     * @param database       the case database
     * @param modelNetUse    use of the model net selected by the user.
     * @param modelNet       the model network
     *
     * @throws UnobservedVariablesException if the algorithm does not support unobserved variables and the model
     *                                      network has variables that are not in the database
     *
     * @return the network to be learned
     */
    private ProbNet applyModelNet(@Nullable LearningAlgorithmDescription<?> algorithm, CaseDatabase database,
                                  ProbNet modelNet, ModelNetUse modelNetUse) throws UnobservedVariablesException {
        
        ProbNet probNet = null;
        List<Variable> missingVariables = getMissingVariables(database.getVariables(), modelNet.getVariables());
        if (algorithm == null) {
            throw new IllegalArgumentException("A model network can only be used with a registered learning algorithm");
        }
        if (!algorithm.supportsUnobservedVariables() && !missingVariables.isEmpty()) {
            // missingVariables is already the model-net variables absent from the database,
            // computed by name (Variable has no equals, so a removeAll here would compare by
            // identity and, with distinct instances, remove nothing and report every variable).
            throw new UnobservedVariablesException(algorithm, missingVariables);
        }
        
        if (modelNetUse.isUseNodePositions()) {
            probNet = new ProbNet();
            for (Variable variable : database.getVariables()) {
                probNet.addNode(variable, NodeType.CHANCE);
            }
            copyNodePositionsFromModelNet(modelNet, probNet);
        }
        if (modelNetUse.isStartFromModelNet()) {
            probNet = modelNet.copy();
            
            // If the database includes variables that are not in the model net, add them
            for (Variable databaseVariable : database.getVariables()) {
                if (!probNet.containsVariable(databaseVariable.getName())) {
                    probNet.addNode(databaseVariable, NodeType.CHANCE);
                }
            }
            
            // ModelNetworkConstraint
            probNet.addConstraint(new ModelNetworkConstraint(modelNet, modelNetUse.isLinkAdditionAllowed(), modelNetUse.isLinkRemovalAllowed(), modelNetUse.isLinkInversionAllowed()));
            adaptDatabaseToModelNet(database, modelNet);
        }
        
        return probNet;
    }
    
    /**
     * Identifies and returns the list of variables that are present in the model network
     * but missing from the database.
     *
     * @param databaseVariables List of variables present in the database
     * @param modelNetVariables List of variables in the model network
     *
     * @return A list of variables that are in the model network but not in the database
     */
    private static List<Variable> getMissingVariables(List<Variable> databaseVariables, List<Variable> modelNetVariables) {
        
        List<Variable> missingVariables = new ArrayList<>(modelNetVariables);
        for (Variable databaseVariable : databaseVariables) {
            int i = 0;
            boolean found = false;
            while (i < missingVariables.size() && !found) {
                if (missingVariables.get(i).getName().equals(databaseVariable.getName())) {
                    found = true;
                    missingVariables.remove(i);
                }
                ++i;
            }
        }
        return missingVariables;
    }
    
    /**
     * Instantiates a learning algorithm using the learned network and the case database.
     *
     * @param algorithmClass the class of the algorithm to instantiate
     * @return the instantiated learning algorithm
     */
    public LearningAlgorithm instantiate(Class<? extends LearningAlgorithm> algorithmClass) {
        try {
            return LearningAlgorithmManager.INSTANCE.instantiateByClass(algorithmClass, List.of(this.learnedNet, this.caseDatabase));
        } catch (InvalidArgumentException e) {
            throw new UnreachableException(e);
        }
    }
    
    
    /**
     * Copies the position of each node of {@code modelNet} to the node of {@code learntNet} that has the same name.
     *
     * @param modelNet - the modelNet to copy the node positions from
     */
    private static void copyNodePositionsFromModelNet(ProbNet modelNet, ProbNet learntNet) {
        
        Node learntNetNode;
        
        /* Take the positions of the nodes */
        if (modelNet != null) {
            for (Node modelNetNode : modelNet.getNodes()) {
                learntNetNode = learntNet.getNode(modelNetNode.getVariable().getName());
                if (learntNetNode != null) {
                    double x = modelNetNode.getCoordinateX();
                    double y = modelNetNode.getCoordinateY();
                    learntNetNode.setCoordinateX(x);
                    learntNetNode.setCoordinateY(y);
                }
            }
        }
    }
    
    /**
     * Replaces each variable of the case database with the model network variable of the same name and, unless one
     * of the two is discretized, renumbers the states of the cases to follow the order of the model network variable.
     *
     * @param database the case database to adapt
     * @param modelNet the model network providing variable definitions
     */
    private void adaptDatabaseToModelNet(CaseDatabase database, ProbNet modelNet) {
        
        for (Variable modelNetVariable : modelNet.getVariables()) {
            Variable caseDatabaseVariable = database.getVariable(modelNetVariable.getName());
            if (caseDatabaseVariable != null) {
                int variableIndex = database.getVariables().indexOf(caseDatabaseVariable);
                /* Check whether the variables are discretized or not before
                 * copying the states order. If both are discretized, they
                 * have to share the same intervals.
                 */
                if (caseDatabaseVariable.getVariableType() != VariableType.DISCRETIZED
                        && modelNetVariable.getVariableType() != VariableType.DISCRETIZED) {
                    updateCases(variableIndex, caseDatabaseVariable, modelNetVariable);
                }
                database.setVariable(variableIndex, modelNetVariable);
            }
        }
    }
    
    /**
     * Updates the cases in the case database for a specific variable by mapping the states
     * from the original variable to the states of the same name in the model network variable. A case whose state
     * has no namesake in the model network variable keeps its old index.
     *
     * @param variableIndex    index of the variable in the case database
     * @param originalVariable the original variable whose states are to be mapped
     * @param modelNetVariable the model network variable to which the states are mapped
     */
    private void updateCases(int variableIndex, Variable originalVariable, Variable modelNetVariable) {
        
        State state;
        
        for (int j = 0; j < caseDatabase.getNumCases(); j++) {
            state = originalVariable.getStates()[caseDatabase.getState(j, variableIndex)];
            int stateIndex = modelNetVariable.getStateIndex(state.getName());
            if (stateIndex == -1) continue;
            caseDatabase.setState(j, variableIndex, stateIndex);
        }
    }
    
}
