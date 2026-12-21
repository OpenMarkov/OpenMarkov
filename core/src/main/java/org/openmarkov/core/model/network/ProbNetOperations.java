/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network;

import org.apache.commons.math3.exception.MathIllegalArgumentException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.ThereIsNoPotentialInNodeException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.expression.ReferencedExpression;
import org.openmarkov.core.inference.InferenceOptions;
import org.openmarkov.core.inference.PartialOrderDAN;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.modelUncertainty.ExactFunction;
import org.openmarkov.core.model.network.modelUncertainty.ProbDensFunction;
import org.openmarkov.core.model.network.modelUncertainty.ProbDensFunctionManager;
import org.openmarkov.core.model.network.modelUncertainty.UncertainValue;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UncertainTablePotential;
import org.openmarkov.core.model.network.potential.UniformPotential;
import org.openmarkov.core.model.network.potential.UnivariateDistrPotential;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Static operations on a {@code ProbNet}: pruning, projection of evidence, topological sorting, conversion of numeric
 * variables into finite-states ones, and queries about the decisions and the asymmetries of the network.
 *
 * @author Manuel Arias
 */
public class ProbNetOperations {
    
    // Methods
    
    /**
     * Performs prune operation in these steps:
     *
     * <ol>
     * <li>Copy the received {@code ProbNet}.
     * <li>Remove barren nodes from the copied {@code ProbNet}.
     * <li>Remove unreachable nodes from {@code variablesOfInterest} given
     * the {@code variablesOfEvidence}.
     * </ol>
     *
     * @param probNet             Network, which is not modified
     * @param evidence            Evidence
     * @param variablesOfInterest Collection of the variables of interest
     *
     * @return the pruned copy of {@code probNet}
     */
    public static ProbNet getPruned(ProbNet probNet, Collection<Variable> variablesOfInterest, EvidenceCase evidence) {
        ProbNet prunedProbNet = probNet.copy();
        HashSet<Variable> variablesOfInterest2 = new HashSet<>(variablesOfInterest);
        HashSet<Variable> variablesOfEvidence2 = new HashSet<>(evidence.getVariables());
        prunedProbNet = removeBarrenNodes(prunedProbNet, variablesOfInterest2, variablesOfEvidence2);
        prunedProbNet = removeUnreachableNodes(prunedProbNet, variablesOfInterest2, variablesOfEvidence2);
        return prunedProbNet;
    }
    
    /**
     * Projects the evidence in the {@code probNet} potentials and remove
     * evidence variables: each potential that contains an evidence variable is
     * replaced by its projection on the evidence, which is discarded if it has
     * no variables left or has one that is not in the network.
     *
     * @throws NonProjectablePotentialException if a potential cannot be projected on the evidence
     */
    public static void projectEvidence(ProbNet probNet, EvidenceCase evidence) throws NonProjectablePotentialException {
        List<Variable> variables = evidence.getVariables();
        for (Variable variable : variables) {
            List<Potential> potentials = probNet.getPotentials(variable);
            for (Potential potential : potentials) {
                probNet.removePotential(potential);
                Potential newPotential = potential.tableProject(evidence, null);
                if (newPotential.getNumVariables() > 0) {
                    boolean containVariables = true;
                    for (Variable potentialVariable : newPotential.getVariables()) {
                        containVariables &= (probNet.getNode(potentialVariable) != null);
                    }
                    if (containVariables) {
                        probNet.addPotential(newPotential);
                    }
                }
            }
            probNet.removeNode(probNet.getNode(variable));
        }
    }
    
    /**
     * @return {@code true} if {@code node} has at least a neighbor
     * other than those in {@code nodes}
     */
    public static boolean hasNeighborsOutside(GraphNetwork probNet, Node node, Collection<Node> nodes) {
        boolean hasNeighborsOutside = false;
        boolean neighborIsInList; // aux for the for-loop
        for (Node neighbor : probNet.getNeighbors(node)) {
            neighborIsInList = false;
            for (Node cliqueNode : nodes) {
                if (neighbor == cliqueNode) {
                    neighborIsInList = true;
                    break;
                }
            }
            if (!neighborIsInList) {
                hasNeighborsOutside = true;
                break;
            }
        }
        return hasNeighborsOutside;
    }
    
    /**
     * Remove from {@code prunedProbNet} the barren nodes, those that:
     * <ol>
     * <li>Are not included in {@code variablesOfInterest}
     * <li>Are not included in {@code variablesOfEvidence}
     * <li>Have no children or all its children are barren nodes.
     * </ol>
     *
     * @param variablesOfEvidence Variables of evidence
     * @param variablesOfInterest Variables of interest
     *
     * @return {@code prunedProbNet} itself, without barren nodes.
     */
    public static ProbNet removeBarrenNodes(ProbNet prunedProbNet, Collection<Variable> variablesOfInterest,
                                            HashSet<Variable> variablesOfEvidence) {
        HashSet<Node> barrenNodes = new HashSet<>();
        List<Node> nodes = prunedProbNet.getNodes();
        for (Node node : nodes) {
            if (node.getNumChildren() == 0) {
                Variable variable = node.getVariable();
                if (!variablesOfInterest.contains(variable) && !variablesOfEvidence.contains(variable)) {
                    barrenNodes.add(node);
                }
            }
        }
        HashSet<Node> newBarrenNodes = new HashSet<>(barrenNodes);
        boolean foundBarrenNodes = !newBarrenNodes.isEmpty();
        while (foundBarrenNodes) {
            foundBarrenNodes = false;
            List<Node> listNewBarrenNodes = new ArrayList<>(newBarrenNodes);
            for (Node node : listNewBarrenNodes) {
                newBarrenNodes.remove(node);
                List<Node> parents = node.getParents();
                for (Node parent : parents) {
                    Variable parentVariable = parent.getVariable();
                    if (!variablesOfInterest.contains(parentVariable) && !variablesOfEvidence.contains(parentVariable)
                            && !barrenNodes.contains(parent)) {
                        List<Node> childrenOfParent = parent.getChildren();
                        boolean allChildrenBarren = true;
                        int numChildren = childrenOfParent.size();
                        if (numChildren > 1) { // at least one children is
                            // barren
                            for (int i = 0; allChildrenBarren && i < numChildren; i++) {
                                Node child = childrenOfParent.get(i);
                                allChildrenBarren &= barrenNodes.contains(child);
                            }
                        }
                        if (allChildrenBarren) {
                            newBarrenNodes.add(parent);
                            foundBarrenNodes = true;
                        }
                    }
                }
            }
            if (foundBarrenNodes) {
                barrenNodes.addAll(newBarrenNodes);
            }
        }
        // Remove barren nodes
        for (Node node : barrenNodes) {
            prunedProbNet.removeNode(node);
        }
        return prunedProbNet;
    }
    
