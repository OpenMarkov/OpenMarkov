/*
 * Copyright (c) CISIAD, UNED, Spain,  2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.constraint;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.StringWithProperties;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;

import java.util.List;

/**
 * Something that an edit would change in a network and that a constraint may refuse in
 * {@link PNConstraint#checkChange}. An edit declares its changes in
 * {@link org.openmarkov.core.action.base.PNEdit#changes()}.
 */
public sealed interface NetworkChange {

    /** A new link. */
    record LinkAdded(Node from, Node to, boolean directed) implements NetworkChange {
    }

    /** A link that is removed. */
    record LinkRemoved(Node from, Node to, boolean directed) implements NetworkChange {
    }

    /** The link from {@code from} to {@code to}, which is turned round. */
    record LinkInverted(Node from, Node to, boolean directed) implements NetworkChange {
    }

    /** The undirected link between two nodes, which becomes a directed link from {@code from} to {@code to}. */
    record LinkOriented(Node from, Node to) implements NetworkChange {
    }

    /** A new node with this variable. */
    record NodeAdded(Variable variable, NodeType nodeType) implements NetworkChange {
    }

    /** A node that is removed, with its links. */
    record NodeRemoved(Node node) implements NetworkChange {
    }

    /** A new base name of a node: its name without the time slice. */
    record BaseNameChanged(Node node, String newBaseName) implements NetworkChange {
    }

    /** A new time slice of a node, with the name that the node gets. */
    record TimeSliceChanged(Node node, int newTimeSlice, String newName) implements NetworkChange {
    }

    /** A new type of the variable of a node. */
    record VariableTypeChanged(Node node, VariableType newType) implements NetworkChange {
    }

    /** A node that becomes always observed, or stops being it. */
    record AlwaysObservedChanged(Node node, boolean alwaysObserved) implements NetworkChange {
    }

    /** A new purpose of a node. */
    record PurposeChanged(Node node, String newPurpose) implements NetworkChange {
    }

    /** A name for a new state of a node or, if {@code renamed} is not {@code null}, for that state. */
    record StateNamed(Node node, String newName, @Nullable State renamed) implements NetworkChange {
    }

    /** New states of a node, in place of those it has. */
    record StatesReplaced(Node node, List<State> newStates) implements NetworkChange {
    }

    /** A new agent of a node, or {@code null} for none. */
    record AgentAssigned(Node node, @Nullable StringWithProperties agent) implements NetworkChange {
    }

    /** A change in the agents of the network, which is left with some agent or with none. */
    record NetworkAgentsChanged(boolean leavesAgents) implements NetworkChange {
    }

    /** A name for a criterion that is added or renamed. */
    record CriterionNamed(Criterion criterion, @Nullable String newName) implements NetworkChange {
    }

    /** A new restriction on the link between two nodes. */
    record LinkRestrictionAdded(Node from, Node to) implements NetworkChange {
    }

    /** A new revelation condition on the link between two nodes. */
    record RevelationConditionAdded(Node from, Node to) implements NetworkChange {
    }
}
