/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.window.decisiontree.elements;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.gui.configuration.GUIColors;
import org.openmarkov.java.initialization.Lazy;

import javax.swing.*;
import java.awt.*;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Abstract base panel for representing decision tree elements in the GUI.
 * Provides the basic layout and structure for nodes and branches.
 */
@SuppressWarnings("serial")
public abstract sealed class DecisionTreeElementPanel extends JPanel permits DecisionTreeBranchPanel, DecisionTreeNodePanel {
    
    /** The component on the left of the panel, made by {@link #makeSummary()} when first needed. */
	protected final Lazy<JComponent> summaryLabel;
	
	/** The label on the right of the summary; a node panel writes its utility there. */
	protected final JLabel descriptionLabel = new JLabel();

    /** List of child panels in the tree hierarchy. */
	protected final List<DecisionTreeElementPanel> children;
	
    /** Formatter for displaying numerical values with at least one and at most four decimal places. */
    final DecimalFormat df = new DecimalFormat("0.0###", new DecimalFormatSymbols(Locale.US));
	
	/**
	 * Returns the component shown on the left of the panel: the drawing of a node or the description of a branch.
	 */
	public abstract JComponent makeSummary();
	
    /**
     * Creates the panel with a border layout; a subclass must call {@link #initialize()} once its own fields are set.
     */
	public DecisionTreeElementPanel() {
		super(new BorderLayout());
		this.summaryLabel = Lazy.of(this::makeSummary);
		this.children = new ArrayList<>();
	}
	
	/** Adds the summary and the description label to the panel. */
	protected void initialize() {
		this.add(summaryLabel.get(), BorderLayout.WEST);
		this.add(descriptionLabel, BorderLayout.CENTER);
	}
	
	@Override public void updateUI() {
        super.updateUI();
        this.setBackground(GUIColors.DecisionTree.BACKGROUND.getColor());
    }
    
    /**
     * Updates the panel's visual state based on its current status in the JTree.
     *
     * @param selected True if the element is selected.
     * @param expanded True if the element's children are visible.
     * @param leaf True if the element has no children.
     * @param row The display row index.
     * @param hasFocus True if the element currently has keyboard focus.
     */
	public abstract void update(boolean selected, boolean expanded, boolean leaf, int row, boolean hasFocus);

    /**
     * Returns the list of child panels.
     * @return A list containing the children of this panel.
     */
	public List<DecisionTreeElementPanel> getChildren() {
		return children;
	}

    /**
     * Adds a child panel to this element's hierarchy.
     * @param child The panel to be added as a child.
     */
	public void addChild(DecisionTreeElementPanel child) {
		children.add(child);
	}

}
