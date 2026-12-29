/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.inference;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.ThereIsNoPotentialInNodeException;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNetOperations;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.FunctionPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.ProductPotential;
import org.openmarkov.core.model.network.potential.SumPotential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.core.model.network.type.DecisionAnalysisNetworkType;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Operations on networks used by the inference algorithms: absorbing numeric nodes into their children, finding
 * terminal utility nodes, computing the partial order of the variables for their elimination, and removing
 * utility nodes.
 */
public class BasicOperations {

    private static final Logger logger = LogManager.getLogger(BasicOperations.class);

    /**
     * Returns a potential of {@code variable}, as an exact distribution, whose table combines the tables of its
     * parents, {@code parentsPotentials}, as {@code nodePotential} says: their sum, their product times the scale of
     * the product, or the value of the formula. The evidence is not used.
     *
     * @throws InvalidArgumentException if {@code nodePotential} is not a sum, a product or a formula
     */
    public static Potential absorbParentPotentials(Variable variable,
                                                   Potential nodePotential,
                                                   ArrayList<TablePotential> parentsPotentials,
                                                   List<Variable> parentVariables,
                                                   EvidenceCase evidence) {
        // create a TablePotential that will be the table of the new ExactDistrPotential
        TablePotential newTable;
        if (nodePotential instanceof SumPotential) {
            newTable = DiscretePotentialOperations.sum(parentsPotentials);
        } else if (nodePotential instanceof ProductPotential product) {
            newTable = product.scaled(DiscretePotentialOperations.multiply(parentsPotentials));
        } else if (nodePotential instanceof FunctionPotential) {
            try {
                newTable = DiscretePotentialOperations.evaluateFunctionPotential(
                        (FunctionPotential) nodePotential, parentsPotentials, parentVariables);
            } catch (NonProjectablePotentialException.CannotEvaluate |
                     NonProjectablePotentialException.CannotResolveVariable e) {
                throw new UnrecoverableException(e); // a formula the parents cannot satisfy
            }
        } else {
            throw new InvalidArgumentException(nodePotential == null ? null : nodePotential.getClass().getSimpleName(),
                    "nodePotential", "only a sum, a product or a formula says how to combine the parents");
        }
        // }
        // create the list of variables for the new ExactDistrPotential
        List<Variable> variables = new ArrayList<>();
        variables.add(variable);
        variables.addAll(newTable.getVariables());
        // create the new potential
        ExactDistrPotential exactDistrPotential = new ExactDistrPotential(variables);
        exactDistrPotential.setTablePotential(newTable);
        return exactDistrPotential;
    }
    
    private static ExactDistrPotential buildExactDistrPotentialUtility(Variable variable, TablePotential pot) {
        List<Variable> variables = new ArrayList<>();
        variables.add(variable);
        variables.addAll(pot.getVariables());
        ExactDistrPotential exact = new ExactDistrPotential(variables);
        exact.setTablePotential(pot);
        return exact;
    }
    
    private static boolean isSumSuperValueNode(ProbNet network, Variable utilityVariable) {
        List<Potential> potentials = network.getNode(utilityVariable).getPotentials();
        return (!potentials.isEmpty() && potentials.get(0) instanceof SumPotential);
    }
    
    /**
     * @param network Network from which we extract terminal utility variables
     *
     * @return A list of utility nodes that have no children
     */
    public static List<Variable> getTerminalUtilityVariables(ProbNet network) {
        List<Variable> utilityVariables = network.getVariables(NodeType.UTILITY);
        List<Variable> terminalUtilityNodes = new ArrayList<>();
        for (Variable utilityVariable : utilityVariables) {
            Node utilityNode = network.getNode(utilityVariable);
            if (network.getNumChildren(utilityNode) == 0) {
                terminalUtilityNodes.add(utilityVariable);
            }
        }
        return terminalUtilityNodes;
    }
    
    static boolean isNumeric(Variable v) {
        return v.getVariableType() == VariableType.NUMERIC;
    }
    
    /**
     * @param network Network from which we extract terminal numeric variables
     *
     * @return the numeric variables that have no numeric children
     */
    public static List<Variable> getNumericVariablesWithoutNumericChildren(ProbNet network) {
        return network.getVariables().stream().filter(v -> (isNumeric(v) && !hasNumericChildren(network, v)))
                      .collect(Collectors.toList());
    }
    
