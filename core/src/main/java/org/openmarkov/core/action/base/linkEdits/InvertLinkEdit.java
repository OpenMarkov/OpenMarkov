/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.base.linkEdits;

import org.openmarkov.core.action.base.ConstraintChecker;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.DistinctLinks;
import org.openmarkov.core.model.network.constraint.EveryCycleHasAnEvent;
import org.openmarkov.core.model.network.constraint.ModelNetworkConstraint;
import org.openmarkov.core.model.network.constraint.NoCycle;
import org.openmarkov.core.model.network.constraint.NoMixedParents;
import org.openmarkov.core.model.network.constraint.NoMultipleLinks;
import org.openmarkov.core.model.network.potential.Potential;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Inverts an existing link. Unless the child is a decision node, the parent's variable is removed from the
 * child's potentials and the child's variable is added to the parent's.
 *
 * @author Manuel Arias
 */
@SuppressWarnings("serial") public final class InvertLinkEdit extends BaseLinkEdit {
    
    /**
     * parent node
     */
    private final Node parent;
    /**
     * child node
     */
    private final Node child;
    
    // Constructor
    
    /**
     * @param probNet    the probabilistic network
     * @param variable1  the current source variable of the link
     * @param variable2  the current destination variable of the link
     * @param isDirected whether the link is directed
     */
    public InvertLinkEdit(ProbNet probNet, Variable variable1, Variable variable2, boolean isDirected) {
        super(probNet, variable1, variable2, isDirected);
        parent = probNet.getNode(this.getVariableFrom());
        child = probNet.getNode(this.getVariableTo());
    }
    
    
    /**
     * Refuses the inversion that breaks one of the constraints checked here. If none of them refuses it, the
     * inversion is tried on a copy of the network, and it is refused if it breaks there any other constraint that
     * the network meets.
     */
    @Override
    public void checkConstraintsWillBeMet(ConstraintChecker constraintChecker) {
        int violationsBefore = constraintChecker.getViolations().size();
        if (probNet.getConstraintOfClass(DistinctLinks.class) instanceof DistinctLinks constraint) {
            Node node1 = probNet.getNode(this.getVariableFrom());
            Node node2 = probNet.getNode(this.getVariableTo());
            boolean directed = this.isDirected();
            if (!DistinctLinks.checkLink(probNet, node2, node1, directed)) {
                constraintChecker.addException(new ConstraintViolatedException.LinkAlreadyExists(constraint, node2, node1));
            }
        }
        if (probNet.getConstraintOfClass(NoCycle.class) instanceof NoCycle constraint) {
            Node node1 = probNet.getNode(this.getVariableFrom());
            Node node2 = probNet.getNode(this.getVariableTo());
            boolean existsPath = probNet.existsPath(node1, node2, true, Collections.singletonList(probNet.getLink(parent, child, true)));
            if (existsPath) {
                constraintChecker.addException(new ConstraintViolatedException.ThereIsACycle(constraint, node2, node1));
            }
        }
        if (probNet.getConstraintOfClass(EveryCycleHasAnEvent.class) instanceof EveryCycleHasAnEvent constraint) {
            if (EveryCycleHasAnEvent.closesACycleWithoutEvents(probNet, child, parent, parent, child)) {
                constraintChecker.addException(new ConstraintViolatedException.CycleWithoutAnEvent(constraint, child, parent));
            }
        }
        if (probNet.getConstraintOfClass(NoMixedParents.class) instanceof NoMixedParents constraint) {
            Node nodeTo = probNet.getNode(this.getVariableTo());
            if (nodeTo.getNodeType() == NodeType.UTILITY) {
                Node nodeFrom = probNet.getNode(this.getVariableFrom());
                var newParents = new ArrayList<>(nodeFrom.getParents());
                newParents.add(nodeTo);
                constraint.checkParents(nodeFrom, newParents, constraintChecker);
            }
        }
        if (probNet.getConstraintOfClass(NoMultipleLinks.class) instanceof NoMultipleLinks constraint) {
            Node node1 = probNet.getNode(this.getVariableFrom());
            Node node2 = probNet.getNode(this.getVariableTo());
            boolean directed = this.isDirected();
            constraint.checkLink(probNet, constraintChecker, node2, node1, directed);
        }
        if (probNet.getConstraintOfClass(ModelNetworkConstraint.class) instanceof ModelNetworkConstraint constraint
                && !constraint.isLinkInversionAllowed() && constraint.isLinkOfTheModel(getVariableFrom(), getVariableTo())) {
            constraintChecker.addException(new ConstraintViolatedException.ModelDoesNotAllowInvertingLink(constraint, this.getVariableFrom(), this.getVariableTo()));
        }
        if (constraintChecker.getViolations().size() == violationsBefore) {
            ProbNet copy = probNet.deepCopy();
            invert(copy, copy.getNode(parent.getName()), copy.getNode(child.getName()), isDirected);
            copy.checkConstraintsIn(constraintChecker, probNet.getUnsatisfiedConstraints());
        }
    }
    
    @Override protected void doEdit() {
        invert(probNet, parent, child, isDirected);
    }
    
    /**
     * Inverts the link from {@code parent} to {@code child} in {@code network}. Unless the child is a decision
     * node, the parent's variable is removed from the child's potentials and the child's variable is added to the
     * parent's.
     */
    private static void invert(ProbNet network, Node parent, Node child, boolean directed) {
        network.removeLink(parent, child, directed);
        if (child.getNodeType() != NodeType.DECISION) {
            List<Potential> newPotentials = new ArrayList<>();
            for (Potential oldPotential : child.getPotentials()) {
                newPotentials.add(oldPotential.removeVariable(parent.getVariable()));
            }
            child.setPotentials(newPotentials);
        }
        network.addLink(child, parent, directed);
        if (child.getNodeType() != NodeType.DECISION) {
            List<Potential> newPotentials = new ArrayList<>();
            for (Potential oldPotential : parent.getPotentials()) {
                newPotentials.add(oldPotential.addVariable(child.getVariable()));
            }
            parent.setPotentials(newPotentials);
        }
    }
    
    /**
     * Method to compare two InvertLinkEdits comparing the names of
     * the source and destination variable alphabetically.
     *
     * @param obj the edit to compare with
     *
     * @return Result of the comparison
     */
    public int compareTo(InvertLinkEdit obj) {
        int result;
        
        if ((
                result = variableFrom.getName().compareTo(obj.getVariableFrom().
                                                             getName())
        ) != 0) {
            return result;
        }
        if ((
                result = variableTo.getName().compareTo(obj.getVariableTo().
                                                           getName())
        ) != 0) {
            return result;
        }
        return 0;
    }
    
    @Override public String getOperationName() {
        return "Invert link";
    }
    
    /**
     * This method assumes that the link is directed, otherwise has no sense.
     */
    public String toString() {
        return getOperationName() + ": " + variableFrom.getName() + "→" + variableTo.getName() +
                " ==> " + variableTo.getName() + "→" + variableFrom.getName();
    }
    
    @Override public BaseLinkEdit getUndoEdit() {
        return new InvertLinkEdit(getProbNet(), getVariableTo(), getVariableFrom(), isDirected());
    }
    
}