    /**
     * Removes the nodes that are not connected to the variables of interest by
     * a path that the evidence leaves open. The nodes of the variables of
     * interest and their neighbors are always kept.
     *
     * @return {@code probNet} itself
     */
    public static ProbNet removeUnreachableNodes(ProbNet probNet, Collection<Variable> variablesOfInterest,
                                                 HashSet<Variable> variablesOfEvidence) {
        // Gets nodes of interest and adds nodes connected to them
        UniqueStack<Node> nodesToExplore = new UniqueStack<>();
        Set<Node> nodesToKeep = new HashSet<>();
        
        // Store nodes of variablesOfInterest in nodesToKeep
        for (Variable variable : variablesOfInterest) {
            nodesToKeep.add(probNet.getNode(variable));
        }
        
        // Add neighbors of variablesOfInterest as nodesToKeep and store them in
        // nodesToExplore
        HashSet<Node> nodesToKeepClon = new HashSet<>(nodesToKeep);
        for (Node node : nodesToKeepClon) {
            List<Node> neighbors = node.getNeighbors();
            for (Node neighbor : neighbors) {
                if (!nodesToKeep.contains(neighbor)) {
                    nodesToKeep.add(neighbor);
                    nodesToExplore.push(neighbor);
                }
            }
        }
        
        // Store evidence nodes and nodes in collections
        Set<Node> hashEvidenceNodes = getEvidenceNodes(probNet, variablesOfEvidence);
        Set<Node> evidenceAndAncestors = getNodesAndAncestors(hashEvidenceNodes);
        
        // For each interest node, finds connected nodes via valid paths.
        while (!nodesToExplore.empty()) {
            Node node = nodesToExplore.pop();
            
            // Find head to head connected nodes: X->Y<-Z and
            // Y is evidence or Y has a descendent that is evidence
            if (evidenceAndAncestors.contains(node)) {
                List<Node> parents = node.getParents();
                int parentsSize = parents.size();
                for (int i = 0; i < parentsSize - 1; i++) {
                    Node parentI = parents.get(i);
                    boolean toKeepI = nodesToKeep.contains(parentI);
                    for (int j = i + 1; j < parentsSize; j++) {
                        Node parentJ = parents.get(j);
                        boolean toKeepJ = nodesToKeep.contains(parentJ);
                        if (toKeepI && !toKeepJ) {
                            pushInExploreAndAddToKeep(parentJ, nodesToExplore, nodesToKeep);
                        } else if (!toKeepI && toKeepJ) {
                            pushInExploreAndAddToKeep(parentI, nodesToExplore, nodesToKeep);
                            toKeepI = true;
                        }
                    }
                }
            }
            // X has a children Y that is part of the evidence or an ancestor of it
            List<Node> xChildren = node.getChildren();
            for (Node child : xChildren) {
                if (evidenceAndAncestors.contains(child)) {
                    pushInExploreAndAddToKeep(child, nodesToExplore, nodesToKeep);
                }
            }
            
            // Find not head to head connected nodes:
            // X->Y->Z, X<-Y<-Z and X<-Y->Z
            if (!hashEvidenceNodes.contains(node)) {
                List<Node> children = node.getChildren();
                List<Node> parents = node.getParents();
                int numChildren = children.size();
                for (int i = 0; i < numChildren; i++) {
                    Node child = children.get(i);
                    boolean childInNodesToKeep = nodesToKeep.contains(child);
                    // X->Y->Z and X<-Y<-Z
                    for (Node parent : parents) {
                        boolean parentInNodesToKeep = nodesToKeep.contains(parent);
                        if (childInNodesToKeep && !parentInNodesToKeep) {
                            pushInExploreAndAddToKeep(parent, nodesToExplore, nodesToKeep);
                        } else if (parentInNodesToKeep && !childInNodesToKeep) {
                            pushInExploreAndAddToKeep(child, nodesToExplore, nodesToKeep);
                            childInNodesToKeep = true;
                        }
                    }
                    // X<-Y->Z
                    for (int j = i + 1; j < numChildren; j++) {
                        Node child2 = children.get(j);
                        boolean child2InNodesToKeep = nodesToKeep.contains(child2);
                        if (child2InNodesToKeep && !childInNodesToKeep) {
                            pushInExploreAndAddToKeep(child, nodesToExplore, nodesToKeep);
                            childInNodesToKeep = true;
                        } else if (childInNodesToKeep && !child2InNodesToKeep) {
                            pushInExploreAndAddToKeep(child2, nodesToExplore, nodesToKeep);
                        }
                    }
                }
            }
        }
        
        // remove nodes that are not in nodesToKeep in prunedProbNet
        List<Node> prunedNodes = probNet.getNodes();
        for (Node node : prunedNodes) {
            if (!nodesToKeep.contains(node)) {
                probNet.removeNode(node);
            }
        }
        
        return probNet;
    }
    
    private static void pushInExploreAndAddToKeep(Node node, UniqueStack<Node> nodesToExplore, Set<Node> nodesToKeep) {
        nodesToExplore.push(node);
        nodesToKeep.add(node);
    }
    
    /**
     * @return the nodes of {@code probNet} of the variables of evidence; a variable not in the network is skipped
     */
    private static Set<Node> getEvidenceNodes(ProbNet probNet, Collection<Variable> variablesOfEvidence) {
        Set<Node> hashEvidenceNodes = new HashSet<>();
        for (Variable variable : variablesOfEvidence) {
            Node evidenceNode = probNet.getNode(variable);
            if (evidenceNode != null) {
                hashEvidenceNodes.add(evidenceNode);
            }
        }
        return hashEvidenceNodes;
    }
    