    private static boolean hasNumericChildren(ProbNet network, Variable v) {
        List<Node> children = network.getChildren(network.getNode(v));
        return children.stream().anyMatch(x -> isNumeric(x.getVariable()));
    }
    
    /*
     * @param network Network from which we extract terminal utility nodes
     * @return A list of utility nodes that have no children
     *//*
     * public static List<Node> getTerminalUtilityNodes(ProbNet network) {
     * List<Node> utilityNodes = network.getNodes(NodeType.UTILITY); List<Node>
     * terminalUtilityNodes = new ArrayList<>(); for (Node utilityNode :
     * utilityNodes) { if (network.getNumChildren(utilityNode) == 0) {
     * terminalUtilityNodes.add(utilityNode); } } return terminalUtilityNodes; }
     */
    /*
     * @param sourceProbNet Network from which we remove utility nodes
     * @return A copy of the probNet after removing utility nodes.
     */
    /*
     * public static ProbNet removeUtilityNodes(ProbNet sourceProbNet) { ProbNet
     * network = sourceProbNet.copy(); for (Variable utilityVariable :
     * network.getVariables(NodeType.UTILITY)) { Node node =
     * network.getNode(utilityVariable); network.removeNode(node); } return network;
     * }
     */
    
    /**
     * Returns a copy of the network in which each numeric node that can absorb all its parents, as
     * {@link #haveParentsAndAreAllAbsorbable} says, has absorbed them, the parents before their children. The
     * evidence is not used.
     */
    public static ProbNet absorbAllIntermediateNumericNodes(ProbNet sourceProbNet, EvidenceCase evidence) {
        ProbNet network = sourceProbNet.copy();
        
        // Get numerical variables without numerical children to start the recursion
        List<Variable> terminalNumericVariables = getNumericVariablesWithoutNumericChildren(network);
        Set<Variable> processed = new HashSet<>();
        terminalNumericVariables.forEach(v -> {
            try {
                absorbAllIntermediateNumericNodes(network, v, evidence, processed);
            } catch (ThereIsNoPotentialInNodeException e) {
                throw new UnrecoverableException(e);
            }
        });
        return network;
        
    }
    
    private static void absorbAllIntermediateNumericNodes(ProbNet network, Variable variable, EvidenceCase evidence,
                                                          Set<Variable> processed) throws ThereIsNoPotentialInNodeException {
        
        Node node = network.getNode(variable);
        List<Node> parents = node.getParents();
        for (Node parent : parents) {
            Variable parentVariable = parent.getVariable();
            if (!processed.contains(parentVariable) && isNumeric(parentVariable)) {
                absorbAllIntermediateNumericNodes(network, parentVariable, evidence, processed);
            }
        }
        if (haveParentsAndAreAllAbsorbable(node)) {
            absorbParents(network, node, evidence);
        }
        processed.add(variable);
    }
    
    
    /**
     * Returns whether the node has parents and can absorb them all: its potential is a sum, a product or a formula,
     * {@link #areAllItsParentsAbsorbable} holds, and the potential of every parent can be projected as a table.
     */
    public static boolean haveParentsAndAreAllAbsorbable(Node node) {
        return !node.getParents().isEmpty() && combinesItsParents(node) && areAllItsParentsAbsorbable(node)
                && allItsParentsAreTables(node);
    }

    /** Whether the potential of every parent can be turned into the table that is absorbed. */
    private static boolean allItsParentsAreTables(Node node) {
        for (Node parent : node.getParents()) {
            Potential potential = parent.getPotential();
            try {
                if (potential != null) {
                    potential.tableProject(null, null);
                }
            } catch (NonProjectablePotentialException e) {
                return false;
            }
        }
        return true;
    }

    /** Only a sum, a product or a formula says how to combine the values of the parents. */
    private static boolean combinesItsParents(Node node) {
        Potential potential = node.getPotential();
        return potential instanceof SumPotential || potential instanceof ProductPotential
                || potential instanceof FunctionPotential;
    }
    
    
    /**
     * The table of a parent that a sum, a product or a formula absorbs. The table of a regression also
     * carries the parent's own variable, which has a single state; it is left out.
     *
     * @throws ThereIsNoPotentialInNodeException if the parent has no potential
     */
    public static TablePotential tableOfAParentToAbsorb(Node parent)
            throws NonProjectablePotentialException, ThereIsNoPotentialInNodeException {
        Potential potential = parent.getPotential();
        if (potential == null) {
            throw new ThereIsNoPotentialInNodeException(parent.getName());
        }
        return (TablePotential) potential.tableProject(null, null).removeVariable(parent.getVariable());
    }

