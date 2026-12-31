/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.potential;

import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.PartitionedInterval;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.sdag.SDAGStrategyTree;
import org.openmarkov.core.model.network.potential.treeadd.Threshold;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.ToIntFunction;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

/**
 * A decision strategy: the variable asked for at the root and, for each of its branches, the states or interval that
 * lead to it and the strategy that follows them. Several branches may lead to the same strategy object.
 */
public class StrategyTree implements Cloneable {
    
    /** The variable asked for at the root of this strategy. */
    protected Variable topVariable;
    
    protected List<StrategyBranch> branches = new ArrayList<>();
    
    /**
     * Creates an intervention without branches.
     */
    public StrategyTree(Variable topVariable) {
        this.topVariable = topVariable;
    }
    
    /**
     * Creates an intervention with one branch for each distinct tree in {@code strategyTrees}, holding
     * the states paired with that tree (state {@code i} goes with tree {@code i}). The number of
     * states and interventions must be the same. States paired with a {@code null} tree get no branch.
     *
     * @param states        One state for each intervention in the list. {@code List} of {@code State}
     * @param strategyTrees It is possible that this list contains some equal interventions, which
     *                      then share a branch.
     */
    public StrategyTree(Variable topVariable, List<State> states, List<StrategyTree> strategyTrees) {
        this(topVariable);
        List<StrategyTree> distinctStrategyTrees = new ArrayList<>();
        // Keyed by identity. The comparison between trees is the deep one below, which this loop calls
        // explicitly.
        Map<StrategyTree, Set<State>> correspondingStates = new IdentityHashMap<>();
        int numInterventions = strategyTrees.size();
        for (int i = 0; i < numInterventions; i++) {
            StrategyTree strategyTree = strategyTrees.get(i);
            int numDistinctInterventions = distinctStrategyTrees.size();
            boolean noMatch = true;
            StrategyTree distinctStrategyTree = null;
            State correspondingState = null;
            
            // Check if there is any intervention equal to "intervention" in "distinctInterventions"
            for (int j = 0; j < numDistinctInterventions && noMatch; j++) {
                distinctStrategyTree = distinctStrategyTrees.get(j);
                noMatch &= !(distinctStrategyTree == strategyTree || (distinctStrategyTree != null && distinctStrategyTree.equals(strategyTree)));
                correspondingState = (!noMatch) ? states.get(i) : correspondingState;
            }
            if (noMatch) { // If no, add it to distinctInterventions and create a set of states in corresponding states
                distinctStrategyTrees.add(strategyTree);
                // In the order in which they come, that of the variable (error 360)
                Set<State> statesIntervention = new LinkedHashSet<>();
                statesIntervention.add(states.get(i));
                correspondingStates.put(strategyTree, statesIntervention);
            } else { // Intervention is equal to a previous intervention. Add the state to the corresponding states set
                if (distinctStrategyTree != null) {
                    correspondingStates.get(distinctStrategyTree).add(correspondingState);
                }
            }
        }
        
        // Create branches
        for (StrategyTree strategyTree : distinctStrategyTrees) {
            List<State> statesOfIntervention = new ArrayList<>(correspondingStates.get(strategyTree));
            if (strategyTree != null) {
                addBranch(new StrategyBranch(topVariable, statesOfIntervention, strategyTree));
            }
        }
    }
    
    /**
     * Creates an intervention with only one branch containing several states.
     */
    public StrategyTree(Variable topVariable, State... states) {
        this(topVariable);
        List<State> branchStates = Arrays.asList(states);
        addBranch(new StrategyBranch(topVariable, branchStates, null));
    }
    
    /**
     * Creates an intervention with only one branch containing several states.
     */
    public StrategyTree(Variable topVariable, List<State> states) {
        this(topVariable);
        List<State> branchStates = new ArrayList<>(states.size());
        branchStates.addAll(states);
        addBranch(new StrategyBranch(topVariable, branchStates, null));
    }
    
