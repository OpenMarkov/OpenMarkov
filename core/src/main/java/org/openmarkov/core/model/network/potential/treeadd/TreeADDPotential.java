/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.potential.treeadd;

import org.apache.logging.log4j.LogManager;
import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotSupportedOperationException;
import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.core.inference.InferenceOptions;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.PartitionedInterval;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.modelUncertainty.UncertainValue;
import org.openmarkov.core.model.network.potential.AugmentedProbTable;
import org.openmarkov.core.model.network.potential.DESSimulablePotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.StrategyTree;
import org.openmarkov.core.model.network.potential.StrategicTablePotential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UncertainTablePotential;
import org.openmarkov.core.model.network.potential.UniformPotential;
import org.openmarkov.core.model.network.potential.operation.AuxiliaryOperations;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Random;
import java.util.Map;
import java.util.Objects;
import java.util.SequencedMap;
import java.util.Set;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.stream.Collectors;

/**
 * A TreeADDPotential is a potential defined by a top variable and its branches.
 * It implies several advantages instead of using tables when the potential has a substructure that repeats
 * information several times.
 *
 * @author myebra
 */
public class TreeADDPotential extends Potential implements DESSimulablePotential {
    
    // Attributes
    /**
     * topVariable is the variable at the root of the tree
     */
    protected Variable topVariable;
    /**
     * The branches that hang from the top variable, in order
     */
    protected List<TreeADDBranch> branches = new ArrayList<>();
    
    /**
     * Creates a tree whose branches cover all the states, or the whole interval, of {@code topVariable}; see
     * {@link #TreeADDPotential(List, Variable, State[], PartitionedInterval, PotentialRole)}.
     */
    public TreeADDPotential(List<Variable> variables, Variable topVariable, PotentialRole role) {
        this(variables, topVariable, topVariable.getStates(), topVariable.getPartitionedInterval(), role);
    }
    
    /**
     * Creates a tree with {@code topVariable} at the root. If the top variable has states and the role is conditional
     * probability, the tree gets one branch for each of {@code branchingStates}, in reverse order; with any other role
     * it gets no branches. If the top variable is numeric, the tree gets a single branch that covers {@code interval}.
     * Each branch holds a table over the first of {@code variables}.
     *
     * @param variables the conditioned variable followed by its parents
     */
    public TreeADDPotential(List<Variable> variables, Variable topVariable, State[] branchingStates,
                            PartitionedInterval interval, PotentialRole role) {
        super(variables, role);
        this.topVariable = topVariable;
        VariableType variableType = topVariable.getVariableType();
        List<Variable> potentialVariables;
        // if topVariable is finite states or discretized, it creates a branch
        // for each state
        if (variableType == VariableType.FINITE_STATES || variableType == VariableType.DISCRETIZED|| variableType==VariableType.EVENT) {
            
            for (int i = branchingStates.length - 1; i >= 0; i--) {
                // if potential role of the treeADD is a conditional probability
                // it is assigned an uniform potential
                // to the conditioned variable which is always the first
                // variable of the arrayList of variables
                if (role == PotentialRole.CONDITIONAL_PROBABILITY) {
                    Variable conditionedVariable = variables.get(0);
                    potentialVariables = new ArrayList<>();
                    potentialVariables.add(conditionedVariable);
                    //Potential potential = new UniformPotential(potentialVariables, role);
                    Potential potential = new TablePotential(potentialVariables, role);
                    List<State> branchStates = new ArrayList<>();
                    branchStates.add(branchingStates[i]);
                    branches.add(new TreeADDBranch(branchStates, topVariable, potential));
                }
            }
        }
        // if topVariable is numeric, it creates a branch whose thresholds are
        // the same as those defined for the variable
        if (variableType == VariableType.NUMERIC) {
            Threshold minimum = new Threshold(interval.getMin(), !interval.isLeftClosed());
            Threshold maximum = new Threshold(interval.getMax(), interval.isRightClosed());
            potentialVariables = new ArrayList<>();
            potentialVariables.add(variables.getFirst());
            //Potential potential = new UniformPotential(potentialVariables, role);
            Potential potential = new TablePotential(potentialVariables, role);
            branches.add(new TreeADDBranch(minimum, maximum, topVariable, potential));
        }
    }
    
    //	/**
    //	 * For role Utility
    //	 *
    //	 * @param variables
    //	 * @param topVariable
    //	 * @param utilityVariable
    //	 */
    //	public TreeADDPotential(Variable utilityVariable, List<Variable> variables, Variable topVariable) {
    //		this(utilityVariable, variables, topVariable, topVariable.getStates(), topVariable.getPartitionedInterval());
    //	}
    