    /**
     * Replaces the potential of the node by one that absorbs the tables of its parents, links the node to the
     * variables of those tables instead of to its parents, and removes the parents left without children. The
     * evidence is not used.
     *
     * @throws ThereIsNoPotentialInNodeException if a parent has no potential
     */
    public static void absorbParents(ProbNet network, Node node, EvidenceCase evidence) throws ThereIsNoPotentialInNodeException {
        List<Node> parents = network.getParents(node);

        Variable nodeVariable = node.getVariable();
        ArrayList<TablePotential> parentsPotential = new ArrayList<>();
        for (Node n : parents) {
            try {
                parentsPotential.add(tableOfAParentToAbsorb(n));
            } catch (NonProjectablePotentialException e) {
                throw new UnreachableException(e);
            }
        }
        
        Potential potential = absorbParentPotentials(nodeVariable, node.getPotential(), parentsPotential,
                                                     parents.stream().map(Node::getVariable).toList(), null);
        
        for (Node parent : parents) {
            network.removeLink(parent.getVariable(), nodeVariable, true);
        }
        for (Variable variable : potential.getVariables()) {
            if (variable != nodeVariable) {
                network.addLink(variable, nodeVariable, true);
            }
        }
        // sets the new potential
        List<Potential> newPotentials = new ArrayList<>();
        newPotentials.add(potential);
        network.getNode(nodeVariable).setPotentials(newPotentials);
        // Only remove parent nodes that have no remaining children in the network.
        // In non-tree super-value structures, a parent may be shared by multiple
        // super-value nodes, so it should only be removed after all its children
        // have absorbed it.
        for (Node parent : parents) {
            if (parent.getChildren().isEmpty()) {
                network.removeNode(parent);
            }
        }
    }
    
    
    /**
     * Assumes the structure of super value verifies that there are no more than one
     * path between two utility nodes.
     *
     * @param sourceProbNet Network from which we extract the utility nodes
     *
     * @return A list of utility nodes that must be kept when we want to have a set
     * of utility nodes with an implicit sum
     */
    private static List<Variable> getUtilityNodesToKeepImplicitSum(ProbNet sourceProbNet) {
        List<Variable> nodesToKeep = getTerminalUtilityVariables(sourceProbNet);
        while (thereAreSumNodesInTheList(sourceProbNet, nodesToKeep)) {
            removeASumNode(sourceProbNet, nodesToKeep);
        }
        return nodesToKeep;
    }
    
    /**
     * @param sourceProbNet Network in which we test if there are sum nodes
     * @param nodesToKeep   List of variables (of the nodes to keep)
     *
     * @return true if there are some sum node in the list 'nodesToKeep'
     */
    private static boolean thereAreSumNodesInTheList(ProbNet sourceProbNet, List<Variable> nodesToKeep) {
        boolean thereAre = false;
        for (Variable auxVar : nodesToKeep) {
            thereAre = isSumSuperValueNode(sourceProbNet, auxVar);
            if (thereAre) break;
        }
        return thereAre;
    }
    
    /**
     * Removes the first sum node of the list and adds its parents to the list.
     *
     * @param sourceProbNet source network
     * @param nodesToKeep   list of variables of the nodes to keep
     */
    private static void removeASumNode(ProbNet sourceProbNet, List<Variable> nodesToKeep) {
        boolean removed = false;
        for (int i = 0; (i < nodesToKeep.size()) && !removed; i++) {
            Variable auxVar = nodesToKeep.get(i);
            removed = (isSumSuperValueNode(sourceProbNet, auxVar));
            if (removed) {
                nodesToKeep.remove(auxVar);
                List<Node> parentNodes = sourceProbNet.getParents(sourceProbNet.getNode(auxVar));
                nodesToKeep.addAll(ProbNet.getVariables(parentNodes));
            }
        }
    }
    
