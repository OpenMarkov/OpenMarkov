/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.window.decisiontree.elements;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.decisiontree.DecisionTreeNode;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.gui.configuration.GUIColors;
import org.openmarkov.gui.graphic.VisualNode;
import org.openmarkov.gui.window.decisiontree.format.DecisionTreeUtilityFormatters;

import javax.swing.*;
import java.awt.*;

/**
 * GUI representation of a logical decision tree node.
 * It manages node-specific icons and displays the utility of every node.
 *
 * @author CISIAD, UNED
 * @version 2019
 */
@SuppressWarnings("serial")
public non-sealed class DecisionTreeNodePanel extends DecisionTreeElementPanel {
    
    /** The underlying logical tree node. */
    private final DecisionTreeNode treeNode;
    
    /**
     * Constructs a panel for a specific decision tree node and initializes its icon.
     *
     * @param treeNode The logical node to be represented.
     */
    public DecisionTreeNodePanel(DecisionTreeNode treeNode) {
        this.treeNode = treeNode;
        super.initialize();
    }
    
    @Override public JComponent makeSummary() {
        double scale = this.descriptionLabel.getFont().getSize2D() / VisualNode.TEXT_FONT.getSize2D();
        return visualNodePanel(this.treeNode.getNodeType(), this.treeNode.getVariable().getName(), canBeExpanded(),
                               scale);
    }
    
    /**
     * Returns a panel that draws a node of type {@code nodeType} named {@code nodeName}, at its normal size and not
     * shaded.
     */
    public static @NotNull JPanel visualNodePanel(NodeType nodeType, String nodeName) {
        return visualNodePanel(nodeType, nodeName, false, 1);
    }
    
    /**
     * @param shaded whether the node is drawn darker, as one that can still be expanded.
     * @param scale  the factor the node is drawn at.
     */
    private static @NotNull JPanel visualNodePanel(NodeType nodeType, String nodeName, boolean shaded, double scale) {
        var visualNode = new VisualNode(new Node(null,
                                                 new Variable(nodeName),
                                                 nodeType), null);
        JPanel panel = new JPanel() {
            @Override public void paint(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.scale(scale, scale);
                visualNode.paint(g2);
                if (shaded) {
                    g2.setColor(GUIColors.DecisionTree.EXPANDABLE_NODE_SHADE.getColor());
                    g2.fill(visualNode.getShape(g2));
                }
            }
        };
        Shape nodeDimensions = visualNode.getShape((Graphics2D) panel.getGraphics());
        double width = nodeDimensions.getBounds2D().getWidth() * scale;
        double height = nodeDimensions.getBounds2D().getHeight() * scale;
        visualNode.setTemporalPosition(new org.openmarkov.core.model.network.Point2D.Double(2, 0));
        panel.setSize(new Dimension((int) width + 2 + 2, (int) height + 2));
        panel.setMinimumSize(new Dimension((int) width + 2 + 2, (int) height + 2));
        panel.setPreferredSize(new Dimension((int) width + 2 + 2, (int) height + 2));
        return panel;
    }
    
    /**
     * Gets the associated logical tree node.
     *
     * @return The {@link DecisionTreeNode} linked to this panel.
     */
    public DecisionTreeNode getTreeNode() {
        return this.treeNode;
    }
    
    
    /**
     * Writes the utility of the node, or its cost-effectiveness partition, next to the icon; that the
     * scenario is impossible instead, if it is; and an ellipsis after it if the node can still be expanded.
     * {@inheritDoc}
     */
    @Override
    public void update(boolean selected, boolean expanded, boolean leaf, int row, boolean hasFocus) {
        String text = this.treeNode.isImpossible()
                ? " " + StringDatabase.getUniqueInstance().getString("DecisionTreeNode.ImpossibleScenario")
                : DecisionTreeUtilityFormatters.format(this.treeNode.getEvaluation(), this.df, false);
        this.descriptionLabel.setText(canBeExpanded() ? text + "  \u2026" : text);
    }
    
    /** Whether the node is a leaf the tree could still go on from. */
    boolean canBeExpanded() {
        return this.treeNode.canBeExpanded();
    }
    
    /**
     * Gets the type of the underlying node.
     *
     * @return The {@link NodeType} of the associated tree node.
     */
    public NodeType getNodeType() {
        return this.treeNode.getNodeType();
    }
}
