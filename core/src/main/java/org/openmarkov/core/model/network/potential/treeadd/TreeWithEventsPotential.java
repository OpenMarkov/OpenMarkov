/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.potential.treeadd;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.core.exception.ThereMustBeJustOneEventInConfiguration;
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
import java.util.HashMap;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

/**
 * Potential which consists on a set of TreeADDPotentials. There is one TreeADDPotential for each parent Variable of VariableType EVENT.
 * The variables of each TreeADDPotential are the conditioned variable, the Event Variable (which is the root Variable) and the
 * parents whose type is not Event.
 */
public class TreeWithEventsPotential extends Potential implements DESSimulablePotential {
    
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
     * Map mapping each Event Variable with its TreeADDPotential
     */
    protected HashMap<Variable, TreeADDPotential> trees;
    
    
    /**
     * Creates a new TreeWithEventsPotential with one tree for each parent of type event.
     *
     * @param variables the conditioned variable followed by its parents
     */
    public TreeWithEventsPotential(List<Variable> variables, PotentialRole role) {
        super(variables, role);
        events = variables.subList(1, variables.size())
                          .stream()
                          .filter(variable -> variable.getVariableType() == VariableType.EVENT)
                          .collect(Collectors.toList());
        noEvents = variables.subList(1, variables.size())
                            .stream()
                            .filter(variable -> variable.getVariableType() != VariableType.EVENT)
                            .collect(Collectors.toList());
        trees = new HashMap<>();
        for (Variable event : events) {
            List<Variable> eventTreeVariables = new ArrayList<>();
            eventTreeVariables.add(getConditionedVariable());
            eventTreeVariables.add(event);
            eventTreeVariables.addAll(noEvents);
            trees.put(event, new TreeADDPotential(eventTreeVariables, event, role));
        }
    }
    
    /**
     * Creates a new TreeWithEventsPotential copying treeWithEvents, with a copy of the tree of each event
     *
     * @param treeWithEvents TreeWithEventsPotential to be copied
     */
    public TreeWithEventsPotential(TreeWithEventsPotential treeWithEvents) {
        this(treeWithEvents.getVariables(), treeWithEvents.role);
        HashMap<Variable, TreeADDPotential> treesToCopy = treeWithEvents.getTrees();
        trees.clear();
        for (Variable event : treeWithEvents.getEvents()) {
            trees.put(event, (TreeADDPotential) treesToCopy.get(event).copy());
        }
        copyAttributesFrom(treeWithEvents);
    }
    
    /**
     * Checks whether this kind of potential can be used for {@code node}: the network must be a network of events
     * ({@link DESNetworkType}) and at least one parent must be an event.
     */
    public static boolean validate(Node node, List<Variable> variables, PotentialRole role) {
        // FIXME Provisional
        if (!(node.getProbNet().getNetworkType() instanceof DESNetworkType)) return false;
        boolean validate = variables.subList(1, variables.size())
                                    .stream()
                                    .anyMatch(variable -> variable.getVariableType() == VariableType.EVENT);
        return validate;
        
    }
    
    
    /**
     * Returns the HashMap which maps the Event variables with its TreeADDPotential
     *
     * @return the HashMap which maps the Event variables with its TreeADDPotential
     */
    public HashMap<Variable, TreeADDPotential> getTrees() {
        return trees;
    }
    