    //	/**
    //	 * For role Utility
    //	 *
    //	 * @param variables
    //	 * @param topVariable
    //	 * @param branchingStates
    //	 * @param utilityVariable
    //	 */
    //	public TreeADDPotential(Variable utilityVariable, List<Variable> variables, Variable topVariable, State[] branchingStates, PartitionedInterval interval) {
    //		super(utilityVariable, variables);
    //		// setUtilityVariable(utilityVariable);
    //		this.topVariable = topVariable;
    //		VariableType variableType = topVariable.getVariableType();
    //		List<Variable> potentialVariables;
    //		// if topVariable is finite states or discretized, it creates a branch
    //		// for each state
    //		if (variableType == VariableType.FINITE_STATES || variableType == VariableType.DISCRETIZED) {
    //			for (int i = 0; i < branchingStates.length; i++) {
    //				// if the role of the treeADD is utility, it assigns a uniform
    //				// potential
    //				if (role == PotentialRole.UTILITY) {
    //					potentialVariables = new ArrayList<>();
    //					Potential potential = new UniformPotential(utilityVariable, potentialVariables);
    //					// potential.setUtilityVariable(utilityVariable);
    //					List<State> branchStates = new ArrayList<>();
    //					branchStates.add(branchingStates[i]);
    //					branches.add(new TreeADDBranch(branchStates, topVariable, potential, variables));
    //				}
    //			}
    //		}
    //		// if topVariable is numeric, it creates a branch whose thresholds are
    //		// the
    //		// same as those defined for the variable
    //		if (variableType == VariableType.NUMERIC) {
    //			Threshold minimum = new Threshold(interval.getMin(), !interval.isLeftClosed());
    //			Threshold maximum = new Threshold(interval.getMax(), interval.isRightClosed());
    //			potentialVariables = new ArrayList<>();
    //			// it is an utility potential for sure so it is not necessary to add
    //			// variable 0 to potential variables
    //			Potential potential = new UniformPotential(utilityVariable, potentialVariables);
    //			// potential.setUtilityVariable(utilityVariable);
    //			branches.add(new TreeADDBranch(minimum, maximum, topVariable, potential, variables));
    //		}
    //	}
    
    /** Creates a tree whose top variable is the second of {@code variables}, that is, the first parent. */
    public TreeADDPotential(List<Variable> variables, PotentialRole role) {
        this(variables, variables.get(1), role);
    }
    
    //	public TreeADDPotential(Variable utilityVariable, List<Variable> variables) {
    //		this(utilityVariable, variables, variables.get(0));
    //	}
    
    /**
     * Constructor for the parser. Each branch that references a label is linked to the branch of the tree that has
     * that label.
     */
    public TreeADDPotential(List<Variable> variables, Variable topVariable, PotentialRole role,
                            List<TreeADDBranch> branches) {
        super(variables, role);
        this.topVariable = topVariable;
        this.role = role;
        this.branches = branches;
        
        // Try to fill references in branches
        updateReferences(getLabeledBranches());
    }
    
    /**
     * Creates a copy of {@code treeADD} with copies of its branches and of their potentials; each reference is linked
     * to the branch of the copy that has its label. The variables are shared.
     */
    public TreeADDPotential(TreeADDPotential treeADD) {
        super(treeADD);
        this.topVariable = treeADD.getRootVariable();
        List<TreeADDBranch> treeBranches = new ArrayList<>();
        for (int i = 0; i < treeADD.getBranches().size(); i++) {
            treeBranches.add(treeADD.getBranches().get(i).copy());
        }
        this.branches = treeBranches;
        updateReferences(getLabeledBranches());
    }
    
    /**
     * Checks whether a tree can be the potential of {@code node}: there must be at least two variables, and the role
     * must be conditional probability, or the node must have a policy, or the role must be unspecified and the node
     * not a super-value node.
     */
    public static boolean validate(Node node, List<Variable> variables, PotentialRole role) {
        // node must have at least one parent node
        // [...] and the node cannot be a super value node (issue #216)
        if (role == PotentialRole.UNSPECIFIED && !node.isSuperValueNode() && variables.size() >= 2) {
            return true;
        }
        if ((role == PotentialRole.CONDITIONAL_PROBABILITY || node.hasPolicy()) && variables.size() >= 2) {
            return true;
        }
        return false;
    }
    
    protected int getNumBranches() {
        return branches.size();
    }
    
    /**
     * Returns the number of leaves of this tree: a branch whose potential is exactly a {@code TreeADDPotential}, not a
     * subclass, adds the leaves of that subtree, any other branch adds one, and a tree without branches counts as one
     * leaf.
     */
    protected int getNumLeaves() {
        int numLeaves = 0;
        for (TreeADDBranch branch : branches) {
            Potential potential = branch.getPotential();
            if (potential.getClass() == TreeADDPotential.class) {
                numLeaves += ((TreeADDPotential) potential).getNumLeaves();
            } else {
                numLeaves++;
            }
        }
        return (numLeaves == 0) ? 1 : numLeaves;
    }
    
    /**
     * @return whether this tree has at least one branch
     */
    public boolean hasAnySubIntervention() {
        return !branches.isEmpty();
    }
    
    public void addBranch(TreeADDBranch branch) {
        branches.add(branch);
    }
    
    public List<TreeADDBranch> getBranches() {
        return branches;
    }
    
    public void setBranches(List<TreeADDBranch> branches) {
        this.branches = branches;
    }
    
    /**
     * Returns the branches of this tree that hold a potential of their own: not the references, which see what their
     * labeled branch holds. The methods that change the tree go through them, so they change each subtree once.
     */
    private List<TreeADDBranch> ownBranches() {
        return branches.stream().filter(branch -> !branch.isReference() && branch.getPotential() != null).toList();
    }
    
