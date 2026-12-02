/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.core;

import org.openmarkov.core.model.decisiontree.DecisionModelEvaluation;
import org.openmarkov.core.model.decisiontree.DecisionTreeBranch;
import org.openmarkov.core.model.decisiontree.DecisionTreeNode;
import org.openmarkov.core.model.decisiontree.ProbAndCEP;
import org.openmarkov.core.model.decisiontree.ProbAndUtilityAndStrategy;
import org.openmarkov.core.exception.*;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.GTablePotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.StrategyTree;
import org.openmarkov.core.model.network.potential.SumPotential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.DecisionTreeComputation;

import java.util.ArrayList;
import java.util.List;

/**
 * Evaluation of a decision analysis network by its expansion as a decision tree, done in the constructor. Each level
 * branches on a variable observed from the beginning (on a chance variable without a finding, when the network has
 * no decisions) or else on the decision to make first, or on which decision to make first when several could be.
 * A subnetwork at the maximum depth becomes a leaf evaluated by {@link DANDecompositionIntoSymmetricDANsInference},
 * and one with nothing left to branch on, a leaf evaluated by {@link DANConditionalSymmetricInference}. In the
 * constructors, the depth is unlimited when absent, {@code computeDecisionTreeForGUI} says whether the tree that
 * {@link #getDecisionTree()} returns is built (it is not when absent), and the evidence may be {@code null}.
 */
public class DANDecisionTreeInference extends DANInference implements DecisionTreeComputation {
    private DecisionTreeNode decisionTree;
    //private ProbNet probNet;
    private boolean computeDecisionTreeForGUI;
    
    public DANDecisionTreeInference(ProbNet probNet, boolean isCEA) throws NotEvaluableNetworkException, NonProjectablePotentialException, IncompatibleEvidenceException, PotentialOperationException.DifferentSizesInPotentialsAndStates {
        this(probNet, false, isCEA);
    }
    
    public DANDecisionTreeInference(ProbNet probNet, boolean computeDecisionTreeForGUI, boolean isCEA)
            throws NotEvaluableNetworkException, IncompatibleEvidenceException, NonProjectablePotentialException, PotentialOperationException.DifferentSizesInPotentialsAndStates {
        this(probNet, null, computeDecisionTreeForGUI, isCEA);
    }
    
    public DANDecisionTreeInference(ProbNet probNet, EvidenceCase evidenceCase, boolean isCEA)
            throws NotEvaluableNetworkException, IncompatibleEvidenceException, NonProjectablePotentialException, PotentialOperationException.DifferentSizesInPotentialsAndStates {
        this(probNet, evidenceCase, false, isCEA);
    }
    
    public DANDecisionTreeInference(ProbNet probNet, int treeDepth, boolean computeDecisionTreeForGUI2) throws NotEvaluableNetworkException, IncompatibleEvidenceException, NonProjectablePotentialException, PotentialOperationException.DifferentSizesInPotentialsAndStates {
        this(probNet, treeDepth, computeDecisionTreeForGUI2, false);
    }
    
    public DANDecisionTreeInference(ProbNet probNet, EvidenceCase evidenceCase, boolean computeDecisionTreeForGUI,
                                    boolean isCEA) throws NotEvaluableNetworkException, IncompatibleEvidenceException, NonProjectablePotentialException, PotentialOperationException.DifferentSizesInPotentialsAndStates {
        this(probNet, evidenceCase, Integer.MAX_VALUE, computeDecisionTreeForGUI, isCEA);
    }
    
    public DANDecisionTreeInference(ProbNet probNet, int treeDepth, boolean computeDecisionTreeForGUI, boolean isCEA)
            throws NotEvaluableNetworkException, IncompatibleEvidenceException, NonProjectablePotentialException, PotentialOperationException.DifferentSizesInPotentialsAndStates {
        this(probNet, null, treeDepth, computeDecisionTreeForGUI, isCEA);
    }
    
    public DANDecisionTreeInference(ProbNet probNet, int treeDepth, boolean computeDecisionTreeForGUI2,
                                    EvidenceCase evidenceCase) throws NotEvaluableNetworkException, IncompatibleEvidenceException, NonProjectablePotentialException, PotentialOperationException.DifferentSizesInPotentialsAndStates {
        this(probNet, evidenceCase, treeDepth, computeDecisionTreeForGUI2, false);
    }
    
