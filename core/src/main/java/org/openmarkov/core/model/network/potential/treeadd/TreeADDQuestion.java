/*
 * Copyright (c) CISIAD, UNED, Spain,  2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.potential.treeadd;

import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.Potential;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

/**
 * A question of a tree: the variable asked for and the branches that cover its states or its interval. The root of a
 * {@link TreeADDPotential} and each of its subtrees are questions; the variables and the role are only in the tree.
 *
 * @author Manuel Arias
 */
public class TreeADDQuestion {

    private Variable variable;

    private List<TreeADDBranch> branches;

    public TreeADDQuestion(Variable variable, List<TreeADDBranch> branches) {
        this.variable = variable;
        this.branches = branches;
    }

    public TreeADDQuestion(Variable variable) {
        this(variable, new ArrayList<>());
    }

    public Variable getVariable() {
        return variable;
    }

    /** Makes {@code variable} the one asked for; the branches are not changed. */
    public void setVariable(Variable variable) {
        this.variable = variable;
    }

    public List<TreeADDBranch> getBranches() {
        return branches;
    }

    public void setBranches(List<TreeADDBranch> branches) {
        this.branches = branches;
    }

    public void addBranch(TreeADDBranch branch) {
        branches.add(branch);
    }

    /**
     * Returns the branches of this question that end in something of their own: not the references, which use what
     * their labeled branch ends in. The methods that change the tree go through them, so they change each subtree once.
     */
    private List<TreeADDBranch> ownBranches() {
        return branches.stream().filter(TreeADDBranch::hasAnEnd).toList();
    }

    /**
     * Returns a copy of this question with copies of its branches and of what they end in; a reference keeps the
     * branch it references until the tree links it again.
     */
    public TreeADDQuestion copy() {
        List<TreeADDBranch> copies = new ArrayList<>();
        for (TreeADDBranch branch : branches) {
            copies.add(branch.copy(variable));
        }
        return new TreeADDQuestion(variable, copies);
    }

    /** Returns a copy of this question over the variables of {@code copyNet} that have the names of its variables. */
    public TreeADDQuestion deepCopy(ProbNet copyNet) {
        Variable newVariable = variable == null ? null : Potential.findVariableToCopy(copyNet, variable, () -> "a tree");
        List<TreeADDBranch> copies = new ArrayList<>();
        for (TreeADDBranch branch : branches) {
            copies.add(branch.deepCopy(copyNet, newVariable));
        }
        return new TreeADDQuestion(newVariable, copies);
    }

    /** The number of leaves under this question: a reference counts the leaves of what it references. */
    int getNumLeaves() {
        int numLeaves = 0;
        for (TreeADDBranch branch : branches) {
            TreeADDQuestion subtree = branch.getSubtree();
            numLeaves += subtree != null ? subtree.getNumLeaves() : 1;
        }
        return (numLeaves == 0) ? 1 : numLeaves;
    }

    /** Whether the potential at the end of some branch, at any depth, is uncertain. */
    boolean isUncertain() {
        for (TreeADDBranch branch : branches) {
            TreeADDQuestion subtree = branch.getSubtree();
            if (subtree != null ? subtree.isUncertain() : branch.getLeaf().isUncertain()) {
                return true;
            }
        }
        return false;
    }

    /** Replaces the potential at the end of each branch, at any depth, with a sample of it. */
    void sampleLeaves(Random randomGenerator) {
        for (TreeADDBranch branch : ownBranches()) {
            if (branch.getSubtree() != null) {
                branch.getSubtree().sampleLeaves(randomGenerator);
            } else {
                branch.setLeaf(branch.getLeaf().sample(randomGenerator));
            }
        }
    }

    /** Multiplies by {@code scale} the potential at the end of each branch, at any depth. */
    void scale(double scale) {
        for (TreeADDBranch branch : ownBranches()) {
            if (branch.getSubtree() != null) {
                branch.getSubtree().scale(scale);
            } else {
                branch.getLeaf().scalePotential(scale);
            }
        }
    }

