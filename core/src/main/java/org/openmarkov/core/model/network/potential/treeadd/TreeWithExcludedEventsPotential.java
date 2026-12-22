/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.potential.treeadd;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.core.inference.InferenceOptions;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.DESSimulablePotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UniformPotential;
import org.openmarkov.core.model.network.type.DESNetworkType;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

/**
 * Potential which consists on a TreeADDPotential over the conditioned variable and its parents that are not events:
 * the sampled value only depends on those parents, and the parents that are events are ignored.
 *
 * @author cmyago
 * @version 1
 */
public class TreeWithExcludedEventsPotential extends Potential implements DESSimulablePotential {
    
    // Attributes
    /**
     * List of parent Variable with VariableType.EVENT
     */
    private List<Variable> events;
    
    /**
     * List of parent Variable with isn't VariableType.EVENT
     */
    private List<Variable> noEvents;
    
    /**
     * TreeADDPotential without events
     */
    private TreeADDPotential noEventTree;
    
    
    /**
     * Creates a new TreeWithExcludedEventsPotential whose tree has the first parent that is not an event at its root.
     *
     * @param variables the conditioned variable followed by its parents
     */
    public TreeWithExcludedEventsPotential(List<Variable> variables, PotentialRole role) {
        super(variables, role);
        events = variables.subList(1, variables.size())
                          .stream()
                          .filter(variable -> variable.getVariableType() == VariableType.EVENT)
                          .collect(Collectors.toList());
        noEvents = variables.subList(1, variables.size())
                            .stream()
                            .filter(variable -> variable.getVariableType() != VariableType.EVENT)
                            .collect(Collectors.toList());
        List<Variable> eventTreeVariables = new ArrayList<>();
        eventTreeVariables.add(getConditionedVariable());
        eventTreeVariables.addAll(noEvents);
        noEventTree = new TreeADDPotential(eventTreeVariables, role);
    }
    
    /**
     * Creates a new TreeWithExcludedEventsPotential copying treeWithExcludedEvents, with a copy of its tree
     *
     * @param treeWithExcludedEvents TreeWithExcludedEventsPotential to be copied
     */
    public TreeWithExcludedEventsPotential(TreeWithExcludedEventsPotential treeWithExcludedEvents) {
        this(treeWithExcludedEvents.getVariables(), treeWithExcludedEvents.role);
        noEventTree = (TreeADDPotential) treeWithExcludedEvents.getNoEventTree().copy();
        copyAttributesFrom(treeWithExcludedEvents);
    }
    
    /**
     * Returns if an instance of a certain Potential type makes sense given the
     * variables and the potential role: in a network of events, with a parent that is an event and one that is not
     */
    public static boolean validate(Node node, List<Variable> variables, PotentialRole role) {
        if (!(node.getProbNet().getNetworkType() instanceof DESNetworkType)) return false;

//		boolean validate =(variables.get(0).getVariableType() ==VariableType.EVENT) && variables.subList(1,variables.size()).stream().anyMatch(variable -> variable.getVariableType() ==VariableType.EVENT);
        List<Variable> parents = variables.subList(1, variables.size());
        return parents.stream().anyMatch(variable -> variable.getVariableType() == VariableType.EVENT)
               && parents.stream().anyMatch(variable -> variable.getVariableType() != VariableType.EVENT);
    }
    
    
    /**
     * Returns the parent variables with VariableType.EVENT
     */
    public List<Variable> getEvents() {
        return events;
    }
    
    /** Samples the conditioned variable with the tree, after removing from {@code parents} the findings of the events. */
    @Override
    public double sampleConditionedVariable(double[] randomNumbers, EvidenceCase parents) throws OpenMarkovException {
        List<Variable> eventVariables = parents.getVariables()
                                               .stream()
                                               .filter(variable -> variable.getVariableType() == VariableType.EVENT)
                                               .toList();
        //treewithoutevents can be used with chance nodes and, therefore some of the configurations may not have events (see inEurHeart=
//		if ( eventVariables.size()!=1) throw new RuntimeException("TreeWithEventsPotential#sampleConditionedVariable: There must be exactly one event in parents configuration");
        for (Variable event : eventVariables) {
            parents.removeFinding(event);
        }
        return noEventTree.sampleConditionedVariable(randomNumbers, parents);
    }
    
    @Override
    public void resetSimulation() {
        noEventTree.resetSimulation();
    }
    
    @Override
    public int numRandomNumbersNeeded() {
        return noEventTree.numRandomNumbersNeeded();
    }
    
    @Override public Potential copy() {
        return new TreeWithExcludedEventsPotential(this);
    }

    /** {@inheritDoc} The tree is sampled. */
    @Override public Potential sample(Random randomGenerator) {
        TreeWithExcludedEventsPotential sampled = new TreeWithExcludedEventsPotential(this);
        sampled.noEventTree = (TreeADDPotential) noEventTree.sample(randomGenerator);
        return sampled;
    }