    /**
     * Sets trees as the HashMap of this TreeWithEventsPotential
     *
     * @param trees HashMap to be set to this TreeWithEventsPotential
     */
    public void setTrees(HashMap<Variable, TreeADDPotential> trees) {
        this.trees = trees;
    }
    
    
    /**
     * Returns the TreeADDPotential associated to eventVariable
     *
     * @param eventVariable Variable with VariableType.EVENT
     *
     * @return the TreeADDPotential associated to eventVariable
     *
     * @throws IncompatibleEvidenceException.VariableMustBeEvent exception thrown when eventVariable has not VariableType.EVENT. TODO Exception type may not be correct
     */
    public TreeADDPotential getTree(Variable eventVariable) throws IncompatibleEvidenceException.VariableMustBeEvent {
        if (eventVariable.getVariableType() != VariableType.EVENT) {
            throw new IncompatibleEvidenceException.VariableMustBeEvent(eventVariable);
        }
        ;
        return trees.get(eventVariable);
    }
    
    
    /**
     * Sets tree associated to eventVariable in this TreeWithEventsPotential
     *
     * @param eventVariable Variable with VariableType.EVENT
     *
     * @throws IncompatibleEvidenceException.VariableMustBeEvent exception thrown when eventVariable has not VariableType.EVENT. TODO Exception type may not be correct
     */
    public void setTree(Variable eventVariable, TreeADDPotential tree) throws IncompatibleEvidenceException.VariableMustBeEvent {
        if (eventVariable.getVariableType() != VariableType.EVENT) {
            throw new IncompatibleEvidenceException.VariableMustBeEvent(eventVariable);
        }
        ;
        trees.put(eventVariable, tree);
    }
    
    
    /**
     * Returns the parent variables with VariableType.EVENT
     */
    public List<Variable> getEvents() {
        return events;
    }
    
    /**
     * Samples the conditioned variable with the tree of the only event that has a finding in {@code parents}; throws
     * {@link ThereMustBeJustOneEventInConfiguration} when there is no such event or more than one.
     */
    @Override
    public double sampleConditionedVariable(double[] randomNumbers, EvidenceCase parents) throws OpenMarkovException {
        List<Variable> eventVariables = parents.getVariables()
                                               .stream()
                                               .filter(variable -> variable.getVariableType() == VariableType.EVENT)
                                               .toList();
        if (eventVariables.size() != 1) {
            throw new ThereMustBeJustOneEventInConfiguration(this, eventVariables.size());
        }
        //
        //It is supposed the tree has a different potential for each event, so this method return a sampled value when an event has happened
        //the event is not part of the branch potential
        return getTree(eventVariables.getFirst()).sampleConditionedVariable(randomNumbers, parents);
    }
    
    @Override
    public void resetSimulation() {
        
        trees.values().forEach(DESSimulablePotential::resetSimulation);
    }
    
    
    @Override public Potential copy() {
        return new TreeWithEventsPotential(this);
    }

    /** {@inheritDoc} The tree of each event is sampled. */
    @Override public Potential sample(Random randomGenerator) {
        TreeWithEventsPotential sampled = new TreeWithEventsPotential(this);
        for (Variable event : events) {
            sampled.trees.put(event, (TreeADDPotential) trees.get(event).sample(randomGenerator));
        }
        return sampled;
    }

    /**
     * {@inheritDoc} The trees are kept: a parent that is not an event joins every tree, which does not ask for it, and
     * a new event gets a copy of the tree of the first event.
     */
    @Override public Potential addVariable(Variable variable) {
        if (variables.contains(variable)) {
            return super.addVariable(variable);
        }
        List<Variable> newVariables = new ArrayList<>(variables);
        newVariables.add(variable);
        TreeWithEventsPotential result = new TreeWithEventsPotential(newVariables, role);
        boolean isAnEvent = variable.getVariableType() == VariableType.EVENT;
        for (Variable event : events) {
            TreeADDPotential tree = trees.get(event);
            result.trees.put(event, (TreeADDPotential) (isAnEvent ? tree.copy() : tree.addVariable(variable)));
        }
        if (isAnEvent && !events.isEmpty()) {
            TreeADDPotential tree = (TreeADDPotential) trees.get(events.getFirst()).copy();
            tree.replaceVariable(events.getFirst(), variable);
            result.trees.put(variable, tree);
        }
        result.copyAttributesFrom(this);
        return result;
    }

