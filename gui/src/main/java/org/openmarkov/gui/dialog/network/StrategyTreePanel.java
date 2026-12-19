/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.network;

import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.StrategyBranch;
import org.openmarkov.core.model.network.potential.StrategyTree;
import org.openmarkov.gui.configuration.GUIColors;
import org.openmarkov.gui.dialog.treeadd.TreeADDCellRenderer;
import org.openmarkov.gui.loader.element.ComponentIcon;
import org.openmarkov.gui.window.decisiontree.elements.DecisionTreeNodePanel;

import javax.swing.*;
import javax.swing.event.TreeExpansionEvent;
import javax.swing.event.TreeExpansionListener;
import javax.swing.event.TreeModelListener;
import javax.swing.plaf.basic.BasicTreeUI;
import javax.swing.tree.TreeCellRenderer;
import javax.swing.tree.TreeModel;
import javax.swing.tree.TreePath;
import javax.swing.tree.TreeSelectionModel;
import java.awt.*;

/**
 * Shows a strategy as a tree that can be expanded and collapsed but not edited: each strategy shows the node of the
 * variable it asks for, and each branch its states.
 *
 * @author Manuel Arias
 */
@SuppressWarnings("serial") public class StrategyTreePanel extends JScrollPane {

    /**
     * Creates the view of {@code strategyTree}, fully expanded. Each of its variables is drawn as the node of
     * {@code probNet} with its name.
     */
    public StrategyTreePanel(ProbNet probNet, StrategyTree strategyTree) {
        TreeModel model = new StrategyTreeModel(strategyTree);
        JTree jTree = new JTree(model);
        jTree.getSelectionModel().setSelectionMode(TreeSelectionModel.SINGLE_TREE_SELECTION);
        jTree.addTreeExpansionListener(new TreeExpansionListener() {
            @Override public void treeExpanded(TreeExpansionEvent event) {
                TreePath path = event.getPath();
                Object expanded = path.getLastPathComponent();
                for (int i = 0; i < model.getChildCount(expanded); i++) {
                    jTree.expandPath(path.pathByAddingChild(model.getChild(expanded, i)));
                }
            }

            @Override public void treeCollapsed(TreeExpansionEvent event) {
            }
        });
        jTree.setShowsRootHandles(true);
        jTree.setRowHeight(0);
        jTree.setCellRenderer(new StrategyCellRenderer(probNet));
        jTree.setUI(new BasicTreeUI());
        for (int i = 0; i < jTree.getRowCount(); i++) {
            jTree.expandRow(i);
        }
        setViewportView(jTree);
    }

    /** The children of a strategy are its branches; the child of a branch is the strategy that follows it, if any. */
    private record StrategyTreeModel(StrategyTree root) implements TreeModel {

        @Override public Object getRoot() {
            return root;
        }

        @Override public Object getChild(Object parent, int index) {
            return parent instanceof StrategyTree strategy ? strategy.getBranches().get(index)
                    : ((StrategyBranch) parent).getNext();
        }

        @Override public int getChildCount(Object parent) {
            if (parent instanceof StrategyTree strategy) {
                return strategy.getBranches().size();
            }
            return ((StrategyBranch) parent).getNext() != null ? 1 : 0;
        }

        @Override public boolean isLeaf(Object node) {
            return false;
        }

        @Override public int getIndexOfChild(Object parent, Object child) {
            for (int i = 0; i < getChildCount(parent); i++) {
                if (getChild(parent, i) == child) {
                    return i;
                }
            }
            return -1;
        }

        @Override public void valueForPathChanged(TreePath path, Object newValue) {
        }

        @Override public void addTreeModelListener(TreeModelListener listener) {
        }

        @Override public void removeTreeModelListener(TreeModelListener listener) {
        }
    }

    /**
     * Shows a strategy as the node of the variable it asks for, and a branch as its states, followed by an ellipsis
     * while it is collapsed and something follows it.
     */
    private static final class StrategyCellRenderer extends JPanel implements TreeCellRenderer {

        private final JLabel leftLabel = new JLabel();
        private final JLabel rightLabel = new JLabel();
        private final ProbNet probNet;

        StrategyCellRenderer(ProbNet probNet) {
            super(new BorderLayout());
            this.probNet = probNet;
            add(leftLabel, BorderLayout.WEST);
            add(rightLabel, BorderLayout.CENTER);
            leftLabel.setHorizontalAlignment(SwingConstants.CENTER);
            leftLabel.setHorizontalTextPosition(SwingConstants.LEADING);
            rightLabel.setHorizontalAlignment(SwingConstants.RIGHT);
            setBackground(GUIColors.DecisionTree.BACKGROUND.getColor());
        }

        @Override public Component getTreeCellRendererComponent(JTree tree, Object value, boolean selected,
                                                                boolean expanded, boolean leaf, int row,
                                                                boolean hasFocus) {
            leftLabel.setText(null);
            leftLabel.setIcon(null);
            rightLabel.setText(null);
            if (value instanceof StrategyTree strategy) {
                Variable variable = strategy.getRootVariable();
                leftLabel.setIcon(new ComponentIcon(DecisionTreeNodePanel.visualNodePanel(
                        probNet.getNode(variable.getName()).getNodeType(), variable.getName())));
            } else if (value instanceof StrategyBranch branch) {
                if (branch.getNext() != null && !expanded) {
                    rightLabel.setText("    ...");
                }
                leftLabel.setText(TreeADDCellRenderer.getBranchDescriptiontHTML(
                        branch.getVariable(), branch.getStates(), branch.getLowerBound(), branch.getUpperBound()));
            }
            return this;
        }
    }
}
