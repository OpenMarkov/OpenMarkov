/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.core;

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.exception.NotSupportedOperationException;
import org.openmarkov.core.inference.BasicOperations;
import org.openmarkov.core.inference.tasks.TaskUtilities;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.CEP;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.LinkOperations;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNetOperations;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.DeltaPotential;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.GTablePotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.SumPotential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Hashtable;
import java.util.List;
import java.util.Set;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Operations on decision analysis networks and influence diagrams used by their evaluation by decomposition into
 * symmetric networks and by their expansion as decision trees.
 */
public class DANOperations {
    
    /**
     * Returns a copy of the network in which the variable has taken the value given by the state; the original
     * network is not modified. In the copy, the potentials that contain the variable, except that of its own node,
     * are projected for the given state, and the links from its node to its children are removed. A child all whose
     * states the link restricts is removed, and so are the nodes that depend on it, except that a sum of utilities
     * only loses that term, the last utility node stays with value 0 and some decisions are kept; a child with some
     * states restricted gets a variable without them. A chance child that the link reveals for this state becomes
     * always observed or, if a decision precedes it, gets revealing links from its preceding decisions. The node of
     * a decision is removed; that of any other variable stays, with the links from its parents. Last, the chance
     * nodes whose probability table is all zeros are removed in the same way.
     *
     * @param originalDAN original network
     * @param state       state of the variable
     *
     * @return instantiated network
     */
    public static ProbNet instantiate(ProbNet originalDAN, Variable variable, State state) throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException {
        ProbNet instantiatedNet = originalDAN.copy();
        
        Node originalNode = originalDAN.getNode(variable.getName());
        
        // Project the potentials that contain the variable for the selected state
        if (originalNode != null /*&& originalNode.getNodeType().equals(NodeType.DECISION)*/) {
            projectPotentials(instantiatedNet, variable, state);
            Node node = instantiatedNet.getNode(variable);
            if (node.getNodeType() == NodeType.CHANCE && !node.getPotentials().isEmpty()) {
                node.setPotential(asTableIfFixed(node.getPotentials().getFirst()));
            }
        }
        
        // Get the links of the node in the original network
        for (Link<Node> link : originalDAN.getLinks(originalNode)) {
            if (!link.getFrom().equals(originalNode)) {
                continue;
            }
            Node destinationNode = instantiatedNet.getNode(link.getTo().getVariable());
            // A previous link of this variable has removed the node from the copy
            if (destinationNode == null) {
                continue;
            }
            // Remove link between restricting originalNode and restricted originalNode
            instantiatedNet.removeLink(link.getFrom().getVariable(), link.getTo().getVariable(), true);
            
            if (destinationNode.getNodeType() == NodeType.CHANCE) {
                if (LinkOperations.hasRevealingConditions(link)) {
                    if (link.getRevealingStates().contains(state)) {
                        List<Node> predecessorDecisions = ProbNetOperations
                                .getPredecessorDecisions(destinationNode, instantiatedNet);
                        // If it has predecessor decisions, it is not known yet: they reveal it
                        TaskUtilities.reveal(instantiatedNet, destinationNode,
                                             ProbNet.getVariables(predecessorDecisions));
                    }
                }
            }
            if (link.hasRestrictions()) {
                Variable destinationVariable = destinationNode.getVariable();
                State[] restrictedVariableStates = destinationVariable.getStates();
                List<State> nonRestrictedStates = ProbNetOperations
                        .getUnrestrictedStates(link, restrictedVariableStates, state);
                
                if (nonRestrictedStates.isEmpty()) {
                    // Remove destination originalNode and its descendants!
                    removeWithDescendants(instantiatedNet, destinationNode, disposableNode -> {
                        // A decision is spared when a decision still reaches it: it can
                        // be made even though this branch removed the node that
                        // restricted it. The path must survive in the copy - a path
                        // through the nodes being removed does not keep a decision
                        // alive - but the link from the very node being instantiated
                        // counts even though it is gone from the copy: this same loop
                        // removes that node's outgoing links one per iteration.
                        Node originalDisposable = originalDAN.getNode(disposableNode.getVariable().getName());
                        return disposableNode != destinationNode
                                && disposableNode.getNodeType() == NodeType.DECISION
                                && (ProbNetOperations.hasPredecessorDecision(disposableNode, instantiatedNet)
                                        || (originalDisposable != null
                                                && originalDAN.getChildren(originalNode).contains(originalDisposable)));
                    });
                    
                    //                    }else if(nonRestrictedStates.size () == 1) // Remove variables with a single variable
                    //                    {
                    //                        ProbNet probNetWithoutSingleStateVariable = probNetCopy.copy ();
                    //                        probNetWithoutSingleStateVariable.removeNode (probNetWithoutSingleStateVariable.getNode (destinationNode.getVariable ()));
                    //                        probNetCopy = applyRestrictionsAndReveal(probNetWithoutSingleStateVariable, destinationNode, nonRestrictedStates.get (0), originalProbNet);
                } else if (nonRestrictedStates.size() < restrictedVariableStates.length) {
                    // At least one of the states of the destination originalNode is restricted.
                    // Make a copy of the variable and remove the restricted states
                    //if (destinationNode.getNodeType()!=NodeType.CHANCE){
                    State[] unrestrictedStates = nonRestrictedStates.toArray(new State[0]);
                    Variable restrictedVariable = new Variable(destinationVariable.getName(), unrestrictedStates);
                    restrictedVariable.setVariableType(destinationVariable.getVariableType());
                    try {
                        updatePotentialsWithNewVariable(instantiatedNet, destinationVariable, restrictedVariable);
                    } catch (NonProjectablePotentialException | NotSupportedOperationException |
                             IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther e) {
                        throw new UnrecoverableException(e);
                    }
                    destinationNode.setVariable(restrictedVariable);
                    for (Node child : instantiatedNet.getChildren(destinationNode)) {
                        instantiatedNet.getLink(destinationNode, child, true).getRevealingStates()
                                .retainAll(nonRestrictedStates);
                    }
                    //}
                }
            }
        }
        if (originalNode.getNodeType() == NodeType.DECISION) {
            instantiatedNet.removeNode(instantiatedNet.getNode(originalNode.getVariable()));
        }
        // Prune chance nodes whose probability distribution became all-zero after projection.
        // This happens when a variable is not relevant in this branch (e.g., not revealed).
        pruneZeroProbabilityChanceNodes(instantiatedNet);
        return instantiatedNet;
    }