    public void setBranchAtIndex(int index, TreeADDBranch treeBranch) {
        this.branches.set(index, treeBranch);
    }
    
    public Variable getRootVariable() {
        return topVariable;
    }
    
    public void setRootVariable(Variable variable) {
        this.topVariable = variable;
    }
    
    /**
     * Returns a copy of this tree with {@code variable} added to it and to each of its subtrees once; this tree is not
     * changed.
     */
    @Override public Potential addVariable(Variable variable) {
        TreeADDPotential tree = (TreeADDPotential) copy();
        tree.addToItsVariables(variable);
        return tree;
    }
    
    /** Adds {@code variable} to the variables of this tree and of each of its subtrees once. */
    private void addToItsVariables(Variable variable) {
        variables.add(variable);
        for (TreeADDBranch branch : ownBranches()) {
            if (branch.getPotential() instanceof TreeADDPotential subtree) {
                subtree.addToItsVariables(variable);
            }
        }
    }
    
    /**
     * Returns a uniform potential over the variables of this tree except {@code variable}, with the comment, the
     * criterion and the properties of this tree, even when {@code variable} is not in it. This tree is not changed.
     */
    @Override public Potential removeVariable(Variable variable) {
        List<Variable> newVariables = getVariables();
        newVariables.remove(variable);
        UniformPotential uniform = new UniformPotential(newVariables, getPotentialRole());
        uniform.copyAttributesFrom(this);
        return uniform;
    }
    
    /*
     * private TablePotential getPotentialMask () { }
     */
    
    @Override
    public @NotNull TablePotential tableProject(EvidenceCase evidenceCase, InferenceOptions inferenceOptions, List<TablePotential> projectedPotentials) throws NonProjectablePotentialException {
        TablePotential projected;
        if (topVariable.getVariableType() != VariableType.NUMERIC) {
            SequencedMap<TreeADDBranch, TablePotential> potentialsToBlend = new LinkedHashMap<>();
            List<TreeADDBranch> branches = this.getBranches();
            for (TreeADDBranch branch : branches) {
                potentialsToBlend.put(branch, branch.getPotential()
                                                    .tableProject(evidenceCase, inferenceOptions, projectedPotentials));
            }
            return blendPotentials(topVariable, potentialsToBlend, evidenceCase);
        }
        // if there is no evidence for the numerical topVariable it is not
        // possible to project the tree
        if (evidenceCase == null || evidenceCase.getFinding(topVariable) == null) {
            throw new NonProjectablePotentialException.MissingEvidenceInVariable(this, topVariable);
        }
        double topVariableValue = evidenceCase.getFinding(topVariable).getNumericalValue();
        List<TreeADDBranch> numericalBranches = getBranches();
        for (TreeADDBranch numericalBranch : numericalBranches) {
            double minLimit = numericalBranch.getLowerBound().getLimit();
            double maxlimit = numericalBranch.getUpperBound().getLimit();
            if (minLimit <= topVariableValue && topVariableValue <= maxlimit) {
                if (minLimit == topVariableValue) {
                    if (!numericalBranch.getLowerBound().belongsToLeft()) {
                        return numericalBranch.getPotential().tableProject(evidenceCase, inferenceOptions);
                    }
                } else if (maxlimit == topVariableValue) {
                    if (numericalBranch.getUpperBound().belongsToLeft()) {
                        return numericalBranch.getPotential().tableProject(evidenceCase, inferenceOptions);
                    }
                } else { // minLimit < topVariableValue < maxLimit
                    return numericalBranch.getPotential().tableProject(evidenceCase, inferenceOptions);
                }
            }
        }
        // if it reached this point. That means finding was not within the numerical variable domain.
        throw new NonProjectablePotentialException.TopVariableNotInDomain(this, numericalBranches);
    }
    
    /** Always throws {@link NotSupportedOperationException}. */
    @Override
    public Potential project(EvidenceCase evidenceCase) {
        throw new NotSupportedOperationException();
    }
    
    /**
     * Removes from the tree the nodes whose variable is named {@code variableName}, ignoring case: a subtree with that
     * root is replaced by the potential of its first branch, and when the root of this tree has that name, the subtree
     * held by the first branch that holds one takes the place of the root. The potentials of the other branches of a
     * removed node are lost, so the variable should have a single branch.
     */
    public void pruneAndGraftNode(String variableName) {
        // The parameter is a plain variable name, not a pattern: brackets and the like, which the
        // temporal variable names carry, must mean nothing special.
        if (getRootVariable().getName().equalsIgnoreCase(variableName)) {
            // Find the first branch whose child is a TreeADDPotential and graft it up
            TreeADDPotential graftCandidate = null;
            for (TreeADDBranch branch : ownBranches()) {
                if (branch.getPotential() instanceof TreeADDPotential subtree) {
                    graftCandidate = subtree;
                    break;
                }
            }
            if (graftCandidate != null) {
                setRootVariable(graftCandidate.getRootVariable());
                branches = graftCandidate.branches;
                indentLevel = graftCandidate.indentLevel;
            }
            // When all branches are leaves, the root variable cannot be removed
            // in-place (a TreeADDPotential must have a root), so the tree is left as it is.
        }
        
        for (TreeADDBranch branch : ownBranches()) {
            if (branch.getPotential() instanceof TreeADDPotential childTreeADDPotential) {
                String childVariableName = childTreeADDPotential.getRootVariable().getName();
                if (childVariableName.equalsIgnoreCase(variableName)) {
                    List<TreeADDBranch> potentialBranches = childTreeADDPotential.getBranches();
                    if (!potentialBranches.isEmpty()) {
                        branch.setPotential(potentialBranches.get(0).getPotential());
                    }
                }
                childTreeADDPotential.pruneAndGraftNode(variableName);
            }
        }
    }
    
