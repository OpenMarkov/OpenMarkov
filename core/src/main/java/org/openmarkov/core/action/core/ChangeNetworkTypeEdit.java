/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.core;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.StringWithProperties;
import org.openmarkov.core.model.network.type.NetworkType;

import java.util.ArrayList;
import java.util.List;

/**
 * Edit that changes the type of a network, and with it the constraints of the network. Doing it fails if the
 * network breaks a constraint of the new type. If the network then allows more than one agent, its agents are
 * replaced by two, {@code Agent 1} and {@code Agent 2}.
 *
 * @author mpalacios
 * @version 1.0 21/12/10
 */
//TODO verify the performance when undo is executed.  
@SuppressWarnings("serial") public class ChangeNetworkTypeEdit extends PNEdit {
    
    /**
     * The network type before the edit
     */
    private final NetworkType currentNetworkType;
    
    /**
     * The network type after the edit
     */
    private final NetworkType newNetworkType;

    /**
     * The agents the network had before the edit, to put them back when it is undone
     */
    private List<StringWithProperties> oldAgents;
    
    public ChangeNetworkTypeEdit(ProbNet probNet, @NotNull NetworkType newNetworkType) {
        super(probNet);
        this.currentNetworkType = probNet.getNetworkType();
        this.newNetworkType = newNetworkType;
    }
    
    // Methods
    @Override protected void doEdit() throws DoEditException.CannotDoEditException {
        oldAgents = probNet.getAgents() != null ? new ArrayList<>(probNet.getAgents()) : null;
        try {
            probNet.setNetworkType(newNetworkType);
        } catch (ConstraintViolatedException e) {
            throw new DoEditException.CannotDoEditException(e, this);
        }
        if (probNet.isMultiagent()) {
            ArrayList<StringWithProperties> agents = new ArrayList<>();
            agents.add(new StringWithProperties("Agent 1"));
            agents.add(new StringWithProperties("Agent 2"));
            probNet.setAgents(agents);
        }
    }
    
    @Override public void undo() {
        super.undo();
        try {
            // The agents go back first: the old type may forbid the ones the edit added.
            probNet.setAgents(oldAgents);
            probNet.setNetworkType(currentNetworkType);
        } catch (ConstraintViolatedException e) {
            throw new UnreachableException(e);
        }
    }
}