    /**
     * Does what {@link #instantiate(ProbNet, Variable, State)} does with {@code node}. If it is a decision with an
     * imposed policy, the copy keeps it as a chance node with that policy, to be given {@code state} as a finding.
     */
    public static ProbNet instantiateWithPolicy(ProbNet originalDAN, Node node, State state) throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException {
        Variable variable = node.getVariable();
        ProbNet instantiatedNet = instantiate(originalDAN, variable, state);
        if (node.hasPolicy()) {
            Potential policy = node.getPotentials().getFirst();
            Node chanceNode = instantiatedNet.addNode(variable, NodeType.CHANCE);
            for (Variable known : policy.getVariables()) {
                if (known != variable) {
                    instantiatedNet.addLink(known, variable, true);
                }
            }
            chanceNode.setPotential(asTableIfFixed(policy));
        }
        return instantiatedNet;
    }

    /**
     * Returns the table of a relation that fixes a value, so that any other state is a scenario of probability zero
     * and not a finding that contradicts it. Returns any other relation as it is.
     */
    private static Potential asTableIfFixed(Potential potential) throws NonProjectablePotentialException {
        boolean hasStates = !potential.getVariables().isEmpty()
                && potential.getConditionedVariable().getVariableType() != VariableType.NUMERIC;
        return potential instanceof DeltaPotential && hasStates
                ? potential.tableProject(new EvidenceCase(), null) : potential;
    }

    /**
     * Removes chance nodes with all-zero probability distributions and their dependent descendants.
     * A chance variable with P=[0,...,0] indicates it's irrelevant in this branch of the DAN
     * (e.g., a variable that is not revealed for the current decision state).
     */
    private static void pruneZeroProbabilityChanceNodes(ProbNet net) {
        boolean changed = true;
        while (changed) {
            changed = false;
            for (Node node : new ArrayList<>(net.getNodes(NodeType.CHANCE))) {
                if (hasAllZeroProbability(node)) {
                    // Remove this node and its descendants (same logic as restriction pruning)
                    removeWithDescendants(net, node, disposableNode -> disposableNode.getNodeType() == NodeType.DECISION
                            && ProbNetOperations.hasPredecessorDecision(disposableNode, net));
                    changed = true;
                    break; // restart iteration since the node list changed
                }
            }
        }
    }

