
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
import org.openmarkov.core.model.network.potential.StrategyTree;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * A branch of a {@link TreeADDPotential}. If the top variable of the
 * treeADD is numeric a branch is defined by two thresholds: a minimum and a
 * maximum. If the top variable has states (finite-states, discretized or event),
 * each branch is defined by its states. A branch holds its own potential or, when
 * it is a reference, uses the potential of the labeled branch it references. If the
 * branch is a leaf, its potential is any kind of potential except a
 * {@code TreeADDPotential}
 *
 * @author myebra
 */
public class TreeADDBranch implements ClassLocalizable {
    /**
     * The potential of this branch; {@code null} when the branch is a reference to another branch
     */
    private Potential potential = null;
    
    private Variable rootVariable;
    
    /**
     * If the topVariable of the tree is a finite states, a discretized or an event
     * variable, each branch has one or more associated states.
     */
    private List<State> states;
    
    /**
     * If the topVariable of the tree is a continuous variable it is defined in
     * a continuous interval which has two thresholds.
     */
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
    
    /**
     * The variables of the tree this branch belongs to.
     * This attribute is used when building a TreeADD at the GUI.
     * This attribute is not necessary for interventions, whose branches may have {@code null} here.
     */
    private List<Variable> parentVariables;
    
    /**
     * A branch can be labeled, labels are used to reference potential from
     * other branches when that potential has more than one parents
     */
    private String label;
    /**
     * A branch can reference a potential from other branch that has been
     * labeled
     */
    private String reference = null;
    private TreeADDBranch referencedBranch = null;
    
    private String indent = "    ";
    
    /**
     * Constructor for discretized and finite states variables; the branch has no potential yet.
     *
     * @param branchStates    states of the top variable that lead to this branch
     * @param parentVariables the variables of the tree the branch belongs to
     */
    public TreeADDBranch(List<State> branchStates, Variable topVariable, List<Variable> parentVariables) {
        this.states = branchStates;
        this.rootVariable = topVariable;
        this.parentVariables = parentVariables;
        this.potential = null;
        this.statesBranch = true;
        this.intervalBranch = false;
    }
    
    /**
     * Constructor for discretized and finite states variables
     *
     * @param branchStates    states of the top variable that lead to this branch
     * @param parentVariables the variables of the tree the branch belongs to
     */
    public TreeADDBranch(List<State> branchStates, Variable topVariable, Potential potential,
                         List<Variable> parentVariables) {
        this(branchStates, topVariable, parentVariables);
        this.potential = potential;
        this.statesBranch = true;
        this.intervalBranch = false;
    }
    
    /**
     * Constructor for numeric variables
     *
     * @param parentVariables the variables of the tree the branch belongs to
     */
    public TreeADDBranch(Threshold lowerBound, Threshold upperBound, Variable topVariable, Potential potential,
                         List<Variable> parentVariables) {
        this.lowerBound = lowerBound;
        this.upperBound = upperBound;
        this.potential = potential;
        this.rootVariable = topVariable;
        this.parentVariables = parentVariables;
        this.statesBranch = false;
        this.intervalBranch = true;
    }
    
    /**
     * Constructor for discretized and finite states variables with reference
     *
     * @param branchStates    states of the top variable that lead to this branch
     * @param reference       label of the branch whose potential this branch uses
     * @param parentVariables the variables of the tree the branch belongs to
     */
    public TreeADDBranch(List<State> branchStates, Variable topVariable, String reference,
                         List<Variable> parentVariables) {
        this.states = branchStates;
        this.reference = reference;
        this.rootVariable = topVariable;
        this.parentVariables = parentVariables;
        this.statesBranch = true;
        this.intervalBranch = false;
    }
    
    /**
     * Constructor for numeric variables with reference
     *
     * @param reference       label of the branch whose potential this branch uses
     * @param parentVariables the variables of the tree the branch belongs to
     */
    public TreeADDBranch(Threshold lowerBound, Threshold upperBound, Variable topVariable, String reference,
                         List<Variable> parentVariables) {
        this.lowerBound = lowerBound;
        this.upperBound = upperBound;
        this.reference = reference;
        this.rootVariable = topVariable;
        this.parentVariables = parentVariables;
        this.statesBranch = false;
        this.intervalBranch = true;
    }
    
    public void setIndent(String indent) {
        this.indent = indent;
    }
    
