/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.core;

import org.apache.logging.log4j.LogManager;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeAbsorptionHandler;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.NetworkChange;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;


import java.util.*;
import java.util.stream.Collectors;

/**
 * Edit that absorbs a node into its utility child, updating the potential of the child, and removes the node. If
 * the node has more than one child, the children are first merged into one utility node whose potential is the
 * sum of theirs.
 * @author iagoparis - summer 2018
 * @version 1.0
 */

@SuppressWarnings("serial") public class AbsorbNodeEdit extends PNEdit {
    
    
    // Both node and variable attributes are created for convenience but one could be extracted from the other
    private final Variable absorbedVariable;

    private final Node absorbedNode;

    // Constructor

    public AbsorbNodeEdit(ProbNet probNet, Variable absorbedVariable) {
        super(probNet);
        this.absorbedVariable = absorbedVariable;
        this.absorbedNode = probNet.getNode(absorbedVariable);
        
        LogManager.getLogger(AbsorbNodeEdit.class.getName());
    }

    @Override protected List<NetworkChange> changes() {
        return List.of(new NetworkChange.NodeRemoved(absorbedNode));
    }

    @Override
    protected void doEdit() throws DoEditException.CannotDoEditException {
        // If there are more than one utility children, merge them into one node
        if (absorbedNode.getChildren().size() > 1) {
            try {
                mergeUtilityChildren();
            } catch (NonProjectablePotentialException e) {
                throw new DoEditException.CannotDoEditException(e, this);
            }
        }
        
        try {
            NodeAbsorptionHandler.absorbNodeConsistently(absorbedNode, absorbedVariable);
        } catch (NonProjectablePotentialException e) {
            throw new DoEditException.CannotDoEditException(e, this);
        }
        probNet.removeNode(absorbedNode);
    }
    
    private void mergeUtilityChildren() throws NonProjectablePotentialException {

        List<Node> oldUtilityChildren = absorbedNode.getChildren();

        /* Create the merged node */
        // Create the name
        String mergedName = oldUtilityChildren.stream().map(Node::getName).collect(Collectors.joining(" + "));
        
        // Get the position for the new node, the gravity center of children (which is the average by coordinate).
        double x = 0;
        double y = 0;
        for (Node child : oldUtilityChildren) {
            x += child.getCoordinateX();
            y += child.getCoordinateY();
        }

        x /= oldUtilityChildren.size(); // Division by 0 is tested in the Validator class.
        y /= oldUtilityChildren.size();

        // Gather all parents of every component node merged
        Set<Node> mergedParents = new HashSet<>();
        for (Node child : oldUtilityChildren) {
            mergedParents.addAll(child.getParents());
        }

        // Create the node
        Variable mergedVariable = new Variable(mergedName);
        // Apostrophes after the base name until no variable of the network has the name
        String baseName = mergedVariable.getBaseName();
        while (probNet.containsVariable(mergedVariable.nameWithBaseName(baseName))) {
            baseName += "'";
        }
        mergedVariable.setBaseName(baseName);
        Node mergedUtility = new Node(probNet, mergedVariable, NodeType.UTILITY);
        mergedUtility.setCoordinateX(x);
        mergedUtility.setCoordinateY(y);
        probNet.addNode(mergedUtility);

        // Create the links
        for (Node parent : mergedParents) {
            probNet.addLink(parent, mergedUtility, true);
        }

        /* Create the potential */

        // Get the potential table of every component child
        List<TablePotential> utilityChildrenPotentials = new ArrayList<>();
        for (Node child : oldUtilityChildren) {
            // Change the variable of the component potentials to the merged variable, on a copy:
            // getCPT() may hand back the child's own potential.
            TablePotential componentPotential = new TablePotential(child.getPotentials().getFirst().getCPT());
            componentPotential.replaceVariable(componentPotential.getVariable(0), mergedVariable);
            // Add the potential to the list to be summed
            utilityChildrenPotentials.add(componentPotential);
        }
        
        // Sum the component potentials
        TablePotential sumPotential = DiscretePotentialOperations.sum(utilityChildrenPotentials);
        mergedUtility.setPotential(sumPotential); // Set the potential to the node

        // Remove the children that merged into the new utility node
        for (Node child : oldUtilityChildren) {
            probNet.removeNode(child);
        }

    }
}