    public DANDecisionTreeInference(ProbNet dan, EvidenceCase evidenceCase, int treeDepth,
                                    boolean computeDecisionTreeForGUI, boolean isCEA) throws NotEvaluableNetworkException, IncompatibleEvidenceException, NonProjectablePotentialException, PotentialOperationException.DifferentSizesInPotentialsAndStates {
        this(dan, evidenceCase, treeDepth, 0, computeDecisionTreeForGUI, isCEA);
    }
    
    
    protected DANDecisionTreeInference(ProbNet dan, EvidenceCase evidenceCase, int maximumTreeDepth,
                                       int currentTreeDepth, boolean computeDecisionTreeForGUI, boolean isCEA) throws NotEvaluableNetworkException, IncompatibleEvidenceException, NonProjectablePotentialException, PotentialOperationException.DifferentSizesInPotentialsAndStates {
        super(dan, isCEA);
        List<Variable> alwaysObservedVariables;
        boolean thereAreDecisions = !dan.getNodes(NodeType.DECISION).isEmpty();
        
        this.setComputeDecisionTreeForGUI(computeDecisionTreeForGUI);
        if (thereAreDecisions) {
            alwaysObservedVariables = getAlwaysObservedVariables(dan, null, evidenceCase);
        } else {
            alwaysObservedVariables = DANOperations.getChanceVariablesNotInEvidence(dan, evidenceCase);
        }
        boolean maximumTreeDepthReached = (currentTreeDepth == maximumTreeDepth);
        if (maximumTreeDepthReached || (alwaysObservedVariables.isEmpty() && !thereAreDecisions)) {
            DANInference evaluation;
            if (maximumTreeDepthReached) {
                evaluation = new DANDecompositionIntoSymmetricDANsInference(dan, null, evidenceCase, isCEAnalysis);
            } else {// alwaysObservedVariables.isEmpty() && !thereAreDecisions
                evaluation = new DANConditionalSymmetricInference(dan, null, evidenceCase, isCEAnalysis);
            }
            setProbabilityAndUtilityFromEvaluation(evaluation);
            // Create the structure of leaves in the DT with utility nodes
            Node svNode = getSuperValueNode(dan, isCEA);
            if (computeDecisionTreeForGUI) {
                decisionTree = createDecisionTreeNode(dan, svNode, evidenceCase);
                //TODO Consider in some moment to have the tree structure of SV nodes in the DT in the GUI
            }
        } else {
            int childTreeDepth = currentTreeDepth + 1;
            if (!alwaysObservedVariables.isEmpty()) { // If O is not empty
                Variable x = DANOperations.selectVariableWithoutAncestorsInVariables(alwaysObservedVariables, dan);
                if (computeDecisionTreeForGUI) {
                    decisionTree = createDecisionTreeNode(dan, x, evidenceCase);
                }
                State[] states = x.getStates();
                for (State state : states) {
                    ProbNet dan_x = DANOperations.instantiate(dan, x, state);
                    childEvaluationDecisionTree(dan_x, DANOperations.extendEvidenceCase(evidenceCase, x, state),
                                                maximumTreeDepth, childTreeDepth, x, state);
                }
                conditionEliminateChanceAndSetProbabilityAndUtility(dan, x);
            } else {
                Variable rootDecision;
                // Get the decisions that can be made first
                List<Node> nextDecisions = DANOperations.getNextDecisions(dan);
                if (nextDecisions.size() == 1) { // If exactly one decision D can be made first
                    rootDecision = nextDecisions.get(0).getVariable();
                    if (computeDecisionTreeForGUI) {
                        decisionTree = createDecisionTreeNode(dan, rootDecision, evidenceCase);
                    }
                    for (State state : rootDecision.getStates()) {
                        ProbNet dan_x = DANOperations.instantiate(dan, rootDecision, state);
                        childEvaluationDecisionTree(dan_x, evidenceCase, maximumTreeDepth, childTreeDepth, rootDecision,
                                                    state);
                    }
                } else {// Several decisions can be made first
                    rootDecision = DANOperations.createDummyVariableOfOrder(nextDecisions);
                    Node orderDecisionNode = new Node(probNet, rootDecision, NodeType.DECISION);
                    if (computeDecisionTreeForGUI) {
                        decisionTree = createDecisionTreeNode(dan, orderDecisionNode, evidenceCase);
                    }
                    // Prioritize each decision
                    for (Node decision : nextDecisions) {
                        ProbNet prioritizedDAN = DANOperations.prioritize(dan, decision);
                        childEvaluationDecisionTree(prioritizedDAN, evidenceCase, maximumTreeDepth, childTreeDepth,
                                                    rootDecision, rootDecision.getState(decision.getName()));
                    }
                }
                conditionMaximizeAndSetProbabilityAndUtility(dan, rootDecision);
            }
        }
        if (computeDecisionTreeForGUI) {
            decisionTree.setEvaluation(evaluationOfTheTreeNode());
            decisionTree.setBranchProbabilitiesFromEvaluations();
        }
        
    }
    