    @Override public void shift(ProbNet probNet, int timeDifference) {
        super.shift(probNet, timeDifference);
        
        if (getRootVariable().isTemporal()) {
            setRootVariable(probNet.getShiftedVariable(getRootVariable(), timeDifference));
        }
        for (TreeADDBranch branch : getBranches()) {
            branch.setRootVariable(getRootVariable());
        }
        for (TreeADDBranch branch : ownBranches()) {
            branch.getPotential().shift(probNet, timeDifference);
        }
    }
    
    /** Compares, besides what {@link Potential} compares, the top variable and the branches in order. */
    @Override public boolean equals(Object other) {
        if (!super.equals(other)) {
            return false;
        }
        TreeADDPotential tree = (TreeADDPotential) other;
        if (topVariable != tree.topVariable || branches.size() != tree.branches.size()) {
            return false;
        }
        for (int i = 0; i < branches.size(); i++) {
            if (!sameBranch(branches.get(i), tree.branches.get(i))) {
                return false;
            }
        }
        return true;
    }

    /** Two branches say the same when they cover the same states or interval and hold the same potential. */
    private static boolean sameBranch(TreeADDBranch one, TreeADDBranch other) {
        return Objects.equals(one.getStates(), other.getStates())
                && Objects.equals(one.getLowerBound(), other.getLowerBound())
                && Objects.equals(one.getUpperBound(), other.getUpperBound())
                && Objects.equals(one.getPotential(), other.getPotential());
    }

    @Override public Potential copy() {
        return new TreeADDPotential(this);
    }
    
    @Override public boolean isUncertain() {
        // If at least one of the leaf potentials has uncertainty then returns
        // true
        boolean hasUncertainty = false;
        for (TreeADDBranch branch : getBranches()) {
            Potential branchPotential = branch.getPotential();
            hasUncertainty = branchPotential.isUncertain();
            if (hasUncertainty)
                break;
        }
        return hasUncertainty;
    }
    
    /**
     * When this potential represents a conditional probability, this method returns a value for the first variable,
     * sampled with the potential of the branch that matches the finding of the top variable in {@code parents}, which
     * loses that finding. If this variable is finite-states, it returns the index of the sampled state. If the
     * variable is numeric, it returns the value sampled. When the top variable is an event, the branch used is the one
     * that holds its first state; when no branch matches, it returns 0.
     */
    @Override
    public double sampleConditionedVariable(double[] randomNumbers, EvidenceCase parents) throws OpenMarkovException {
        //It may be several states in a branch
        double branchValue=0;
        // TTE is the variableValue of events
        // A numeric variable can be split into intervals each of one is a branch of the tree
        if (topVariable.getVariableType()!=VariableType.EVENT)
            branchValue = parents.getFinding(topVariable).getNumericalValue();
        double result=0;
        
        for (TreeADDBranch branch: branches) {
            boolean sample = false;
            if (branch.isIntervalBranch()) {
                if (branch.isInsideInterval(branchValue)) sample = true;
            } else{
                List<State> branchStates = branch.getBranchStates();
                String stateName = topVariable.getStateName((int)branchValue);
                sample = branchStates.stream().anyMatch(state -> state.getName().equals(stateName));
            }
            if (sample){

                    parents.removeFinding(topVariable);

                result = ((DESSimulablePotential)branch.getPotential()).sampleConditionedVariable(randomNumbers, parents);
                return result;
            }
            
        }
        return result;
    }

    @Override
    public void resetSimulation(){
        for (TreeADDBranch branch: branches){
            ((DESSimulablePotential)branch.getPotential()).resetSimulation();
        }
    }
    

    @Override
    public int numRandomNumbersNeeded(){
        int max =1;
        for (TreeADDBranch branch: branches){
            int needed = ((DESSimulablePotential)branch.getPotential()).numRandomNumbersNeeded();
            if (needed > max) max = needed;
        }
        return max;
    }

    
    /**
     * Returns a copy of this tree in which the potential at the end of each branch is a sample of it; a reference has
     * the sample of its labeled branch.
     */
    @Override public Potential sample(Random randomGenerator) {
        TreeADDPotential sampledTree = (TreeADDPotential) this.copy();
        sampledTree.sampleItsLeaves(randomGenerator);
        return sampledTree;
    }
    
    /** Replaces the potential at the end of each branch of this tree, at any depth, with a sample of it. */
    private void sampleItsLeaves(Random randomGenerator) {
        for (TreeADDBranch branch : ownBranches()) {
            if (branch.getPotential() instanceof TreeADDPotential subtree) {
                subtree.sampleItsLeaves(randomGenerator);
            } else {
                branch.setPotential(branch.getPotential().sample(randomGenerator));
            }
        }
    }
    
