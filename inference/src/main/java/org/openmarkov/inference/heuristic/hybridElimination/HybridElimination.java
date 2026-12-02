/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.heuristic.hybridElimination;

import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.TablePotential;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Implements the heuristic triangulation algorithm for Simple Markov Models.
 * Among the variables of the last group still to eliminate, it chooses the one with the smallest ratio between the
 * size of the clique its elimination creates and the sum of the sizes of the cliques among it and its neighbours,
 * as in the heuristic of Andres Cano and Serafin Moral. The size of a clique is the product of the numbers of states
 * of its variables.
 *
 * @author mkpalacio
 * @version 1.0
 * @since OpenMarkov 1.0
 */
public class HybridElimination extends EliminationHeuristic {
    
    // Attributes
    /**
     * The {@code Graph} triangulated.
     */
    private ProbNet triangulatedNet;
    
    // Constructor
    
    public HybridElimination(ProbNet probNet, List<List<Variable>> variablesToEliminate) {
        super(probNet, variablesToEliminate);
        // Creates an undirected graph to be used for triangulation
        triangulatedNet = probNet.copy();
        //triangulatedNet.removeConstraint(NetworkTypeConstraint.class);
        //triangulatedNet.removeConstraint(OnlyDirectedLinks.class);
        removeSuperValueNodes();
		/*nodesToEliminate = new ArrayList<Node>();
		for (Variable variable : variablesToEliminate) {
			nodesToEliminate.add(triangulatedNet.getNode(variable));
		}*/
    }
    
    /**
     * @return A {@code long} integer. Clique size = the product of the
     * cardinalities of the variables stored in the nodes.
     */
    public static long cliqueSize(Collection<Node> collection) {
        long result = 1;
        for (Node node : collection) {
            result *= node.getVariable().getNumStates();
        }
        return result;
    }
    