    /**
     * Returns the probability and the utility computed for this network, as the evaluation of its node in the tree.
     */
    private DecisionModelEvaluation evaluationOfTheTreeNode() {
        double probability = DANOperations.getOnlyValuePotential(getProbability());
        if (isCEAnalysis) {
            return new ProbAndCEP(probability, DANOperations.getOnlyValuePotentialCEP((GTablePotential) getUtility()));
        }
        return new ProbAndUtilityAndStrategy(probability, DANOperations.getOnlyValuePotential((TablePotential) getUtility()));
    }
    
    
    /**
     * Returns the utility node without children if there is exactly one, or null if there is none. If there are
     * several, it returns a new utility node named {@code Global Utility} ({@code Value} if {@code isCEA}); when
     * {@code addSVNodeToTheDAN} is true, that node is added to {@code probNet} with a link from each of them and a
     * potential that sums them.
     *
     * @param probNet network
     */
    public static Node oldGetSuperValueNode(ProbNet probNet, boolean addSVNodeToTheDAN, boolean isCEA) {
        Node svNode = null;
        // Look for leaves
        List<Node> leaves = getUtilityLeaves(probNet);
        // if there is more than one leave, create a new super value node
        int numLeaves = leaves.size();
        if (numLeaves > 1) {
            Variable svVariable = new Variable(!isCEA ? "Global Utility" : "Value");
            NodeType svType = NodeType.UTILITY;
            if (addSVNodeToTheDAN) {
                svNode = probNet.addNode(svVariable, svType);
                List<Variable> leafVariables = new ArrayList<>(numLeaves);
                for (Node leafNode : leaves) {
                    leafVariables.add(leafNode.getVariable());
                }
                svNode.addPotential(new SumPotential(leafVariables, PotentialRole.UNSPECIFIED));
                for (Node leaf : leaves) {
                    probNet.addLink(leaf, svNode, true);
                }
            } else {
                svNode = new Node(probNet, svVariable, svType);
            }
        } else if (numLeaves == 1) {
            svNode = leaves.get(0);
        }
        return svNode;
    }
    
    
    /**
     * Returns the utility node without children if there is exactly one; otherwise, a new utility node named
     * {@code Global Utility} ({@code Value} if {@code isCEA}) that is not added to {@code probNet}.
     */
    public static Node getSuperValueNode(ProbNet probNet, boolean isCEA) {
        Node svNode = null;
        // Look for leaves
        List<Node> leaves = getUtilityLeaves(probNet);
        // if there is not exactly one leaf, create a new super value node
        int numLeaves = leaves.size();
        if (numLeaves != 1) {
            Variable svVariable = new Variable(!isCEA ? "Global Utility" : "Value");
            NodeType svType = NodeType.UTILITY;
            svNode = new Node(probNet, svVariable, svType);
        } else if (numLeaves == 1) {
            svNode = leaves.get(0);
        }
        return svNode;
    }
    
    private static List<Node> getUtilityLeaves(ProbNet probNet) {
        List<Node> leaves = new ArrayList<>();
        for (Node node : probNet.getNodes()) {
            if (node.getNodeType() == NodeType.UTILITY && probNet.getChildren(node).isEmpty()) {
                leaves.add(node);
            }
        }
        return leaves;
    }
    
    
    /**
     * Renames {@code dan} after the last finding of {@code evidence}, if there is one, and returns a tree node that
     * branches on {@code rootDecision}.
     */
    private DecisionTreeNode createDecisionTreeNode(ProbNet dan, Variable rootDecision, EvidenceCase evidence) {
        setDANNameFromEvidence(dan, evidence);
        return new DecisionTreeNode(rootDecision, dan, evidence);
    }
    
    private static void setDANNameFromEvidence(ProbNet dan, EvidenceCase evidence) {
        if (evidence != null) {
            List<Finding> findings = evidence.getFindings();
            int size = findings.size();
            if (size > 0) {
                Finding lastFinding = findings.get(size - 1);
                Variable variable = lastFinding.getVariable();
                dan.setName(nameAfterFinding(dan.getName(), variable, variable.getStateName(lastFinding.getStateIndex())));
            }
        }
    }