    /**
     * @return the variables that a tree on {@code variables} can ask for: all of them but the one it defines. The
     * variable of a node that is a parent of itself, as in a network of events, is twice among them, and its value as
     * a parent can be asked for.
     */
    public static List<Variable> variablesToAskFor(List<Variable> variables, Variable conditionedVariable) {
        List<Variable> variablesToAskFor = new ArrayList<>(variables);
        variablesToAskFor.remove(conditionedVariable);
        return variablesToAskFor;
    }
    
    /** Returns the branches of this tree, at any depth, that have a label, keyed by that label. */
    public Map<String, TreeADDBranch> getLabeledBranches() {
        Map<String, TreeADDBranch> labeledBranches = new HashMap<>();
        Deque<TreeADDPotential> subtrees = new ArrayDeque<>();
        subtrees.push(this);
        while (!subtrees.isEmpty()) {
            TreeADDPotential treeADD = subtrees.pop();
            for (TreeADDBranch branch : treeADD.getBranches()) {
                if (branch.getLabel() != null) {
                    labeledBranches.put(branch.getLabel(), branch);
                }
                if (!branch.isReference() && branch.getPotential() instanceof TreeADDPotential subtree) {
                    subtrees.push(subtree);
                }
            }
        }
        return labeledBranches;
    }
    
    /**
     * Links each branch of this tree, at any depth, that references a label of {@code labeledBranches} to the branch
     * with that label.
     */
    public void updateReferences(Map<String, TreeADDBranch> labeledBranches) {
        Deque<TreeADDPotential> subtrees = new ArrayDeque<>();
        if (!labeledBranches.isEmpty()) {
            subtrees.push(this);
            while (!subtrees.isEmpty()) {
                TreeADDPotential treeADD = subtrees.pop();
                for (TreeADDBranch branch : treeADD.getBranches()) {
                    if (branch.getReference() != null && labeledBranches.containsKey(branch.getReference())) {
                        branch.setReferencedBranch(labeledBranches.get(branch.getReference()));
                    }
                    if (branch.getPotential() instanceof TreeADDPotential) {
                        subtrees.push((TreeADDPotential) branch.getPotential());
                    }
                }
            }
        }
    }
    
    /**
     * @return a copy of {@code potential} to be put in a branch of this tree; a subtree is copied without the labels
     * that branches of this tree have, so that each label names a single branch
     */
    public Potential copyForThisTree(Potential potential) {
        Set<String> labelsOfThisTree = getLabeledBranches().keySet();
        Potential copy = potential.copy();
        if (copy instanceof TreeADDPotential subtree) {
            Deque<TreeADDPotential> subtrees = new ArrayDeque<>();
            subtrees.push(subtree);
            while (!subtrees.isEmpty()) {
                for (TreeADDBranch branch : subtrees.pop().getBranches()) {
                    if (labelsOfThisTree.contains(branch.getLabel())) {
                        branch.setLabel(null);
                    }
                    if (!branch.isReference() && branch.getPotential() instanceof TreeADDPotential inner) {
                        subtrees.push(inner);
                    }
                }
            }
        }
        return copy;
    }

    /**
     * Gives each branch that references a label no branch of this tree has its own copy of the potential it used.
     *
     * @return whether some branch was given a copy
     */
    public boolean copyThePotentialOfReferencesWithoutLabel() {
        List<TreeADDBranch> referencesWithoutLabel = getReferencesWithoutLabel();
        for (TreeADDBranch reference : referencesWithoutLabel) {
            reference.replaceReferenceWith(copyForThisTree(reference.getPotential()));
        }
        if (!referencesWithoutLabel.isEmpty()) {
            updateReferences(getLabeledBranches());
        }
        return !referencesWithoutLabel.isEmpty();
    }

    /** @return whether {@code branch} can take {@code label}: no other branch of this tree has it */
    public boolean isLabelFreeFor(String label, TreeADDBranch branch) {
        TreeADDBranch labeledBranch = getLabeledBranches().get(label);
        return labeledBranch == null || labeledBranch == branch;
    }

    /** @return the branches of this tree, at any depth, that reference a label that no branch of this tree has */
    public List<TreeADDBranch> getReferencesWithoutLabel() {
        Set<String> labels = getLabeledBranches().keySet();
        List<TreeADDBranch> referencesWithoutLabel = new ArrayList<>();
        Deque<TreeADDPotential> subtrees = new ArrayDeque<>();
        subtrees.push(this);
        while (!subtrees.isEmpty()) {
            for (TreeADDBranch branch : subtrees.pop().getBranches()) {
                if (branch.isReference()) {
                    if (!labels.contains(branch.getReference())) {
                        referencesWithoutLabel.add(branch);
                    }
                } else if (branch.getPotential() instanceof TreeADDPotential subtree) {
                    subtrees.push(subtree);
                }
            }
        }
        return referencesWithoutLabel;
    }
    