    /**
     * @return {@code nodes} and its ancestors.
     */
    private static Set<Node> getNodesAndAncestors(Collection<Node> nodes) {
        Set<Node> ancestors = new HashSet<>(nodes);
        
        Deque<Node> noExploredNodes = new ArrayDeque<>();
        noExploredNodes.addAll(nodes);

        while (!noExploredNodes.isEmpty()) {
            Node node = noExploredNodes.pop();
            List<Node> parents = node.getParents();
            for (Node parent : parents) {
                if (ancestors.add(parent)) {
                    noExploredNodes.push(parent);
                }
            }
        }
        return ancestors;
    }
    
    /**
     * Uses the algorithm by Kahn (1962)
     *
     * @param probNet         Network
     * @param variablesToSort Variables to sort
     *
     * @return List of variables sorted topologically: those of {@code variablesToSort} whose nodes are in the order
     * that {@link #sortTopologically(ProbNet)} returns
     */
    public static List<Variable> sortTopologically(ProbNet probNet, List<Variable> variablesToSort) {
        List<Node> sortedNodes = sortTopologically(probNet);
        List<Variable> sortedVariables = new ArrayList<>(sortedNodes.size());
        for (Node node : sortedNodes) {
            if (variablesToSort.contains(node.getVariable())) {
                sortedVariables.add(node.getVariable());
            }
        }
        return sortedVariables;
    }
    
    /**
     * Uses the algorithm by Kahn (1962)
     *
     * @param probNet Network
     *
     * @return the nodes of {@code probNet} sorted topologically, following its directed links; the nodes in a
     * directed cycle, and those below them, are left out
     */
    public static List<Node> sortTopologically(ProbNet probNet) {
        ProbNet graph = probNet.copy();
        
        // Empty list that will contain the sorted elements
        Deque<Node> stackOrderedNodes = new ArrayDeque<>();
        // Set of all nodes with no incoming edges
        List<Node> noEdgesListOfNodes = new ArrayList<>();
        // Look for variables/nodes with no parents
        for (Node node : graph.getNodes()) {
            if (node.getParents().isEmpty()) {
                stackOrderedNodes.push(node);
            }
        }
        while (!stackOrderedNodes.isEmpty()) {
            // remove a node from stack
            Node nodeOrdered = stackOrderedNodes.pop();
            // insert int into no edges list of nodes
            noEdgesListOfNodes.add(nodeOrdered);
            // for each node  with an edge e from n to m do
            for (Node childOfOrdered : nodeOrdered.getChildren()) {
                // remove edges from childOfOrdered to its children
                graph.removeLink(nodeOrdered, childOfOrdered, true);
                // if the node has no other incoming edges then insert it into the stack of ordered nodes
                if (childOfOrdered.getParents().isEmpty()) {
                    stackOrderedNodes.push(childOfOrdered);
                }
            }
        }
        
        List<Node> sortedNodes = new ArrayList<>();
        for (Node node : noEdgesListOfNodes)
            sortedNodes.add(probNet.getNode(node.getVariable()));
        return sortedNodes;
    }
    