    /**
     * Removes a node that this branch rules out, and the nodes that depend on it, except those that {@code spared}
     * keeps. A removed node is worth zero in the nodes that combine utilities: a sum just loses that term, and a
     * product becomes zero, so it is removed in turn, and so are the factors that only fed it. Otherwise those
     * factors would be left as utilities of their own and added to the result. The last utility node of the network
     * is not removed: its potential becomes a constant 0.
     */
    private static void removeWithDescendants(ProbNet net, Node start, Predicate<Node> spared) {
        Deque<Node> disposableNodes = new ArrayDeque<>();
        disposableNodes.push(start);
        while (!disposableNodes.isEmpty()) {
            Node disposableNode = disposableNodes.pop();
            if (!net.getNodes().contains(disposableNode) || spared.test(disposableNode)) {
                continue;
            }
            for (Node child : net.getChildren(disposableNode)) {
                if (!dropTermOfSum(net, child, disposableNode.getVariable())) {
                    disposableNodes.push(child);
                }
            }
            List<Node> utilityParents = net.getParents(disposableNode).stream()
                    .filter(parent -> parent.getNodeType() == NodeType.UTILITY).toList();
            // Guarantee that the DAN has at least a utility node
            if (disposableNode.getNodeType() != NodeType.UTILITY || net.getNodes(NodeType.UTILITY).size() > 1) {
                net.removeNode(disposableNode);
            } else {//If the node of utility should be removed, then we leave it in the network with a zero value
                replaceUtilityPotentialWithZero(net, disposableNode);
            }
            for (Node parent : utilityParents) {
                if (net.getChildren(parent).isEmpty()) {
                    disposableNodes.push(parent);
                }
            }
        }
    }

    /**
     * Removes {@code term} from {@code node} when it is a sum of utilities with other terms left.
     *
     * @return whether it did
     */
    private static boolean dropTermOfSum(ProbNet net, Node node, Variable term) {
        if (node.getNodeType() != NodeType.UTILITY || node.getPotentials().size() != 1
                || !(node.getPotentials().getFirst() instanceof SumPotential sum)) {
            return false;
        }
        List<Variable> variables = sum.getVariables();
        variables.remove(term);
        if (variables.stream().noneMatch(variable -> variable != node.getVariable())) {
            return false;
        }
        net.removePotentials(node);
        net.addPotential(new SumPotential(variables, sum.getPotentialRole()));
        return true;
    }

    private static boolean hasAllZeroProbability(Node node) {
        if (node.getNodeType() != NodeType.CHANCE) {
            return false;
        }
        List<Potential> potentials = node.getPotentials();
        if (potentials == null || potentials.isEmpty()) {
            return false;
        }
        Potential potential = potentials.get(0);
        if (potential instanceof TablePotential tablePotential) {
            double[] values = tablePotential.getValues();
            for (double v : values) {
                if (v != 0.0) {
                    return false;
                }
            }
            return true;
        }
        return false;
    }
    
    
    /** Replaces the potentials of {@code node} with a constant potential of value 0. */
    public static void replaceUtilityPotentialWithZero(ProbNet dan, Node node) {
        dan.removePotentials(node);
        TablePotential newUtilityPotential = new TablePotential(Arrays.asList(node.getVariable()), PotentialRole.UNSPECIFIED);
        double[] values = new double[1];
        values[0] = 0.0;
        newUtilityPotential.setValues(values);
        dan.addPotential(newUtilityPotential);
    }
    
    
    private static void updatePotentialsWithNewVariable(ProbNet instantiatedNet, Variable oldVariable,
                                                        Variable newVariable) throws NonProjectablePotentialException, IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther {
        Hashtable<State, EvidenceCase> evidence = new Hashtable<>();
        for (State auxState : newVariable.getStates()) {
            EvidenceCase auxEvi = new EvidenceCase();
            auxEvi.addFinding(new Finding(oldVariable, auxState));
            evidence.put(auxState, auxEvi);
        }
        List<Potential> oldPotentials = instantiatedNet.getPotentials(oldVariable);
        if (oldPotentials != null && !oldPotentials.isEmpty()) {
            for (Potential auxPotential : instantiatedNet.getPotentials(oldVariable)) {
                List<Variable> newVars = new ArrayList<>();
                for (Variable auxVar : auxPotential.getVariables()) {
                    newVars.add(auxVar != oldVariable ? auxVar : newVariable);
                }
                Node node = instantiatedNet.getNode(auxPotential.getConditionedVariable());
                TreeADDPotential newPot = new TreeADDPotential(newVars, newVariable, auxPotential.getPotentialRole());
                newPot.setRootVariable(newVariable);
                List<TreeADDBranch> branches = new ArrayList<>();
                for (State auxState : newVariable.getStates()) {
                    EvidenceCase auxEvidence = evidence.get(auxState);
                    Potential auxPotBranch = (
                            auxPotential instanceof TablePotential || auxPotential instanceof ExactDistrPotential
                    ) ? auxPotential.project(auxEvidence) : auxPotential.tableProject(auxEvidence, null);
                    branches.add(new TreeADDBranch(Arrays.asList(auxState), auxPotBranch));
                }
                newPot.setBranches(branches);
                node.removePotential(auxPotential);
                node.setPotential(newPot);
            }
        }
    }
    
