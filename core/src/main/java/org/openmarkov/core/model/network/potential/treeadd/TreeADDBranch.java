
/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.potential.treeadd;

import org.openmarkov.core.localize.ClassLocalizable;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.Potential;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * A branch of a question of a tree. If the variable asked for is numeric, a branch is defined by two thresholds: a
 * minimum and a maximum; otherwise, by its states. A branch ends in one of three things, its {@link BranchEnd}: a
 * potential that is not a tree, which is a leaf; a subtree, which is another {@link TreeADDQuestion}; or, when it is a
 * reference, what the labeled branch it references ends in.
 *
 * @author myebra
 */
public class TreeADDBranch implements ClassLocalizable {
    /** What this branch ends in; null while it ends in nothing */
    private BranchEnd end;

    /**
     * If the variable asked for has states (finite states, discretized or event), each branch has one or more of them.
     */
    private List<State> states;

    /** If the variable asked for is numeric, each branch covers the interval between these two thresholds. */
    private Threshold lowerBound;
    private Threshold upperBound;

    /**
     * If the top variable is continuous, there is an interval and this variable is true.
     */
    private boolean intervalBranch;

    /**
     * If the top variable is discrete, the branch is associated to one or more states and this variable is true.
     */
    private boolean statesBranch;

    /** The label that other branches of the tree reference this one by, or null */
    private String label;

    /** A branch for {@code branchStates} that does not end in anything yet. */
    private TreeADDBranch(List<State> branchStates) {
        this.states = branchStates;
        this.statesBranch = true;
    }

    /** A branch for the interval between the two thresholds that does not end in anything yet. */
    private TreeADDBranch(Threshold lowerBound, Threshold upperBound) {
        this.lowerBound = lowerBound;
        this.upperBound = upperBound;
        this.intervalBranch = true;
    }

    /**
     * A branch for {@code branchStates} that ends in {@code potential}, which must not be a tree.
     *
     * @param branchStates states of the variable asked for that lead to this branch
     */
    public TreeADDBranch(List<State> branchStates, Potential potential) {
        this(branchStates);
        setLeaf(potential);
    }

    /** A branch for {@code branchStates} that ends in {@code subtree}. */
    public TreeADDBranch(List<State> branchStates, TreeADDQuestion subtree) {
        this(branchStates);
        setSubtree(subtree);
    }

    /**
     * A branch for {@code branchStates} that references the branch labeled {@code reference}.
     */
    public TreeADDBranch(List<State> branchStates, String reference) {
        this(branchStates);
        this.end = new BranchEnd.Reference(reference, null);
    }

    /** A branch for an interval of a numeric variable that ends in {@code potential}, which must not be a tree. */
    public TreeADDBranch(Threshold lowerBound, Threshold upperBound, Potential potential) {
        this(lowerBound, upperBound);
        setLeaf(potential);
    }

    /** A branch for an interval of a numeric variable that ends in {@code subtree}. */
    public TreeADDBranch(Threshold lowerBound, Threshold upperBound, TreeADDQuestion subtree) {
        this(lowerBound, upperBound);
        setSubtree(subtree);
    }

    /** A branch for an interval of a numeric variable that references the branch labeled {@code reference}. */
    public TreeADDBranch(Threshold lowerBound, Threshold upperBound, String reference) {
        this(lowerBound, upperBound);
        this.end = new BranchEnd.Reference(reference, null);
    }

    /**
     * Returns a copy of this branch of a question on {@code variable}, with its own list of states or its own
     * thresholds, as that variable has states or is numeric, its label, and a copy of what it ends in; a reference
     * keeps the branch it references until the tree links it again.
     */
    public TreeADDBranch copy(Variable variable) {
        VariableType type = variable.getVariableType();
        boolean byStates = type == VariableType.FINITE_STATES || type == VariableType.DISCRETIZED
                || type == VariableType.EVENT;
        if (!byStates && type != VariableType.NUMERIC) {
            return null;
        }
        TreeADDBranch branch = byStates ? new TreeADDBranch(new ArrayList<>(states))
                : new TreeADDBranch(new Threshold(lowerBound), new Threshold(upperBound));
        branch.label = label;
        branch.end = switch (end) {
            case BranchEnd.Leaf(Potential potential) -> new BranchEnd.Leaf(potential.copy());
            case BranchEnd.Subtree(TreeADDQuestion subtree) -> new BranchEnd.Subtree(subtree.copy());
            case BranchEnd.Reference reference -> reference;
            case null -> null;
        };
        return branch;
    }