    /**
     * Converts the numerical variables of the chance nodes into finite state
     * variables, in a copy of {@code probNet}. A variable with a finding in
     * {@code evidence} becomes a variable with one state, named by the observed
     * value, whose potential gives for each configuration of its parents how
     * likely that value is; in {@code evidence} itself, its finding is replaced
     * by one on the new variable. Any other numerical variable takes as states
     * the values that its potential gives for the configurations of its
     * parents, rounded to its precision. It also adapts the potentials affected
     * by these conversions.
     *
     * @param probNet  Network
     * @param evidence Evidence
     *
     * @return Network with numerical variables transformed into finite-states ones
     *
     * @throws NonProjectablePotentialException if a potential cannot be projected on a configuration of the parents,
     *                                          or the density of an observed value cannot be computed
     */
    public static ProbNet convertNumericalVariablesToFS(ProbNet probNet, EvidenceCase evidence) throws NonProjectablePotentialException, IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther {
        ProbNet convertedNet = probNet.copy();
        List<Node> sortedNodes = sortTopologically(convertedNet);
        List<Node> convertedNodes = new ArrayList<>();
        Map<Variable, Variable> originalVariables = new LinkedHashMap<>();
        Map<Variable, Variable> convertedVariables = new LinkedHashMap<>();
        
        for (Node node : sortedNodes) {
            Variable oldVariable = node.getVariable();
            // Should the node be converted
            if (oldVariable.getVariableType() == VariableType.NUMERIC && node.getNodeType() == NodeType.CHANCE) {
                if (node.getPotentials().isEmpty()) {
                    throw new UnrecoverableException(new ThereIsNoPotentialInNodeException(node.getName()));
                }
                EvidenceCase configuration = new EvidenceCase(evidence);
                Potential oldPotential = node.getPotentials().get(0);
                if (configuration.contains(oldVariable)) {
                    // Convert numerical variables with evidence to one-state
                    // variables
                    Finding finding = configuration.removeFinding(oldVariable);
                    if (finding != null) {
                        double value = finding.numericalValue;
                        // What the finding tells about the parents: how likely the observed value is in each of
                        // their configurations
                        List<Double> likelihoods = new ArrayList<>();
                        InferenceOptions inferenceOptions = new InferenceOptions(convertedNet, null);
                        forEachConfigurationOfParents(node, originalVariables, configuration, parentConfiguration ->
                                likelihoods.add(likelihoodOfObservedValue(oldPotential, oldVariable, value,
                                                                          parentConfiguration, inferenceOptions)));
                        Variable newVariable = new Variable(oldVariable.getName(), String.valueOf(value));
                        List<Variable> potentialVariables = new ArrayList<>();
                        potentialVariables.add(newVariable);
                        for (Node parent : node.getParents()) {
                            potentialVariables.add(parent.getVariable());
                        }
                        node.setVariable(newVariable);
                        originalVariables.put(newVariable, oldVariable);
                        convertedVariables.put(oldVariable, newVariable);
                        convertedNodes.add(node);
                        TablePotential potential = new TablePotential(potentialVariables,
                                                                      oldPotential.getPotentialRole());
                        for (int i = 0; i < likelihoods.size(); i++) {
                            potential.getValues()[i] = likelihoods.get(i);
                        }
                        node.setPotential(potential);
                    }
                } else {
                    List<Double> newStates = new ArrayList<>();
                    List<Double> projectedValues = new ArrayList<>();
                    List<Node> parents = node.getParents();
                    InferenceOptions inferenceOptions = new InferenceOptions(convertedNet, null);
                    // For each configuration x, add f(x) to the list (if it is not already in)
                    forEachConfigurationOfParents(node, originalVariables, configuration, parentConfiguration -> {
                        double scalarValue = oldPotential.tableProject(parentConfiguration, inferenceOptions)
                                                         .getValues()[0];
                        scalarValue = oldVariable.round(scalarValue);
                        projectedValues.add(scalarValue);
                        if (!newStates.contains(scalarValue)) {
                            newStates.add(scalarValue);
                        }
                    });
                    int numConfigurations = projectedValues.size();
                    
                    Collections.sort(newStates);
                    State[] states = new State[newStates.size()];
                    Map<Double, Integer> stateIndices = new HashMap<>();
                    DecimalFormat df = new DecimalFormat("#.#####", new DecimalFormatSymbols(Locale.US));
                    for (int i = 0; i < newStates.size(); ++i) {
                        states[i] = new State(df.format(newStates.get(i)));
                        stateIndices.put(newStates.get(i), i);
                    }
                    
                    Variable newVariable = new Variable(oldVariable.getName(), states);
                    node.setVariable(newVariable);
                    originalVariables.put(newVariable, oldVariable);
                    convertedVariables.put(oldVariable, newVariable);
                    convertedNodes.add(node);
                    
                    List<Variable> newPotentialVariables = new ArrayList<>();
                    newPotentialVariables.add(newVariable);
                    for (Node parent : parents) {
                        newPotentialVariables.add(parent.getVariable());
                    }
                    
                    TablePotential newPotential = new TablePotential(newPotentialVariables,
                                                                     oldPotential.getPotentialRole());
                    double[] values = newPotential.getValues();
                    int newVariableNumStates = newVariable.getNumStates();
                    for (int i = 0; i < numConfigurations; i++) {
                        int stateIndex = stateIndices.get(projectedValues.get(i));
                        for (int j = 0; j < newVariableNumStates; j++) {
                            values[i * newVariableNumStates + j] = (stateIndex == j) ? 1 : 0;
                        }
                    }
                    node.setPotential(newPotential);
                }
            } else if (!node.getPotentials().isEmpty() && doesPotentialContainAnyConvertedNode(node.getPotentials()
                                                                                                   .get(0),
                                                                                               convertedVariables.keySet())) {
                // Node is not numeric but contains numeric parents
                // Adapt potential to numeric finite states variables
                Potential newPotential = node.getPotentials().get(0).copy();
                List<Variable> convertedParentVariables = getConvertedParentVariables(newPotential, convertedVariables);
                for (Variable convertedParentVariable : convertedParentVariables) {
                    newPotential.replaceNumericVariable(convertedParentVariable);
                }
                node.setPotential(newPotential);
            }
        }
        
        // Update evidence, replacing references to old variables with new ones
        List<Finding> findings = evidence.getFindings();
        for (Finding finding : findings) {
            Variable originalVariable = finding.getVariable();
            if (convertedVariables.containsKey(originalVariable)) {
                evidence.removeFinding(originalVariable);
                // The variable of an observed node has a single state, the observed value
                evidence.addFinding(new Finding(convertedVariables.get(originalVariable), 0));
            }
        }
        
        return convertedNet;
    }
    
    /** What is done with each configuration of the parents of a numeric node that is converted. */
    @FunctionalInterface
    private interface ConfigurationOfParentsAction {
        void accept(EvidenceCase configuration) throws NonProjectablePotentialException;
    }
    
    /**
     * Calls {@code action} with each configuration of the parents of {@code node}, written in
     * {@code configuration}, the first parent changing fastest, as in the tables of the node. A numeric parent
     * already converted takes as values the names of its states.
     */
    private static void forEachConfigurationOfParents(Node node, Map<Variable, Variable> originalVariables,
                                                      EvidenceCase configuration,
                                                      ConfigurationOfParentsAction action)
            throws NonProjectablePotentialException {
        List<Node> parents = node.getParents();
        // Set initial configuration
        int[] parentIndices = new int[parents.size()];
        for (int i = 0; i < parents.size(); ++i) {
            parentIndices[i] = 0;
            // The walk starts at the first state of every parent, replacing the evidence
            // the user may have set on it: the states given to the numeric node are the
            // same with evidence and without it.
            writeStateOfParent(parents.get(i).getVariable(), 0, originalVariables, configuration);
        }
        boolean nextConfiguration = true;
        int parentIndex;
        while (nextConfiguration) {
            action.accept(configuration);
            
            // Get next configuration
            nextConfiguration = false;
            parentIndex = 0;
            while (!nextConfiguration && parentIndex < parents.size()) {
                Variable parentVariable = parents.get(parentIndex).getVariable();
                int nextStateIndex = ++parentIndices[parentIndex];
                if (nextStateIndex < parentVariable.getNumStates()) {
                    nextConfiguration = true;
                    writeStateOfParent(parentVariable, nextStateIndex, originalVariables, configuration);
                } else {
                    // The parent goes back to its first state, in the configuration too
                    parentIndices[parentIndex] = 0;
                    writeStateOfParent(parentVariable, 0, originalVariables, configuration);
                    parentIndex++;
                }
            }
        }
    }
    
    /**
     * Writes in {@code configuration} the state {@code stateIndex} of a parent: as a numeric finding on its
     * original variable if it is a numeric parent already converted, whose states are named by their values.
     */
    private static void writeStateOfParent(Variable parentVariable, int stateIndex,
                                           Map<Variable, Variable> originalVariables, EvidenceCase configuration) {
        if (originalVariables.containsKey(parentVariable)) {
            Variable originalVariable = originalVariables.get(parentVariable);
            double numericalValue = Double.parseDouble(parentVariable.getStates()[stateIndex].getName());
            configuration.changeFinding(new Finding(originalVariable, numericalValue));
        } else if (parentVariable.getVariableType() == VariableType.FINITE_STATES) {
            configuration.changeFinding(new Finding(parentVariable, stateIndex));
        } else {
            // TODO throw some exception
        }
    }
    
