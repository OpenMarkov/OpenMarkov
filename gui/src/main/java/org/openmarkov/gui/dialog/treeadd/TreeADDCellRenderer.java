/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.treeadd;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.gui.configuration.GUIFonts;
import org.openmarkov.core.model.network.*;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.treeadd.Threshold;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDQuestion;
import org.openmarkov.gui.configuration.GUIColors;
import org.openmarkov.gui.loader.element.ComponentIcon;
import org.openmarkov.gui.loader.element.IconBind;
import org.openmarkov.gui.window.decisiontree.elements.DecisionTreeNodePanel;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.tree.TreeCellRenderer;
import java.awt.*;
import java.util.List;

/**
 * Renderer of the rows of the tree of a {@link TreeADDPotential}: a subtree shows the node of its root variable, a
 * branch shows its states or its interval and its label, a leaf potential shows its description in a box, and a
 * reference shows {@code @} followed by the label it references.
 */
public class TreeADDCellRenderer extends JPanel implements TreeCellRenderer {
    private static final long serialVersionUID = 1L;
    /**
     * Shows the states or interval of a branch, the node of the root variable of a subtree, or the label of a
     * reference.
     */
    private final JLabel leftLabel = new JLabel();
    /**
     * Container of leaf data: Potential description or value
     */
    private static final String HTML_START = "<html>";
    private static final String HTML_END = "</html>";
    /** The characters of the leaf that a folded branch shows. */
    private static final int SHORT_LENGTH = 20;
    
    private final JLabel rightLabel = new JLabel();
    /**
     * Font used in icon text
     */
    private final Font textIconFont;
    
    private final ProbNet probNet;
    /*
     * Precision Proxy: every node of the tree could have its own precision
     * (number of decimals)
     */
    // protected PrecisionProxy precisionProxy;
    
    // TODO: Add a new constructor with font and default precision values
    /**
     * Creates a renderer for trees over variables of {@code probNet}, which gives the type of node of the root
     * variable of each subtree.
     */
    public TreeADDCellRenderer(ProbNet probNet) {
        super(new BorderLayout());
        this.probNet = probNet;
        this.add(leftLabel, BorderLayout.WEST);
        this.add(rightLabel, BorderLayout.CENTER);
        leftLabel.setHorizontalAlignment(SwingConstants.CENTER);
        leftLabel.setHorizontalTextPosition(SwingConstants.LEADING);
        rightLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        setBackground(GUIColors.DecisionTree.BACKGROUND.getColor());
        // TODO: Add a background color attribute
        textIconFont = GUIFonts.of(Font.BOLD, 15);
        // precisionProxy= new PrecisionProxy(2);
    }

    @Override
    public @Nullable Component getTreeCellRendererComponent(
            JTree tree, Object value, boolean selected,
            boolean expanded, boolean leaf, int row, boolean hasFocus) {

        leftLabel.setText(null);
        rightLabel.setText(null);

        // LIMPIAR BORDE Y TEXTO
        rightLabel.setBorder(null);
        rightLabel.setIcon(null);

        if (value instanceof TreeADDBranch) {
            return getTreeCellRendererBranch(tree, (TreeADDBranch) value,
                    selected, expanded, leaf, row, hasFocus);
        }

        if (value instanceof TreeADDQuestion question) {
            return getTreeCellRendererQuestion(question.getVariable());
        }

        if (value instanceof Potential) {
            return getTreeCellRendererPotential((Potential) value);
        }

        if (value instanceof String) {
            leftLabel.setText("@" + value);
            return this;
        }

        return null;
    }
    
    /**
     * Sets up this renderer for a branch: its states or interval on the left and, on the right, its label and, while it
     * is collapsed, a summary of its child.
     *
     * @param branch   TreeADDBranch being painted
     * @param selected Selection Flag: true when this treenode is selected
     * @param expanded true when this treenode is expanded
     * @param leaf     true when this treenode is a leaf
     * @return this renderer
     */
    public Component getTreeCellRendererBranch(JTree tree, TreeADDBranch branch, boolean selected, boolean expanded,
                                               boolean leaf, int row, boolean hasFocus) {
        // This kind of nodes won't display an icon
        leftLabel.setIcon(null);
        // A TreeADDBranch has at most one child: its subtree, its potential, or the label of the branch it references
        Object child = tree.getModel().getChild(branch, 0);
        boolean isLeaf = tree.getModel().isLeaf(child);
        if (!leaf && child instanceof TreeADDQuestion && !expanded) {
            rightLabel.setText("    ...");
        }
        if (isLeaf && !expanded) {
            getTreeCellRendererComponent(tree, child, selected, expanded, leaf, row, hasFocus);
            String txt = rightLabel.getText();
            if (txt != null) {
                rightLabel.setText(shortened(txt));
            }
        }
        if (branch.isLabeled()) {
            String oldText = (rightLabel.getText() != null) ? rightLabel.getText() : "";
            rightLabel.setText(" {" + branch.getLabel() + "}" + oldText);
        }
        leftLabel.setText(getBranchDescriptiontHTML(branch, ((TreeADDModel) tree.getModel()).askedVariableOf(branch)));
        return this;
    }
    