    /**
     * Returns the name of the subnetwork produced by observing a state of a variable in a network: the name of the
     * network, without its file extension, followed by the finding, with the white spaces of the names of the
     * variable and the state replaced by underscores.
     */
    public static String nameAfterFinding(String networkName, Variable variable, String stateName) {
        return baseName(networkName) + "-" + replaceWhiteSpaces(variable.getName()) + "=" + replaceWhiteSpaces(stateName);
    }

    /**
     * Returns the name of the network without its file extension, if it has one, or an empty string for
     * {@code null}. Only the name a network was read with has an extension: from the first renaming on, the
     * name ends in the finding that produced the subnetwork, and the dot of a state name is not an extension.
     */
    private static String baseName(String name) {
        if (name == null) {
            return "";
        }
        if (name.contains("=")) {
            return name;
        }
        int lastDot = name.lastIndexOf('.');
        return lastDot > 0 ? name.substring(0, lastDot) : name;
    }

    private static String replaceWhiteSpaces(String name) {
        return name.replaceAll("\\s", "_");
    }
    
    /**
     * Renames {@code dan} after the last finding of {@code evidence}, if there is one, and returns a tree node for
     * {@code node}.
     */
    private DecisionTreeNode createDecisionTreeNode(ProbNet dan, Node node, EvidenceCase evidence) {
        setDANNameFromEvidence(dan, evidence);
        return new DecisionTreeNode(node, dan, evidence);
    }
    
    
    /**
     * Evaluates {@code dan}, the subnetwork for {@code state} of {@code x}, at depth {@code childTreeDepth}, adds its
     * probability and utility to {@link #childrenProbability} and {@link #childrenUtility} and, if the tree is being
     * built, adds to it a branch for {@code state} that leads to the tree of {@code dan}.
     */
    private void childEvaluationDecisionTree(ProbNet dan, EvidenceCase evidenceCase, int maximumTreeDepth,
                                             int childTreeDepth, Variable x, State state) throws NotEvaluableNetworkException, IncompatibleEvidenceException, NonProjectablePotentialException, PotentialOperationException.DifferentSizesInPotentialsAndStates {
        DANDecisionTreeInference auxEval = constructDecisionTreeInference(dan, evidenceCase, maximumTreeDepth, childTreeDepth);
        addChildEvaluationResultsAndUpdateDecisionTree(auxEval, dan, x, state);
    }
    
    /**
     * Creates the evaluation of the subnetwork {@code dan} at depth {@code childTreeDepth}, which evaluates it in the
     * constructor. Subclasses override it to create evaluations of their own class.
     */
    protected DANDecisionTreeInference constructDecisionTreeInference(ProbNet dan, EvidenceCase evidenceCase,
                                                                      int maximumTreeDepth, int childTreeDepth) throws NotEvaluableNetworkException, IncompatibleEvidenceException, NonProjectablePotentialException, PotentialOperationException.DifferentSizesInPotentialsAndStates {
        return new DANDecisionTreeInference(dan, evidenceCase, maximumTreeDepth, childTreeDepth, computeDecisionTreeForGUI(), isCEAnalysis);
    }
    
    /**
     * Adds the results of {@code childEvaluation} to {@link #childrenProbability} and {@link #childrenUtility} and,
     * if the tree is being built, adds to it a branch for {@code state} that leads to the tree of
     * {@code childEvaluation}. The probability of the branch is set once this node is evaluated.
     */
    private void addChildEvaluationResultsAndUpdateDecisionTree(DANDecisionTreeInference childEvaluation, ProbNet dan,
                                                                Variable x, State state) {
        super.addResultsOfChildEvaluation(childEvaluation);
        if (computeDecisionTreeForGUI()) {
            addBranchAndChildToDecisionTree(state, childEvaluation);
        }
    }
    
    private void addBranchAndChildToDecisionTree(State state, DANDecisionTreeInference auxEval) {
        DecisionTreeBranch treeBranch = new DecisionTreeBranch(state);
        decisionTree.addChild(treeBranch);
        treeBranch.setChild(auxEval.getDecisionTree());
    }
    
    
    /** Returns {@code null}: this class computes no strategy tree. */
    public static StrategyTree getOptimalStrategyTree() {
        return null;
    }
    
    @Override
    public DecisionTreeNode getDecisionTree() {
        return decisionTree;
    }
    
    public boolean computeDecisionTreeForGUI() {
        return computeDecisionTreeForGUI;
    }
    
    public void setComputeDecisionTreeForGUI(boolean computeDecisionTreeForGUI) {
        this.computeDecisionTreeForGUI = computeDecisionTreeForGUI;
    }
    
    
}
