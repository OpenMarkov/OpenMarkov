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
import org.openmarkov.core.model.network.potential.DESSimulablePotential;
import org.openmarkov.core.model.network.potential.DeltaPotential;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.StrategyTree;
import org.openmarkov.core.model.network.potential.StrategicTablePotential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UncertainTablePotential;
import org.openmarkov.core.model.network.potential.UniformPotential;
import org.openmarkov.core.model.network.potential.operation.AuxiliaryOperations;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.core.model.network.potential.plugin.PotentialUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Random;
import java.util.Map;
import java.util.SequencedMap;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * A TreeADDPotential is a potential defined by the question at its root: a variable and its branches, each of which
 * ends in a potential, in a subtree or in a reference to another branch. The variables and the role of the potential
 * are those of the whole tree; its subtrees have none of their own.
 * It implies several advantages instead of using tables when the potential has a substructure that repeats
 * information several times.
 *
 * @author myebra
 */
public class TreeADDPotential extends Potential implements DESSimulablePotential {

    /** The question at the root of the tree */
    private TreeADDQuestion root;

    /**
     * Creates a tree whose branches cover all the states, or the whole interval, of {@code topVariable}; see
     * {@link #TreeADDPotential(List, Variable, State[], PartitionedInterval, PotentialRole)}.
     */
    public TreeADDPotential(List<Variable> variables, Variable topVariable, PotentialRole role) {
        this(variables, topVariable, topVariable.getStates(), topVariable.getPartitionedInterval(), role);
    }

    /**
     * Creates a tree with {@code topVariable} at the root. If the top variable has states, the tree gets one branch for
     * each of {@code branchingStates}, in reverse order; if it is numeric, a single branch that covers
     * {@code interval}. Each branch ends in a {@link #newLeaf()}.
     *
     * @param variables the conditioned variable followed by its parents
     */
    public TreeADDPotential(List<Variable> variables, Variable topVariable, State[] branchingStates,
                            PartitionedInterval interval, PotentialRole role) {
        super(variables, role);
        this.root = new TreeADDQuestion(topVariable);
        VariableType variableType = topVariable.getVariableType();
        if (variableType == VariableType.FINITE_STATES || variableType == VariableType.DISCRETIZED|| variableType==VariableType.EVENT) {
            for (int i = branchingStates.length - 1; i >= 0; i--) {
                root.addBranch(new TreeADDBranch(new ArrayList<>(List.of(branchingStates[i])), newLeaf()));
            }
        }
        if (variableType == VariableType.NUMERIC) {
            Threshold minimum = new Threshold(interval.getMin(), !interval.isLeftClosed());
            Threshold maximum = new Threshold(interval.getMax(), interval.isRightClosed());
            root.addBranch(new TreeADDBranch(minimum, maximum, newLeaf()));
        }
    }

    /** A new leaf for a branch of this tree, over its first variable: see {@link #newLeaf(List)}. */
    public Potential newLeaf() {
        return newLeaf(List.of(variables.getFirst()));
    }

    /**
     * A new leaf for a branch of this tree over {@code variables}, the first of which is the variable of the tree: for
     * an event, the fixed time of a new event; for a utility, whose role is unspecified, every value is 0; otherwise it
     * is a uniform table.
     */
    public Potential newLeaf(List<Variable> variables) {
        if (variables.getFirst().getVariableType() == VariableType.EVENT) {
            return new DeltaPotential(variables, role, PotentialUtils.TIME_TO_A_NEW_EVENT);
        }
        return role == PotentialRole.UNSPECIFIED ? new ExactDistrPotential(variables, role)
                : new TablePotential(variables, role);
    }

    /** Creates a tree whose top variable is the second of {@code variables}, that is, the first parent. */
    public TreeADDPotential(List<Variable> variables, PotentialRole role) {
        this(variables, variables.get(1), role);
    }

