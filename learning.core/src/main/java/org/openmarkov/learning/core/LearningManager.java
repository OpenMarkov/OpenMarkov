/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.core;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.PNESupport;
import org.openmarkov.core.exception.*;
import org.openmarkov.core.inference.InferenceProgress;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.PartitionedInterval;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.learning.core.algorithm.LearningAlgorithm;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmManager;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmDescription;
import org.openmarkov.core.model.network.constraint.FixedNodes;
import org.openmarkov.core.model.network.constraint.ModelNetworkConstraint;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.learning.core.exception.EmptyModelNetException;
import org.openmarkov.learning.core.exception.CasesWithZeroProbabilityException;
import org.openmarkov.learning.core.exception.NodesWithoutProbabilityException;
import org.openmarkov.learning.core.exception.StatesNotInModelNetException;
import org.openmarkov.learning.core.exception.UnobservedVariablesException;
import org.openmarkov.learning.core.util.ModelNetUse;

import java.util.*;
import java.util.stream.Stream;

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
    
    /** Name of the state that stands for a missing value of the database. */
    private static final String MISSING_VALUE = "?";
    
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
    
    /** The constraints of the network before those that are only for learning it. */
    private final List<PNConstraint> ownConstraints;
    
    private List<PNConstraint> constraintsAddedToLearn = List.of();
    
    private List<PNConstraint> constraintsRemovedToLearn = List.of();
    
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
     * @throws StatesNotInModelNetException if learning starts from the model network and the database has values that
     *                                      are not states of its variables
     */
    public LearningManager(CaseDatabase caseDatabase, Class<? extends LearningAlgorithm> algorithmName, ProbNet modelNet, ModelNetUse modelNetUse)
            throws EmptyModelNetException, UnobservedVariablesException, NodesWithoutProbabilityException,
            StatesNotInModelNetException {
        this(caseDatabase, LearningAlgorithmManager.info(algorithmName), modelNet, modelNetUse);
    }

    /**
     * Builds the network to be learned by the algorithm described, as
     * {@link #LearningManager(CaseDatabase, Class, ProbNet, ModelNetUse)} does. With no description, the network is not
     * checked against what the algorithm can do, and a model network cannot be used.
     */
    public LearningManager(CaseDatabase caseDatabase, @Nullable LearningAlgorithmDescription<?> algorithm, ProbNet modelNet,
                           ModelNetUse modelNetUse)
            throws EmptyModelNetException, UnobservedVariablesException, NodesWithoutProbabilityException,
            StatesNotInModelNetException {
        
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
        this.ownConstraints = List.copyOf(learnedNet.getConstraints());
        if (modelNetUse != null && modelNetUse.isUseModelNet() && modelNetUse.isStartFromModelNet()) {
            learnedNet.addConstraint(new ModelNetworkConstraint(modelNet, modelNetUse.isLinkAdditionAllowed(),
                                                                modelNetUse.isLinkRemovalAllowed(),
                                                                modelNetUse.isLinkInversionAllowed()));
        }
        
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
     * Sets the learning algorithm, initializes it with the model network use given to the constructor and checks that
     * it can learn from the initial network.
     *
     * @throws CasesWithZeroProbabilityException if {@link LearningAlgorithm#checkInitialNetwork} refuses the network
     */
    public void init(LearningAlgorithm learningAlgorithm)
            throws CasesWithZeroProbabilityException, NotEvaluableNetworkException.NotApplicableNetwork,
            ConstraintViolatedException, IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther,
            NonProjectablePotentialException {
        
        this.learningAlgorithm = learningAlgorithm;
        learningAlgorithm.init(modelNetUse);
        List<PNConstraint> constraints = learnedNet.getConstraints();
        this.constraintsAddedToLearn = constraints.stream().filter(each -> !ownConstraints.contains(each)).toList();
        this.constraintsRemovedToLearn = ownConstraints.stream().filter(each -> !constraints.contains(each)).toList();
        learningAlgorithm.checkInitialNetwork();
    }
    
    /** Refuses to add nodes to the learned network and to remove them from it until {@link #endLearning()}. */
    public void keepItsNodes() {
        FixedNodes fixedNodes = new FixedNodes();
        learnedNet.addConstraint(fixedNodes);
        this.constraintsAddedToLearn =
                Stream.concat(constraintsAddedToLearn.stream(), Stream.of(fixedNodes)).toList();
    }
    
    /**
     * Leaves the learned network to the user: the algorithm no longer follows its edits, and its constraints are again
     * those it would have without having been learned. Undoing the edits of the learning does not bring the others back.
     */
    public void endLearning() {
        learningAlgorithm.stopListening();
        learnedNet.getPNESupport().changeOutsideTheHistory(() -> {
            learnedNet.removeConstraints(constraintsAddedToLearn);
            constraintsRemovedToLearn.forEach(learnedNet::addConstraint);
        });
    }
    
    /** Main method to launch the learning process, which then ends (see {@link #endLearning()}). */
    public void learn() throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException, CannotNormalizePotentialException, NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
        try {
            learningAlgorithm.run(modelNetUse);
        } finally {
            endLearning();
        }
    }
    
    /**
     * Goes on learning from the network as it is, as the «Finish» button of the interactive learning does, and ends
     * the learning (see {@link #endLearning()}), unless it fails.
     */
    public void learnFromTheCurrentState() throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException, CannotNormalizePotentialException, NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
        learningAlgorithm.runFromTheCurrentState();
        endLearning();
    }
    
    /** A step of the learning, such as completing a phase. */
    @FunctionalInterface
    public interface Step<T> {
        T run() throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException, CannotNormalizePotentialException, NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException;
    }
    
    /**
     * Runs a step that can be stopped. If {@code progress} is asked to stop, the network and the algorithm go back to
     * where they were before the step. The network must have undo enabled.
     *
     * @throws InferenceStoppedException if the step has been stopped
     */
    public <T> T runOrGoBack(InferenceProgress progress, Step<T> step) throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException, CannotNormalizePotentialException, NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
        PNESupport edits = learnedNet.getPNESupport();
        edits.openNewSubEditHistory();
        learningAlgorithm.setProgress(progress);
        Runnable goBack = learningAlgorithm.rememberState();
        boolean stopped = false;
        try {
            return step.run();
        } catch (InferenceStoppedException e) {
            stopped = true;
            throw e;
        } finally {
            // The algorithm also computes when an edit is undone, and that must not be stopped
            learningAlgorithm.setProgress(new InferenceProgress());
            if (stopped) {
                while (edits.getCanUndo()) {
                    edits.undo();
                }
                edits.cancelLastSubEditHistory();
                goBack.run();
            } else {
                edits.closeSubEditHistoryKeepingItsEdits();
            }
        }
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
     * network, it is a copy of it, with its own variables and potentials, plus a chance node for each database
     * variable it lacks; the database is then adapted to the variables of that copy.
     *
     * @param algorithm      the learning algorithm
     * @param database       the case database
     * @param modelNetUse    use of the model net selected by the user.
     * @param modelNet       the model network
     *
     * @throws UnobservedVariablesException if the algorithm does not support unobserved variables and the model
     *                                      network has variables that are not in the database
     * @throws StatesNotInModelNetException if learning starts from the model network and the database has values that
     *                                      are not states of its variables
     *
     * @return the network to be learned
     */
    private ProbNet applyModelNet(@Nullable LearningAlgorithmDescription<?> algorithm, CaseDatabase database,
                                  ProbNet modelNet, ModelNetUse modelNetUse)
            throws UnobservedVariablesException, StatesNotInModelNetException {
        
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
            probNet = modelNet.deepCopy();
            
            // If the database includes variables that are not in the model net, add them
            for (Variable databaseVariable : database.getVariables()) {
                if (!probNet.containsVariable(databaseVariable.getName())) {
                    probNet.addNode(databaseVariable, NodeType.CHANCE);
                }
            }
            
            adaptDatabaseToNetwork(database, probNet, algorithm.supportsUnobservedVariables());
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
     * Replaces each variable of the case database with the variable of the same name of the network to be learned, and
     * renumbers the states of the cases to follow the order of that variable. If a variable has missing values, its
     * last state is {@code "?"}: only in the database when {@code supportsUnobservedVariables}, and otherwise also in
     * the network, as when learning without a model network.
     *
     * @throws StatesNotInModelNetException if some case has a value that is not a state of the network
     */
    private static void adaptDatabaseToNetwork(CaseDatabase database, ProbNet probNet,
                                               boolean supportsUnobservedVariables) throws StatesNotInModelNetException {
        refuseUnknownStates(database, probNet);
        for (int column = 0; column < database.getVariables().size(); column++) {
            Variable databaseVariable = database.getVariables().get(column);
            Node node = probNet.getNode(databaseVariable.getName());
            Variable variable = node.getVariable();
            if (databaseVariable.containsState(MISSING_VALUE) && !variable.containsState(MISSING_VALUE)) {
                variable = withMissingValue(node, supportsUnobservedVariables);
            }
            for (int i = 0; i < database.getNumCases(); i++) {
                String stateName = databaseVariable.getStateName(database.getState(i, column));
                database.setState(i, column, variable.getStateIndex(stateName));
            }
            database.setVariable(column, variable);
        }
    }
    
    /** Refuses a database with values, other than the missing one, that are not states of the network. */
    private static void refuseUnknownStates(CaseDatabase database, ProbNet probNet) throws StatesNotInModelNetException {
        Map<Variable, Set<String>> unknownStates = new LinkedHashMap<>();
        for (int column = 0; column < database.getVariables().size(); column++) {
            Variable databaseVariable = database.getVariables().get(column);
            Variable variable = probNet.getVariable(databaseVariable.getName());
            for (int i = 0; i < database.getNumCases(); i++) {
                String stateName = databaseVariable.getStateName(database.getState(i, column));
                if (!stateName.equals(MISSING_VALUE) && !variable.containsState(stateName)) {
                    unknownStates.computeIfAbsent(variable, unknown -> new TreeSet<>()).add(stateName);
                }
            }
        }
        if (!unknownStates.isEmpty()) {
            throw new StatesNotInModelNetException(unknownStates);
        }
    }
    
    /**
     * Returns the variable of {@code node} with one more state, {@code "?"}, after the others: a copy if
     * {@code onlyInTheDatabase}; otherwise the variable itself, in which case the node and its children lose their
     * probabilities.
     */
    private static Variable withMissingValue(Node node, boolean onlyInTheDatabase) {
        Variable variable = node.getVariable();
        State[] states = Arrays.copyOf(variable.getStates(), variable.getNumStates() + 1);
        states[states.length - 1] = new State(MISSING_VALUE);
        if (onlyInTheDatabase) {
            Variable databaseVariable = new Variable(variable);
            databaseVariable.setStates(states);
            return databaseVariable;
        }
        // replaceStates gives a discretized variable the default intervals
        PartitionedInterval intervals = variable.getPartitionedInterval();
        variable.replaceStates(node, states);
        variable.setPartitionedInterval(intervals);
        return variable;
    }
    
}