    /**
     * How likely {@code observedValue} of {@code variable} is in a configuration of its parents: the density of its
     * distribution there or, if its relation gives a single value, 1 if it is the observed one and 0 if it is not. A
     * uniform relation, which needs the finding to have a value, makes every configuration equally likely.
     *
     * @throws NonProjectablePotentialException.DensityCannotBeCalculated if the distribution cannot give its density
     * @throws NonProjectablePotentialException.DensityIsInfinite if that density is infinite
     */
    private static double likelihoodOfObservedValue(Potential potential, Variable variable, double observedValue,
                                                    EvidenceCase configuration, InferenceOptions inferenceOptions)
            throws NonProjectablePotentialException {
        if (potential instanceof UniformPotential) {
            // The same density for every value: the finding tells nothing about the parents
            return 1;
        }
        double value;
        if (potential instanceof UnivariateDistrPotential distribution) {
            ProbDensFunction function = distribution.probDensFunction(configuration);
            if (!(function instanceof ExactFunction)) {
                double density;
                try {
                    density = function.getDensity(observedValue);
                } catch (MathIllegalArgumentException impossibleParameters) {
                    // Commons Math refuses to build the distribution with the parameters of this configuration
                    throw new NonProjectablePotentialException.ParametersAreNotADistribution(
                            variable, distribution.getProbDensFunctionName(),
                            whereIn(potential, configuration), parametersOf(function));
                }
                if (Double.isNaN(density)) {
                    throw new NonProjectablePotentialException.DensityCannotBeCalculated(
                            variable, distribution.getProbDensFunctionName());
                }
                if (Double.isInfinite(density)) {
                    // Infinite over infinite when the weights are normalized: the parents would be NaN
                    throw new NonProjectablePotentialException.DensityIsInfinite(
                            variable, distribution.getProbDensFunctionName(), observedValue);
                }
                return density;
            }
            value = function.getMean();
        } else {
            value = potential.tableProject(configuration, inferenceOptions).getValues()[0];
        }
        return isTheSameValue(variable, value, observedValue) ? 1 : 0;
    }
    
    /** @return the configuration of the parents of {@code potential}, such as "with A = a0 and B = b1, " */
    private static String whereIn(Potential potential, EvidenceCase configuration) {
        List<String> parents = new ArrayList<>();
        for (Variable parent : potential.getVariables().subList(1, potential.getNumVariables())) {
            Finding finding = configuration.getFinding(parent);
            if (finding != null) {
                parents.add(parent.getName() + " = " + (parent.getVariableType() == VariableType.NUMERIC
                        ? ReferencedExpression.toExpression(finding.getNumericalValue()) : finding.getState()));
            }
        }
        if (parents.isEmpty()) {
            return "";
        }
        String last = parents.removeLast();
        return "with " + (parents.isEmpty() ? last : String.join(", ", parents) + " and " + last) + ", ";
    }
    
    /** @return the parameters of {@code function} with their names, such as "mu = 5 and sigma = 0" */
    private static String parametersOf(ProbDensFunction function) {
        String[] names = ProbDensFunctionManager.getUniqueInstance().info(function.getClass()).parameters();
        double[] values = function.getParameters();
        List<String> parameters = new ArrayList<>();
        for (int i = 0; i < values.length; i++) {
            parameters.add((i < names.length ? names[i] + " = " : "") + ReferencedExpression.toExpression(values[i]));
        }
        String last = parameters.removeLast();
        return parameters.isEmpty() ? last : String.join(", ", parameters) + " and " + last;
    }
    
    /** Whether two values of a numeric variable are equal once rounded to its precision, but for rounding errors. */
    private static boolean isTheSameValue(Variable variable, double value, double otherValue) {
        double rounded = variable.round(value);
        double otherRounded = variable.round(otherValue);
        return Math.abs(rounded - otherRounded)
                <= 1e-9 * Math.max(1, Math.max(Math.abs(rounded), Math.abs(otherRounded)));
    }
    
    public static ProbNet convertNumericalVariablesToFS(ProbNet probNet) throws NonProjectablePotentialException, IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther {
        return convertNumericalVariablesToFS(probNet, new EvidenceCase());
    }
    
    /**
     * Writes the values of {@code projectedPotential} (and its uncertain values, if it has them and
     * {@code potential} is an {@link UncertainTablePotential}) into the entries of {@code potential} that match
     * {@code configuration}. The values are copied, not added. {@code projectedPotential} must have the variables of
     * {@code potential} that are not in {@code configuration}, and the conditioned variable must be the first one in
     * both.
     *
     * @param configuration - configuration of projected variables
     */
    public static void sumProjectedPotential(TablePotential potential, TablePotential projectedPotential,
                                             EvidenceCase configuration) {
        List<Variable> variables = potential.getVariables();
        List<Variable> unprojectedVariables = projectedPotential.getVariables();
        int[] unprojectedVariablesIndices = new int[unprojectedVariables.size()];
        int[] potentialVariableIndices = new int[variables.size()];
        // Set indices for initial configuration
        for (int i = 0; i < potentialVariableIndices.length; ++i) {
            Variable variable = variables.get(i);
            if (configuration.contains(variable)) {
                potentialVariableIndices[i] = configuration.getState(variable);
            } else {
                unprojectedVariablesIndices[unprojectedVariables.indexOf(variable)] = i;
                potentialVariableIndices[i] = 0;
            }
        }
        // Add uncertain values if projected potential has them
        UncertainTablePotential uncertainPotential = (potential instanceof UncertainTablePotential utp) ? utp : null;
        UncertainValue[] projUV = projectedPotential.getUncertainValues();
        if (projUV != null && uncertainPotential != null && uncertainPotential.uncertainValues == null) {
            uncertainPotential.uncertainValues = new UncertainValue[potential.getTableSize()];
        }

        Variable conditionedVariable = potential.getConditionedVariable();
        // Index of the current configuration in the projected potential
        int projectedConfigIndex = 0;
        // Index of the current configuration in the original potential
        int configIndex;
        boolean nextConfiguration = true;
        while (nextConfiguration) {
            configIndex = potential.getPosition(potentialVariableIndices);
            // TODO update potentialVariableIndices
            for (int i = 0; i < conditionedVariable.getNumStates(); ++i) {
                potential.getValues()[configIndex + i] = projectedPotential.getValues()[projectedConfigIndex + i];
                if (projUV != null && uncertainPotential != null && uncertainPotential.uncertainValues != null) {
                    uncertainPotential.uncertainValues[configIndex + i] = projUV[projectedConfigIndex + i];
                }
            }
            // TODO update projectedConfigIndex
            projectedConfigIndex += conditionedVariable.getNumStates();
            
            // Get next configuration
            nextConfiguration = false;
            int unprojectedParentIndex = (conditionedVariable == variables.get(unprojectedVariablesIndices[0])) ? 1 : 0;
            while (!nextConfiguration && unprojectedParentIndex < unprojectedVariablesIndices.length) {
                int parentIndex = unprojectedVariablesIndices[unprojectedParentIndex];
                if (potentialVariableIndices[parentIndex] + 1 < variables.get(parentIndex).getNumStates()) {
                    potentialVariableIndices[parentIndex]++;
                    nextConfiguration = true;
                } else {
                    potentialVariableIndices[parentIndex] = 0;
                    unprojectedParentIndex++;
                }
            }
        }
    }
    
