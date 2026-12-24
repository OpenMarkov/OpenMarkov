/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.constraint;

import org.openmarkov.core.action.base.ConstraintChecker;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.core.AddNodeEdit;
import org.openmarkov.core.action.core.NodeBaseNameEdit;
import org.openmarkov.core.action.core.TimeSliceEdit;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.network.GraphNetwork;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.Variable;

import java.util.ArrayList;
import java.util.List;

/**
 * Constraint that forbids two variables with the same name.
 */
public class DistinctVariableNames extends PNConstraint {
    
    @Override public void checkProbNet(GraphNetwork probNet, ConstraintChecker constraintChecker) {
        List<Variable> variablesProbNet = probNet.getVariables();
        List<String> variablesProbNetNames = new ArrayList<>();
        for (Variable variable : variablesProbNet) {
            variablesProbNetNames.add(variable.getName());
        }
        // check that new variables have distinct names
        int numVariables = variablesProbNetNames.size();
        for (int i = 0; i < numVariables - 1; i++) {
            for (int j = i + 1; j < numVariables; j++) {
                if (variablesProbNetNames.get(i).compareTo(variablesProbNetNames.get(j)) == 0) {
                    constraintChecker.addException(new ConstraintViolatedException.VariableNameIsAlreadyPresent(this, variablesProbNetNames.get(i)));
                }
            }
        }
    }
    
    /**
     * Whether another variable of the network already has the name that the node would get with the base
     * name {@code newName}; its twins in other time slices share the base name but not the name.
     */
    public static boolean nameIsAlreadyPresent(Node node, String newName) {
        String fullName = node.getVariable().nameWithBaseName(newName);
        return node.getProbNet().getVariables().stream()
                   .anyMatch(variable -> variable != node.getVariable() && variable.getName().equals(fullName));
    }
    
    /** Refuses a new node, or a new base name or time slice of a node, whose name another variable already has. */
    @Override public void checkEdit(PNEdit edit, ConstraintChecker constraintChecker) {
        if (edit instanceof AddNodeEdit addNode
                && edit.getProbNet().getVariablesNames().contains(addNode.getVariable().getName())) {
            constraintChecker.addException(new ConstraintViolatedException.VariableNameIsAlreadyPresent(this, addNode.getVariable().getName()));
        }
        if (edit instanceof NodeBaseNameEdit rename && nameIsAlreadyPresent(rename.getNode(), rename.getNewName())) {
            constraintChecker.addException(new ConstraintViolatedException.VariableNameIsAlreadyPresent(this, rename.getNewName()));
        }
        if (edit instanceof TimeSliceEdit timeSliceEdit) {
            List<String> otherNames = edit.getProbNet().getVariablesNames();
            otherNames.remove(timeSliceEdit.getPreviousName());
            if (otherNames.contains(timeSliceEdit.getNewName())) {
                constraintChecker.addException(new ConstraintViolatedException.VariableNameIsAlreadyPresent(this, timeSliceEdit.getNewName()));
            }
        }
    }
}