    //	@Override
    //	public void setUtilityVariable(Variable utilityVariable) {
    //		super.setUtilityVariable(utilityVariable);
    //		for (TreeADDBranch branch : branches) {
    //			if (branch.getPotential() != null && branch.getPotential().getUtilityVariable() == null) {
    //				branch.getPotential().setUtilityVariable(utilityVariable);
    //			}
    //		}
    //	}
    
    @Override public Collection<Finding> getInducedFindings(EvidenceCase evidenceCase) {
        List<Finding> newFindings = new ArrayList<>();
        for (TreeADDBranch branch : branches) {
            if (evidenceCase.contains(topVariable)) {
                boolean isInduced = false;
                Finding finding = evidenceCase.getFinding(topVariable);
                if (topVariable.getVariableType() == VariableType.NUMERIC) {
                    isInduced = branch.isInsideInterval(finding.getNumericalValue());
                } else {
                    int i = 0;
                    List<State> branchStates = branch.getBranchStates();
                    while (i < branchStates.size() && !isInduced) {
                        isInduced = finding.getState().equals(branchStates.get(i++).getName());
                    }
                }
                if (isInduced) {
                    newFindings.addAll(branch.getPotential().getInducedFindings(evidenceCase));
                }
            }
        }
        return newFindings;
    }
    
    /** Two criteria are the same one when they are named the same; {@code Criterion} has no equality of its own. */
    private static boolean isSameCriterion(Criterion one, Criterion other) {
        if (one == null || other == null) {
            return one == other;
        }
        return Criterion.sameName(one.getCriterionName(), other.getCriterionName());
    }