    public List<State> getStates() {
        return states;
    }

    public void setStates(List<State> states) {
        this.states = states;
    }

    /** Makes the states of this branch those of {@code variable} with their names. */
    public void convertStatesTo(Variable variable) {
        if (variable != null && states != null) {
            states = variable.ownStates(states);
        }
    }

    /**
     * Returns the variables of the tree that can still be added to the potential of this leaf: those that the tree
     * can ask for, except the variable its question asks for and those the potential already has.
     *
     * @param treeVariables the variables of the tree this branch hangs from
     * @param askedVariable the variable that the question of this branch asks for
     */
    public List<Variable> getAddableVariables(List<Variable> treeVariables, Variable askedVariable) {
        Potential leaf = getLeaf();
        Variable conditionedVariable = leaf.getConditionedVariable();
        List<Variable> addableVariables = TreeADDPotential.variablesToAskFor(treeVariables, conditionedVariable);
        // Those the leaf already has, each once
        TreeADDPotential.variablesToAskFor(leaf.getVariables(), conditionedVariable).forEach(addableVariables::remove);
        if (leaf instanceof ExactDistrPotential) {
            addableVariables.remove(leaf.getVariable(0));
        }
        addableVariables.remove(askedVariable);
        return addableVariables;
    }

    public List<State> getBranchStates() {
        return this.states;
    }

    /** Returns what this branch ends in, or null if it ends in nothing. */
    public BranchEnd getEnd() {
        return end;
    }

    /** Returns whether this branch ends in a potential or a subtree of its own. */
    public boolean hasAnEnd() {
        return end instanceof BranchEnd.Leaf || end instanceof BranchEnd.Subtree;
    }

    /**
     * Returns the branch whose end this branch uses: this branch or, when it is a reference, the branch that the chain
     * of references ends at.
     */
    public TreeADDBranch getBranchWithTheEnd() {
        return end instanceof BranchEnd.Reference(String _, TreeADDBranch branch) && branch != null
               ? branch.getBranchWithTheEnd() : this;
    }

    /**
     * Returns the potential this branch ends in or, when it is a reference, the one of the branch it references; null
     * when it ends in a subtree.
     */
    public Potential getLeaf() {
        return getBranchWithTheEnd().end instanceof BranchEnd.Leaf(Potential potential) ? potential : null;
    }

    /**
     * Makes this branch end in {@code potential}, which must not be a tree, or in nothing if it is null; the subtree
     * or the reference it ended in is dropped.
     */
    public void setLeaf(Potential potential) {
        end = potential == null ? null : new BranchEnd.Leaf(potential);
    }

    /**
     * Returns the subtree this branch ends in or, when it is a reference, the one of the branch it references; null
     * when it ends in a potential.
     */
    public TreeADDQuestion getSubtree() {
        return getBranchWithTheEnd().end instanceof BranchEnd.Subtree(TreeADDQuestion subtree) ? subtree : null;
    }

    /**
     * Makes this branch end in {@code subtree}, or in nothing if it is null; the potential or the reference it ended in
     * is dropped.
     */
    public void setSubtree(TreeADDQuestion subtree) {
        end = subtree == null ? null : new BranchEnd.Subtree(subtree);
    }

    /** Makes this branch end in what {@code other} ends in, the same object, not a copy. */
    void takeTheEndOf(TreeADDBranch other) {
        if (other.getSubtree() != null) {
            setSubtree(other.getSubtree());
        } else {
            setLeaf(other.getLeaf());
        }
    }

    /**
     * Makes this branch end in what {@code other} ends in: the same object or, when {@code other} is a reference, a copy
     * without labels.
     */
    void takeTheEndOrACopyOf(TreeADDBranch other) {
        if (!other.isReference()) {
            takeTheEndOf(other);
        } else if (other.getSubtree() != null) {
            setSubtree(other.getSubtree().copyWithoutLabels());
        } else {
            setLeaf(other.getLeaf().copy());
        }
    }

    public Threshold getLowerBound() {
        return lowerBound;
    }

    public void setLowerBound(Threshold lowerBound) {
        this.lowerBound = lowerBound;
    }

    public Threshold getUpperBound() {
        return upperBound;
    }

    public void setUpperBound(Threshold upperBound) {
        this.upperBound = upperBound;
    }

    /** Checks whether {@code numericValue} lies in the interval of this branch; a {@code null} bound sets no limit. */
    public boolean isInsideInterval(double numericValue) {
        return (lowerBound == null || lowerBound.isBelow(numericValue)) && (
                upperBound == null || upperBound.isAbove(numericValue)
        );
    }