    /**
     * Projects the potentials of {@code network} on {@code evidence} as tables and builds a Markov network with them,
     * leaving out the constant ones that have no effect: utilities of value 0 and probabilities of value 1.
     *
     * @throws NonProjectablePotentialException if a potential cannot be projected
     */
    public static ProbNet projectTablesAndBuildMarkovDecisionNetwork(ProbNet network, EvidenceCase evidence)
            throws NonProjectablePotentialException {
        List<TablePotential> returnedProjectedPotentials = network.tableProjectPotentials(evidence);
        List<TablePotential> projectedPotentials = new ArrayList<>();
        
        for (TablePotential potential : returnedProjectedPotentials) {
            if (!potential.getVariables().isEmpty()) {
                projectedPotentials.add(potential);
            } else {
                if (potential.isAdditive()) {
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
        }
        
        ProbNet markovNetworkInference = network.buildMarkovDecisionNetwork(projectedPotentials);
        
        return markovNetworkInference;
    }
    
    /**
     * In {@link #triangulatedNet}, links each utility node that has utility parents from the nodes that
     * {@link #getChanceAncestors(Variable, List)} finds for it, and removes the links from its utility parents.
     */
    private void removeSuperValueNodes() {
        List<Variable> utilityVariables = triangulatedNet.getVariables(NodeType.UTILITY);
        List<Node> nodes = new ArrayList<Node>(0);
        // add links between supervalue nodes and the next chance nodes
        for (Variable utilityVariable : utilityVariables) {
            if (isSuperValueNode(utilityVariable)) {
                getChanceAncestors(utilityVariable, nodes);
                for (Node ancestor : nodes) {
                    triangulatedNet.addLink(ancestor.getVariable(), utilityVariable, true);
                    
                }
                nodes.clear();
            }
        }
        //remove links between supervalue nodes and  their utility parents
        for (Variable utilityVariable : utilityVariables) {
            if (isSuperValueNode(utilityVariable)) {
                Node utilityNode = triangulatedNet.getNode(utilityVariable);
                //ArrayList<Node> parent =  utilityNode.getParents();
                for (Node parent : utilityNode.getParents()) {
                    if (parent.getNodeType() == NodeType.UTILITY) {
                        triangulatedNet.removeLink(parent.getVariable(), utilityVariable, true);
                        
                    }
                }
            }
        }
        
    }
    
    /**
     * Adds to {@code parents} the parents of the node of {@code utilityVariable} that are not utility nodes, the
     * parents of its utility parents without utility parents and, in the same way, those of its utility parents with
     * utility parents.
     */
    private void getChanceAncestors(Variable utilityVariable, List<Node> parents) {
        Node utilityNode = triangulatedNet.getNode(utilityVariable);
        
        for (Node parent : utilityNode.getParents()) {
            if ((parent.getNodeType() == NodeType.UTILITY) && (isSuperValueNode(parent.getVariable()))) {
                getChanceAncestors(parent.getVariable(), parents);
            } else if (parent.getNodeType() == NodeType.UTILITY) {
                parents.addAll(parent.getParents());
            } else {
                parents.add(parent);
            }
        }
        
    }
    
    // Methods
    
    @SuppressWarnings("unused")
    private static Node getNoUtilityAncestor(Node node) {
        if (node.getNodeType() == NodeType.UTILITY) {
            return HybridElimination.getNoUtilityAncestor(node);
        }
        return node;
    }
    
    /**
     * Returns whether the node of the variable has at least one utility parent.
     *
     * @param utilityVariable the variable to test
     */
    private boolean isSuperValueNode(Variable utilityVariable) {
        Node utilityNode = triangulatedNet.getNode(utilityVariable);
        int numOfUtilityParents = 0;
        for (Node parent : utilityNode.getParents()) {
            if (parent.getNodeType() == NodeType.UTILITY) {
                if ((numOfUtilityParents++) >= 2)
                    ;
                return true;
            }
        }
        return false;
    }
    
    /**
     * Applies the algorithm
     *
     * @return A triangulated undirected graph.
     */
    public ProbNet getTriangulatedGraph() throws NonProjectablePotentialException {
        List<Node> deletionSequence = getDeletionSequence();
        triangulate(deletionSequence);
        return triangulatedNet;
    }
    
    /**
     * Also removes the node of the removed variable, and its links, from the copy of the network.
     */
    @Override public void afterEditExecutes(PNEdit edit) {
        super.afterEditExecutes(edit);
        Variable variableToDelete = getEventVariable(edit);
        if (variableToDelete != null) {
            Node nodeToDelete = triangulatedNet.getNode(variableToDelete);
            // Create a clique with the siblings of this node
            List<Node> siblings = nodeToDelete.getSiblings();
            createClique(siblings);
            
            // Eliminate the node and its links
            triangulatedNet.removeLinks(nodeToDelete);
            triangulatedNet.removeNode(nodeToDelete);
        }
    }
    
    /**
     * Triangulate the graph given the deletion sequence
     */
    public void triangulate(List<Node> deletionSequence) {
        // Creates an array of booleans for each node in the deletion sequence
        List<Node> nodeList = triangulatedNet.getNodes();
        int nodeListSize = nodeList.size();
        Map<Integer, Node> eliminated = new HashMap<Integer, Node>(nodeListSize);
        
        for (Node toDelete : deletionSequence) {
            // Collect the neighbors nodes to each node in the deletion sequence
            List<Node> notDeletedNeighbors = collectNeighbors(eliminated, toDelete);
            
            // Adds links between the collected filtered nodes
            createClique(notDeletedNeighbors);
        }
    }
    
    @Override
    public Variable getVariableToDelete() {
        Node toDeleteNode = null;
        // Heuristic algorithm from Andres Cano and Serafin Moral
        double H6 = Double.MAX_VALUE, aux;
        for (int i = nodesToEliminate.size() - 1; i >= 0 && toDeleteNode == null; i--) {
            for (Node node : nodesToEliminate.get(i)) {
                double createdCliqueSize = createdCliqueSize(node);
                double sumCliqueSizes = sumCliqueSizes(node);
                aux = createdCliqueSize / sumCliqueSizes;
                if (aux < H6) {
                    H6 = aux;
                    toDeleteNode = node;
                }
            }
        }
        if (toDeleteNode == null) {
            return null;
        }
        return toDeleteNode.getVariable();
    }
    
    /**
     * Collect the neighbors nodes of a node that belongs to the deletion
     * sequence excluding the nodes of the eliminated array. Also adds
     * {@code nodeToDelete} to {@code eliminated}, under its hash code.
     *
     * @return Not deleted neighbors (an {@code ArrayList} of
     * {@code node}s)
     */
    public static List<Node> collectNeighbors(Map<Integer, Node> eliminated, Node nodeToDelete) {
        List<Node> neighbors = nodeToDelete.getNeighbors();
        eliminated.put(nodeToDelete.hashCode(), nodeToDelete);//Delete this node
        List<Node> notDeletedNeighbors = new ArrayList<Node>();
        for (Node node : neighbors) { // Filter the collected nodes
            if (!eliminated.containsValue(node)) {
                notDeletedNeighbors.add(node);
            }
        }
        return notDeletedNeighbors;
    }
    
    /**
     * Creates an undirected {@code Link} for each pair of nodes in the collection
     * received that are not siblings; it does not add them to any graph.
     */
    public static void createClique(Collection<? extends Node> nodes) {
        for (Node node1 : nodes) {
            for (Node node2 : nodes) {
                if ((node1 != node2) && (!node1.isSibling(node2))) {
                    new Link<Node>(node1, node2, false);
                }
            }
        }
    }
    
    /**
     * @return An ordered list of nodes in an {@code List}
     */
    private List<Node> getDeletionSequence() throws NonProjectablePotentialException {
        List<Node> nodesUndirected = triangulatedNet.getNodes();
        int numNodes = nodesUndirected.size();
        int[] ordering = new int[numNodes];
        List<Node> deletionSequence = new ArrayList<Node>(numNodes);
        
        List<Variable> variablesUndirected = new ArrayList<Variable>(numNodes);
        for (Node node : nodesUndirected) {
            variablesUndirected.add(node.getVariable());
        }
        
        // Builds the deletion sequence
        for (int i = 0; i < numNodes; i++) {
            Node toDeleteNode = triangulatedNet.getNode(getVariableToDelete());
            
            // Store the node
            ordering[i] = variablesUndirected.indexOf(toDeleteNode.getVariable());
            
            // Create a clique with the siblings of this node
            List<Node> siblings = toDeleteNode.getSiblings();
            createClique(siblings);
            
            // Eliminate the node and its links
            triangulatedNet.removeLinks(toDeleteNode);
        }
            triangulatedNet = projectTablesAndBuildMarkovDecisionNetwork(probNet, null);
        
        // Builds the pointers array to the deletion sequence from the ordering
        nodesUndirected = triangulatedNet.getNodes();
        for (int i = 0; i < numNodes; i++) {
            deletionSequence.add(nodesUndirected.get(ordering[i]));
        }
        return deletionSequence;
    }
    
    /**
     * Calculates the heuristic metric <i>S(i)</i>: size of the clique created
     * by deleting the <i>i</i> node
     *
     * @return The heuristic metric <i>S(i)</i>. {@code long}.
     */
    private static long createdCliqueSize(Node toDeleteNode) {
        return cliqueSize(toDeleteNode.getNeighbors());
    }
    
    /**
     * Calculates the heuristic metric <i>C(i)</i>: sum of clique sizes in the
     * subgraph of <i>X<sub>i</sub></i> and its adjacent nodes.
     */
    private static long sumCliqueSizes(Node center) {
        // Obtains the subgraph
        List<Node> subgraph = center.getNeighbors();
        List<Set<Node>> cliques = getSubgraphCliques(center, subgraph);
        long sum = 0;
        for (Set<Node> clique : cliques) {
            sum += cliqueSize(clique);
        }
        return sum;
    }
    
    /**
     * A node (called center) and its neighbors constitute a subgraph.
     * This method calculates the subgraph cliques.
     *
     * @param subgraph The {@code center} neighbors
     *
     * @return An {@code ArrayList} with the cliques in
     * {@code HashSet}s
     */
    private static List<Set<Node>> getSubgraphCliques(Node center, List<Node> subgraph) {
        List<Set<Node>> cliques = new ArrayList<Set<Node>>();
        List<Set<Node>> newCliques;
        // First clique
        Set<Node> firstClique = new HashSet<Node>();
        firstClique.add(center);
        cliques.add(firstClique);
        
        // For each node adds that node to each clique (if it is possible).
        // Otherwise creates a new clique with the intersection of the neighbors
        // of that node with the clique
        for (Node node : subgraph) {
            newCliques = new ArrayList<Set<Node>>();
            Set<Node> siblingsNode = new HashSet<Node>(node.getSiblings());
            for (Set<Node> clique : cliques) {
                if (siblingsNode.containsAll(clique)) {
                    clique.add(node);
                } else {
                    Set<Node> newClique = new HashSet<Node>(clique);
                    newClique.retainAll(siblingsNode);
                    newClique.add(node);
                    newCliques.add(newClique);
                }
            }
            
            // Elimination of redundant cliques
            int numNewCliques = newCliques.size();
            boolean[] eliminated = new boolean[numNewCliques];
            for (int i = 0; i < numNewCliques; i++) {
                eliminated[i] = false;
            }
            List<Set<Node>> toEliminate = new ArrayList<Set<Node>>();
            for (int i = 0; i < numNewCliques - 1; i++) {
                if (!eliminated[i]) {
                    Set<Node> clique_i = newCliques.get(i);
                    for (int j = i + 1; j < numNewCliques; j++) {
                        if (!eliminated[j]) {
                            Set<Node> clique_j = newCliques.get(j);
                            if (clique_i.containsAll(clique_j)) {
                                toEliminate.add(clique_j);
                                eliminated[j] = true;
                            } else {
                                if (clique_j.containsAll(clique_i)) {
                                    toEliminate.add(clique_i);
                                    eliminated[i] = true;
                                }
                            }
                        }
                    }
                }
            }
            for (Set<Node> clique : toEliminate) {
                newCliques.remove(clique);
            }
            
            // Elimination of newCliques included in Cliques or vice versa
            numNewCliques = newCliques.size();
            int numCliques = cliques.size();
            eliminated = new boolean[numCliques];
            boolean[] eliminatedNew = new boolean[numNewCliques];
            for (int i = 0; i < numCliques; i++) {
                eliminated[i] = false;
            }
            for (int i = 0; i < numNewCliques; i++) {
                eliminatedNew[i] = false;
            }
            toEliminate = new ArrayList<Set<Node>>();
            List<Set<Node>> toEliminateNew = new ArrayList<Set<Node>>();
            // Comparison between new and old cliques
            for (int i = 0; i < numNewCliques; i++) {
                if (!eliminatedNew[i]) {
                    Set<Node> newClique = newCliques.get(i);
                    for (int j = 0; j < numCliques; j++) {
                        if (!eliminated[j]) {
                            Set<Node> clique = cliques.get(j);
                            if (newClique.containsAll(clique)) {
                                eliminated[j] = true;
                                toEliminate.add(clique);
                            } else {
                                if (clique.containsAll(newClique)) {
                                    eliminatedNew[i] = true;
                                    toEliminateNew.add(newClique);
                                    j = numCliques;
                                }
                            }
                        }
                    }
                }
            }
            
            // Eliminate redundant cliques
            for (Set<Node> clique : toEliminate) {
                cliques.remove(clique);
            }
            for (Set<Node> clique : toEliminateNew) {
                newCliques.remove(clique);
            }
            
            // Adds the new cliques to cliques collection
            cliques.addAll(newCliques);
        }
        
        return cliques;
    }
    
    public String toString() {
        return nodesToEliminate.toString();
    }
}