    /**
     * @param node the node to test
     *
     * @return true if all the parents of a node can be absorbed. It must be fulfill
     * three conditions: 1) It is a numeric node 2) Its parents are all
     * numeric 3) Its grandparents all have finite states or are divided into intervals
     */
    public static boolean areAllItsParentsAbsorbable(Node node) {
        
        // Verify condition 1)
        boolean areAbsorbable = getVariableType(node) == VariableType.NUMERIC;
        
        if (areAbsorbable) {
            // Verify condition 2)
            List<Node> parents = node.getParents();
            areAbsorbable = areAllVariablesOfType(parents, VariableType.NUMERIC);
            
            if (areAbsorbable) {
                // Verify condition 3)
                Set<Node> grandParents = new HashSet<>();
                parents.forEach(x -> grandParents.addAll(x.getParents()));
                List<Node> grandParentsList = new ArrayList<>(grandParents);
                areAbsorbable = grandParentsList.stream().map(BasicOperations::getVariableType)
                        .allMatch(type -> type == VariableType.FINITE_STATES || type == VariableType.DISCRETIZED);
            }
        }
        
        return areAbsorbable;
    }
    
    private static boolean areAllVariablesOfType(List<Node> nodes, VariableType type) {
        boolean areAll = true;
        
        for (Node node : nodes) {
            areAll = getVariableType(node) == type;
            if (!areAll) break;
        }
        return areAll;
    }
    
    private static VariableType getVariableType(Node node) {
        return node.getVariable().getVariableType();
    }
    
    /*
     *************************
     *************************
     *************************
     *************************
     * // TODO: check this... PARTIAL ORDER OPERATIONS. SOME OF THEM TO BE REMOVED
     *************************
     *************************
     *************************
     *************************
     *
     */
    
    /**
     * Returns the partial order of the variables of the network, as {@link #calculatePartialOrder} does.
     */
    public static List<List<Variable>> getOrder(ProbNet probNet) {
        List<List<Variable>> copyOfOrder = new ArrayList<>();
        for (List<Variable> list : calculatePartialOrder(probNet)) {
            copyOfOrder.add(new ArrayList<>(list));
        }
        return copyOfOrder;
    }
    
    /**
     * Returns the partial order of the chance and decision variables of the network, as a list of groups: for each
     * decision, from the first to the last, the chance variables observed before it that are not in an earlier group,
     * then the decision alone; the chance variables never observed come last. In a decision analysis network, the
     * variables observed before a decision are the always-observed ones and those revealed by an earlier decision or by
     * an observed variable, except those that depend on a decision not made yet.
     *
     * @throws InvalidArgumentException if the decisions cannot be ordered because the network has a cycle
     */
    public static @NotNull List<List<Variable>> calculatePartialOrder(ProbNet probNet) {
        ProbNet idCopy = probNet.copy(); // Copy influence diagram
        
        /* A partial order is a list of lists of variables. */
        
        // Get decisions (only) in elimination order
        Deque<Variable> decisions = getSequenceOfDecisions(idCopy);
        
        // Create elimination order adding chance nodes
        List<List<Variable>> partialOrder = new ArrayList<>();
        List<Node> chanceNodes = probNet.getNodes(NodeType.CHANCE);
        Set<Variable> chanceVariables = new LinkedHashSet<>();
        for (Node chanceNode : chanceNodes) {
            chanceVariables.add(chanceNode.getVariable());
        }
        List<Variable> decisionsList = new ArrayList<>(decisions);
        Collections.reverse(decisionsList);
        
        for (int i = 0; i < decisionsList.size(); i++) {
            Variable decision = decisionsList.get(i);
            Node decisionNode = probNet.getNode(decision);
            // Get nodes of the decision parents
            List<Node> parentDecisionNodes = new ArrayList<>();
            List<Node> parentsCandidates;
            if (probNet.getNetworkType() != DecisionAnalysisNetworkType.getUniqueInstance()) {
                parentsCandidates = probNet.getParents(decisionNode);
            } else {
                parentsCandidates = getVariablesKnownBefore(decisionsList, i, probNet);
            }
            for (Node parent : parentsCandidates) {
                if (parent.getNodeType() != NodeType.DECISION) {
                    if (chanceVariables.contains(parent.getVariable())) {
                        parentDecisionNodes.add(parent);
                        chanceVariables.remove(parent.getVariable());
                    }
                }
            }
            // Add parents and decision
            int numParents = parentDecisionNodes.size();
            if (numParents > 0) {
                List<Variable> decisionVariableParents = new ArrayList<>(numParents);
                for (Node parent : parentDecisionNodes) {
                    decisionVariableParents.add(parent.getVariable());
                }
                partialOrder.add(decisionVariableParents);
            }
            // Add decision variable
            partialOrder.add(Collections.singletonList(decision));
        }
        List<Variable> remainingVariables = new ArrayList<>(chanceVariables.size());
        remainingVariables.addAll(chanceVariables);
        if (!remainingVariables.isEmpty()) {
            partialOrder.add(remainingVariables);
        }
        return partialOrder;
    }
    
