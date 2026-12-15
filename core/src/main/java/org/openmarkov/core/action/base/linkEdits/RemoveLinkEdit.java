/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.base.linkEdits;

import org.openmarkov.core.action.base.ConstraintChecker;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.constraint.ModelNetworkConstraint;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.UniformPotential;
import org.openmarkov.core.model.network.potential.operation.PotentialOperations;
import org.openmarkov.core.model.network.potential.plugin.PotentialUtils;
import org.openmarkov.core.model.network.type.DESNetworkType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

/**
 * Removes a directed or undirected link between two nodes and optionally
 * updates the destination node's potentials to no longer reference the removed parent.
 *
 * @author Manuel Arias
 */
public final class RemoveLinkEdit extends BaseLinkEdit {
    
    /**
     * parent node
     */
    private final Node node1;
    /**
     * child node
     */
    private final Node node2;
    /**
     * The new {@code Potential} of the second node
     */
    private final List<Potential> newPotentials = new ArrayList<>();
    private List<Potential> oldPotentials;
    private final boolean updatePotentials;
    // Constructor
    
    /**
     * @param probNet          the probabilistic network
     * @param variable1        the source variable of the link
     * @param variable2        the destination variable of the link
     * @param isDirected       {@code true} for a directed link
     * @param updatePotentials whether to update potentials after removal
     */
    public RemoveLinkEdit(ProbNet probNet, Variable variable1, Variable variable2, boolean isDirected,
                          boolean updatePotentials) {
        super(probNet, variable1, variable2, isDirected);
        
        node1 = probNet.getNode(variable1);
        node2 = probNet.getNode(variable2);
        
        this.updatePotentials = updatePotentials;
    }
    
    public RemoveLinkEdit(ProbNet probNet, Variable variable1, Variable variable2, boolean isDirected) {
        this(probNet, variable1, variable2, isDirected, true);
    }
    
    @Override public void checkConstraintsWillBeMet(ConstraintChecker constraintChecker) {
        if (probNet.getConstraintOfClass(ModelNetworkConstraint.class) instanceof ModelNetworkConstraint constraint
                && !constraint.isLinkRemovalAllowed() && !constraint.canEditBeDone(this)) {
            constraintChecker.addException(new ConstraintViolatedException.ModelDoesNotAllowRemovingLink(constraint, this.getVariableFrom(), this.getVariableTo()));
        }
    }
    
    @Override protected void doEdit() throws DoEditException.CannotDoEditException {
        probNet.removeLink(node1, node2, isDirected);
        if (updatePotentials) {
            this.oldPotentials = node2.getPotentials();
            if (node2.getNodeType() == NodeType.UTILITY) {// supervalue nodes
                
                if (node2.onlyNumericalParents()) {// utility and numerical parents sum
                    for (Potential oldPotential : oldPotentials) {
                        // Update potential
                        List<Variable> variables = oldPotential.getVariables();
                        variables.remove(node1.getVariable());
                        Potential newPotential = PotentialOperations.superValuePotential(oldPotential, variables);
                        newPotential.copyAttributesFrom(oldPotential);
                        newPotentials.add(newPotential);
                    }
                } else {
                    for (Potential oldPotential : oldPotentials) {
                        newPotentials.add(withoutTheParents(node2, oldPotential, List.of(node1.getVariable())));
                    }
                }
                node2.setPotentials(newPotentials);
            } else {
                
                // Update potentials
                this.oldPotentials = node2.getPotentials();
                for (Potential oldPotential : oldPotentials) {
                    Potential newPotential;
                    
                    if (node1.equals(node2) && oldPotential.keepsItsValuesWithALinkToItself()) {
                        // It removes the parent, the last occurrence of the variable, keeping its values (error 99)
                        newPotential = oldPotential.removeVariable(node1.getVariable());
                    } else if (node1.equals(node2)){

						/* Potential#removeVariable(Variable variable) removes variable when it if first encountered,
						does not take into account self loops, then creates a new Uniform potential.
						When removing self-loops Variable appears twice: in potential.variables(0) and potential.variables(k) so it is necessary
						to remove potential.variables(k) instead of potential.variables(0).
						Therefore I replicate the behaviour of removeVariable but removing the last ocurrence
						but removing the last occurrence of Variable because if not */
                        List<Variable> variables = oldPotential.getVariables();
                        variables.remove(oldPotential.getVariables().lastIndexOf(node2.getVariable()));
                        newPotential = new UniformPotential(variables, oldPotential.getPotentialRole());
                        
                    } else {
                        
                        newPotential = oldPotential.removeVariable(node1.getVariable());
                    }
                    
//					Potential newPotential = oldPotential.removeVariable(node1.getVariable());
                    //
                    
                    
                    // TODO - Implements validate for all potential types, at this moment it always return true.
					/*
					if (!newPotential.validate(node2, newPotential.getVariables(), newPotential.getPotentialRole())){
						newPotential = new UniformPotential(newPotential.getVariables(), newPotential.getPotentialRole());
					};
					 */
                    newPotentials.add(asTheRelationOf(node2, oldPotential, newPotential));
                }
                node2.setPotentials(newPotentials);
            }
        }
    }
    