    /**
     * Creates an intervention with only one branch, which holds {@code states} and leads to
     * {@code strategyTree}.
     */
    public StrategyTree(Variable topVariable, List<State> states, StrategyTree strategyTree) {
        this(topVariable);
        List<State> branchStates = new ArrayList<>(states.size());
        branchStates.addAll(states);
        addBranch(new StrategyBranch(topVariable, branchStates, strategyTree));
    }
    
    /**
     * Creates an intervention with a continuous variable with a partitioned interval.
     * The partitioned interval must have the same number of sub-intervals than interventions.
     */
    public StrategyTree(Variable topVariable, PartitionedInterval partitionedInterval,
                        List<StrategyTree> strategyTrees) {
        this(topVariable);
        double[] limits = partitionedInterval.getLimits();
        for (int i = 0; i < limits.length - 1; i++) {
            addBranch(new StrategyBranch(topVariable, new Threshold(limits[i], false),
                                         new Threshold(limits[i + 1], true), strategyTrees.get(i)));
        }
    }
    
    public Variable getRootVariable() {
        return topVariable;
    }
    
    public List<StrategyBranch> getBranches() {
        return branches;
    }
    
    public void addBranch(StrategyBranch branch) {
        branches.add(branch);
    }
    
    /**
     * Creates an intervention from the interventions of the states of {@code chanceVariable} whose
     * probability is greater than 0: {@code null} if there are none, that intervention if there is
     * only one or all are equal, and otherwise a new tree with {@code chanceVariable} at the root.
     *
     * @param probabilities  the probability of each state of {@code chanceVariable}
     * @param strategyTrees  the intervention that follows each state of {@code chanceVariable}
     */
    public static StrategyTree averageOfInterventions(Variable chanceVariable, double[] probabilities,
                                                      StrategyTree[] strategyTrees) {
        State[] states = chanceVariable.getStates();
        
        // Select interventions and states whose probability is greater than
        // 0.0.
        List<StrategyTree> selectedStrategyTrees = new ArrayList<>();
        List<State> selectedStates = new ArrayList<>();
        for (int i = 0; i < probabilities.length; i++) {
            if (probabilities[i] > 0.0) {
                selectedStrategyTrees.add(strategyTrees[i]);
                selectedStates.add(states[i]);
            }
        }
        int numSelectedInterventions = selectedStrategyTrees.size();
        StrategyTree strategyTree;
        if (numSelectedInterventions == 0) { // All probabilities == 0.0
            strategyTree = null;
        } else {
            if (numSelectedInterventions == 1) { // Only one intervention with
                // probability != 0.0
                strategyTree = selectedStrategyTrees.get(0);
            } else { // More than one intervention with probability != 0.0
                if (equalInterventions(selectedStrategyTrees.toArray(new StrategyTree[numSelectedInterventions]))) {
                    // All interventions are equals
                    strategyTree = selectedStrategyTrees.get(0);
                } else {
                    strategyTree = new StrategyTree(chanceVariable, selectedStates, selectedStrategyTrees);
                }
            }
        }
        return strategyTree;
    }
    
    /**
     * Creates an intervention with {@code decisionVariable} at the root for the states of maximum
     * utility, followed by their interventions.
     *
     * @param utilities              the utility of each state of {@code decisionVariable}
     * @param strategyTrees          the intervention that follows each state of {@code decisionVariable}
     * @param coalescedInterventions whether to return a {@link SDAGStrategyTree}
     *
     * @return Optimal intervention
     */
    public static StrategyTree optimalIntervention(Variable decisionVariable, double[] utilities,
                                                   StrategyTree[] strategyTrees, boolean coalescedInterventions) {
        State[] states = decisionVariable.getStates();
        List<State> optimalStates = new ArrayList<>();
        List<StrategyTree> optimalStrategyTrees = new ArrayList<>();
        double max = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < states.length; i++) {
            StrategyTree strategyTreeI = strategyTrees[i];
            double utilityI = utilities[i];
            if (utilityI > max) {
                max = utilityI;
                optimalStates.clear();
                optimalStates.add(states[i]);
                optimalStrategyTrees.clear();
                optimalStrategyTrees.add(strategyTreeI);
            } else if (utilityI == max) {  // there is a tie
                optimalStates.add(states[i]);
                if (strategyTreeI != null) {
                    boolean isInOptimalInterventions = false;
                    for (int j = 0; j < optimalStrategyTrees.size() && !isInOptimalInterventions; j++) {
                        isInOptimalInterventions = optimalStrategyTrees.get(j).equals(strategyTreeI);
                    }
                    if (!isInOptimalInterventions) {
                        optimalStrategyTrees.add(strategyTreeI);
                    }
                }
            }
        }
        