    /**
     * Returns one instance of the network for each state of the variable, as
     * {@link #instantiate(ProbNet, Variable, State)} builds it, in the order of the states.
     *
     * @param originalDAN original network
     *
     * @return list of instantiated networks
     */
    public static List<ProbNet> instantiate(ProbNet originalDAN, Variable variable) throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException {
        List<ProbNet> instantiatedNetworks = new ArrayList<>();
        for (State state : variable.getStates()) {
            instantiatedNetworks.add(instantiate(originalDAN, variable, state));
        }
        return instantiatedNetworks;
    }
    
    /**
     * Returns a copy of the network with a link from {@code decisionVariable} to each of the other decisions that
     * {@link #getNextDecisions(ProbNet)} returns for it; the original network is not modified.
     *
     * @param probNet          original network
     * @param decisionVariable priority decision
     *
     * @return Network with the decision prioritized
     */
    public static ProbNet prioritize(ProbNet probNet, Variable decisionVariable) {
        ProbNet prioritizedNetwork = probNet.copy();
        List<Node> nextDecisions = getNextDecisions(prioritizedNetwork);
        Variable priorVariable = prioritizedNetwork.getVariable(decisionVariable.getName());
        
        for (Node decisionNode : nextDecisions) {
            Variable nextDecisionVariable = decisionNode.getVariable();
            if (nextDecisionVariable != priorVariable) {
                prioritizedNetwork.addLink(priorVariable, nextDecisionVariable, true);
            }
        }
        return prioritizedNetwork;
    }
    
    public static ProbNet prioritize(ProbNet probNet, Node node) {
        return prioritize(probNet, node.getVariable());
    }
    
    /**
     * Returns the decisions that could be made first, as {@link #getNextDecisions(ProbNet, EvidenceCase)} does
     * without evidence.
     *
     * @param probNet network
     *
     * @return list of possible next decisions
     */
    public static List<Node> getNextDecisions(ProbNet probNet) {
        return getNextDecisions(probNet, null);
    }

    /**
     * Returns the decisions that could be made first: those without decisions among their ancestors. A decision is
     * discarded when another candidate that reveals some node reveals everything that it and the decisions among its
     * descendants reveal: considering it first adds no order worth exploring. When two candidates discard each other,
     * the one listed first stays — one of a tie is discardable, the whole tie is not, because an empty answer tells
     * the caller the model has nothing left to decide.
     *
     * @param probNet network
     * @param evidence evidence whose variables are excluded from the candidates; may be {@code null}
     *
     * @return list of possible next decisions
     */
    public static List<Node> getNextDecisions(ProbNet probNet, EvidenceCase evidence) {
        List<Node> decisionNodes = ProbNetOperations.getParentlessDecisions(probNet);
        if (evidence != null) {
            List<Variable> eviVariables = evidence.getVariables();
            if (eviVariables != null) {
                for (Variable var : evidence.getVariables()) {
                    decisionNodes.remove(probNet.getNode(var.getName()));
                }
            }
        }

        List<List<Node>> revealedNodes = new ArrayList<>();
        List<Set<Node>> revealedFromEach = new ArrayList<>();
        for (Node node : decisionNodes) {
            revealedNodes.add(revealedBy(node));
            revealedFromEach.add(revealedByItAndTheDecisionsAfterIt(node));
        }
        List<Node> dominatedDecisions = new ArrayList<>();
        for (int i = 0; i < decisionNodes.size(); ++i) {
            for (int j = 0; j < decisionNodes.size(); ++j) {
                // On an exact tie only the later candidate is dominated, so
                // exactly one of the tie survives instead of none.
                if (i != j && reveals(revealedNodes.get(i), revealedFromEach.get(j))
                        && (!reveals(revealedNodes.get(j), revealedFromEach.get(i)) || i < j)) {
                    dominatedDecisions.add(decisionNodes.get(j));
                }
            }
        }
        decisionNodes.removeAll(dominatedDecisions);

        return decisionNodes;
    }

