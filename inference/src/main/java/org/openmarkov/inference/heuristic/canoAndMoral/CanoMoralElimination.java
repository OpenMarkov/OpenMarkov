/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.heuristic.canoAndMoral;

import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Implements the heuristic triangulation algorithm defined by <cite>Andres
 * Cano and Serafin Moral</cite> in <cite>Heuristic Algorithms for the  Triangulation of Graphs</cite>.
 * Among the variables of the last group still to eliminate, it chooses the one with the smallest ratio between
 * the size of the clique its elimination creates and the sum of the sizes of the maximal cliques that contain it
 * among its neighbours; on a tie, the last one examined. The size of a clique is the product of the numbers of
 * states of its variables.
 *
 * @author Manuel arias
 * @version 1.0
 * @since OpenMarkov 1.0
 */
public class CanoMoralElimination extends EliminationHeuristic {
    
    // Attributes
    /**
     * Stores a copy of the {@code Node} {@code Graph}
     */
    private final ProbNet graph;
    
    /**
     * For each group of variables to eliminate, the nodes of {@link #graph} that are still to eliminate.
     */
    private final List<Set<Node>> listOfSetsOfNodes;
    
    // Constructor
    public CanoMoralElimination(ProbNet probNet, List<List<Variable>> variablesToEliminate) {
        super(probNet, variablesToEliminate);
        graph = probNet.copy();
        listOfSetsOfNodes = new ArrayList<Set<Node>>();
        for (Collection<Variable> listOfVariables : variablesToEliminate) {
            Set<Node> nodes = new LinkedHashSet<Node>();
            listOfSetsOfNodes.add(nodes);
            for (Variable variable : listOfVariables) {
                nodes.add(graph.getNode(variable));
            }
        }
    }
    
    // Methods
    
    /**
     * @return Set of Nodes to explore: the last group that is not empty, or null if all are
     */
    private Set<Node> getLastNonEmptySetOfNodes() {
        int indexSetsOfNodes = listOfSetsOfNodes.size() - 1;
        while (indexSetsOfNodes >= 0 && listOfSetsOfNodes.get(indexSetsOfNodes).isEmpty()) {
            indexSetsOfNodes--;
        }
        return indexSetsOfNodes >= 0 ? listOfSetsOfNodes.get(indexSetsOfNodes) : null;
    }
    
    @Override
    public Variable getVariableToDelete() {
        Set<Node> setOfNodes = getLastNonEmptySetOfNodes();
        Node toDeleteNode = null;
        // Heuristic algorithm from Andres Cano and Serafin Moral
        double H6 = Double.MAX_VALUE;
        if (setOfNodes != null) {
            for (Node node : setOfNodes) {
                double createdCliqueSize = createdCliqueSize(node);
                double sumCliqueSizes = sumCliqueSizes(node);
                double auxH6;
                if (sumCliqueSizes != 0) {
                    auxH6 = createdCliqueSize / sumCliqueSizes;
                } else if (createdCliqueSize > 0) {
                    auxH6 = Double.MAX_VALUE;
                } else {
                    auxH6 = 1.0;
                }
                if (auxH6 <= H6 && setOfNodes.contains(node)) {
                    H6 = auxH6;
                    toDeleteNode = node;
                }
            }
        }
        return toDeleteNode != null ? toDeleteNode.getVariable() : null;
    }
    
    /**
     * Calculates the heuristic metric <i>S(i)</i>: size of the clique created
     * by deleting the <i>i</i> node
     *
     * @return The heuristic metric <i>S(i)</i>. {@code long}.
     */
    private long createdCliqueSize(Node toDeleteNode) {
        Set<Node> neighbors = new LinkedHashSet<Node>(toDeleteNode.getNeighbors());
        Set<Node> allNodes = new LinkedHashSet<Node>(graph.getNodes());
        allNodes.remove(toDeleteNode);
        return getCliqueSize(getMaxClique(neighbors, allNodes));
    }
    