    /**
     * Returns a copy of this branch with its own list of states, thresholds and copy of the potential; the variables
     * and the referenced branch are shared with this branch.
     */
    public TreeADDBranch copy() {
        TreeADDBranch branch = null;
        if (potential != null) {
            if (this.rootVariable.getVariableType() == VariableType.FINITE_STATES
                    || this.rootVariable.getVariableType() == VariableType.DISCRETIZED
                    || this.rootVariable.getVariableType() == VariableType.EVENT
            ) {
                branch = new TreeADDBranch(new ArrayList<>(getBranchStates()), this.getRootVariable(),
                                           this.getPotential().copy(), this.getParentVariables());
                
            } else if (this.rootVariable.getVariableType() == VariableType.NUMERIC) {
                branch = new TreeADDBranch(new Threshold(this.getLowerBound()), new Threshold(this.getUpperBound()),
                                           this.getRootVariable(), this.getPotential()
                                                                       .copy(), this.getParentVariables());
            }
            if (label != null) {
                branch.setLabel(label);
            }
        } else if (reference != null) {
            if (this.rootVariable.getVariableType() == VariableType.FINITE_STATES
                    || this.rootVariable.getVariableType() == VariableType.DISCRETIZED
                    || this.rootVariable.getVariableType() == VariableType.EVENT
            ) {
                branch = new TreeADDBranch(new ArrayList<>(getBranchStates()), this.getRootVariable(), this.reference,
                                           this.getParentVariables());
            } else if (this.rootVariable.getVariableType() == VariableType.NUMERIC) {
                branch = new TreeADDBranch(new Threshold(this.getLowerBound()), new Threshold(this.getUpperBound()),
                                           this.getRootVariable(), this.reference, this.getParentVariables());
            }
            if (referencedBranch != null) {
                branch.setReferencedBranch(referencedBranch);
            }
        } else // HACK for interventions
        {
            if (this.rootVariable.getVariableType() == VariableType.FINITE_STATES
                    || this.rootVariable.getVariableType() == VariableType.DISCRETIZED
                    || this.rootVariable.getVariableType() == VariableType.EVENT
            ) {
                branch = new TreeADDBranch(new ArrayList<>(getBranchStates()), this.getRootVariable(), (Potential) null,
                                           this.getParentVariables());

            } else if (this.rootVariable.getVariableType() == VariableType.NUMERIC) {
                branch = new TreeADDBranch(new Threshold(this.getLowerBound()), new Threshold(this.getUpperBound()),
                                           this.getRootVariable(), (Potential) null, this.getParentVariables());
            }
        }
        return branch;
    }
    
    public List<State> getStates() {
        return states;
    }
    
    public void setStates(List<State> states) {
        this.states = states;
    }
    
    /**
     * Returns the variables of the tree that can still be added to the potential of this leaf: those that the tree
     * can ask for, except the root variable of this branch and those the potential already has.
     *
     * @param treeVariables the variables of the tree this branch hangs from
     */
    public List<Variable> getAddableVariables(List<Variable> treeVariables) {
        Variable conditionedVariable = potential.getConditionedVariable();
        List<Variable> addableVariables = TreeADDPotential.variablesToAskFor(treeVariables, conditionedVariable);
        // Those the leaf already has, each once
        TreeADDPotential.variablesToAskFor(potential.getVariables(), conditionedVariable).forEach(addableVariables::remove);
        if (potential instanceof ExactDistrPotential) {
            addableVariables.remove(potential.getVariable(0));
        }
        addableVariables.remove(rootVariable);
        return addableVariables;
    }
    
    public List<State> getBranchStates() {
        return this.states;
    }
    
    public List<Variable> getParentVariables() {
        return this.parentVariables;
    }
    
    public void setParentVariables(List<Variable> parentVariables) {
        this.parentVariables = parentVariables;
    }
    
    public Variable getRootVariable() {
        return this.rootVariable;
    }
    
    /** Makes {@code topVariable} the root of this branch, whose states become the ones of that variable with their names. */
    public void setRootVariable(Variable topVariable) {
        this.rootVariable = topVariable;
        if (topVariable != null && states != null) {
            states = topVariable.ownStates(states);
        }
    }
    
    /** Returns the potential of this branch or, when it is a reference, the one of the branch it references. */
    public Potential getPotential() {
        return (potential != null || referencedBranch == null) ? potential : referencedBranch.getPotential();
    }
    
