/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.action;

import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.localize.ConsiderAutoLocalizationIsValid;
import org.openmarkov.core.model.network.Point2D;
import org.openmarkov.gui.graphic.VisualNode;

import java.util.List;

/**
 * Edit that moves a group of nodes to new positions, supporting undo.
 *
 * @author Miguel Palacios
 * @version 1.0
 */
@ConsiderAutoLocalizationIsValid
public class MoveNodeEdit extends PNEdit {
    
    private static final long serialVersionUID = 7578733825996342882L;
    
    private final List<Movement> movements;
    
    record Movement(VisualNode visualNode, String nodeName, Point2D.Double previousPosition,
                    Point2D.Double newPosition) {
    }
    
    /**
     * Creates the edit. Each node moves from the position stored in its node to the position where it is drawn
     * ({@link VisualNode#getTemporalPosition()}).
     *
     * @param movedNodes the nodes to move; it must not be empty
     */
    public MoveNodeEdit(List<VisualNode> movedNodes) {
        super(movedNodes.getFirst().getNode().getProbNet());
        this.movements = movedNodes.stream()
                                   .map(visualNode -> new Movement(visualNode,
                                                                   visualNode.getNode().getName(),
                                                                   visualNode.getPosition().clone(),
                                                                   visualNode.getTemporalPosition().clone()))
                                   .toList();
    }
    
    @Override protected void doEdit() {
        probNet.moveNode(this.movements.stream().map(Movement::nodeName).toList()
                , this.movements.stream().map(Movement::newPosition).toList());
        for (Movement movement : this.movements) {
            movement.visualNode.setTemporalPosition(movement.newPosition);
        }
    }
    
    @Override protected void undoOutsideNetwork() {
        for (Movement movement : this.movements) {
            movement.visualNode.setTemporalPosition(movement.previousPosition);
        }
    }

    @Override protected void redoOutsideNetwork() {
        for (Movement movement : this.movements) {
            movement.visualNode.setTemporalPosition(movement.newPosition);
        }
    }
}
