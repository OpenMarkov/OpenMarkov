/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.base.linkEdits;

import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.ConstraintChecker;
import org.openmarkov.core.model.network.constraint.NetworkChange;
import org.openmarkov.core.model.network.potential.Potential;

import java.util.ArrayList;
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
    
    
    @Override protected List<NetworkChange> changes() {
        return List.of(new NetworkChange.LinkInverted(probNet.getNode(this.getVariableFrom()),
                                                      probNet.getNode(this.getVariableTo()), this.isDirected()));
    }
    
    /** Inverts the link on a copy of the network and adds the breaches that the copy has and the network does not. */
    @Override protected void checkTheNetworkItWouldLeave(ConstraintChecker constraintChecker) {
        ProbNet copy = probNet.deepCopy();
        invert(copy, copy.getNode(parent.getName()), copy.getNode(child.getName()), isDirected);
        copy.getConstraintViolationsNotIn(probNet.getConstraintViolations()).forEach(constraintChecker::addException);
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