    /**
     * @param branchPotentials the projection of each branch, in the order of the branches of the
     *                         tree. The order matters and is therefore part of the type: it decides
     *                         the order of the variables of the result, the role the result is
     *                         given, and which criterion it carries.
     */
    private TablePotential blendPotentials(Variable topVariable,
                                           SequencedMap<TreeADDBranch, TablePotential> branchPotentials,
                                           EvidenceCase evidence) {
        List<TablePotential> potentials = new ArrayList<>();
        // branchStateIndex contains in it's i-th position the index of the
        // potential in potentials that is relevant for topVariable's i-th state
        int[] branchStateIndex = new int[topVariable.getNumStates()];
        Criterion criterion = null;
        for (Map.Entry<TreeADDBranch, TablePotential> branchPotential : branchPotentials.entrySet()) {
            TreeADDBranch branch = branchPotential.getKey();
            TablePotential potential = branchPotential.getValue();

            // The criterion of the first additive branch. Branches that disagree are a fault of the
            // model rather than of this operation, so they are reported and the first one stands.
            if (potential.isAdditive()) {
                if (criterion == null) {
                    criterion = potential.getCriterion();
                } else if (!isSameCriterion(criterion, potential.getCriterion())) {
                    LogManager.getLogger(TreeADDPotential.class)
                              .warn("Branches of the tree of {} carry different criteria, {} and {}; the first one is "
                                              + "the criterion of the result", topVariable.getName(),
                                      criterion.getCriterionName(), potential.getCriterion().getCriterionName());
                }
            }
            potentials.add(potential);
            for (State branchState : branch.getBranchStates()) {
                int stateIndex = topVariable.getStateIndex(branchState);
                branchStateIndex[stateIndex] = potentials.size() - 1;
            }
        }
        
        int numPotentials = potentials.size();
        
        // Gets the union
        List<Variable> resultVariables = AuxiliaryOperations.getUnionVariables(potentials);
        
        // Make sure conditioned variable is in first position
        int conditionedVarIndex = resultVariables.indexOf(getConditionedVariable());
        if (conditionedVarIndex > 0) {
            Variable otherVariable = resultVariables.get(0);
            resultVariables.set(0, getConditionedVariable());
            resultVariables.set(conditionedVarIndex, otherVariable);
        }
        
        // Add top variable to resulting potential's variable list
        int topVariableIndex = resultVariables.indexOf(topVariable);
        int topVariableEvidenceStateIndex = -1;
        if (evidence == null || !evidence.contains(topVariable)) {
            if (topVariableIndex == -1) {
                topVariableIndex = resultVariables.indexOf(getConditionedVariable()) + 1;
                resultVariables.add(topVariableIndex, topVariable);
            }
        } else {
            topVariableEvidenceStateIndex = evidence.getFinding(topVariable).getStateIndex();
        }
        
        // Number of variables
        int numVariables = resultVariables.size();

        // Gets the tables of each TablePotential; also detect interventions/uncertainty
        double[][] tables = new double[numPotentials][];
        StrategyTree[][] interventionsTables = new StrategyTree[numPotentials][];
        UncertainValue[][] uncertaintyTables = new UncertainValue[numPotentials][];
        boolean containsUncertainty = false;
        boolean containsInterventions = false;
        for (int i = 0; i < numPotentials; i++) {
            TablePotential tp = potentials.get(i);
            tables[i] = tp.getValues();
            if (tp instanceof StrategicTablePotential stp) {
                interventionsTables[i] = stp.strategyTrees;
                containsInterventions = true;
            }
            uncertaintyTables[i] = tp.getUncertainValues();
            containsUncertainty |= uncertaintyTables[i] != null;
        }

        PotentialRole potentialRole = potentials.get(0).getPotentialRole();
        TablePotential resultPotential;
        StrategicTablePotential strategicResult = null;
        UncertainTablePotential uncertainResult = null;
        if (containsInterventions) {
            strategicResult = new StrategicTablePotential(resultVariables, potentialRole);
            strategicResult.strategyTrees = new StrategyTree[strategicResult.getTableSize()];
            resultPotential = strategicResult;
            // Note: the result has no room for uncertain values, so branches that mix
            // interventions and uncertainty are not supported.
        } else if (containsUncertainty) {
            uncertainResult = new UncertainTablePotential(resultVariables, potentialRole);
            uncertainResult.uncertainValues = new UncertainValue[uncertainResult.getTableSize()];
            resultPotential = uncertainResult;
        } else {
            resultPotential = new TablePotential(resultVariables, potentialRole);
        }
        resultPotential.setCriterion(criterion);

        // Gets dimensions
        int[] resultDimensions = resultPotential.getDimensions();

        // Gets accumulated offsets
        int[][] accumulatedOffsets = DiscretePotentialOperations.getAccumulatedOffsets(potentials, resultVariables);

        // Gets coordinate
        int[] resultCoordinates;
        if (numVariables != 0) {
            resultCoordinates = new int[numVariables];
        } else {
            resultCoordinates = new int[1];
            resultCoordinates[0] = 0;
        }

        // Position in each table potential
        int[] potentialPositions = new int[numPotentials];

        int incrementedVariable = 0;
        int tableSize = resultPotential.getTableSize();
        double[] resultValues = resultPotential.getValues();
        StrategyTree[] resultStrategyTrees = containsInterventions ? strategicResult.strategyTrees : null;
        UncertainValue[] uncertainValues = (uncertainResult != null) ? uncertainResult.uncertainValues : null;
        int topVariableStateIndex = (topVariableEvidenceStateIndex != -1) ?
                topVariableEvidenceStateIndex :
                resultCoordinates[topVariableIndex];
        int potentialIndex = branchStateIndex[topVariableStateIndex];
        
        if (!potentials.isEmpty()) {
            for (int resultPosition = 0; resultPosition < tableSize; resultPosition++) {
                /*
                 * increment the result coordinate and find out which variable
                 * is to be incremented
                 */
                for (int iVariable = 0; iVariable < resultCoordinates.length; iVariable++) {
                    // try by incrementing the current variable (given by
                    // iVariable)
                    resultCoordinates[iVariable]++;
                    if (resultDimensions == null || resultCoordinates[iVariable] != resultDimensions[iVariable]) {
                        // we have incremented the right variable
                        incrementedVariable = iVariable;
                        // do not increment other variables;
                        break;
                    }
                    /*
                     * this variable could not be incremented; we set it to 0 in
                     * resultCoordinate (the next iteration of the for-loop will
                     * increment the next variable)
                     */
                    resultCoordinates[iVariable] = 0;
                }
                
                // Find out which is the relevant potential for this state of the root variable
                
                // Copy the value of the relevant potential onto the result potential
                int i = potentialPositions[potentialIndex];
                resultValues[resultPosition] = tables[potentialIndex][i];
                StrategyTree[] interventionsTablesPotentialIndices = interventionsTables[potentialIndex];
                if (interventionsTablesPotentialIndices != null) {
                    resultStrategyTrees[resultPosition] = interventionsTablesPotentialIndices[i];
                }
                UncertainValue[] uncertainValuesPotentialIndex = uncertaintyTables[potentialIndex];
                if (uncertainValuesPotentialIndex != null) {
                    uncertainValues[resultPosition] = uncertainValuesPotentialIndex[i];
                }
                
                for (int iPotential = 0; iPotential < numPotentials; iPotential++) {
                    // update the current position in each potential table
                    if (accumulatedOffsets[iPotential].length > 0) {
                        potentialPositions[iPotential] += accumulatedOffsets[iPotential][incrementedVariable];
                    }
                }
                topVariableStateIndex = (topVariableEvidenceStateIndex != -1) ?
                        topVariableEvidenceStateIndex :
                        resultCoordinates[topVariableIndex];
                potentialIndex = branchStateIndex[topVariableStateIndex];
                
            }
        }
        return resultPotential;
    }
    
    @Override public void replaceVariable(int position, Variable variable) {
        Variable oldVariable = variables.get(position);
        super.replaceVariable(position, variable);
        if (topVariable.equals(oldVariable)) {
            topVariable = variable;
        }
        for (TreeADDBranch branch : branches) {
            if (branch.getRootVariable() == oldVariable) {
                branch.setRootVariable(variable);
            }
        }
        for (TreeADDBranch branch : ownBranches()) {
            branch.getPotential().replaceVariable(oldVariable, variable);
        }
    }
    
    @Override public void replaceNumericVariable(Variable convertedParentVariable) {
        super.replaceNumericVariable(convertedParentVariable);
        
        if (topVariable.getName().equals(convertedParentVariable.getName())) {
            State[] states = convertedParentVariable.getStates();
            double[] stateValues = new double[states.length];
            for (int i = 0; i < states.length; ++i) {
                stateValues[i] = Double.parseDouble(states[i].getName());
            }
            for (TreeADDBranch branch : branches) {
                List<State> branchStates = new ArrayList<>();
                for (int i = 0; i < stateValues.length; ++i) {
                    if (branch.isInsideInterval(stateValues[i])) {
                        branchStates.add(states[i]);
                    }
                }
                branch.setStates(branchStates);
                branch.setRootVariable(convertedParentVariable);
            }
            topVariable = convertedParentVariable;
        }
        for (TreeADDBranch branch : ownBranches()) {
            branch.getPotential().replaceNumericVariable(convertedParentVariable);
        }
    }
    