    /** Whether a decision that reveals {@code revealed} reveals some node and all those of {@code others}. */
    private static boolean reveals(List<Node> revealed, Set<Node> others) {
        return !revealed.isEmpty() && revealed.containsAll(others);
    }

    /** Returns the nodes that {@code decision} reveals in some of its states. */
    private static List<Node> revealedBy(Node decision) {
        List<Node> revealed = new ArrayList<>();
        for (Link<Node> link : decision.getLinks()) {
            if (link.getFrom().equals(decision) && LinkOperations.hasRevealingConditions(link)) {
                revealed.add(link.getTo());
            }
        }
        return revealed;
    }

    /** Returns the nodes revealed by {@code decision} or by a decision among its descendants. */
    private static Set<Node> revealedByItAndTheDecisionsAfterIt(Node decision) {
        Set<Node> revealed = new HashSet<>();
        Set<Node> visited = new HashSet<>();
        Deque<Node> pending = new ArrayDeque<>(List.of(decision));
        while (!pending.isEmpty()) {
            Node node = pending.pop();
            if (visited.add(node)) {
                if (node.getNodeType() == NodeType.DECISION) {
                    revealed.addAll(revealedBy(node));
                }
                pending.addAll(node.getChildren());
            }
        }
        return revealed;
    }
    
    /**
     * Projects for {@code state} the potentials where {@code variable} appears, except the potential of its own node,
     * and puts each result in the node of the potential projected. The projection of a potential that is neither a
     * {@code TablePotential} nor an {@code ExactDistrPotential} is a table; in a utility node, its first variable is
     * made to be that of the node.
     *
     * @param probNet  network
     * @param variable the variable that takes the state
     * @param state    state of the variable
     *
     * @throws NonProjectablePotentialException if a potential cannot be projected
     */
    private static void projectPotentials(ProbNet probNet, Variable variable, State state)
            throws NonProjectablePotentialException, IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther {
        
        EvidenceCase decisionEvidence = new EvidenceCase();
        decisionEvidence.addFinding(new Finding(variable, state));
        List<Potential> nodePotentials = probNet.getNode(variable).getPotentials();
        Potential nodePotential;
        
        if (nodePotentials != null && !nodePotentials.isEmpty()) {
            nodePotential = nodePotentials.get(0);
        } else {
            nodePotential = null;
        }
        
        for (Potential potential : probNet.getPotentials(variable)) {
            // Project all potentials except the potential of the node
            if (nodePotential == null || (!nodePotential.equals(potential))) {
                Variable conditionedVariable = potential.getConditionedVariable();
                Node node = probNet.getNode(conditionedVariable);
                if (potential instanceof TablePotential || potential instanceof ExactDistrPotential) {
                    // Maintain the type of potential.
                    node.setPotential(potential.project(decisionEvidence));
                } else {
                    //We ensure here that the first variable of a utility potential is the variable of the utility node.
                    //This condition is necessary to correctly evaluate the network with VariableEliminationCore
                    TablePotential potentialProjectedFromTreeADD = potential.tableProject(decisionEvidence, null);
                    if (potentialProjectedFromTreeADD != null) {
                        Potential newPotential;
                        Node newConditionedVariable = probNet
                                .getNode(potentialProjectedFromTreeADD.getConditionedVariable());
                        NodeType utilityType = NodeType.UTILITY;
                        if (((newConditionedVariable == null) || (newConditionedVariable.getNodeType() != utilityType)) && (
                                node.getNodeType() == utilityType
                        )) {
                            List<Variable> newVarsPotential = new ArrayList<>();
                            newVarsPotential.add(conditionedVariable);
                            newVarsPotential.addAll(potentialProjectedFromTreeADD.getVariables());
                            newPotential = new ExactDistrPotential(newVarsPotential, PotentialRole.UNSPECIFIED,
                                                                   potentialProjectedFromTreeADD.getValues());
                        } else {
                            newPotential = potentialProjectedFromTreeADD;
                        }
                        node.setPotential(newPotential);
                    }
                }
            }
        }
    }
    