    /**
     * @param seed     Set of nodes that must be expanded to find the maximum clique
     *                 that contains the seed. {@code Set} of {@code Node}
     * @param allNodes Set of nodes among which maximum clique will be searched. {@code Set} of {@code Node}
     *
     * @return Maximum clique that contains {@code seed}. {@code Set} of {@code Node}
     */
    private static Set<Node> getMaxClique(Set<Node> seed, Set<Node> allNodes) {
        // 1. Get seed neighbors
        Set<Node> neighbors = new LinkedHashSet<Node>();
        for (Node node : seed) {
            neighbors.addAll(node.getNeighbors());
        }
        
        // 2. Remove nodes outside allNodes and nodes in seed
        Set<Node> toDelete = new LinkedHashSet<Node>(seed);
        for (Node node : neighbors) {
            if (!allNodes.contains(node)) {
                toDelete.add(node);
            }
        }
        neighbors.removeAll(toDelete);
        
        // 3. Get nodes in neighbors whose neighbors contains all the nodes in seed
        Set<Node> candidates = new LinkedHashSet<Node>();
        for (Node node : neighbors) {
            Set<Node> nodeNeighbors = new LinkedHashSet<Node>(node.getNeighbors());
            nodeNeighbors.add(node);
            if (nodeNeighbors.containsAll(seed)) {
                candidates.add(node);
            }
        }
        
        // 4. Expand seed recursively; if no expansion is possible, the seed itself is the maximal clique
        Set<Node> maxClique = seed;
        long maxCliqueSize = getCliqueSize(seed);
        for (Node node : candidates) {
            Set<Node> expandedSeed = new LinkedHashSet<Node>(seed);
            expandedSeed.add(node);
            Set<Node> maxCliqueCandidate = getMaxClique(expandedSeed, allNodes);
            long maxCliqueCandidateSize = getCliqueSize(maxCliqueCandidate);
            if (maxCliqueCandidateSize > maxCliqueSize) {
                maxCliqueSize = maxCliqueCandidateSize;
                maxClique = maxCliqueCandidate;
            }
        }

        return maxClique;
    }
    
    /**
     * @return clique size = product of the number of states of each variable, or 0 if {@code clique} is
     * {@code null}. {@code long}
     */
    public static long getCliqueSize(Collection<Node> clique) {
        long cliqueSize;
        if (clique == null) {
            cliqueSize = 0;
        } else {
            cliqueSize = 1;
            for (Node node : clique) {
                cliqueSize *= node.getVariable().getNumStates();
            }
        }
        return cliqueSize;
    }
    
    /**
     * Calculates the heuristic metric <i>C(i)</i>: sum of clique sizes in the
     * subgraph of <i>X<sub>i</sub></i> and its adjacent nodes.
     */
    private static long sumCliqueSizes(Node centerNode) {
        
        // 1. Initialize. Create a candidate to clique per each neighbor to the received node
        List<Node> neighbors = centerNode.getNeighbors();
        List<Set<Node>> candidateCliques = new ArrayList<Set<Node>>();
        for (Node neighborNode : neighbors) {
            Set<Node> neighborSet = new LinkedHashSet<Node>();
            neighborSet.add(centerNode);
            neighborSet.add(neighborNode);
            candidateCliques.add(neighborSet);
        }
        
        // 2. Get the maximal clique per each candidate
        // Set in which the maximal clique will be searched:
        Set<Node> allNodes = new LinkedHashSet<Node>(neighbors);
        allNodes.add(centerNode);
        
        // Set of maximal cliques
        List<Set<Node>> maximalCliques = new ArrayList<Set<Node>>();

        for (int numCandidate = 0; numCandidate < candidateCliques.size(); numCandidate++) {
            Set<Node> maximalClique = getMaxClique(candidateCliques.get(numCandidate), allNodes);
            // Add only if not already subsumed by an existing maximal clique
            int numMaximalCliques = maximalCliques.size();
            int i;
            for (i = 0; i < numMaximalCliques && !maximalCliques.get(i).containsAll(maximalClique); i++) {
            }
            if (i == numMaximalCliques) {
                maximalCliques.add(maximalClique);
            }
        }
        
        long sumCliqueSizes = 0;
        for (Set<Node> clique : maximalCliques) {
            sumCliqueSizes += getCliqueSize(clique);
        }
        
        return sumCliqueSizes;
    }
    
    public String toString() {
        return nodesToEliminate.toString();
    }
    
    /**
     * Also removes the node of the removed variable from the copy of the network and from the groups of nodes.
     */
    @Override public void afterEditExecutes(PNEdit edit) {
        super.afterEditExecutes(edit);
        Variable variableToDelete = getEventVariable(edit);
        if (variableToDelete != null) {
            Node nodeToDelete = graph.getNode(variableToDelete);
            // Create a clique with the siblings of this node
            List<Node> neighbors = nodeToDelete.getNeighbors();
            createClique(neighbors);
            
            graph.removeNode(nodeToDelete); // Eliminate the node and its links
            for (Set<Node> set : listOfSetsOfNodes) {
                set.remove(nodeToDelete);
            }
        }
    }
    
    /**
     * Creates an undirected {@code Link} for each pair of nodes that are not siblings; it does not add them to any
     * graph.
     */
    private static void createClique(List<Node> nodes) {
        int numSiblings = nodes.size();
        for (int i = 0; i < numSiblings - 1; i++) {
            Node node1 = nodes.get(i);
            for (int j = i + 1; j < numSiblings; j++) {
                Node node2 = nodes.get(j);
                if (!node1.isSibling(node2)) {
                    new Link(node1, node2, false);
                }
            }
        }
    }
    
}
