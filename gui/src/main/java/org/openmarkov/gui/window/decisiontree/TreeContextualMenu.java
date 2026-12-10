/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.window.decisiontree;

import org.openmarkov.gui.localize.LocalizedMenuItem;
import org.openmarkov.gui.menutoolbar.common.MenuItemNames;
import org.openmarkov.gui.menutoolbar.menu.ContextualMenu;
import org.openmarkov.gui.window.decisiontree.elements.DecisionTreeElementPanel;
import org.openmarkov.gui.window.decisiontree.elements.DecisionTreeNodePanel;
import org.openmarkov.java.swing.JTreeUtils;

import javax.swing.JComponent;
import javax.swing.JMenuItem;
import javax.swing.tree.TreePath;

/**
 * Contextual menu displayed when the user right-clicks on a node in the
 * decision tree view. Provides options for expanding the tree one level or
 * all levels, opening the network of the node, showing its cost-effectiveness
 * partition, and saving the tree as Graphviz or exporting it to Amua.
 */
public class TreeContextualMenu extends ContextualMenu {
    /**
     * Static field for serializable class.
     */
    private static final long serialVersionUID = 8556550111033250304L;
    /**
     * Object that represents the item 'Expand next'.
     */
    private LocalizedMenuItem expandNextMenuItem = null;
    
    private LocalizedMenuItem collapsePreviousMenuItem;

    /**
     * Object that represents the item 'Expand all'.
     */
    private LocalizedMenuItem expandAllMenuItem = null;
    
    
    private LocalizedMenuItem collapseAllMenuItem;
    
    /**
     * Object that represents the item 'Open network'.
     */
    private LocalizedMenuItem openNetworkMenuItem = null;
    /**
     * Object that represents the item 'Show CEP'.
     */
    private LocalizedMenuItem showCEPMenuItem = null;
    /**
     * Object that represents the item 'Save GraphViz'.
     */
    private LocalizedMenuItem saveGraphvizMenuItem = null;
    /**
     * Object that represents the item 'Export to Amua'.
     */
    private LocalizedMenuItem exportAmuaMenuItem = null;
    
    private LocalizedMenuItem expandElementMenuItem;
    private LocalizedMenuItem expandElementFullMenuItem;
    
    private final DecisionTreeEditor decisionTreeEditor;
    private final DecisionTreeElementPanel selectedComponent;
    private final TreePath selectionPath;
    
    /**
     * Creates the menu, with the item 'Show CEP' only if {@code enableShowCEP} is true.
     */
    public TreeContextualMenu(DecisionTreeEditor decisionTreeEditor, DecisionTreeElementPanel selectedComponent, TreePath selectionPath, boolean enableShowCEP) {
        super();
        this.decisionTreeEditor = decisionTreeEditor;
        this.selectedComponent = selectedComponent;
        this.selectionPath = selectionPath;
        initialize(enableShowCEP);
    }
    
    /**
     * Construct the menu from the items
     *
     * @param enableShowCEP true to add the item 'Show CEP'
     */
    private void initialize(boolean enableShowCEP) {
        if (selectedComponent == null) {
            add(getExpandNextMenuItem());
            add(getCollapsePreviousMenuItem());
            add(getExpandAllMenuItem());
            add(getCollapseAllMenuItem());
        }
        if (selectedComponent instanceof DecisionTreeElementPanel) {
            add(getExpandElementMenuItem());
            add(getExpandElementFullMenuItem());
        }
        if (selectedComponent instanceof DecisionTreeNodePanel) {
            add(getOpenNetworkMenuItem());
            if (enableShowCEP) {
                add(getShowCEPMenuItem());
            }
            add(getSaveGraphvizMenuItem());
        }
        if (selectedComponent == null) {
            add(getExportAmuaMenuItem());
        }
    }
    
    /**
     * This method initializes expandNextMenuItem.
     *
     * @return a new 'Expand next' menu item.
     */
    private JMenuItem getExpandNextMenuItem() {
        if (expandNextMenuItem == null) {
            expandNextMenuItem = new LocalizedMenuItem(MenuItemNames.TREE_EXPAND_NEXT_MENUITEM);
            expandNextMenuItem.addActionListener(_ -> TreeContextualMenu.this.decisionTreeEditor.inferenceExpandNextLevel());
            if (this.decisionTreeEditor.currentDepth() instanceof JTreeUtils.Expansion.AllExpanded) {
                expandNextMenuItem.setEnabled(false);
                expandNextMenuItem.setToolTipText("Already expanded to the maximum depth");
            }
        }
        return expandNextMenuItem;
    }
    
    private JMenuItem getCollapsePreviousMenuItem() {
        if (collapsePreviousMenuItem == null) {
            collapsePreviousMenuItem = new LocalizedMenuItem(MenuItemNames.TREE_COLLAPSE_PREVIOUS_MENUITEM);
            collapsePreviousMenuItem.addActionListener(_ -> TreeContextualMenu.this.decisionTreeEditor.inferenceCollapsePreviousLevel());
            var level = switch (this.decisionTreeEditor.currentDepth()) {
                case JTreeUtils.Expansion.AllExpanded allExpanded -> this.decisionTreeEditor.maxDepth();
                case JTreeUtils.Expansion.Level lev -> lev.level();
            };
            if (level <= 1) {
                collapsePreviousMenuItem.setEnabled(false);
                collapsePreviousMenuItem.setToolTipText("Already collapsed to the minimum depth");
            }
        }
        return collapsePreviousMenuItem;
    }
    