    public void setPotential(Potential potential) {
        this.potential = potential;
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
    
    public void setLabel(String label) {
        this.label = label;
    }
    
    public boolean isLabeled() {
        return this.label != null;
    }
    
    public String getReference() {
        return this.reference;
    }
    
    public boolean isReference() {
        return this.reference != null;
    }
    
    public void setReference(String reference) {
        this.reference = reference;
    }
    
    /** Gives this branch {@code copy}, a copy of the potential it references, so that it is no longer a reference. */
    public void replaceReferenceWith(Potential copy) {
        potential = copy;
        reference = null;
        referencedBranch = null;
    }
    
    @Override public String toString() {
        String out = rootVariable.getName() + " = ";
        if (states != null) {
            out += states.stream().map(State::getName).collect(Collectors.joining(", "));
        }
        
        if (potential != null) {
            out += " -> ";
        }
        boolean isNullPotential = potential == null;
        boolean isStrategyTree = !isNullPotential && potential.getClass() == StrategyTree.class;
        if (!isNullPotential && !isStrategyTree) {
            List<Variable> potentialVariables = potential.getVariables();
            if (potentialVariables != null && !potentialVariables.isEmpty()) {
                out += " " + potentialVariables.size() + " variables(";
                for (int i = 0; i < potentialVariables.size(); i++) {
                    out += potentialVariables.get(i).getName() + ((i < potentialVariables.size() - 1) ? ", " : "); ");
                }
            }
        }
        if (parentVariables != null && !parentVariables.isEmpty() && !isStrategyTree) {
            //			out.append("\n");
            out += indent + "ParentVariables = " + parentVariables;
        }
        if (lowerBound != null && upperBound != null) {
            //			out.append("\n");
            out += indent + "Interval: (" + lowerBound + ", " + upperBound + ")";
        }
        //out.append("\n");
        if (isStrategyTree) {
            List<TreeADDBranch> branches = ((StrategyTree) potential).getBranches();
            for (TreeADDBranch branch : branches) {
                branch.setIndent(indent + "    ");
                if (branches.size() > 1) {
                    out += " IF ";
                }
                out += branch.toString();
            }
        }
        return out;
    }
    
    /** Makes this branch a reference to {@code treeADDBranch}, whose label it takes; its own potential is dropped. */
    public void setReferencedBranch(TreeADDBranch treeADDBranch) {
        this.reference = treeADDBranch.getLabel();
        this.referencedBranch = treeADDBranch;
        this.potential = null;
    }
    
    public boolean isIntervalBranch() {
        return intervalBranch;
    }
    
    public boolean isStatesBranch() {
        return statesBranch;
    }
    
    /** Puts {@code variable} in place of the parent variable of this branch that has its name. */
    void replaceParentVariableNamedAs(Variable variable) {
        if (parentVariables != null) {
            parentVariables.replaceAll(parent -> parent.getName().equals(variable.getName()) ? variable : parent);
        }
    }
    
    /**
     * Returns a copy of this branch over the variables of {@code copyNet} that have the names of its variables; a
     * referenced branch is copied too.
     */
    public TreeADDBranch deepCopy(ProbNet copyNet) {
        Variable newRootVariable = Potential.findVariableToCopy(copyNet, this.rootVariable, "a branch of a tree");
        List<State> newStates = null;
        if (states != null) {
            newStates = newRootVariable.ownStates(states);
        }

        List<Variable> newParentVariables = new ArrayList<>();
        for (Variable variable : this.parentVariables) {
            newParentVariables.add(Potential.findVariableToCopy(copyNet, variable, "a branch of a tree"));
        }
        
        TreeADDBranch branch = new TreeADDBranch(newStates, newRootVariable, newParentVariables);
        
        branch.indent = this.indent;
        branch.intervalBranch = this.intervalBranch;
        
        if (this.label != null) {
            branch.label = this.label;
        }
        
        if (this.lowerBound != null) {
            branch.lowerBound = new Threshold(this.lowerBound);
        }
        
        if (this.upperBound != null) {
            branch.upperBound = new Threshold(this.upperBound);
        }
        
        if (this.potential != null) {
            branch.potential = this.potential.deepCopy(copyNet);
        }
        
        if (this.reference != null) {
            branch.reference = this.reference;
        }
        
        if (this.referencedBranch != null) {
            branch.referencedBranch = this.referencedBranch.deepCopy(copyNet);
        }
        
        branch.statesBranch = this.statesBranch;
        
        return branch;
    }
}