    /**
     * Returns true if the probNet is symmetric: it has no structural asymmetry and, leaving aside the decisions with
     * a finding in {@code evidence} (which may be {@code null}), no order asymmetry.
     *
     * @param probNet network
     */
    public static boolean isSymmetric(ProbNet probNet, EvidenceCase evidence) {
        boolean hasStrucAsymm = ProbNetOperations.hasStructuralAsymmetry(probNet);
        boolean hasOrderAsymm = ProbNetOperations
                .hasOrderAsymmetry(probNet, (evidence != null) ? evidence.getVariables() : null);
        return !(hasStrucAsymm || hasOrderAsymm);
    }
    
    /**
     * @return List of always observed variables
     */
    public static List<Variable> getAlwaysObservedVariables(ProbNet probNet) {
        List<Variable> alwaysObservedVariables = new ArrayList<>();
        for (Node node : probNet.getNodes()) {
            if (node.isAlwaysObserved()) {
                alwaysObservedVariables.add(node.getVariable());
            }
        }
        return alwaysObservedVariables;
    }
    
    /**
     * Returns the network in which every chance node that an always-observed node reveals in all its states is known
     * as soon as it can be: always observed too or, if it comes after decisions, revealed by them. It is a copy when
     * something changes.
     */
    static ProbNet withWhatTheObservedNodesAlwaysReveal(ProbNet dan) {
        if (revealedLate(dan).isEmpty()) {
            return dan;
        }
        ProbNet copy = dan.copy();
        for (List<Node> nodes = revealedLate(copy); !nodes.isEmpty(); nodes = revealedLate(copy)) {
            for (Node node : nodes) {
                TaskUtilities.reveal(copy, node,
                                     ProbNet.getVariables(ProbNetOperations.getPredecessorDecisions(node, copy)));
            }
        }
        return copy;
    }

    /** Returns the chance nodes that an always-observed node reveals in all its states and are not known that soon. */
    private static List<Node> revealedLate(ProbNet dan) {
        List<Node> nodes = new ArrayList<>();
        for (Node observed : ProbNetOperations.getAlwaysObservedVariables(dan)) {
            for (Node child : observed.getChildren()) {
                if (child.getNodeType() == NodeType.CHANCE && alwaysReveals(dan.getLink(observed, child, true))
                        && !isKnownAsSoonAsItCanBe(child, dan) && !nodes.contains(child)) {
                    nodes.add(child);
                }
            }
        }
        return nodes;
    }

    /** Whether the node is always observed or, if it comes after decisions, all of them always reveal it. */
    private static boolean isKnownAsSoonAsItCanBe(Node node, ProbNet dan) {
        List<Node> decisions = ProbNetOperations.getPredecessorDecisions(node, dan);
        return node.isAlwaysObserved() || (!decisions.isEmpty()
                && decisions.stream().allMatch(decision -> alwaysReveals(dan.getLink(decision, node, true))));
    }

    /** Whether the link, which may be {@code null}, reveals its child in all the states of its parent. */
    private static boolean alwaysReveals(Link<Node> link) {
        return link != null && LinkOperations.hasRevealingConditions(link)
                && !LinkOperations.revealsOnlyInSomeStates(link);
    }

    /**
     * @return List of asymmetric observed variables: the always-observed variables A such that a link
     * A-&gt;B has restrictions or reveals B only for some states of A, once for each such link
     */
    public static List<Variable> getAsymmetricObservableVariables(ProbNet probNet) {
        List<Variable> asymetricObservableVariables = new ArrayList<>();
        for (Link<Node> link : probNet.getLinks()) {
            Node parentNode = link.getFrom();
            if (parentNode.isAlwaysObserved()
                    && (link.hasRestrictions() || LinkOperations.revealsOnlyInSomeStates(link))) {
                asymetricObservableVariables.add(parentNode.getVariable());
            }
        }
        return asymetricObservableVariables;
    }
    
    /**
     * Returns the chance variables with a link that rules out the child in some state, when neither the child nor a
     * node that depends on it can be observed; once for each such link.
     */
    public static List<Variable> getVariablesThatRuleOutHiddenNodes(ProbNet probNet) {
        Set<Node> observableOrAbove = new HashSet<>();
        for (Node observable : ProbNetOperations.getObservableVariables(probNet)) {
            observableOrAbove.add(observable);
            observableOrAbove.addAll(ProbNetOperations.getNodeAncestors(observable));
        }
        List<Variable> variables = new ArrayList<>();
        for (Link<Node> link : probNet.getLinks()) {
            if (link.getFrom().getNodeType() == NodeType.CHANCE && link.hasTotalRestriction()
                    && !observableOrAbove.contains(link.getTo())) {
                variables.add(link.getFrom().getVariable());
            }
        }
        return variables;
    }