    public String getLabel() {
        return this.label;
    }

    /** Gives this branch {@code label} without the blanks at its ends; a blank label, or null, removes it. */
    public void setLabel(String label) {
        this.label = label == null || label.isBlank() ? null : label.strip();
    }

    public boolean isLabeled() {
        return this.label != null;
    }

    /** Returns the label this branch references, or null if it is not a reference. */
    public String getReference() {
        return end instanceof BranchEnd.Reference(String reference, TreeADDBranch _) ? reference : null;
    }

    public boolean isReference() {
        return end instanceof BranchEnd.Reference;
    }

    /** The states or the interval of this branch and, below it with {@code indent}, what it ends in. */
    String toString(String indent) {
        String out = states != null ? states.stream().map(State::getName).collect(Collectors.joining(", ")) : "";
        if (lowerBound != null && upperBound != null) {
            out += "(" + lowerBound + ", " + upperBound + ")";
        }
        if (label != null) {
            out += " {" + label + "}";
        }
        return switch (end) {
            case BranchEnd.Reference reference -> out + " -> " + reference;
            case BranchEnd.Subtree(TreeADDQuestion subtree) -> out + " -> " + subtree.toString(indent);
            case BranchEnd.Leaf(Potential potential) -> out + " -> " + potential.getVariables().stream()
                    .map(Variable::getName)
                    .collect(Collectors.joining(", ", potential.getClass().getSimpleName() + "(", ")"));
            case null -> out;
        };
    }

    @Override public String toString() {
        return toString("    ");
    }

    /**
     * Makes this branch a reference to {@code treeADDBranch}, whose label it takes; what it ended in is dropped.
     *
     * @throws IllegalArgumentException if this branch cannot reference {@code treeADDBranch}; see {@link #canReference}
     */
    public void setReferencedBranch(TreeADDBranch treeADDBranch) {
        if (!canReference(treeADDBranch)) {
            throw new IllegalArgumentException("The branch labeled " + treeADDBranch.getLabel()
                                                       + " leads back to the branch that would reference it");
        }
        end = new BranchEnd.Reference(treeADDBranch.getLabel(), treeADDBranch);
    }

    /**
     * @return whether this branch can reference {@code labeledBranch}: following what {@code labeledBranch} ends in,
     * through its subtrees and references, does not lead back to this branch
     */
    public boolean canReference(TreeADDBranch labeledBranch) {
        return !leadsTo(labeledBranch, this, Collections.newSetFromMap(new IdentityHashMap<>()));
    }

    private static boolean leadsTo(TreeADDBranch from, TreeADDBranch to, Set<TreeADDBranch> visited) {
        if (from == to) {
            return true;
        }
        if (!visited.add(from)) {
            return false;
        }
        return switch (from.end) {
            case BranchEnd.Reference(String _, TreeADDBranch referenced) ->
                    referenced != null && leadsTo(referenced, to, visited);
            case BranchEnd.Subtree(TreeADDQuestion subtree) ->
                    subtree.getBranches().stream().anyMatch(branch -> leadsTo(branch, to, visited));
            case null, default -> false;
        };
    }

    public boolean isIntervalBranch() {
        return intervalBranch;
    }

    public boolean isStatesBranch() {
        return statesBranch;
    }

    /**
     * Returns a copy of this branch of a question that, in {@code copyNet}, asks for {@code newVariable}: its states are
     * those of that variable, and what it ends in is over the variables of {@code copyNet} that have the names of its
     * variables. A reference is linked again by the tree.
     */
    public TreeADDBranch deepCopy(ProbNet copyNet, Variable newVariable) {
        TreeADDBranch branch = new TreeADDBranch(states == null ? null : newVariable.ownStates(states));
        branch.intervalBranch = this.intervalBranch;
        branch.statesBranch = this.statesBranch;
        branch.label = this.label;
        if (this.lowerBound != null) {
            branch.lowerBound = new Threshold(this.lowerBound);
        }
        if (this.upperBound != null) {
            branch.upperBound = new Threshold(this.upperBound);
        }
        branch.end = switch (end) {
            case BranchEnd.Leaf(Potential potential) -> new BranchEnd.Leaf(potential.deepCopy(copyNet));
            case BranchEnd.Subtree(TreeADDQuestion subtree) -> new BranchEnd.Subtree(subtree.deepCopy(copyNet));
            case BranchEnd.Reference(String reference, TreeADDBranch _) -> new BranchEnd.Reference(reference, null);
            case null -> null;
        };
        return branch;
    }
}