    /**
     * {@inheritDoc} The trees of the other events are kept, each without the parent and with the branch of its first
     * state. Without event parents, or if a tree has no branch for that state, the relation is uniform.
     */
    @Override public Potential removeVariable(Variable variable) {
        int parent = variables.lastIndexOf(variable);
        if (parent < 1) {
            return super.removeVariable(variable);
        }
        List<Variable> newVariables = new ArrayList<>(variables);
        newVariables.remove(parent);
        TreeWithEventsPotential result = new TreeWithEventsPotential(newVariables, role);
        for (Variable event : result.events) {
            TreeADDPotential tree = variable.getVariableType() == VariableType.EVENT
                                    ? (TreeADDPotential) trees.get(event).copy()
                                    : trees.get(event).withoutTheParent(variable);
            if (tree == null) {
                return uniform(newVariables);
            }
            result.trees.put(event, tree);
        }
        if (result.events.isEmpty()) {
            return uniform(newVariables);
        }
        result.copyAttributesFrom(this);
        return result;
    }

    /** A uniform relation on {@code newVariables}, with the comment, the criterion and the properties of this one. */
    private Potential uniform(List<Variable> newVariables) {
        Potential uniform = new UniformPotential(newVariables, role);
        uniform.copyAttributesFrom(this);
        return uniform;
    }
    
    
    @Override public boolean isUncertain() {
        //TODO
        return false;
    }
    
    /** {@inheritDoc} The lists of parents and every tree follow, and so does the key of the tree of a replaced event. */
    @Override public void replaceVariable(int position, Variable variable) {
        Variable oldVariable = variables.get(position);
        super.replaceVariable(position, variable);
        events.replaceAll(event -> event == oldVariable ? variable : event);
        noEvents.replaceAll(noEvent -> noEvent == oldVariable ? variable : noEvent);
        TreeADDPotential treeOfTheReplacedEvent = trees.remove(oldVariable);
        if (treeOfTheReplacedEvent != null) {
            trees.put(variable, treeOfTheReplacedEvent);
        }
        for (TreeADDPotential tree : trees.values()) {
            tree.replaceVariable(oldVariable, variable);
        }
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
     * {@inheritDoc} The tree of each event is copied too. The copy refers to the variables of {@code copyNet}.
     */
    @Override public Potential deepCopy(ProbNet copyNet) {
        TreeWithEventsPotential copy = new TreeWithEventsPotential(variablesIn(copyNet), role);
        for (Variable event : events) {
            copy.trees.put(findVariableToCopy(copyNet, event, () -> "the tree of " + event + " in " + this),
                           (TreeADDPotential) trees.get(event).deepCopy(copyNet));
        }
        copy.copyAttributesFrom(this);
        return copy;
    }

    /** The variables of this relation, taken from {@code copyNet}. */
    private List<Variable> variablesIn(ProbNet copyNet) {
        List<Variable> copied = new ArrayList<>();
        for (Variable variable : variables) {
            copied.add(findVariableToCopy(copyNet, variable, this::toString));
        }
        return copied;
    }
    
    /** Returns {@code null}: reordering is not implemented for this potential. */
    @Override
    public Potential reorder(List<Variable> newOrderOfVariables) {
        return null;
    }
    
    /** {@inheritDoc} In the tree of each event, a new state of a parent takes the branch of its first state. */
    @Override public Potential withTheNewStatesOf(Variable variable, int oldNumStates, int[] oldStateOf) {
        TreeWithEventsPotential copy = new TreeWithEventsPotential(this);
        for (Variable event : getEvents()) {
            TreeADDPotential tree = trees.get(event).withBranchesForTheNewStatesOf(variable, oldNumStates, oldStateOf);
            if (tree == null) {
                return null;
            }
            copy.trees.put(event, tree);
        }
        return copy;
    }

    /** A copy in which the tree of each event keeps each number with its state of {@code variable}. */
    @Override
    public Potential reorder(Variable variable, State[] newOrder) {
        TreeWithEventsPotential reordered = new TreeWithEventsPotential(this);
        reordered.trees.replaceAll((event, tree) -> (TreeADDPotential) tree.reorder(variable, newOrder));
        return reordered;
    }
    
    
}