    /**
     * Returns a new list with the variables of {@code list1} followed by those of {@code list2} that are not already
     * in it. Either list may be {@code null}.
     */
    public static List<Variable> join(List<Variable> list1, List<Variable> list2) {
        List<Variable> result = new ArrayList<>();
        if (!isEmpty(list1)) {
            result.addAll(list1);
        }
        if (!isEmpty(list2)) {
            for (Variable var : list2) {
                if (!result.contains(var)) {
                    result.add(var);
                }
            }
        }
        return result;
    }
    
    private static boolean isEmpty(List<Variable> list) {
        return ((list == null) || (list.isEmpty()));
    }
    
    /**
     * Selects a variable of {@code variables} that has no ancestor among the other
     * {@code variables}, so that a decision tree branches on causes before effects.
     *
     * @param variables the candidates; must not be empty
     * @param dan the network the candidates belong to
     *
     * @return a variable of {@code variables} with no ancestor among the others
     */
    public static Variable selectVariableWithoutAncestorsInVariables(List<Variable> variables, ProbNet dan) {
        for (Variable candidate : variables) {
            Set<Variable> ancestorVariables = new HashSet<>();
            for (Node ancestor : ProbNetOperations.getNodeAncestors(dan.getNode(candidate))) {
                ancestorVariables.add(ancestor.getVariable());
            }
            boolean hasAncestorAmongCandidates = false;
            for (Variable other : variables) {
                if (other != candidate && ancestorVariables.contains(other)) {
                    hasAncestorAmongCandidates = true;
                    break;
                }
            }
            if (!hasAncestorAmongCandidates) {
                return candidate;
            }
        }
        // Unreachable for an acyclic model; a cycle would make every candidate its own ancestor.
        return variables.get(0);
    }
    
    /**
     * Returns a copy of {@code evidenceCase}, which may be {@code null}, with the finding that {@code x} takes
     * {@code state}.
     */
    static EvidenceCase extendEvidenceCase(EvidenceCase evidenceCase, Variable x, State state)
            throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther {
        EvidenceCase newEvi = new EvidenceCase(evidenceCase);
        newEvi.addFinding(new Finding(x, state));
        return newEvi;
    }
    
    /**
     * Returns the sum of the potentials of {@code potentials} that have a criterion; with none, a constant
     * potential of value 0.
     */
    public static TablePotential sumUtilityPotentials(ProbNet dan, List<TablePotential> potentials) {
        List<TablePotential> utilPotentials = new ArrayList<>();
        
        for (int i = 0; i < potentials.size(); i++) {
            TablePotential aux = potentials.get(i);
            if (aux.isAdditive()) {
                utilPotentials.add(aux);
            }
        }
        TablePotential result = DiscretePotentialOperations.sum(utilPotentials);
        if (result == null) {
            result = DiscretePotentialOperations.createZeroUtilityPotential(dan);
        }
        return result;
    }

	
/*	public static TablePotential firstUtilityPotential(ProbNet dan,List<TablePotential> potentials) {
		TablePotential result = getUtilityPotential(potentials);
		if (result == null) {
			if (potentials.size()>0){
				result = potentials.get(0);
			}
			else{
				result = createZeroUtilityPotential(dan);
			}
		}
		return result;
	}*/
    
    /**
     * Name of the dummy variable that a decision tree branches on when several
     * decisions could be made first: its states are the candidate decisions, and
     * it has no node in the model. Everyone who needs to recognize that variable
     * must compare against this constant, not against a literal.
     */
    public static final String ORDER_VARIABLE_NAME = "OD";

