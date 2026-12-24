/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.constraint;

import org.openmarkov.core.action.base.ConstraintChecker;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.linkEdits.AddLinkEdit;
import org.openmarkov.core.action.core.TimeSliceEdit;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.network.GraphNetwork;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.Variable;

import java.util.List;

/**
 * Constraint that forbids a link from a temporal variable to a temporal variable of an earlier time slice.
 */
public class NoBackwardLink
        extends PNConstraint {
    
    @Override public void checkProbNet(GraphNetwork probNet, ConstraintChecker constraintChecker) {
        List<Node> probNetNodes = probNet.getNodes();
        for (Node node : probNetNodes) {
            // If the node is temporal
            Variable parentVariable = probNet.getVariable(node.getName());
            if (parentVariable.isTemporal()) {
                // We retrieve its children
                List<Node> children = probNet.getChildren(node);
                // and we iterate over them
                for (Node child : children) {
                    // checking if there is any not allowed link
                    Variable childVariable = probNet.getVariable(child.getName());
                    if (!NoBackwardLink.allowedLink(parentVariable, childVariable)) {
                        constraintChecker.addException(new ConstraintViolatedException.CannotAddLinkToAPreviousTimeSlice(this, parentVariable, childVariable));
                    }
                }
            }
            
        }
    }
    
    /**
     * Refuses a directed link from a temporal variable to a temporal variable of an earlier time slice, and a new
     * time slice of a node that would leave one of its links like that.
     */
    @Override public void checkEdit(PNEdit edit, ConstraintChecker constraintChecker) {
        if (edit instanceof AddLinkEdit addLink && addLink.isDirected()
                && !allowedLink(addLink.getVariableFrom(), addLink.getVariableTo())) {
            constraintChecker.addException(new ConstraintViolatedException.CannotAddLinkToAPreviousTimeSlice(this, addLink.getVariableFrom(), addLink.getVariableTo()));
        }
        if (edit instanceof TimeSliceEdit timeSliceEdit
                && timeSliceEdit.getNewTimeSlice() != Variable.noTemporalTimeSlice) {
            Node node = timeSliceEdit.getNode();
            int newTimeSlice = timeSliceEdit.getNewTimeSlice();
            for (Node child : edit.getProbNet().getChildren(node)) {
                Variable childVariable = child.getVariable();
                if (child != node && childVariable.isTemporal() && childVariable.getTimeSlice() < newTimeSlice) {
                    constraintChecker.addException(new ConstraintViolatedException.CannotAddLinkToAPreviousTimeSlice(this, node.getVariable(), childVariable));
                }
            }
            for (Node parent : edit.getProbNet().getParents(node)) {
                Variable parentVariable = parent.getVariable();
                if (parent != node && parentVariable.isTemporal() && newTimeSlice < parentVariable.getTimeSlice()) {
                    constraintChecker.addException(new ConstraintViolatedException.CannotAddLinkToAPreviousTimeSlice(this, parentVariable, node.getVariable()));
                }
            }
        }
    }
    
    /**
     * Returns whether a link from {@code variable1} to {@code variable2} is allowed: always, unless both are
     * temporal and {@code variable2} belongs to an earlier time slice.
     */
    public static boolean allowedLink(Variable variable1, Variable variable2) {
        // If both variables are temporal, the second must not belong to a previous time slices
        boolean v1IsAtemporal = !variable1.isTemporal();
        boolean v2IsAtemporal = !variable2.isTemporal();
        return v1IsAtemporal || v2IsAtemporal || variable2.getTimeSlice() >= variable1.getTimeSlice();
    }
    
}