    /**
     * Constructor for the parser. Each branch that references a label is linked to the branch of the tree that has
     * that label.
     */
    public TreeADDPotential(List<Variable> variables, Variable topVariable, PotentialRole role,
                            List<TreeADDBranch> branches) {
        super(variables, role);
        this.role = role;
        this.root = new TreeADDQuestion(topVariable, branches);
        updateReferences(getLabeledBranches());
    }

    /**
     * Creates a copy of {@code treeADD} with copies of its branches and of what they end in; each reference is linked
     * to the branch of the copy that has its label. The variables are shared.
     */
    public TreeADDPotential(TreeADDPotential treeADD) {
        super(treeADD);
        this.root = treeADD.root.copy();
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

    /** Returns the question at the root of this tree. */
    public TreeADDQuestion getRoot() {
        return root;
    }

    protected int getNumBranches() {
        return root.getBranches().size();
    }

    /**
     * Returns the number of leaves of this tree: a branch that ends in a subtree adds the leaves of that subtree, any
     * other branch adds one, and a tree without branches counts as one leaf.
     */
    protected int getNumLeaves() {
        return root.getNumLeaves();
    }

    /**
     * @return whether this tree has at least one branch
     */
    public boolean hasAnySubIntervention() {
        return !root.getBranches().isEmpty();
    }

    public void addBranch(TreeADDBranch branch) {
        root.addBranch(branch);
    }

    /** Returns the branches of the question at the root of this tree. */
    public List<TreeADDBranch> getBranches() {
        return root.getBranches();
    }

    public void setBranches(List<TreeADDBranch> branches) {
        root.setBranches(branches);
    }

    public void setBranchAtIndex(int index, TreeADDBranch treeBranch) {
        root.getBranches().set(index, treeBranch);
    }

    public Variable getRootVariable() {
        return root.getVariable();
    }

    public void setRootVariable(Variable variable) {
        root.setVariable(variable);
    }

    /** Returns a copy of this tree with {@code variable} added to its variables; this tree is not changed. */
    @Override public Potential addVariable(Variable variable) {
        TreeADDPotential tree = (TreeADDPotential) copy();
        tree.variables.add(variable);
        return tree;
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

    /**
     * A copy of this tree once {@code variable}, one of its parents, has gained or lost states: a new state takes the
     * branch of its first old state and a removed one leaves its branch, as {@link TreeADDQuestion#takeTheNewStatesOf}
     * says. Returns null if it cannot.
     *
     * @param oldStateOf the old index of each state of {@code variable}, or -1 for a new one
     */
    public TreeADDPotential withBranchesForTheNewStatesOf(Variable variable, int oldNumStates, int[] oldStateOf) {
        TreeADDPotential tree = new TreeADDPotential(this);
        if (!tree.root.takeTheNewStatesOf(variable, oldNumStates, oldStateOf)) {
            return null;
        }
        boolean referencesWithoutLabel = true;
        while (referencesWithoutLabel) {
            referencesWithoutLabel = tree.copyThePotentialOfReferencesWithoutLabel();
        }
        return tree;
    }

    /**
     * A copy of this tree without the parent {@code variable}: each question for it gives way to what its branch for the
     * first state, or for the lowest values of a numeric variable, ends in, and each potential at the end of a branch
     * loses it as its {@link Potential#removeVariable} says. If the root asked for it and that branch ends in a
     * potential, the root asks for the next parent and its only branch ends in that potential. Returns null when there
     * is no such branch or no parent left.
     */
    public TreeADDPotential withoutTheParent(Variable variable) {
        TreeADDPotential tree = (TreeADDPotential) copy();
        tree.variables.remove(tree.variables.lastIndexOf(variable));
        do {
            while (tree.root.getVariable().equals(variable)) {
                TreeADDBranch kept = tree.root.branchOfTheFirstState();
                if (kept == null || kept.getSubtree() == null && kept.getLeaf() == null) {
                    return null;
                }
                if (kept.getSubtree() == null) {
                    return tree.withARootThatDoesNotAsk(kept.getLeaf(), variable);
                }
                tree.root = kept.isReference() ? kept.getSubtree().copyWithoutLabels() : kept.getSubtree();
            }
            if (!tree.root.stopAskingFor(variable)) {
                return null;
            }
        } while (tree.copyThePotentialOfReferencesWithoutLabel());
        return tree;
    }

    /**
     * This tree with a root that asks for its first parent and has a single branch, ending in {@code leaf} without
     * {@code removed}; null if it has no parent.
     */
    private TreeADDPotential withARootThatDoesNotAsk(Potential leaf, Variable removed) {
        if (variables.size() < 2) {
            return null;
        }
        Potential end = leaf.getVariables().contains(removed) ? leaf.removeVariable(removed) : leaf.copy();
        Variable parent = variables.get(1);
        root = new TreeADDQuestion(parent);
        if (parent.getVariableType() == VariableType.NUMERIC) {
            PartitionedInterval interval = parent.getPartitionedInterval();
            root.addBranch(new TreeADDBranch(new Threshold(interval.getMin(), !interval.isLeftClosed()),
                                             new Threshold(interval.getMax(), interval.isRightClosed()), end));
        } else {
            root.addBranch(new TreeADDBranch(new ArrayList<>(List.of(parent.getStates())), end));
        }
        return this;
    }

    @Override
    public @NotNull TablePotential tableProject(EvidenceCase evidenceCase, InferenceOptions inferenceOptions, List<TablePotential> projectedPotentials) throws NonProjectablePotentialException {
        return project(root, evidenceCase, inferenceOptions, projectedPotentials);
    }

    /** Projects {@code question}, the root of this tree or one of its subtrees, as {@link #tableProject} says. */
    private TablePotential project(TreeADDQuestion question, EvidenceCase evidenceCase,
                                   InferenceOptions inferenceOptions, List<TablePotential> projectedPotentials)
            throws NonProjectablePotentialException {
        Variable topVariable = question.getVariable();
        if (topVariable.getVariableType() != VariableType.NUMERIC) {
            SequencedMap<TreeADDBranch, TablePotential> potentialsToBlend = new LinkedHashMap<>();
            for (TreeADDBranch branch : question.getBranches()) {
                potentialsToBlend.put(branch, projectTheEndOf(branch, evidenceCase, inferenceOptions,
                                                              projectedPotentials));
            }
            return blendPotentials(topVariable, potentialsToBlend, evidenceCase);
        }
        // if there is no evidence for the numerical topVariable it is not
        // possible to project the tree
        if (evidenceCase == null || evidenceCase.getFinding(topVariable) == null) {
            throw new NonProjectablePotentialException.MissingEvidenceInVariable(this, topVariable);
        }
        double topVariableValue = evidenceCase.getFinding(topVariable).getNumericalValue();
        List<TreeADDBranch> numericalBranches = question.getBranches();
        for (TreeADDBranch numericalBranch : numericalBranches) {
            double minLimit = numericalBranch.getLowerBound().getLimit();
            double maxlimit = numericalBranch.getUpperBound().getLimit();
            if (minLimit <= topVariableValue && topVariableValue <= maxlimit) {
                if (minLimit == topVariableValue) {
                    if (!numericalBranch.getLowerBound().belongsToLeft()) {
                        return projectTheEndOf(numericalBranch, evidenceCase, inferenceOptions, new ArrayList<>());
                    }
                } else if (maxlimit == topVariableValue) {
                    if (numericalBranch.getUpperBound().belongsToLeft()) {
                        return projectTheEndOf(numericalBranch, evidenceCase, inferenceOptions, new ArrayList<>());
                    }
                } else { // minLimit < topVariableValue < maxLimit
                    return projectTheEndOf(numericalBranch, evidenceCase, inferenceOptions, new ArrayList<>());
                }
            }
        }
        // if it reached this point. That means finding was not within the numerical variable domain.
        throw new NonProjectablePotentialException.TopVariableNotInDomain(this, numericalBranches);
    }

    /** Projects what {@code branch} ends in: its subtree, or its potential. */
    private TablePotential projectTheEndOf(TreeADDBranch branch, EvidenceCase evidenceCase,
                                           InferenceOptions inferenceOptions,
                                           List<TablePotential> projectedPotentials)
            throws NonProjectablePotentialException {
        TreeADDQuestion subtree = branch.getSubtree();
        return subtree != null ? project(subtree, evidenceCase, inferenceOptions, projectedPotentials)
                : branch.getLeaf().tableProject(evidenceCase, inferenceOptions, projectedPotentials);
    }

    /** Always throws {@link NotSupportedOperationException}. */
    @Override
    public Potential project(EvidenceCase evidenceCase) {
        throw new NotSupportedOperationException();
    }

    /**
     * Removes from the tree the questions whose variable is named {@code variableName}, ignoring case: a branch that
     * ends in one takes what the first branch of that question ends in, and when the root has that name, the first
     * subtree of its branches takes the place of the root. What the other branches of a removed question end in is
     * lost, so the variable should have a single branch.
     */
    public void pruneAndGraftNode(String variableName) {
        root.pruneAndGraft(variableName);
    }

    @Override public void shift(ProbNet probNet, int timeDifference) {
        super.shift(probNet, timeDifference);
        root.shift(probNet, timeDifference);
    }

    /** Compares, besides what {@link Potential} compares, the root question: its variable and its branches in order. */
    @Override public boolean equals(Object other) {
        if (!super.equals(other)) {
            return false;
        }
        return root.equals(((TreeADDPotential) other).root);
    }

    @Override public Potential copy() {
        return new TreeADDPotential(this);
    }

    /** Whether the potential at the end of some branch, at any depth, is uncertain. */
    @Override public boolean isUncertain() {
        return root.isUncertain();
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
        return sampleConditionedVariable(root, randomNumbers, parents);
    }

    /** Samples the first variable with the leaf that the states of {@code sampledParents} reach. */
    @Override
    public int sampleConditionedVariable(Random randomGenerator, Map<Variable, Integer> sampledParents) {
        return leafReachedBy(sampledParents).sampleConditionedVariable(randomGenerator, sampledParents);
    }

    /** The probability of the configuration {@code sampledStateIndexes} in the leaf that it reaches. */
    @Override
    public double getProbability(HashMap<Variable, Integer> sampledStateIndexes) throws NonProjectablePotentialException {
        return leafReachedBy(sampledStateIndexes).getProbability(sampledStateIndexes);
    }

    /** The leaf that the states of {@code stateIndexes}, which must give one to each variable asked for, reach. */
    private Potential leafReachedBy(Map<Variable, Integer> stateIndexes) {
        TreeADDQuestion question = root;
        while (true) {
            Variable asked = question.getVariable();
            State state = asked.getStates()[stateIndexes.get(asked)];
            TreeADDBranch branch = question.getBranches().stream()
                    .filter(candidate -> candidate.getBranchStates().contains(state)).findFirst().orElseThrow();
            if (branch.getSubtree() == null) {
                return branch.getLeaf();
            }
            question = branch.getSubtree();
        }
    }

    /** Samples the first variable with {@code question}, as {@link #sampleConditionedVariable(double[], EvidenceCase)} says. */
    private static double sampleConditionedVariable(TreeADDQuestion question, double[] randomNumbers,
                                                    EvidenceCase parents) throws OpenMarkovException {
        Variable topVariable = question.getVariable();
        //It may be several states in a branch
        double branchValue=0;
        // TTE is the variableValue of events
        // A numeric variable can be split into intervals each of one is a branch of the tree
        if (topVariable.getVariableType()!=VariableType.EVENT)
            branchValue = parents.getFinding(topVariable).getNumericalValue();
        double result=0;

        for (TreeADDBranch branch: question.getBranches()) {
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

                TreeADDQuestion subtree = branch.getSubtree();
                result = subtree != null ? sampleConditionedVariable(subtree, randomNumbers, parents)
                        : ((DESSimulablePotential) branch.getLeaf()).sampleConditionedVariable(randomNumbers, parents);
                return result;
            }

        }
        return result;
    }

    @Override
    public void resetSimulation(){
        resetSimulation(root);
    }

    private static void resetSimulation(TreeADDQuestion question) {
        for (TreeADDBranch branch : question.getBranches()) {
            if (branch.getSubtree() != null) {
                resetSimulation(branch.getSubtree());
            } else {
                ((DESSimulablePotential) branch.getLeaf()).resetSimulation();
            }
        }
    }


    @Override
    public int numRandomNumbersNeeded(){
        return numRandomNumbersNeeded(root);
    }

    private static int numRandomNumbersNeeded(TreeADDQuestion question) {
        int max = 1;
        for (TreeADDBranch branch : question.getBranches()) {
            int needed = branch.getSubtree() != null ? numRandomNumbersNeeded(branch.getSubtree())
                    : ((DESSimulablePotential) branch.getLeaf()).numRandomNumbersNeeded();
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
        sampledTree.root.sampleLeaves(randomGenerator);
        return sampledTree;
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

    /**
     * Gives each branch on {@code variable} the state of {@code newStates} at the position that each of its states has
     * in {@code oldStates}.
     */
    public void replaceTheStatesOf(Variable variable, State[] oldStates, State[] newStates) {
        root.replaceTheStatesOf(variable, List.of(oldStates), newStates);
    }

    /** @return what is wrong with the shape of this tree, the problems that make it unusable first */
    public List<TreeProblem> problems() {
        return TreeProblems.of(this);
    }

    /**
     * @return the trees of {@code potential}: itself if it is a tree, those of a tree with events, or the one of a tree
     * with excluded events
     */
    public static List<TreeADDPotential> treesIn(Potential potential) {
        return switch (potential) {
            case TreeADDPotential tree -> List.of(tree);
            case TreeWithEventsPotential treeWithEvents -> new ArrayList<>(treeWithEvents.getTrees().values());
            case TreeWithExcludedEventsPotential treeWithExcludedEvents ->
                    Stream.ofNullable(treeWithExcludedEvents.getNoEventTree()).toList();
            case null, default -> List.of();
        };
    }

    /** Returns the potentials in which the branches of this tree end, at any depth. */
    public List<Potential> getLeaves() {
        List<Potential> leaves = new ArrayList<>();
        addLeaves(root, leaves);
        return leaves;
    }

    private static void addLeaves(TreeADDQuestion question, List<Potential> leaves) {
        for (TreeADDBranch branch : question.getBranches()) {
            if (branch.getSubtree() != null) {
                addLeaves(branch.getSubtree(), leaves);
            } else if (branch.getLeaf() != null) {
                leaves.add(branch.getLeaf());
            }
        }
    }

    /** Returns the branches of this tree, at any depth, that have a label, keyed by that label. */
    public Map<String, TreeADDBranch> getLabeledBranches() {
        Map<String, TreeADDBranch> labeledBranches = new HashMap<>();
        root.collectLabeledBranches(labeledBranches);
        return labeledBranches;
    }

    /**
     * Links each branch of this tree, at any depth, that references a label of {@code labeledBranches} to the branch
     * with that label.
     */
    public void updateReferences(Map<String, TreeADDBranch> labeledBranches) {
        if (!labeledBranches.isEmpty()) {
            root.linkReferences(labeledBranches);
        }
    }

    /** @return a copy of {@code potential} to be put at the end of a branch of this tree */
    public Potential copyForThisTree(Potential potential) {
        return potential.copy();
    }

    /**
     * @return a copy of {@code subtree} to be put at the end of a branch of this tree, without the labels that branches
     * of this tree have, so that each label names a single branch
     */
    public TreeADDQuestion copyForThisTree(TreeADDQuestion subtree) {
        Set<String> labelsOfThisTree = getLabeledBranches().keySet();
        TreeADDQuestion copy = subtree.copy();
        copy.removeLabels(labelsOfThisTree);
        return copy;
    }

    /**
     * Makes {@code target} end in a copy, for this tree, of what {@code source} ends in; when {@code target} is a
     * reference, it stops being one.
     */
    public void copyTheEndOf(TreeADDBranch source, TreeADDBranch target) {
        TreeADDQuestion subtree = source.getSubtree();
        if (subtree != null) {
            target.setSubtree(copyForThisTree(subtree));
        } else {
            target.setLeaf(copyForThisTree(source.getLeaf()));
        }
    }

    /**
     * Gives each branch that references a label no branch of this tree has its own copy of the potential it used.
     *
     * @return whether some branch was given a copy
     */
    public boolean copyThePotentialOfReferencesWithoutLabel() {
        return copyThePotentialOfReferencesWithoutLabel(Set.of());
    }

    /**
     * As {@link #copyThePotentialOfReferencesWithoutLabel()}, but a reference to one of {@code labelsAround}, labels of
     * a larger tree that this one is a subtree of, stays a reference.
     */
    public boolean copyThePotentialOfReferencesWithoutLabel(Set<String> labelsAround) {
        List<TreeADDBranch> referencesWithoutLabel = getReferencesWithoutLabel().stream()
                .filter(reference -> !labelsAround.contains(reference.getReference())).toList();
        for (TreeADDBranch reference : referencesWithoutLabel) {
            copyTheEndOf(reference, reference);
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
        List<TreeADDBranch> referencesWithoutLabel = new ArrayList<>();
        root.collectReferencesWithoutLabel(getLabeledBranches().keySet(), referencesWithoutLabel);
        return referencesWithoutLabel;
    }

    @Override public Collection<Finding> getInducedFindings(EvidenceCase evidenceCase) {
        return inducedFindings(root, evidenceCase);
    }

    /** The findings that {@code evidenceCase} induces through {@code question} and what its branches end in. */
    private static List<Finding> inducedFindings(TreeADDQuestion question, EvidenceCase evidenceCase) {
        Variable topVariable = question.getVariable();
        List<Finding> newFindings = new ArrayList<>();
        for (TreeADDBranch branch : question.getBranches()) {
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
                    TreeADDQuestion subtree = branch.getSubtree();
                    newFindings.addAll(subtree != null ? inducedFindings(subtree, evidenceCase)
                                               : branch.getLeaf().getInducedFindings(evidenceCase));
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
        root.replaceVariable(oldVariable, variable);
    }

    @Override public void replaceNumericVariable(Variable convertedParentVariable) {
        super.replaceNumericVariable(convertedParentVariable);
        root.replaceNumericVariable(convertedParentVariable);
    }

    @Override public void scalePotential(double scale) {
        root.scale(scale);
    }

    /** Each reference of the copy is linked to the branch of the copy that has its label, as in {@link #copy()}. */
    @Override public Potential deepCopy(ProbNet copyNet) {
        TreeADDPotential treeADDPotential = (TreeADDPotential) super.deepCopy(copyNet);
        treeADDPotential.root = root.deepCopy(copyNet);
        treeADDPotential.updateReferences(treeADDPotential.getLabeledBranches());
        return treeADDPotential;
    }

    /** The class, the variables and the questions of this tree, one branch a line. */
    public String toString() {
        return getClass().getSimpleName() + " - Variables ("
                + variables.stream().map(Variable::getName).collect(Collectors.joining(", ")) + ") - "
                + root;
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
     *   <li>When a question asks for the variable, its branches are reordered to match {@code newOrder}.</li>
     *   <li>The potentials at the end of the branches that have the variable are reordered too.</li>
     * </ul>
     */
    @Override
    public Potential reorder(Variable variable, State[] newOrder) {
        TreeADDPotential reordered = new TreeADDPotential(this); // deep copy
        reordered.root.reorder(variable, newOrder);
        return reordered;
    }

}