        StrategyTree strategyTree;
        boolean severalOptimalInterventions = optimalStrategyTrees.size() > 1;
        if (!coalescedInterventions) {
            strategyTree = severalOptimalInterventions ?
                    new StrategyTree(decisionVariable, optimalStates, optimalStrategyTrees) :
                    new StrategyTree(decisionVariable, optimalStates, optimalStrategyTrees.get(0));
        } else {
            strategyTree = severalOptimalInterventions ?
                    new SDAGStrategyTree(decisionVariable, optimalStates, optimalStrategyTrees) :
                    new SDAGStrategyTree(decisionVariable, optimalStates, optimalStrategyTrees.get(0));
            
        }
        
        return strategyTree;
    }
    
    /**
     * Creates an intervention with {@code decisionVariable} at the root and a single branch: the first
     * state of maximum utility, followed by its intervention.
     *
     * @param utilities              the utility of each state of {@code decisionVariable}
     * @param strategyTrees          the intervention that follows each state of {@code decisionVariable}
     * @param coalescedInterventions whether to return a {@link SDAGStrategyTree}
     *
     * @return Optimal intervention
     */
    public static StrategyTree optimalInterventionTakingOneOptimal(Variable decisionVariable, double[] utilities,
                                                                   StrategyTree[] strategyTrees, boolean coalescedInterventions) {
        State[] states = decisionVariable.getStates();
        List<State> optimalStates = new ArrayList<>();
        State optimalState = null;
        StrategyTree optimalStrategyTree = null;
        double max = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < states.length; i++) {
            StrategyTree strategyTreeI = strategyTrees[i];
            double utilityI = utilities[i];
            if (utilityI > max) {
                max = utilityI;
                optimalState = states[i];
                optimalStrategyTree = strategyTreeI;
            }
        }
        optimalStates.add(optimalState);
        StrategyTree strategyTree;
        if (optimalStrategyTree != null) {
            strategyTree = (!coalescedInterventions) ?
                    new StrategyTree(decisionVariable, optimalStates, optimalStrategyTree) :
                    new SDAGStrategyTree(decisionVariable, optimalStates, optimalStrategyTree);
        } else {
            strategyTree = (!coalescedInterventions) ?
                    new StrategyTree(decisionVariable, optimalStates) :
                    new SDAGStrategyTree(decisionVariable, optimalStates);
            
        }
        return strategyTree;
        
    }
    
    /**
     * Creates an intervention with {@code decisionVariable} at the root that holds all the states of
     * maximum utility; states followed by equal interventions share a branch. If the first of those
     * states has no intervention, all of them go in a single branch.
     *
     * @param utilities        the utility of each state of {@code decisionVariable}
     * @param strategyTrees    the intervention that follows each state of {@code decisionVariable}
     *
     * @return Optimal intervention
     */
    public static StrategyTree optimalInterventionTakingAllOptimal(Variable decisionVariable, double[] utilities,
                                                                   StrategyTree[] strategyTrees) {
        State[] states = decisionVariable.getStates();
        List<State> optimalStates = new ArrayList<>();
        List<StrategyTree> optimalStrategyTrees = new ArrayList<>();
        StrategyTree strategyTree;
        double max = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < states.length; i++) {
            double utilityI = utilities[i];
            if (utilityI >= max) {
                if (utilityI > max) {
                    max = utilityI;
                    optimalStates = new ArrayList<>();
                    optimalStrategyTrees = new ArrayList<>();
                }
                optimalStates.add(states[i]);
                optimalStrategyTrees.add(strategyTrees[i]);
            }
        }
        
        if (!areNullOptimalInterventions(optimalStrategyTrees)) {
            strategyTree = new StrategyTree(decisionVariable, optimalStates, optimalStrategyTrees);
        } else {
            strategyTree = new StrategyTree(decisionVariable, optimalStates);
        }
        return strategyTree;
    }
    
    private static boolean areNullOptimalInterventions(List<StrategyTree> strategyTrees) {
        return (strategyTrees.isEmpty() || strategyTrees.get(0) == null);
    }
    
    /**
     * Creates an intervention with {@code decisionVariable} at the root and a single branch: a state of
     * maximum utility whose intervention has the smallest depth, followed by that intervention.
     *
     * @param utilities              the utility of each state of {@code decisionVariable}
     * @param strategyTrees          the intervention that follows each state of {@code decisionVariable}
     * @param coalescedInterventions whether to return a {@link SDAGStrategyTree}
     *
     * @return Optimal intervention
     */
    public static StrategyTree optimalInterventionTakingOptimalMinimalDepth(Variable decisionVariable,
                                                                            double[] utilities, StrategyTree[] strategyTrees, boolean coalescedInterventions) {
        State[] states = decisionVariable.getStates();
        List<State> optimalStates = new ArrayList<>();
        State optimalState = null;
        StrategyTree optimalStrategyTree = null;
        int depthOfOptimalInterv = Integer.MAX_VALUE;
        double max = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < states.length; i++) {
            StrategyTree strategyTreeI = strategyTrees[i];
            double utilityI = utilities[i];
            if (utilityI > max) {
                max = utilityI;
                optimalState = states[i];
                optimalStrategyTree = strategyTreeI;
            }
            if (utilityI == max) {
                if (strategyTreeI != null) {
                    int auxDepth = strategyTreeI.getDepth();
                    if (auxDepth < depthOfOptimalInterv) {
                        optimalState = states[i];
                        optimalStrategyTree = strategyTreeI;
                        depthOfOptimalInterv = auxDepth;
                    }
                }
                
            }
        }
        optimalStates.add(optimalState);
        StrategyTree strategyTree;
        if (optimalStrategyTree != null) {
            strategyTree = (!coalescedInterventions) ?
                    new StrategyTree(decisionVariable, optimalStates, optimalStrategyTree) :
                    new SDAGStrategyTree(decisionVariable, optimalStates, optimalStrategyTree);
        } else {
            strategyTree = (!coalescedInterventions) ?
                    new StrategyTree(decisionVariable, optimalStates) :
                    new SDAGStrategyTree(decisionVariable, optimalStates);
            
        }
        return strategyTree;
        
    }
    
    /**
     * @return {@code true} when all the interventions are equal.
     */
    protected static boolean equalInterventions(StrategyTree[] strategyTrees) {
        if (strategyTrees.length == 0) {
            return true;
        }
        StrategyTree firstStrategyTree = strategyTrees[0];
        for (int i = 1; i < strategyTrees.length; i++) {
            StrategyTree argumentTree = strategyTrees[i];
            boolean bothAreEqual = firstStrategyTree == null ? argumentTree == null : firstStrategyTree.equals(argumentTree);
            if (!bothAreEqual) {
                return false;
            }
        }
        return true;
    }
    
    /**
     * @return The intervention corresponding to {@code branch}, or {@code null} if it has none
     */
    public static StrategyTree getInterventionBranch(StrategyBranch branch) {
        return branch.getNext();
    }
    
    private int getDepth() {
        int depth = 0;
        
        if (branches != null) {
            if (!branches.isEmpty()) {
                int auxDepth = 0;
                for (int i = 0; i < branches.size(); i++) {
                    StrategyBranch auxBranch = branches.get(i);
                    StrategyTree auxStrategyTreeBranch = getInterventionBranch(auxBranch);
                    if (auxStrategyTreeBranch != null) {
                        auxDepth = Math.max(auxDepth, auxStrategyTreeBranch.getDepth());
                    }
                }
                depth = 1 + auxDepth;
            }
        }
        
        return depth;
    }
    
    /**
     * Adds {@code strategyTree} at the end of every branch of this intervention, the same object at
     * all of them. This intervention is modified.
     *
     * @return this intervention
     */
    public StrategyTree concatenate(StrategyTree strategyTree) {
        //
        StrategyTree oldStrategyTree;
        for (StrategyBranch branch : branches) {
            oldStrategyTree = branch.getNext();
            if (oldStrategyTree == null) {
                branch.setNext(strategyTree);
            } else {
                StrategyTree branchStrategyTree = branch.getNext();
                branchStrategyTree.concatenate(strategyTree);
            }
        }
        return this;
    }
    
    /**
     * Returns this strategy with its variables in the order of {@code groups}, the partial order in which they were
     * eliminated: no variable follows one of a later group. What it recommends is the same.
     */
    public StrategyTree inTheOrderOf(List<List<Variable>> groups) {
        Map<Variable, Integer> positions = new HashMap<>();
        for (int i = 0; i < groups.size(); i++) {
            for (Variable variable : groups.get(i)) {
                positions.put(variable, i);
            }
        }
        return sorted(variable -> positions.getOrDefault(variable, groups.size()));
    }
    
    /**
     * Returns this strategy with every variable after those of a lower position. A variable that has to go up comes from
     * a strategy joined at the end of all the branches, so all of them have it, with the same branches.
     */
    private StrategyTree sorted(ToIntFunction<Variable> position) {
        StrategyTree sorted = new StrategyTree(topVariable);
        for (StrategyBranch branch : branches) {
            StrategyTree next = branch.getNext();
            sorted.addBranch(branch.copyOver(UnaryOperator.identity(), next == null ? null : next.sorted(position)));
        }
        StrategyTree next = branches.isEmpty() ? null : sorted.branches.getFirst().getNext();
        if (next == null || position.applyAsInt(next.topVariable) >= position.applyAsInt(topVariable)) {
            return sorted;
        }
        StrategyTree raised = new StrategyTree(next.topVariable);
        for (int i = 0; i < next.branches.size(); i++) {
            StrategyTree rest = new StrategyTree(topVariable);
            for (StrategyBranch branch : sorted.branches) {
                rest.addBranch(branch.copyOver(UnaryOperator.identity(), branch.getNext().branches.get(i).getNext()));
            }
            raised.addBranch(next.branches.get(i).copyOver(UnaryOperator.identity(), rest.sorted(position)));
        }
        return raised;
    }
    
    /**
     * @return {@code true} if any branch of this strategy tree can reach this same
     *         tree, i.e. the tree contains a cycle.
     */
    public boolean cehasCycle() {
        boolean hasCycle = false;
        if (branches != null) {
            for (int i = 0; (i < branches.size() && !hasCycle); i++) {
                StrategyBranch branch = branches.get(i);
                if (branch != null) {
                    StrategyTree strategyTreeBranch = branch.getNext();
                    if (strategyTreeBranch != null) {
                        hasCycle = strategyTreeBranch.isReachable(this);
                    }
                }
                
            }
        }
        return hasCycle;
        
    }
    
    /**
     * @return True iff {@code strategyTree} can be reached from this intervention through its branches
     */
    private boolean isReachable(StrategyTree strategyTree) {
        boolean isReachable = false;
        if (branches != null)
            for (int i = 0; (i < branches.size() && !isReachable); i++) {
                StrategyBranch branch = branches.get(i);
                if (branch != null) {
                    StrategyTree auxBranchStrategyTree = branch.getNext();
                    if (auxBranchStrategyTree != null) {
                        isReachable = auxBranchStrategyTree == strategyTree;
                        isReachable = isReachable || auxBranchStrategyTree.isReachable(strategyTree);
                    }
                }
            }
        return isReachable;
    }
    
    /**
     * Returns {@code true} when {@code strategyTree} has the same top variable and, for each branch of
     * this intervention, a branch with the same states whose intervention is equal, compared in the
     * same way.
     */
    public boolean equals(StrategyTree strategyTree) {
        int numBranches = branches.size();
        boolean stillEqual = strategyTree != null && strategyTree.topVariable == topVariable
                && strategyTree.branches.size() == numBranches;
        if (stillEqual) {
            // Compare each branch
            for (int i = 0; i < numBranches && stillEqual; i++) {
                StrategyBranch branch = branches.get(i);
                // Get the corresponding branch to "this.branches.get(i)" in the other "intervention"
                List<State> states = branch.getStates();
                // A branch always has at least one state
                StrategyBranch interventionBranch = strategyTree.getBranch(states.get(0));
                stillEqual &= interventionBranch != null;
                // Compare states
                if (stillEqual) {
                    List<State> interventionBranchStates = interventionBranch.getStates();
                    stillEqual &= interventionBranchStates.size() == states.size() && interventionBranchStates
                            .containsAll(states);
                }
                // Compare potentials
                if (stillEqual) {
                    StrategyTree strategyTreeBranchPotential = interventionBranch.getNext();
                    StrategyTree branchPotential = branch.getNext();
                    stillEqual &= !(
                            strategyTreeBranchPotential == null ? branchPotential != null : branchPotential == null
                    );
                    // Recursive part
                    stillEqual &= strategyTreeBranchPotential == null || strategyTreeBranchPotential.equals(branchPotential);
                }
            }
        }
        return stillEqual;
    }
    
    /**
     * @return List of interventions contained in branches if they are not null.
     */
    public List<StrategyTree> getNextInterventions() {
        List<StrategyTree> nextStrategyTrees = new ArrayList<>();
        for (StrategyBranch branch : branches) {
            StrategyTree branchPotential = branch.getNext();
            if (branchPotential != null) {
                nextStrategyTrees.add(branchPotential);
            }
        }
        return nextStrategyTrees;
    }
    
    /**
     * Returns the states of all the branches of this intervention.
     */
    public List<State> getNonZeroProbabilityStates() {
        List<State> states = new ArrayList<>();
        for (StrategyBranch branch : branches) {
            states.addAll(branch.getStates());
        }
        return states;
    }
    
    /**
     * @return branch that contains state or null
     */
    public StrategyBranch getBranch(State state) {
        for (StrategyBranch branch : branches) {
            if (branch.getStates().contains(state)) {
                return branch;
            }
        }
        return null;
    }
    
    public String toString() {
        if (branches != null && !branches.isEmpty()) {
            // Print variables
            return branches.stream().map(String::valueOf).collect(Collectors.joining());
        }
        return "";
    }
    
    /**
     * Renders this strategy tree as a Graphviz {@code digraph} description, using
     * the network to determine node shapes and colors.
     *
     * @param net Network used to look up node types; may be {@code null}.
     * @return The Graphviz DOT source representing this strategy tree.
     */
    public String toStringForGraphviz(ProbNet net) {
        
        String content = "digraph G {\n";
        
        // By identity: two nodes of the drawing that happen to look alike are still two nodes.
        Map<StrategyTree, Integer> idNode = new IdentityHashMap<>();
        
        Set<StrategyTree> nodes = this.getInterventions();
        Set<StrategyTree> leaves = this.getInterventionsLeaves();
        
        int i = 0;
        for (StrategyTree skNode : nodes) {
            idNode.put(skNode, i);
            String strNodes;
            
            if (skNode.topVariable != null) {
                strNodes = skNode.topVariable.getName();
                if (leaves.contains(skNode)) {
                    List<StrategyBranch> skNodeBranches = skNode.getBranches();
                    if ((skNodeBranches != null) && (!skNodeBranches.isEmpty())) {
                        strNodes = strNodes + "=" + skNodeBranches.get(0).getStates().toString();
                    }
                }
                
                content = content + i + " [label=\"" + strNodes + "\",shape=" + toStringShapeForGraphviz(net,
                                                                                                         skNode.topVariable) + ",fillcolor=" + toStringColorShapeForGraphviz(net, skNode.topVariable)
                        + ",style=filled];\n";
            }
            i = i + 1;
        }
        
        for (StrategyTree node : nodes) {
            int nodeIdNode = idNode.get(node);
            if (node.branches != null) {
                List<StrategyTree> nodeInterv = node.getInterventionsChildren();
                
                for (int j = 0; j < node.branches.size(); j++) {
                    
                    StrategyTree child = nodeInterv.get(j);
                    if (child != null) {
                        
                        List<State> states = node.branches.get(j).getStates();
                        String strStates = getStringStates(states);
                        content = content + nodeIdNode + "->" + idNode.get(child) + "[label=\"" + strStates + "\"];\n";
                    }
                }
            }
        }
        
        content = content + "}\n";
        return content;
    }
    
    /**
     * @return The Interventions that are the leaves of the tree rooted at 'this'
     */
    private Set<StrategyTree> getInterventionsLeaves() {
        
        Set<StrategyTree> auxSet = identitySetOfStrategyTrees();
        
        if (branches.isEmpty()) {
            auxSet.add(this);
        } else {
            for (StrategyBranch auxBranch : branches) {
                StrategyTree auxStrategyTreeBranch = getInterventionBranch(auxBranch);
                if (auxStrategyTreeBranch != null) {
                    auxSet.addAll(auxStrategyTreeBranch.getInterventionsLeaves());
                } else {
                    auxSet.add(this);
                }
            }
        }
        
        return auxSet;
    }
    
    private static String getStringStates(List<State> states) {
        String str = "";
        
        if (states != null) {
            int size = states.size();
            if (size > 0) {
                str = states.get(0).toString();
                for (int i = 1; i < size; i++) {
                    str = str + states.get(i).toString();
                    if (i < size - 1) {
                        str = str + ", ";
                    }
                }
            }
        }
        
        return str;
    }
    
    /**
     * Returns the intervention of each branch, in order, with {@code null} for a branch without one.
     */
    public List<StrategyTree> getInterventionsChildren() {
        
        List<StrategyTree> list = new ArrayList<>();
        if (branches != null) {
            for (StrategyBranch branch : branches) {
                list.add(getInterventionBranch(branch));
            }
        }
        return list;
    }
    
    private static String toStringShapeForGraphviz(ProbNet net, Variable topVariable) {
        String string = null;
        
        if (net != null) {
            Node node = net.getNode(topVariable.getName());
            if (node != null) {
                switch (node.getNodeType()) {
                    case DECISION:
                        string = "box";
                        break;
                    case CHANCE:
                        string = "ellipse";
                        break;
                    default:
                        break;
                }
            } else {
                string = "box";
            }
        } else {
            string = "box";
        }
        
        return string;
    }
    
    private static String toStringColorShapeForGraphviz(ProbNet net, Variable topVariable) {
        String string = null;
        String colorDecision = "lightblue";
        String colorChance = "yellow";
        
        if (net != null) {
            Node node = net.getNode(topVariable.getName());
            if (node != null) {
                switch (node.getNodeType()) {
                    case DECISION:
                        string = colorDecision;
                        break;
                    case CHANCE:
                        string = colorChance;
                        break;
                    default:
                        break;
                }
            } else {
                string = colorDecision;
            }
        } else {
            string = colorDecision;
        }
        
        return string;
    }
    
    /**
     * Returns a set that tells its members apart by identity: the nodes of a tree are distinct objects
     * even when two of them have the same shape, which {@link #equals(Object)} would take as equal.
     */
    private static Set<StrategyTree> identitySetOfStrategyTrees() {
        return Collections.newSetFromMap(new IdentityHashMap<>());
    }

    private Set<StrategyTree> getInterventions() {
        return this.auxGetInterventions();
    }
    
    private Set<StrategyTree> auxGetInterventions() {
        
        Set<StrategyTree> auxSet = identitySetOfStrategyTrees();
        auxSet.add(this);
        
        if (branches != null) {
            
            for (int i = 0; i < branches.size(); i++) {
                StrategyBranch auxBranch = branches.get(i);
                StrategyTree auxStrategyTreeBranch = getInterventionBranch(auxBranch);
                if (auxStrategyTreeBranch != null) {
                    auxSet.addAll(auxStrategyTreeBranch.auxGetInterventions());
                }
            }
        }
        
        return auxSet;
    }
    
    /**
     * @param decision Decision variable to look for.
     * @return {@code true} if this strategy tree, or any of its descendants,
     *         contains an intervention on the given decision variable.
     */
    public boolean hasInterventionForDecision(Variable decision) {
        boolean hasInterv = false;
        
        if (topVariable == decision) {
            hasInterv = true;
        } else {
            if (branches != null) {
                for (int i = 0; i < branches.size() && !hasInterv; i++) {
                    StrategyBranch branch = branches.get(i);
                    StrategyTree branchInterv = getInterventionBranch(branch);
                    if (branchInterv != null) {
                        hasInterv = branchInterv.hasInterventionForDecision(decision);
                    }
                }
            }
        }
        return hasInterv;
    }
    
    /**
     * Removes from this strategy the nodes whose variable is named {@code variableName}, ignoring case: a sub-strategy
     * with that root is replaced by the one that follows its first branch, and when the root of this strategy has that
     * name, the sub-strategy that follows the first branch that has one takes the place of the root.
     */
    public void pruneAndGraftNode(String variableName) {
        if (topVariable.getName().equalsIgnoreCase(variableName)) {
            StrategyTree graftCandidate = null;
            for (StrategyBranch branch : branches) {
                if (branch.getNext() != null) {
                    graftCandidate = branch.getNext();
                    break;
                }
            }
            if (graftCandidate != null) {
                topVariable = graftCandidate.topVariable;
                branches = graftCandidate.branches;
            }
        }
        for (StrategyBranch branch : branches) {
            StrategyTree child = branch.getNext();
            if (child != null) {
                if (child.topVariable.getName().equalsIgnoreCase(variableName) && !child.branches.isEmpty()) {
                    branch.setNext(child.branches.get(0).getNext());
                }
                child.pruneAndGraftNode(variableName);
            }
        }
    }
    
    /** Compares as {@link #equals(StrategyTree)} does. */
    @Override public boolean equals(Object other) {
        return other instanceof StrategyTree strategyTree && equals(strategyTree);
    }
    
    @Override public int hashCode() {
        return Objects.hash(topVariable, branches.size());
    }
    
    /**
     * Returns a copy of this strategy over the variables of {@code copyNet} that have the names of its own.
     *
     * @throws org.openmarkov.core.exception.InvalidArgumentException if {@code copyNet} lacks one of the variables
     */
    public StrategyTree deepCopy(ProbNet copyNet) {
        return copyOver(variable -> Potential.findVariableToCopy(copyNet, variable, () -> "a strategy"));
    }
    
    /** Returns a copy of this strategy in which each branch is followed by a copy of its sub-strategy. */
    public StrategyTree copy() {
        return copyOver(UnaryOperator.identity());
    }
    
    @Override public StrategyTree clone() {
        return copy();
    }
    
    /**
     * Returns a copy of this strategy over the variables {@code variableOf} gives; a sub-strategy that several branches
     * share is copied once for each of them.
     */
    protected StrategyTree copyOver(UnaryOperator<Variable> variableOf) {
        StrategyTree copy = new StrategyTree(variableOf.apply(topVariable));
        for (StrategyBranch branch : branches) {
            StrategyTree next = branch.getNext();
            copy.addBranch(branch.copyOver(variableOf, next == null ? null : next.copyOver(variableOf)));
        }
        return copy;
    }
    
}