    public static void sumProjectedPotential(TablePotential potential, TablePotential projectedPotential,
                                             List<Variable> projectedVariables, int[] projectedIndices) throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther {
        EvidenceCase configuration = new EvidenceCase();
        for (int i = 0; i < projectedVariables.size(); ++i) {
            configuration.addFinding(new Finding(projectedVariables.get(i), projectedIndices[i]));
        }
        sumProjectedPotential(potential, projectedPotential, configuration);
    }
    
    @SuppressWarnings("unused") private static List<Variable> getConvertedPotentialVariables(Potential oldPotential,
                                                                                             Map<Variable, Variable> convertedVariables) {
        List<Variable> originalVariables = oldPotential.getVariables();
        List<Variable> convertedPotentialVariables = new ArrayList<>(originalVariables.size());
        for (Variable originalVariable : originalVariables) {
            if (convertedVariables.containsKey(originalVariable)) {
                convertedPotentialVariables.add(convertedVariables.get(originalVariable));
            } else {
                convertedPotentialVariables.add(originalVariable);
            }
        }
        return convertedPotentialVariables;
    }
    
    private static List<Variable> getConvertedParentVariables(Potential potential,
                                                              Map<Variable, Variable> convertedVariables) {
        List<Variable> convertedParentVariables = new ArrayList<>();
        for (Variable parentVariable : potential.getVariables()) {
            if (convertedVariables.containsKey(parentVariable)) {
                convertedParentVariables.add(convertedVariables.get(parentVariable));
            }
        }
        convertedParentVariables.remove(potential.getConditionedVariable());
        return convertedParentVariables;
    }
    
    private static boolean doesPotentialContainAnyConvertedNode(Potential potential, Set<Variable> convertedVariables) {
        return potential.getVariables().stream().anyMatch(convertedVariables::contains);
    }
    
    /**
     * Returns the states among {@code restrictedVariableStates}, of the destination variable of {@code link}, that
     * the restrictions of the link allow when its source variable takes {@code state}. The link must have
     * restrictions.
     */
    public static List<State> getUnrestrictedStates(Link<Node> link, State[] restrictedVariableStates, State state) throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException {
        List<State> nonRestrictedStates = new ArrayList<>();
        Potential linkRestrictions = link.getRestrictionsPotential();
        List<Variable> variables = linkRestrictions.getVariables();
        Variable sourceVariable = variables.get(0);
        Variable destinationVariable = variables.get(1);
        EvidenceCase configuration = new EvidenceCase();
        configuration.addFinding(new Finding(sourceVariable, state));
        for (State restrictedVariableState : restrictedVariableStates) {
            configuration.changeFinding(new Finding(destinationVariable, restrictedVariableState));
            if (linkRestrictions.getProbability(configuration) > 0) {
                nonRestrictedStates.add(restrictedVariableState);
            }
        }
        return nonRestrictedStates;
    }
    
    /**
     * Returns whether a link of the network makes it asymmetric: a link with a total restriction, a link with
     * restrictions into a decision, or a link with revealing conditions that reveal its child only for some states of
     * its parent.
     */
    public static boolean hasStructuralAsymmetry(ProbNet probNet) {
        boolean asymmetryFound = false;
        
        for (Link<Node> link : probNet.getLinks()) {
            // There is asymmetry if there are total restrictions or if only some states reveal a certain variable
            asymmetryFound |= link.hasTotalRestriction() || (
                    link.hasRestrictions() && link.getTo().getNodeType() == NodeType.DECISION
            ) || (
                    LinkOperations.hasRevealingConditions(link) && link.getRevealingStates().size() < link.getFrom().getVariable()
                                                                                            .getNumStates()
            );
        }
        
        return asymmetryFound;
    }
    
    /**
     * Returns if a ProbNet has order asymmetry. A ProbNet has order asymmetry
     * if and only if there is no directed path that goes through all the
     * decision nodes
     *
     * @param probNet Network
     *
     * @return True if the network has order asymmetry
     */
    public static boolean hasOrderAsymmetry(ProbNet probNet) {
        return hasOrderAsymmetry(probNet, null);
    }
    