    /** @return {@code text} with at most {@link #SHORT_LENGTH} visible characters, keeping its HTML marks whole */
    static String shortened(String text) {
        boolean html = text.startsWith(HTML_START) && text.endsWith(HTML_END);
        String visible = html ? text.substring(HTML_START.length(), text.length() - HTML_END.length()) : text;
        if (visible.length() > SHORT_LENGTH) {
            visible = visible.substring(0, SHORT_LENGTH) + "...";
        }
        return html ? HTML_START + visible + HTML_END : visible;
    }
    
    /**
     * Sets up this renderer for a potential: a subtree shows the node of its root variable; any other potential shows
     * its description in a box, with the uncertainty icon when it is uncertain.
     *
     * @param potential Potential Node of the ADD/Tree
     * @return this renderer
     */
    public Component getTreeCellRendererPotential(Potential potential) {
        if (potential instanceof TreeADDPotential treeADDPotential) {
            getTreeCellRendererQuestion(treeADDPotential.getRootVariable());
        } else {
            String text = potential.treeADDString();
            if (text.contains("P(")){
                text = text.replaceFirst("P", "<i>P</i>");
            }
            rightLabel.setText(HTML_START + text + HTML_END);
            Border normalBorder = BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Color.GRAY, 1),
                    BorderFactory.createEmptyBorder(2, 4, 2, 4)
            );
            Border leftSpacing = BorderFactory.createEmptyBorder(0, 6, 0, 0);
            if (potential.isUncertain()) {
                rightLabel.setIcon(IconBind.UNCERTAINTY.icon());
                rightLabel.setHorizontalTextPosition(SwingConstants.LEFT);
                rightLabel.setHorizontalAlignment(SwingConstants.LEFT);
                rightLabel.setVerticalAlignment(SwingConstants.TOP);
                rightLabel.setIconTextGap(0);
                rightLabel.setBorder(
                        BorderFactory.createCompoundBorder(
                                leftSpacing,
                                BorderFactory.createCompoundBorder(
                                        BorderFactory.createLineBorder(Color.GRAY, 1),
                                        BorderFactory.createEmptyBorder(0, 4, 0, 2)
                                )
                        )
                );
                rightLabel.setPreferredSize(null);
            } else {
                rightLabel.setBorder(
                        BorderFactory.createCompoundBorder(
                                leftSpacing,
                                normalBorder
                        )
                );
            }
        }
        return this;
    }
    
    /** Sets up this renderer for a question: the node of the variable it asks for. */
    private Component getTreeCellRendererQuestion(Variable topVariable) {
        var node = probNet.getNode(topVariable);
        leftLabel.setIcon(new ComponentIcon(DecisionTreeNodePanel.visualNodePanel(node.getNodeType(), topVariable.getName())));
        return this;
    }
    
    /**
     * Returns the HTML shown for a branch of a question on {@code askedVariable}: for a numeric variable, its name and
     * the interval of the branch, such as {@code X=[0.0, 1.0)}; for any other variable, the states of the branch, in
     * braces when there are several.
     */
    public static String getBranchDescriptiontHTML(TreeADDBranch treeBranch, Variable askedVariable) {
        return getBranchDescriptiontHTML(askedVariable, treeBranch.getBranchStates(),
                                         treeBranch.getLowerBound(), treeBranch.getUpperBound());
    }
    
    /**
     * Returns the HTML shown for a branch of {@code topVariable} that holds {@code branchStates} or, when the variable
     * is numeric, the interval between {@code min} and {@code max}; see {@link #getBranchDescriptiontHTML(TreeADDBranch, Variable)}.
     */
    public static String getBranchDescriptiontHTML(Variable topVariable, List<State> branchStates, Threshold min,
                                                   Threshold max) {
        String txtLeft = "<html>";
        if (topVariable == null) {
        } else if (topVariable.getVariableType() == VariableType.NUMERIC) {
            String varName = topVariable.getName();
            String intervalString = "";
            String minimun;
            String maximun;
            intervalString += !min.belongsToLeft() ? "[" : "(";
            if (min.getLimit() == Double.NEGATIVE_INFINITY) {
                minimun = "-" + "\u221E";
            } else {
                minimun = String.valueOf(min.getLimit());
            }
            intervalString += minimun;
            intervalString += ", ";
            if (max.getLimit() == Double.POSITIVE_INFINITY) {
                maximun = "\u221E";
            } else {
                maximun = String.valueOf(max.getLimit());
            }
            intervalString += maximun;
            intervalString += max.belongsToLeft() ? "]" : ")";
            txtLeft += varName + "=" + intervalString;
        } else {
            String varStateNames = "";
            if (branchStates.size() > 1) {
                varStateNames += "{";
            }
            boolean bFirst = true;
            for (State state : branchStates) {
                if (bFirst) {
                    bFirst = false;
                } else {
                    varStateNames += ", ";
                }
                varStateNames += state.getName();
            }
            if (branchStates.size() > 1) {
                varStateNames += "}";
            }
            txtLeft += varStateNames;
        }
        txtLeft += "</html>";
        return txtLeft;
    }
}