    /**
     * Shifts in time the variable asked for, when it is temporal, and the potentials at the end of the branches, at
     * any depth; the states of each branch become those of the shifted variable.
     */
    void shift(ProbNet probNet, int timeDifference) {
        if (variable.isTemporal()) {
            variable = probNet.getShiftedVariable(variable, timeDifference);
        }
        for (TreeADDBranch branch : branches) {
            branch.convertStatesTo(variable);
        }
        for (TreeADDBranch branch : ownBranches()) {
            if (branch.getSubtree() != null) {
                branch.getSubtree().shift(probNet, timeDifference);
            } else {
                branch.getLeaf().shift(probNet, timeDifference);
            }
        }
    }

    /**
     * Puts {@code newVariable} in the place of {@code oldVariable} in this question, whose branches then take the
     * states of {@code newVariable}, and in what each branch ends in, at any depth.
     */
    void replaceVariable(Variable oldVariable, Variable newVariable) {
        if (variable.equals(oldVariable)) {
            variable = newVariable;
            for (TreeADDBranch branch : branches) {
                branch.convertStatesTo(newVariable);
            }
        }
        for (TreeADDBranch branch : ownBranches()) {
            if (branch.getSubtree() != null) {
                branch.getSubtree().replaceVariable(oldVariable, newVariable);
            } else {
                branch.getLeaf().replaceVariable(oldVariable, newVariable);
            }
        }
    }

