/*
 * Copyright (c) CISIAD, UNED, Spain. Licensed under the GPLv3 licence.
 */
package org.openmarkov.gui.action;

import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.Point2D;
import org.openmarkov.core.model.network.ProbNet;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Edit that moves the nodes of a {@link ProbNet} to the positions given in a map from node name to position,
 * supporting undo. It does not need any {@code VisualNode}, so it can be used on a network that is not drawn yet, such
 * as one just produced by a learning algorithm.
 */
public class AutoArrangeEdit extends PNEdit {

    private static final long serialVersionUID = 1L;

    private final List<String> namesNode = new ArrayList<>();
    private final List<Point2D.Double> lastPositions = new ArrayList<>();
    private final List<Point2D.Double> newPositions  = new ArrayList<>();

    /**
     * Creates the edit. The nodes whose name is not in {@code targetPositions} keep their position.
     */
    public AutoArrangeEdit(ProbNet probNet,
                           Map<String, Point2D.Double> targetPositions) {
        super(probNet);
        for (Node node : probNet.getNodes()) {
            Point2D.Double target = targetPositions.get(node.getName());
            if (target == null) continue;
            namesNode.add(node.getName());
            lastPositions.add(new Point2D.Double(node.getCoordinateX(),
                                                 node.getCoordinateY()));
            newPositions.add(target.clone());
        }
    }

    @Override protected void doEdit() {
        probNet.moveNode(namesNode, newPositions);
    }

    @Override public void undo() {
        super.undo();
        probNet.moveNode(namesNode, lastPositions);
    }
}
