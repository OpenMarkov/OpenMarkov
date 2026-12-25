/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.core;

import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.NetworkChange;
import java.util.List;

/**
 * Edit that changes the time slice of a node's variable, and with it the time slice in brackets at the end of the
 * variable's name. The time slice {@link Variable#noTemporalTimeSlice} makes the variable atemporal.
 *
 * @author myebra
 */
@SuppressWarnings("serial") public class TimeSliceEdit extends PNEdit {
    private final int lastTimeSlice;
    private final int newTimeSlice;
    private final Node node;
    private final String lastBaseName;
    private final String lastName;
    private final Variable variable;
    
    public TimeSliceEdit(Node node, int timeSlice) {
        super(node.getProbNet());
        this.variable = node.getVariable();
        this.lastTimeSlice = variable.getTimeSlice();
        this.newTimeSlice = timeSlice;
        this.lastBaseName = variable.getBaseName();
        this.lastName = variable.getName();
        this.node = node;
    }
    
    @Override protected List<NetworkChange> changes() {
        return List.of(new NetworkChange.TimeSliceChanged(node, newTimeSlice, getNewName()));
    }

    @Override protected void doEdit() {
        //onlyTemporal && not only atemporal
        variable.setTimeSlice(newTimeSlice);
        if (newTimeSlice == Integer.MIN_VALUE && lastTimeSlice != Integer.MIN_VALUE && lastBaseName != null) {
            variable.setBaseName(null);
            int beginSlicePart = lastName.lastIndexOf('[') - 1;
            String newName = null;
            if (beginSlicePart > 0) {
                newName = lastName.substring(0, beginSlicePart);
            }
            variable.setName(newName);
        }
        //not only temporaL && not only atemporal but also set name and base name
        if (lastTimeSlice == Integer.MIN_VALUE) {
            variable.setBaseName(lastBaseName);
            variable.setName(lastName + " " + "[" + String.valueOf(newTimeSlice) + "]");
        }
    }
    
    public Node getNode() {
        return node;
    }
    
    /** Returns the time slice the variable will have; {@link Variable#noTemporalTimeSlice} if it becomes atemporal. */
    public int getNewTimeSlice() {
        return newTimeSlice;
    }
    
    /**
     * Gets the new name of the node
     *
     * @return the new name of the node: the base name alone if it becomes atemporal
     */
    public String getNewName() {
        if (newTimeSlice == Variable.noTemporalTimeSlice) {
            return lastBaseName;
        }
        return lastBaseName + " " + "[" + String.valueOf(newTimeSlice) + "]";
    }
    
    /**
     * Gets the previous name of the node
     *
     * @return the previous name of the node
     */
    public String getPreviousName() {
        return lastName;
    }
}