    /**
     * When this question asks for the numeric variable that {@code convertedParentVariable} replaces, which has its
     * name, asks for the latter instead, and each branch takes the states whose values fall in its interval; the same
     * is done, at any depth, in what each branch ends in.
     */
    void replaceNumericVariable(Variable convertedParentVariable) {
        if (variable.getName().equals(convertedParentVariable.getName())) {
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
            }
            variable = convertedParentVariable;
        }
        for (TreeADDBranch branch : ownBranches()) {
            if (branch.getSubtree() != null) {
                branch.getSubtree().replaceNumericVariable(convertedParentVariable);
            } else {
                branch.getLeaf().replaceNumericVariable(convertedParentVariable);
            }
        }
    }

    /**
     * Orders the states of {@code variable} as {@code newOrder}: when this question asks for it, its branches follow
     * that order; the potentials at the end of the branches that have that variable are reordered, at any depth.
     */
    void reorder(Variable variable, State[] newOrder) {
        if (variable.equals(this.variable)) {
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
        for (TreeADDBranch branch : ownBranches()) {
            if (branch.getSubtree() != null) {
                branch.getSubtree().reorder(variable, newOrder);
            } else if (branch.getLeaf().getVariables().contains(variable)) {
                branch.setLeaf(branch.getLeaf().reorder(variable, newOrder));
            }
        }
    }

    /**
     * Removes the questions whose variable is named {@code variableName}, ignoring case: a branch that ends in one
     * takes what the first branch of that question ends in, and when this question has that name, the first subtree
     * of its branches takes its place. What the other branches of a removed question end in is lost.
     */
    void pruneAndGraft(String variableName) {
        if (variable.getName().equalsIgnoreCase(variableName)) {
            TreeADDQuestion graftCandidate = null;
            for (TreeADDBranch branch : ownBranches()) {
                if (branch.getSubtree() != null) {
                    graftCandidate = branch.getSubtree();
                    break;
                }
            }
            if (graftCandidate != null) {
                variable = graftCandidate.variable;
                branches = graftCandidate.branches;
            }
        }
        for (TreeADDBranch branch : ownBranches()) {
            TreeADDQuestion child = branch.getSubtree();
            if (child != null) {
                if (child.variable.getName().equalsIgnoreCase(variableName) && !child.branches.isEmpty()) {
                    branch.takeTheEndOf(child.branches.getFirst());
                }
                child.pruneAndGraft(variableName);
            }
        }
    }

    /**
     * The branch kept when this question stops asking for its variable: the one that holds its first state or, for a
     * numeric variable, the one of its lowest values; null if there is none.
     */
    TreeADDBranch branchOfTheFirstState() {
        if (variable.getVariableType() == VariableType.NUMERIC) {
            return branches.stream().filter(TreeADDBranch::isIntervalBranch)
                           .min(Comparator.comparingDouble(branch -> branch.getLowerBound().getLimit())).orElse(null);
        }
        String firstState = variable.getStates()[0].getName();
        return branches.stream()
                       .filter(branch -> branch.getStates() != null && branch.getStates().stream()
                               .anyMatch(state -> state.getName().equals(firstState)))
                       .findFirst().orElse(null);
    }

    /**
     * Gives the states of {@code variable} their branches from this question down: a new state, -1 in
     * {@code oldStateOf}, joins the branch of the first old state, and a state that the variable no longer has leaves
     * its branch, which goes when it has no state left; a potential at the end of a branch that has {@code variable}
     * takes them as its {@link Potential#withTheNewStatesOf} says. Returns false if it cannot.
     */
    boolean takeTheNewStatesOf(Variable variable, int oldNumStates, int[] oldStateOf) {
        for (TreeADDBranch branch : ownBranches()) {
            if (branch.getSubtree() != null) {
                if (!branch.getSubtree().takeTheNewStatesOf(variable, oldNumStates, oldStateOf)) {
                    return false;
                }
            } else if (branch.getLeaf().getVariables().contains(variable)) {
                Potential leaf = branch.getLeaf().withTheNewStatesOf(variable, oldNumStates, oldStateOf);
                if (leaf == null) {
                    return false;
                }
                branch.setLeaf(leaf);
            }
        }
        return !variable.equals(this.variable) || giveTheBranchesTheNewStates(oldStateOf);
    }

    /**
     * Puts each new state of the variable asked for in the branch of its first old state and takes out of its branch
     * each state that it no longer has; returns false if a branch is an interval or none has the first old state.
     */
    private boolean giveTheBranchesTheNewStates(int[] oldStateOf) {
        if (branches.stream().anyMatch(branch -> branch.getStates() == null)) {
            return false;
        }
        List<State> states = List.of(variable.getStates());
        branches.forEach(branch -> branch.getStates().retainAll(states));
        branches.removeIf(branch -> branch.getStates().isEmpty());
        List<State> newStates = new ArrayList<>();
        State firstOldState = null;
        for (int state = 0; state < oldStateOf.length; state++) {
            if (oldStateOf[state] < 0) {
                newStates.add(states.get(state));
            } else if (oldStateOf[state] == 0) {
                firstOldState = states.get(state);
            }
        }
        if (newStates.isEmpty()) {
            return true;
        }
        State first = firstOldState;
        TreeADDBranch branchOfTheFirstState = branches.stream().filter(branch -> branch.getStates().contains(first))
                                                      .findFirst().orElse(null);
        if (branchOfTheFirstState == null) {
            return false;
        }
        branchOfTheFirstState.getStates().addAll(newStates);
        return true;
    }

    /**
     * Gives each branch on {@code variable}, from this question down, the state of {@code newStates} at the position
     * that each of its states has in {@code oldStates}. A subtree that several branches share is changed once.
     */
    void replaceTheStatesOf(Variable variable, List<State> oldStates, State[] newStates) {
        for (TreeADDBranch branch : branches) {
            if (this.variable.equals(variable) && branch.getStates() != null) {
                branch.setStates(new ArrayList<>(branch.getStates().stream().map(
                        state -> oldStates.contains(state) ? newStates[oldStates.indexOf(state)] : state).toList()));
            }
            if (branch.hasAnEnd() && branch.getSubtree() != null) {
                branch.getSubtree().replaceTheStatesOf(variable, oldStates, newStates);
            }
        }
    }

    /**
     * Stops asking for {@code variable} below this question, at any depth: a branch whose subtree asks for it ends in
     * what the branch of that subtree for its first state ends in, and the potential at the end of a branch loses it as
     * its {@link Potential#removeVariable} says.
     *
     * @return false if a question for {@code variable} has no branch for its first state
     */
    boolean stopAskingFor(Variable variable) {
        for (TreeADDBranch branch : ownBranches()) {
            TreeADDQuestion subtree = branch.getSubtree();
            while (subtree != null && subtree.variable.equals(variable)) {
                TreeADDBranch kept = subtree.branchOfTheFirstState();
                if (kept == null || kept.getSubtree() == null && kept.getLeaf() == null) {
                    return false;
                }
                branch.takeTheEndOrACopyOf(kept);
                subtree = branch.getSubtree();
            }
            if (subtree != null) {
                if (!subtree.stopAskingFor(variable)) {
                    return false;
                }
            } else if (branch.getLeaf().getVariables().contains(variable)) {
                branch.setLeaf(branch.getLeaf().removeVariable(variable));
            }
        }
        return true;
    }

    /** A copy of this question whose branches, at any depth, have no label. */
    TreeADDQuestion copyWithoutLabels() {
        TreeADDQuestion copy = copy();
        Map<String, TreeADDBranch> labeledBranches = new HashMap<>();
        copy.collectLabeledBranches(labeledBranches);
        copy.removeLabels(labeledBranches.keySet());
        return copy;
    }

    /** Puts in {@code labeledBranches} the branches of this question, at any depth, that have a label. */
    void collectLabeledBranches(Map<String, TreeADDBranch> labeledBranches) {
        for (TreeADDBranch branch : branches) {
            if (branch.getLabel() != null) {
                labeledBranches.put(branch.getLabel(), branch);
            }
            if (branch.getEnd() instanceof BranchEnd.Subtree(TreeADDQuestion subtree)) {
                subtree.collectLabeledBranches(labeledBranches);
            }
        }
    }

    /**
     * Links each branch, at any depth, that references a label of {@code labeledBranches} to the branch with it, unless
     * that branch leads back to it.
     */
    void linkReferences(Map<String, TreeADDBranch> labeledBranches) {
        for (TreeADDBranch branch : branches) {
            switch (branch.getEnd()) {
                case BranchEnd.Reference(String label, TreeADDBranch _)
                        when labeledBranches.containsKey(label) && branch.canReference(labeledBranches.get(label)) ->
                        branch.setReferencedBranch(labeledBranches.get(label));
                case BranchEnd.Subtree(TreeADDQuestion subtree) -> subtree.linkReferences(labeledBranches);
                case null, default -> { }
            }
        }
    }

    /** Puts in {@code references} the branches, at any depth, that reference a label not in {@code labels}. */
    void collectReferencesWithoutLabel(Set<String> labels, List<TreeADDBranch> references) {
        for (TreeADDBranch branch : branches) {
            switch (branch.getEnd()) {
                case BranchEnd.Reference(String label, TreeADDBranch _) when !labels.contains(label) ->
                        references.add(branch);
                case BranchEnd.Subtree(TreeADDQuestion subtree) ->
                        subtree.collectReferencesWithoutLabel(labels, references);
                case null, default -> { }
            }
        }
    }

    /** Removes from the branches of this question, at any depth, the labels in {@code labels}. */
    void removeLabels(Set<String> labels) {
        for (TreeADDBranch branch : branches) {
            if (labels.contains(branch.getLabel())) {
                branch.setLabel(null);
            }
            if (branch.getEnd() instanceof BranchEnd.Subtree(TreeADDQuestion subtree)) {
                subtree.removeLabels(labels);
            }
        }
    }

    /** Two questions are equal when they ask for the same variable and their branches are equal in order. */
    @Override public boolean equals(Object other) {
        if (!(other instanceof TreeADDQuestion question)) {
            return false;
        }
        if (variable != question.variable || branches.size() != question.branches.size()) {
            return false;
        }
        for (int i = 0; i < branches.size(); i++) {
            if (!sameBranch(branches.get(i), question.branches.get(i))) {
                return false;
            }
        }
        return true;
    }

    /** Two branches say the same when they cover the same states or interval and end in the same thing. */
    private static boolean sameBranch(TreeADDBranch one, TreeADDBranch other) {
        return Objects.equals(one.getStates(), other.getStates())
                && Objects.equals(one.getLowerBound(), other.getLowerBound())
                && Objects.equals(one.getUpperBound(), other.getUpperBound())
                && Objects.equals(one.getLeaf(), other.getLeaf())
                && Objects.equals(one.getSubtree(), other.getSubtree());
    }

    @Override public int hashCode() {
        return Objects.hash(variable, branches.size());
    }

    /** The variable asked for and, below it with {@code indent}, its branches. */
    String toString(String indent) {
        StringBuilder out = new StringBuilder(variable == null ? "?" : variable.getName());
        for (TreeADDBranch branch : branches) {
            out.append('\n').append(indent).append(branch.toString(indent + "    "));
        }
        return out.toString();
    }

    @Override public String toString() {
        return toString("    ");
    }
}