    /**
     * As {@link #hasOrderAsymmetry(ProbNet)}, except that the decisions whose variables are in {@code evidentialNodes}
     * are discarded from the unordered decisions found at the end; {@code null} discards none.
     */
    public static boolean hasOrderAsymmetry(ProbNet probNet, List<Variable> evidentialNodes) {
        List<Node> parentlessDecisions = getParentlessDecisions(probNet);
        if (parentlessDecisions.size() == 1) {
            List<Node> decisionNodes = probNet.getNodes(NodeType.DECISION);
            while (parentlessDecisions.size() == 1) {
                decisionNodes.remove(parentlessDecisions.get(0));
                parentlessDecisions.clear();
                for (Node decisionNode : decisionNodes) {
                    boolean hasParentDecisions = false;
                    Set<Node> visited = new HashSet<>();
                    Deque<Node> parentNodes = new ArrayDeque<>();
                    parentNodes.push(decisionNode);
                    while (!hasParentDecisions && !parentNodes.isEmpty()) {
                        Node node = parentNodes.pop();
                        List<Node> parents = node.getParents();
                        int i = 0;
                        while (i < parents.size() && !hasParentDecisions) {
                            Node parentNode = parents.get(i++);
                            boolean isDecision = parentNode.getNodeType() == NodeType.DECISION;
                            if (!isDecision || decisionNodes.contains(parentNode)) {
                                hasParentDecisions |= isDecision;
                                if (visited.add(parentNode)) {
                                    parentNodes.push(parentNode);
                                }
                            }
                        }
                    }
                    if (!hasParentDecisions) {
                        parentlessDecisions.add(decisionNode);
                    }
                }
            }
        }
        if (evidentialNodes != null) {
            for (Variable variable : evidentialNodes) {
                parentlessDecisions.remove(probNet.getNode(variable));
            }
        }
        
        return parentlessDecisions.size() > 1;
    }
    
    public static List<Node> getNeverObservedVariables(ProbNet probNet) {
        List<Node> neverObservedVariables = new ArrayList<>();
        
        Set<Node> observableVariables = getObservableVariables(probNet);
        
        for (Node node : probNet.getNodes(NodeType.CHANCE)) {
            if (!observableVariables.contains(node)) {
                neverObservedVariables.add(node);
            }
        }
        return neverObservedVariables;
    }
    
    /**
     * @param probNet A DAN (decision analysis network)
     *
     * @return The nodes of the chance variables that are observable; this set includes always observed variables and
     * those variables that can be reached from an always observed variable or from a decision, always following
     * a path formed exclusively by revelation links.
     */
    public static Set<Node> getObservableVariables(ProbNet probNet) {
        ConcurrentLinkedQueue<Variable> variablesToProcess = new ConcurrentLinkedQueue<>();
        
        Set<Node> observable = new HashSet<>(getAlwaysObservedVariables(probNet));
        for (Node auxNode : observable) {
            variablesToProcess.add(auxNode.getVariable());
        }
        PartialOrderDAN order = new PartialOrderDAN(probNet);
        for (Node auxNode : getParentlessDecisions(probNet)) {
            variablesToProcess.add(auxNode.getVariable());
        }
        Set<Variable> visitedDecisions = new HashSet<>();
        while (!variablesToProcess.isEmpty()) {
            Variable variableToProcess = variablesToProcess.poll();
            Node nodeToProcess = probNet.getNode(variableToProcess);
            
            //Process children in the graph
            for (Node child : nodeToProcess.getChildren()) {
                if (!observable.contains(child)) {
                    boolean isFound = false;
                    List<Link<Node>> links = probNet.getLinks();
                    Link<Node> link = null;
                    for (int i = 0; (i < links.size()) && !isFound; i++) {
                        link = links.get(i);
                        isFound = link.getFrom().equals(nodeToProcess) && link.getTo() == child;
                    }
                    if (LinkOperations.hasRevealingConditions(link)) {
                        observable.add(child);
                        variablesToProcess.add(child.getVariable());
                    }
                }
            }
            if (nodeToProcess.getNodeType() == NodeType.DECISION) {
                visitedDecisions.add(variableToProcess);
                //Process the children of the decision in the partial order that we have not still visited
                for (Node childNodeInOrder : order.getOrder().getNode(variableToProcess).getChildren()) {
                    Variable varChild = childNodeInOrder.getVariable();
                    if (!visitedDecisions.contains(varChild)) {
                        variablesToProcess.add(varChild);
                    }
                }
            }
            
        }
        return observable;
        
    }
    
    /**
     * Generates a list of decision nodes that don't have a decision among their ancestors
     *
     * @param probNet Network
     *
     * @return Parentless decisions
     */
    public static List<Node> getParentlessDecisions(ProbNet probNet) {
        List<Node> parentlessDecisions = new ArrayList<>();
        for (Node parent : probNet.getNodes(NodeType.DECISION)) {
            boolean hasParentDecisions = false;
            Set<Node> visited = new HashSet<>();
            Deque<Node> parentNodes = new ArrayDeque<>();
            parentNodes.push(parent);
            while (!hasParentDecisions && !parentNodes.isEmpty()) {
                Node node = parentNodes.pop();
                List<Node> parents = node.getParents();
                int i = 0;
                while (i < parents.size() && !hasParentDecisions) {
                    Node parentNode = parents.get(i++);
                    hasParentDecisions |= parentNode.getNodeType() == NodeType.DECISION;
                    if (visited.add(parentNode)) {
                        parentNodes.push(parentNode);
                    }
                }
            }
            if (!hasParentDecisions) {
                parentlessDecisions.add(parent);
            }
        }
        return parentlessDecisions;
    }
    
    /**
     * Gets the list of always-observed-variables in the DAN
     *
     * @param probNet Network
     *
     * @return list of always-observed-variables
     */
    public static List<Node> getAlwaysObservedVariables(ProbNet probNet) {
        List<Node> alwaysObservedVariables = new ArrayList<>();
        for (Node node : probNet.getNodes()) {
            if (node.isAlwaysObserved()) {
                alwaysObservedVariables.add(node);
            }
        }
        return alwaysObservedVariables;
    }
    
    /**
     * Returns whether the node has a predecessor decision
     *
     * @param node    Node
     * @param probNet Network
     *
     * @return True if the node has a predecessor decision
     */
    public static boolean hasPredecessorDecision(Node node, ProbNet probNet) {
        Set<Node> visited = new HashSet<>();
        Deque<Node> predecessors = new ArrayDeque<>();
        predecessors.add(node);
        boolean found = false;
        while (!found && !predecessors.isEmpty()) {
            Node predecessor = predecessors.pop();
            found = !predecessor.equals(node) && predecessor.getNodeType() == NodeType.DECISION;
            for (Node parent : predecessor.getParents()) {
                if (visited.add(parent)) {
                    predecessors.push(parent);
                }
            }
        }
        return found;
    }
    