    /** Returns the variables of a DAN observed before the decision at {@code position} is made. */
    private static List<Node> getVariablesKnownBefore(List<Variable> decisions, int position, ProbNet probNet) {
        Set<Node> notMade = new HashSet<>();
        for (Variable decision : decisions.subList(position, decisions.size())) {
            notMade.add(probNet.getNode(decision));
        }
        Set<Node> known = new LinkedHashSet<>();
        for (Node observed : ProbNetOperations.getAlwaysObservedVariables(probNet)) {
            addIfKnown(observed, notMade, known, probNet);
        }
        for (Variable decision : decisions.subList(0, position)) {
            addRevealedBy(probNet.getNode(decision), notMade, known, probNet);
        }
        return new ArrayList<>(known);
    }
    
    /** Adds {@code node} and what it reveals to {@code known}, unless it depends on a decision not made yet. */
    private static void addIfKnown(Node node, Set<Node> notMade, Set<Node> known, ProbNet probNet) {
        if (!known.contains(node) && Collections.disjoint(ProbNetOperations.getNodeAncestors(node), notMade)) {
            known.add(node);
            addRevealedBy(node, notMade, known, probNet);
        }
    }
    
    /** Adds to {@code known} the children that {@code node} reveals in all its states, and what they reveal. */
    private static void addRevealedBy(Node node, Set<Node> notMade, Set<Node> known, ProbNet probNet) {
        for (Node child : probNet.getChildren(node)) {
            if (probNet.getLink(node, child, true).getRevealingStates().size() == node.getVariable().getStates().length) {
                addIfKnown(child, notMade, known, probNet);
            }
        }
    }
    
    /**
     * Returns the decisions of the network, the last one first: it removes the nodes without children again and
     * again, and takes the decisions in the order in which they are removed. It removes nodes from the network it
     * receives, so it must receive a copy.
     *
     * @throws InvalidArgumentException if the decisions cannot be ordered because the network has a cycle
     */
    public static Deque<Variable> getSequenceOfDecisions(ProbNet idCopy) {
        int numDecisions = idCopy.getNumNodes(NodeType.DECISION);
        Deque<Variable> decisions = new ArrayDeque<>();
        do {
            List<Node> nodes = idCopy.getNodes();
            int removed = 0;
            for (Node node : nodes) {
                if (idCopy.getNumChildren(node) == 0) {
                    if (node.getNodeType() == NodeType.DECISION) {
                        decisions.addLast(node.getVariable());
                        numDecisions--;
                    }
                    idCopy.removeNode(node);
                    removed++;
                }
            }
            // A decision is still to be placed and nothing came off, so every node left has a
            // child and there is a cycle among them: peeling the network from the outside
            // would go round for ever.
            if (removed == 0 && numDecisions > 0) {
                throw new InvalidArgumentException("idCopy",
                        "the decisions cannot be ordered because the network has a cycle");
            }
        } while (numDecisions > 0);
        return decisions;
    }
    
    /** Returns the decisions of the network in the order of {@link #calculatePartialOrder}, the first one first. */
    public static List<Variable> getAnAdmissibleOrderOfDecisions(ProbNet probNet) {
        List<Variable> decisions = new ArrayList<>();
        
        for (List<Variable> variablesSet : calculatePartialOrder(probNet)) {
            if (containsOneDecision(probNet, variablesSet)) {
                decisions.addAll(variablesSet);
            }
        }
        return decisions;
    }
    
    private static boolean containsOneDecision(ProbNet probNet, Collection<Variable> variables) {
        boolean containsOneDecision = false;
        if (variables.size() == 1) {
            for (Variable variable : variables) {
                containsOneDecision = probNet.getNode(variable).getNodeType() == NodeType.DECISION;
            }
        }
        
        return containsOneDecision;
    }
    