    @Override public void scalePotential(double scale) {
        for (TreeADDBranch branch : ownBranches()) {
            branch.getPotential().scalePotential(scale);
        }
    }
    
    /** Each reference of the copy is linked to the branch of the copy that has its label, as in {@link #copy()}. */
    @Override public Potential deepCopy(ProbNet copyNet) {
        TreeADDPotential treeADDPotential = (TreeADDPotential) super.deepCopy(copyNet);
        List<TreeADDBranch> treeADDBranches = new ArrayList<>();
        for (TreeADDBranch branch : this.branches) {
            treeADDBranches.add(branch.deepCopy(copyNet));
        }
        
        treeADDPotential.setBranches(treeADDBranches);
        treeADDPotential.updateReferences(treeADDPotential.getLabeledBranches());
        
        treeADDPotential.indent = this.indent;
        treeADDPotential.indentLevel = this.indentLevel;
        
        if (this.topVariable != null) {
            treeADDPotential.topVariable = findVariableToCopy(copyNet, this.topVariable, "the TreeADDPotential over "
                    + this.variables);
        }
        
        return treeADDPotential;
    }
    
    // Attributes used in toString()
    private static final String DEFAULT_INDENT_STRING = "";
    protected static int indentIncrement = 4;
    private String indent = DEFAULT_INDENT_STRING;
    private int indentLevel;
    
    // Methods used in toString()
    public void setIndentLevel(int indentLevel) {
        this.indentLevel = indentLevel;
        indent = "";
        for (int i = 0; i < indentLevel; i++) {
            indent = indent + " ";
        }
    }
    
    // Methods for toString()
    public String toString() {
        String out = indent + this.getClass().getSimpleName() + " - topVariable: " + topVariable.getName();
        // Print variables
        if (variables != null) {
            int numVariables = variables.size();
            int i = 0;
            if (numVariables > 0) {
                out += " - Variables (" + variables.stream()
                                                   .map(Variable::getName)
                                                   .collect(Collectors.joining(", ")) + ")";
            } else {
                out += " - No variables";
            }
        }
        if (branches != null && !branches.isEmpty()) {
            out += "\n";
            for (TreeADDBranch branch : branches) {
                out += branch;
            }
        } else {
            out += " - No branches.)\n";
        }
        return out;
    }
    
    /**
     * Expands the tree to a {@link TablePotential} and reorders its variables.
     * The tree structure is not preserved, but the probability semantics are correct.
     * When the tree cannot be expanded, returns a copy of the tree with its variables in their original order.
     */
    @Override
    public Potential reorder(List<Variable> newOrderOfVariables) {
        try {
            return getCPT().reorder(newOrderOfVariables);
        } catch (NonProjectablePotentialException e) {
            return copy();
        }
    }

    /**
     * Reorders the states of the given variable throughout the tree, preserving
     * the tree structure.
     * <ul>
     *   <li>If the variable is the {@link #topVariable}, the branches are
     *       reordered to match {@code newOrder} and leaf potentials are updated
     *       recursively.</li>
     *   <li>Otherwise the reorder is propagated into each branch's potential.</li>
     * </ul>
     */
    @Override
    public Potential reorder(Variable variable, State[] newOrder) {
        TreeADDPotential reordered = new TreeADDPotential(this); // deep copy
        reordered.reorderItself(variable, newOrder);
        return reordered;
    }
    
    /** Reorders, in this tree and in its subtrees, the branches and the potentials as {@link #reorder} says. */
    private void reorderItself(Variable variable, State[] newOrder) {
        if (variable.equals(topVariable)) {
            // Reorder branches to match the new state ordering
            Map<State, TreeADDBranch> stateToBranch = new HashMap<>();
            for (TreeADDBranch branch : branches) {
                for (State state : branch.getStates()) {
                    stateToBranch.put(state, branch);
                }
            }
            List<TreeADDBranch> newBranches = new ArrayList<>();
            Set<TreeADDBranch> alreadyAdded = new HashSet<>();
            for (State state : newOrder) {
                TreeADDBranch branch = stateToBranch.get(state);
                if (branch != null && alreadyAdded.add(branch)) {
                    newBranches.add(branch);
                }
            }
            branches = newBranches;
        }
        // Propagate into each branch's leaf potential (whether or not this was
        // the top variable, because the same variable may also appear in leaves)
        for (TreeADDBranch branch : ownBranches()) {
            Potential branchPotential = branch.getPotential();
            if (branchPotential instanceof TreeADDPotential subtree) {
                subtree.reorderItself(variable, newOrder);
            } else if (branchPotential.getVariables().contains(variable)) {
                branch.setPotential(branchPotential.reorder(variable, newOrder));
            }
        }
    }
    
}