    /**
     * Returns the decisions that are ancestors of {@code node} through paths with no other decision in between, each
     * of them once.
     *
     * @param probNet Network, which is not used
     */
    public static List<Node> getPredecessorDecisions(Node node, ProbNet probNet) {
        List<Node> predecessorDecisions = new ArrayList<>();
        Set<Node> visited = new HashSet<>();
        Deque<Node> predecessors = new ArrayDeque<>();
        // push first the parents of node
        for (Node parent : node.getParents()) {
            if (visited.add(parent)) {
                predecessors.push(parent);
            }
        }
        // loop until we have processed all predecessors
        while (!predecessors.isEmpty()) {
            Node predecessor = predecessors.pop();
            if (predecessor.getNodeType() == NodeType.DECISION) {
                predecessorDecisions.add(predecessor);
            } else {
                for (Node parent : predecessor.getParents()) {
                    if (visited.add(parent)) {
                        predecessors.push(parent);
                    }
                }
            }
        }
        return predecessorDecisions;
    }
    
    /**
     * Returns the decisions in the order in which they are made, for as long as that order is total: it stops when
     * no remaining decision, or more than one, lacks a decision among its ancestors. The nodes returned belong to a
     * copy of {@code probNet}.
     */
    public static List<Node> getDecisionSequence(ProbNet probNet) {
        List<Node> decisionSequence = new ArrayList<>();
        ProbNet probNetCopy = probNet.copy();
        List<Node> orphanDecisionNodes = getParentlessDecisions(probNetCopy);
        while (orphanDecisionNodes.size() == 1) {
            Node decision = orphanDecisionNodes.iterator().next();
            decisionSequence.add(decision);
            probNetCopy.removeNode(decision);
            orphanDecisionNodes = getParentlessDecisions(probNetCopy);
        }
        return decisionSequence;
    }
    
    /**
     * Method to add non-forgetting arcs.
     * The assumption of "no forgetting" is made explicit by arcs
     * from predecessors of decision nodes: taking the decisions in topological
     * order, each decision and each of its parents get a link to every later
     * decision, where it is missing.
     *
     * @param probNet Network
     */
    public static void addNoForgettingArcs(ProbNet probNet) {
        // First, we retrieve the decision variables from the network
        List<Variable> decisionVariables = probNet.getVariables(NodeType.DECISION);
        // We need some auxiliary variables
        List<Variable> orderedVariables;
        Variable upperVariable;
        Node upperNode;
        List<Variable> lowerVariables;
        Node lowerNode;
        List<Node> nodesParentsUpperVariable;
        // It's only necessary to add "no forgetting arcs" when there is more than one decision node
        if (decisionVariables.size() > 1) {
            // If so, we order the decision variables
            orderedVariables = ProbNetOperations.sortTopologically(probNet, decisionVariables);
            // There is no need to treat the last decision, as it does not have decisions after it
            for (int i = 0; i < orderedVariables.size() - 1; i++) {
                // The "upper" variable is the one that is before in the order
                upperVariable = orderedVariables.get(i);
                // We retrieve also its node
                upperNode = probNet.getNode(upperVariable);
                // and its parents
                nodesParentsUpperVariable = probNet.getNode(upperVariable).getParents();
                // And then, the "lower" variables, those that came after the "upperNode", one are calculated
                lowerVariables = new ArrayList<>();
                for (int j = i + 1; j < orderedVariables.size(); j++) {
                    lowerVariables.add(orderedVariables.get(j));
                }
                // All the parents of the upper decision have to be parents of the lower decisions
                // Therefore, we iterate "lower" variables
                for (Variable lowerVariable : lowerVariables) {
                    // retrieve the corresponding node of the variable that is being treated
                    lowerNode = probNet.getNode(lowerVariable);
                    // and for each one of the fathers of the upper variable
                    for (Node nodeParentsHigherVariable : nodesParentsUpperVariable) {
                        // if the parent node is not already parent of the lower variable
                        if (!lowerNode.isParent(nodeParentsHigherVariable)) {
                            // a new link is created
                            probNet.addLink(nodeParentsHigherVariable, lowerNode, true);
                        }
                    }
                    // Should the upper node not be a father of the lower decision.
                    if (!lowerNode.isParent(upperNode)) {
                        // a new link is created for the former has to be a father of the latter
                        probNet.addLink(upperNode, lowerNode, true);
                    }
                }
            }
        }
    }
    
    /**
     * Returns the decisions from which there is a directed path to the decision of {@code variable}, that decision
     * included, followed by the chance variables that are parents of any of those decisions.
     */
    public static List<Variable> getInformationalPredecessors(ProbNet network, Variable variable) {
        Node decisionNode = network.getNode(variable);
        
        List<Node> predecessorDecisions = new ArrayList<>();
        for (Node candidateDecisionNode : network.getNodes(NodeType.DECISION)) {
            if (network.existsPath(candidateDecisionNode, decisionNode, true, Collections.emptyList())) {
                predecessorDecisions.add(candidateDecisionNode);
            }
        }
        List<Variable> informationalPredecessors = new ArrayList<>(ProbNet.getVariables(predecessorDecisions));
        
        for (Node candidateNode : network.getNodes(NodeType.CHANCE)) {
            boolean isInformationalPredecessor = decisionNode.isParent(candidateNode);
            int i = 0;
            while (i < predecessorDecisions.size() && !isInformationalPredecessor) {
                isInformationalPredecessor = predecessorDecisions.get(i).isParent(candidateNode);
                ++i;
            }
            if (isInformationalPredecessor) {
                informationalPredecessors.add(candidateNode.getVariable());
            }
        }
        return informationalPredecessors;
    }
    
    /**
     * @return the ancestors of {@code node}, not including {@code node} itself.
     */
    public static Set<Node> getNodeAncestors(Node node) {
        Set<Node> ancestors = new HashSet<>();
        
        Deque<Node> noExploredNodes = new ArrayDeque<>();
        noExploredNodes.add(node);

        while (!noExploredNodes.isEmpty()) {
            Node noExploredNode = noExploredNodes.pop();
            List<Node> parents = noExploredNode.getParents();
            for (Node parent : parents) {
                if (ancestors.add(parent)) {
                    noExploredNodes.push(parent);
                }
            }
        }
        return ancestors;
    }
    
}