    private JMenuItem getExpandAllMenuItem() {
        if (expandAllMenuItem == null) {
            expandAllMenuItem = new LocalizedMenuItem(MenuItemNames.TREE_EXPAND_ALL_MENUITEM);
            expandAllMenuItem.addActionListener(_ -> TreeContextualMenu.this.decisionTreeEditor.inferenceExpandAllLevels());
            if (this.decisionTreeEditor.currentDepth() instanceof JTreeUtils.Expansion.AllExpanded) {
                expandAllMenuItem.setEnabled(false);
                expandAllMenuItem.setToolTipText("Already expanded to the maximum depth");
            }
        }
        return expandAllMenuItem;
    }
    
    /**
     * This method initialises expandAllMenuItem.
     *
     * @return a new 'Expand all' menu item.
     */
    private JMenuItem getCollapseAllMenuItem() {
        if (collapseAllMenuItem == null) {
            collapseAllMenuItem = new LocalizedMenuItem(MenuItemNames.TREE_COLLAPSE_ALL_MENUITEM);
            collapseAllMenuItem.addActionListener(_ -> TreeContextualMenu.this.decisionTreeEditor.inferenceCollapseAllLevels());
            var level = switch (this.decisionTreeEditor.currentDepth()) {
                case JTreeUtils.Expansion.AllExpanded allExpanded -> this.decisionTreeEditor.maxDepth();
                case JTreeUtils.Expansion.Level lev -> lev.level();
            };
            if (level <= 1) {
                collapseAllMenuItem.setEnabled(false);
                collapseAllMenuItem.setToolTipText("Already collapsed to the minimum depth");
            }
        }
        return collapseAllMenuItem;
    }
    
    private JMenuItem getExpandElementMenuItem() {
        if (expandElementMenuItem == null) {
            expandElementMenuItem = new LocalizedMenuItem(MenuItemNames.TREE_EXPAND_ELEMENT);
            expandElementMenuItem.addActionListener(_ -> TreeContextualMenu.this.decisionTreeEditor.expandElement(selectedComponent, selectionPath));
            if (decisionTreeEditor.isExpanded(selectionPath)) {
                expandElementMenuItem.setEnabled(false);
                expandElementMenuItem.setToolTipText("It is already expanded");
            }
        }
        return expandElementMenuItem;
    }
    
    private JMenuItem getExpandElementFullMenuItem() {
        if (expandElementFullMenuItem == null) {
            expandElementFullMenuItem = new LocalizedMenuItem(MenuItemNames.TREE_EXPAND_ELEMENT_FULLY);
            expandElementFullMenuItem.addActionListener(_ -> TreeContextualMenu.this.decisionTreeEditor.fullyExpandElement(selectedComponent, selectionPath));
            if (decisionTreeEditor.isFullyExpanded(selectionPath)) {
                expandElementFullMenuItem.setEnabled(false);
                expandElementFullMenuItem.setToolTipText("Children are already expanded");
            }
        }
        return expandElementFullMenuItem;
    }
    
    /**
     * This method initialises openNetworkMenuItem.
     *
     * @return a new 'Open network' menu item.
     */
    private JMenuItem getOpenNetworkMenuItem() {
        if (openNetworkMenuItem == null) {
            openNetworkMenuItem = new LocalizedMenuItem(MenuItemNames.TREE_OPEN_NETWORK_MENUITEM);
            openNetworkMenuItem.addActionListener(_ -> TreeContextualMenu.this.decisionTreeEditor.openAssociatedNetwork(selectedComponent));
        }
        return openNetworkMenuItem;
    }
    
    /**
     * This method initialises showCEPMenuItem.
     *
     * @return a new 'Show CEP' menu item.
     */
    private JMenuItem getShowCEPMenuItem() {
        if (showCEPMenuItem == null) {
            showCEPMenuItem = new LocalizedMenuItem(MenuItemNames.TREE_SHOW_CEP_MENUITEM);
            showCEPMenuItem.addActionListener(_ -> TreeContextualMenu.this.decisionTreeEditor.openAssociatedCEP(selectedComponent));
            showCEPMenuItem.setActionCommand("TreeShowCEP");
        }
        return showCEPMenuItem;
    }
    
    /**
     * This method initialises saveGraphvizMenuItem.
     *
     * @return a new 'Save Graphviz' menu item.
     */
    private JMenuItem getSaveGraphvizMenuItem() {
        if (saveGraphvizMenuItem == null) {
            saveGraphvizMenuItem = new LocalizedMenuItem(MenuItemNames.TREE_SAVE_GRAPHVIZ);
            saveGraphvizMenuItem.addActionListener(_ -> TreeContextualMenu.this.decisionTreeEditor.saveGraphviz(selectedComponent));
        }
        return saveGraphvizMenuItem;
    }
    
    /**
     * This method initialises exportAmuaMenuItem.
     *
     * @return a new 'Export to Amua' menu item.
     */
    private JMenuItem getExportAmuaMenuItem() {
        if (exportAmuaMenuItem == null) {
            exportAmuaMenuItem = new LocalizedMenuItem(MenuItemNames.TREE_EXPORT_AMUA_MENUITEM);
            exportAmuaMenuItem.addActionListener(_ -> TreeContextualMenu.this.decisionTreeEditor.exportToAmua());
        }
        return exportAmuaMenuItem;
    }
    
    /**
     * Returns the component that corresponds to an action command.
     *
     * @param actionCommand action command that identifies the component.
     *
     * @return the component identified by the action command, or null if this menu has none.
     */
    @Override public JComponent getJComponentActionCommand(String actionCommand) {
        return null;
    }
    
}