    /**
     * @return the partial order of the network pruned by eliminating the variables that are
     * in queryVariables or in evidenceVariables or in conditioningVariables
     * or not in variablesToEliminate, without the groups left empty
     */
    public static List<List<Variable>> projectPartialOrder(ProbNet probNet, List<Variable> queryVariables,
                                                           List<Variable> evidenceVariables, List<Variable> conditioningVariables,
                                                           List<Variable> variablesToEliminate) {
        // Remove variables
        List<List<Variable>> newOrder = new ArrayList<>();
        for (List<Variable> auxArray : calculatePartialOrder(probNet)) {
            List<Variable> cloneAuxArray = new ArrayList<>(auxArray);
            for (Variable auxVar : auxArray) {
                if (queryVariables.contains(auxVar) || evidenceVariables.contains(auxVar)
                        || conditioningVariables.contains(auxVar) || !variablesToEliminate.contains(auxVar)) {
                    cloneAuxArray.remove(auxVar);
                }
            }
            newOrder.add(cloneAuxArray);
            
        }
        // Copy the non empty array lists
        List<List<Variable>> newOrder2 = new ArrayList<>();
        
        for (List<Variable> auxArray : newOrder) {
            if (!auxArray.isEmpty()) {
                newOrder2.add(auxArray);
            }
        }
        return newOrder2;
    }
    
    /** Returns the number of variables in the partial order of the network: its chance and decision variables. */
    public static int getNumVariables(ProbNet probNet) {
        List<List<Variable>> partialOrder = calculatePartialOrder(probNet);
        return partialOrder.stream().filter(Objects::nonNull).mapToInt(List::size).sum();
    }
    
    /** Returns a partial order with a single group that holds all the chance and decision variables of the network. */
    public static List<List<Variable>> resetPartialOrderToTrivial(ProbNet probNet) {
        List<Variable> variables = probNet.getChanceAndDecisionVariables();
        List<List<Variable>> variablesOrder = new ArrayList<>();
        variablesOrder.add(variables);
        List<List<Variable>> partialOrder = new ArrayList<>(variablesOrder);
        return partialOrder;
    }
    
    /** Returns a copy of the network that keeps, of its utility nodes, only those without children. */
    public static ProbNet removeSuperValueNodes(ProbNet sourceProbNet, EvidenceCase evidence) {
        return removeSuperValueNodes(sourceProbNet, evidence, false, false, null);
    }
    
    /**
     * Returns a copy of the network without some of its utility nodes. It only removes nodes: it does not compute any
     * utility function, and the evidence is not used.
     *
     * @param keepComponents        if true, the copy keeps every node
     * @param leaveImplicitSum      if true, and {@code utilityVariableToKeep} is null, the copy keeps the utility nodes
     *                              without children, each sum node among them replaced by its parents, again and
     *                              again; if false, it keeps the utility nodes without children
     * @param utilityVariableToKeep if not null, the only utility node that the copy keeps
     */
    //TODO This method should never be used as we are moving from the UTILITY / SUPER-VALUE nodes ideas to the DISCRETE / NUMERIC ones.
    public static ProbNet removeSuperValueNodes(ProbNet sourceProbNet, EvidenceCase evidence, boolean keepComponents,
                                                boolean leaveImplicitSum, Variable utilityVariableToKeep) {
        ProbNet network = sourceProbNet.copy();
        List<Node> utilityNodes = network.getNodes(NodeType.UTILITY);
        if (!keepComponents) {
            List<Variable> nodesToKeep;
            if (utilityVariableToKeep == null) {
                if (leaveImplicitSum) {
                    // Get the nodes such as there is an implicit sum
                    // between them
                    nodesToKeep = getUtilityNodesToKeepImplicitSum(sourceProbNet);
                } else {
                    nodesToKeep = getTerminalUtilityVariables(sourceProbNet);
                }
            } else {
                nodesToKeep = new ArrayList<>();
                nodesToKeep.add(utilityVariableToKeep);
            }
            for (Node utilityNode : utilityNodes) {
                if (!nodesToKeep.contains(utilityNode.getVariable())) {
                    network.removeNode(utilityNode);
                }
            }
        }
        return network;
    }
    
    
}