    /** {@inheritDoc} The tree is kept: it does not ask for the new parent. */
    @Override public Potential addVariable(Variable variable) {
        if (variables.contains(variable)) {
            return super.addVariable(variable);
        }
        List<Variable> newVariables = new ArrayList<>(variables);
        newVariables.add(variable);
        TreeWithExcludedEventsPotential result = new TreeWithExcludedEventsPotential(newVariables, role);
        result.noEventTree = (TreeADDPotential) (variable.getVariableType() == VariableType.EVENT
                                                 ? noEventTree.copy() : noEventTree.addVariable(variable));
        result.copyAttributesFrom(this);
        return result;
    }

    /**
     * {@inheritDoc} The tree is kept, without the parent and with the branch of its first state. Without a parent that
     * is an event and one that is not, or if the tree has no branch for that state, the relation is uniform.
     */
    @Override public Potential removeVariable(Variable variable) {
        int parent = variables.lastIndexOf(variable);
        if (parent < 1) {
            return super.removeVariable(variable);
        }
        List<Variable> newVariables = new ArrayList<>(variables);
        newVariables.remove(parent);
        List<Variable> parents = newVariables.subList(1, newVariables.size());
        TreeADDPotential tree = variable.getVariableType() == VariableType.EVENT
                                ? (TreeADDPotential) noEventTree.copy() : noEventTree.withoutTheParent(variable);
        if (tree == null || parents.stream().allMatch(other -> other.getVariableType() == VariableType.EVENT)
            || parents.stream().noneMatch(other -> other.getVariableType() == VariableType.EVENT)) {
            Potential uniform = new UniformPotential(newVariables, role);
            uniform.copyAttributesFrom(this);
            return uniform;
        }
        TreeWithExcludedEventsPotential result = new TreeWithExcludedEventsPotential(newVariables, role);
        result.noEventTree = tree;
        result.copyAttributesFrom(this);
        return result;
    }
    
    
    @Override public boolean isUncertain() {
        //TODO
        return false;
    }
    
    /** {@inheritDoc} The lists of parents and the tree follow. */
    @Override public void replaceVariable(int position, Variable variable) {
        Variable oldVariable = variables.get(position);
        super.replaceVariable(position, variable);
        events.replaceAll(event -> event == oldVariable ? variable : event);
        noEvents.replaceAll(noEvent -> noEvent == oldVariable ? variable : noEvent);
        noEventTree.replaceVariable(oldVariable, variable);
    }
    
    /**
     * Always throws {@link NonProjectablePotentialException}: this potential cannot be converted to a table.
     */
    @Override
    public @NotNull TablePotential tableProject(EvidenceCase evidenceCase, InferenceOptions inferenceOptions, List<TablePotential> alreadyProjectedPotentials) throws NonProjectablePotentialException {
        throw new NonProjectablePotentialException.PotentialCannotBeConvertedToATable(this);
    }
    
    /**
     * Always throws {@link NonProjectablePotentialException}: this potential cannot be converted to a table.
     */
    @Override public Potential project(EvidenceCase evidenceCase) throws NonProjectablePotentialException {
        throw new NonProjectablePotentialException.PotentialCannotBeConvertedToATable(this);
    }
    
    @Override public void replaceNumericVariable(Variable convertedParentVariable) {
        //TODO
    }
    
    @Override public void scalePotential(double scale) {
        //TODO
        
    }
    
    /**
     * {@inheritDoc} The tree used when no event happens is copied too. The copy refers to the variables of
     * {@code copyNet}.
     */
    @Override public Potential deepCopy(ProbNet copyNet) {
        TreeWithExcludedEventsPotential copy = new TreeWithExcludedEventsPotential(variablesIn(copyNet), role);
        copy.noEventTree = (TreeADDPotential) noEventTree.deepCopy(copyNet);
        copy.copyAttributesFrom(this);
        return copy;
    }

    /** The variables of this relation, taken from {@code copyNet}. */
    private List<Variable> variablesIn(ProbNet copyNet) {
        List<Variable> copied = new ArrayList<>();
        for (Variable variable : variables) {
            copied.add(findVariableToCopy(copyNet, variable, this.toString()));
        }
        return copied;
    }
    
    /** Returns {@code null}: reordering is not implemented for this potential. */
    @Override
    public Potential reorder(List<Variable> newOrderOfVariables) {
        return null;
    }
    
    /** {@inheritDoc} A new state of a parent takes the branch of its first state. */
    @Override public Potential withTheNewStatesOf(Variable variable, int oldNumStates, int[] oldStateOf) {
        TreeADDPotential tree = noEventTree.withBranchesForTheNewStatesOf(variable, oldNumStates, oldStateOf);
        if (tree == null) {
            return null;
        }
        TreeWithExcludedEventsPotential copy = new TreeWithExcludedEventsPotential(this);
        copy.noEventTree = tree;
        return copy;
    }

    /** A copy whose tree keeps each number with its state of {@code variable}. */
    @Override
    public Potential reorder(Variable variable, State[] newOrder) {
        TreeWithExcludedEventsPotential reordered = new TreeWithExcludedEventsPotential(this);
        reordered.noEventTree = (TreeADDPotential) noEventTree.reorder(variable, newOrder);
        return reordered;
    }
    
    
    /**
     * TreeADDPotential without events
     */
    public TreeADDPotential getNoEventTree() {
        return noEventTree;
    }
    
    public void setNoEventTree(TreeADDPotential noEventTree) {
        this.noEventTree = noEventTree;
    }
}