    /**
     * Returns a new variable named {@link #ORDER_VARIABLE_NAME} with one state for each node, named as the node and in
     * the same order.
     */
    public static Variable createDummyVariableOfOrder(List<Node> nodes) {
        Variable dummyVariable = new Variable(ORDER_VARIABLE_NAME);
        dummyVariable.setVariableType(VariableType.FINITE_STATES);
        State[] statesDummyVariable = new State[nodes.size()];
        for (int i = 0; i < nodes.size(); i++) {
            statesDummyVariable[i] = new State(nodes.get(i).getName());
        }
        dummyVariable.setStates(statesDummyVariable);
        return dummyVariable;
        
    }
    
    
    /**
     * Returns the variables observed from the beginning that are not in {@code conditioningVariablesList} and have no
     * finding in {@code evidenceCase}; both may be {@code null}. If {@code isDAN}, the variables observed from the
     * beginning are the always-observed ones; otherwise, the parents of the first decision of an influence diagram.
     */
    public static List<Variable> getVariablesObservedFromTheBegginning(ProbNet dan, List<Variable> conditioningVariablesList,
                                                                       EvidenceCase evidenceCase, boolean isDAN) {
        List<Variable> variablesObservedFromBeginning = isDAN ? DANOperations.getAlwaysObservedVariables(dan) :
                DANOperations.getVariablesObservedByFirstDecision(dan);
        if (conditioningVariablesList != null) {
            variablesObservedFromBeginning.removeAll(conditioningVariablesList);
        }
        if (evidenceCase != null) {
            for (Variable variable : evidenceCase.getVariables()) {
                Variable variableInDAN = dan.getVariable(variable.getName());
                if (variableInDAN != null) {
                    variablesObservedFromBeginning.remove(variableInDAN);
                }
            }
        }
        return variablesObservedFromBeginning;
    }
    
    
    /**
     * Returns the variables of the parents of the first decision of the influence diagram {@code dan}.
     */
    public static List<Variable> getVariablesObservedByFirstDecision(ProbNet dan) {
        ProbNet idCopy = dan.copy(); // Copy influence diagram
        Deque<Variable> decisions = BasicOperations.getSequenceOfDecisions(idCopy);
        Node decisionNode = dan.getNode(decisions.peekLast());
        // Get nodes of the decision parents
        return dan.getParents(decisionNode).stream()
                  .map(Node::getVariable)
                  .collect(Collectors.toCollection(ArrayList::new));
    }
    
    
    /**
     * Returns the chance variables of {@code dan} that have no finding in {@code evidenceCase}, which may be
     * {@code null}; findings are matched by the name of their variable.
     */
    public static List<Variable> getChanceVariablesNotInEvidence(ProbNet dan, EvidenceCase evidenceCase) {
        List<Variable> variables = DANOperations.getChanceVariables(dan);
        if (evidenceCase != null) {
            for (Variable variable : evidenceCase.getVariables()) {
                Variable variableInDAN = dan.getVariable(variable.getName());
                if (variableInDAN != null) {
                    variables.remove(variableInDAN);
                }
            }
        }
        return variables;
    }
    
    public static List<Variable> getChanceVariables(ProbNet dan) {
        List<Variable> variables = new ArrayList<>();
        for (Node node : dan.getNodes()) {
            if (node.getNodeType() == NodeType.CHANCE) {
                variables.add(node.getVariable());
            }
        }
        return variables;
    }
    
    /**
     * Returns a copy of {@code evidenceCase} whose findings use the variables of {@code network} with the same names,
     * or {@code null} if {@code evidenceCase} is {@code null}. Findings whose variable is not in {@code network} are
     * left out. This method is necessary in case the evidence of 'evidenceCase' has variables whose names appear in
     * 'network', but in different Variable objects.
     *
     * @throws IncompatibleEvidenceException.FindingVariableIsMissingAState if the variable of {@code network} lacks
     *                                                                      the state of a finding
     */
    static EvidenceCase translateEvidenceTo(ProbNet network, EvidenceCase evidenceCase) throws IncompatibleEvidenceException.FindingVariableIsMissingAState, IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther {
        if (evidenceCase == null) return null;
        EvidenceCase newEvidenceCase = new EvidenceCase();
        for (Finding finding : evidenceCase.getFindings()) {
            Variable newVariable = network.getVariable(finding.getVariable().getName());
            //newVariable = network.getVariable(finding.getVariable().getName());
            if (newVariable != null) {
                State state = newVariable.getState(finding.getState());
                if (state == null) {
                    throw new IncompatibleEvidenceException.FindingVariableIsMissingAState(finding, newVariable, finding.getState());
                }
                Finding newFinding = new Finding(newVariable, state);
                newEvidenceCase.addFinding(newFinding);
            }
        }
        return newEvidenceCase;
    }
    
    public static double getOnlyValuePotential(TablePotential potential) {
        return potential.getFirstValue();
    }
    
    
    public static CEP getOnlyValuePotentialCEP(GTablePotential potential) {
        return (CEP) potential.elementTable.get(0);
    }
    
    
}