    /**
     * The relation {@code relation} of {@code node} without the variables {@code parents}, as removing the links
     * from them leaves it.
     */
    public static Potential withoutTheParents(Node node, Potential relation, Collection<Variable> parents) {
        if (parents.isEmpty()) {
            return relation;
        }
        Potential newRelation = relation;
        for (Variable parent : parents) {
            newRelation = newRelation.removeVariable(parent);
        }
        return asTheRelationOf(node, relation, newRelation);
    }
    
    /**
     * {@code newRelation}, which {@code oldRelation} of {@code node} became without a parent, with the attributes of
     * {@code oldRelation}. A utility left uniform becomes the relation of a new utility node, and a table of
     * probabilities of a variable with states that adds up to zero becomes uniform.
     */
    private static Potential asTheRelationOf(Node node, Potential oldRelation, Potential newRelation) {
        if (node.getNodeType() == NodeType.UTILITY) {
            if (newRelation instanceof UniformPotential) {
                newRelation = PotentialUtils.generateDefaultPotential(node);
            }
        } else if (isATableOfProbabilitiesThatAddsUpToZero(node, newRelation)) {
            newRelation = new UniformPotential(newRelation.getVariables(), newRelation.getPotentialRole());
        }
        newRelation.copyAttributesFrom(oldRelation);
        return newRelation;
    }
    
    /**
     * Whether {@code relation} is a table of probabilities of the variable of {@code node}, one with states, that adds
     * up to zero. A regression, a formula or an exact relation gives values, not probabilities.
     */
    private static boolean isATableOfProbabilitiesThatAddsUpToZero(Node node, Potential relation) {
        if (node.getVariable().getVariableType() == VariableType.NUMERIC || relation instanceof ExactDistrPotential) {
            return false;
        }
        try {
            return Arrays.stream(relation.getCPT().getValues()).sum() == 0;
        } catch (NonProjectablePotentialException e) {
            return false;
        }
    }
    
    /**
     * Method to compare two RemoveLinkEdits comparing the names of
     * the source and destination variable alphabetically.
     *
     * @param obj RemoveLinkEdit to be compared
     * @return Result of comparison
     */
    public int compareTo(RemoveLinkEdit obj) {
        int result;
        
        if ((
                result = variableFrom.getName().compareTo(obj.getVariableFrom().
                                                             getName())
        ) != 0)
            return result;
        if ((
                result = variableTo.getName().compareTo(obj.getVariableTo().
                                                           getName())
        ) != 0)
            return result;
        return 0;
    }
    
    @Override public String getOperationName() {
        return "Remove link";
    }
    
    @Override public BaseLinkEdit getUndoEdit() {
        return new AddLinkEdit(getProbNet(), getVariableFrom(), getVariableTo(), isDirected());
    }
    
    public String toString() {
        return "Remove link between " + variableFrom.getName() + (isDirected ? " -> " : " -- ") + variableTo.getName();
    }
}
