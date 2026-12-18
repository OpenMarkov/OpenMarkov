/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.menutoolbar.menu;

import org.openmarkov.gui.graphic.VisualElement;
import org.openmarkov.gui.graphic.VisualLink;
import org.openmarkov.gui.graphic.VisualNode;
import org.openmarkov.gui.window.decisiontree.DecisionTreeEditor;
import org.openmarkov.gui.window.decisiontree.TreeContextualMenu;
import org.openmarkov.gui.window.decisiontree.elements.DecisionTreeElementPanel;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import javax.swing.tree.TreePath;
import java.awt.event.ActionListener;

/**
 * Creates the contextual menus of a network (of the background, of a node or of a link) and of a decision tree.
 *
 * @author jmendoza
 */
public class ContextualMenuFactory {
    
    /**
     * Constant that indentifies the network contextual menu.
     */
    public static final int NETWORK = 0;
    
    /**
     * Constant that indentifies the node contextual menu.
     */
    public static final int NODE = 1;
    
    /**
     * Constant that indentifies the link contextual menu.
     */
    public static final int LINK = 2;
    
    /**
     * Constant that indentifies the instance contextual menu.
     */
    public static final int INSTANCE = 3;
    
    /**
     * Constant that identifies the tree contextual menu.
     */
    public static final int TREE = 4;
    
    /**
     * Contextual menu that has the options of a whole network.
     */
    private ContextualMenu networkContextualMenu = null;
    
    /**
     * Contextual menu that has the options of a node.
     */
    private ContextualMenu nodeContextualMenu = null;
    
    /**
     * Contextual menu that has the options of a link.
     */
    private ContextualMenu linkContextualMenu = null;
    
    /**
     * Contextual menu that has the options of a node in a decision tree.
     */
    private ContextualMenu treeContextualMenu = null;
    
    
    
    /**
     * Listener for all the contextual menus.
     */
    private final ActionListener listener;
    
    /**
     * Creates a new instance.
     *
     * @param newListener listener of the user's actions.
     */
    public ContextualMenuFactory(ActionListener newListener) {
        listener = newListener;
    }
    
    public ContextualMenuFactory() {
        listener = null;
    }
    
    
    /**
     * Creates and registers a new contextual menu of the network background.
     *
     * @param canBeExpanded true to add the items 'Temporal evolution by criterion' and 'Expand Network'.
     *
     * @return the network panel contextual menu.
     */
    public ContextualMenu getNetworkContextualMenu(boolean canBeExpanded) {
        
        networkContextualMenu = new NetworkContextualMenu(listener, canBeExpanded);
        networkContextualMenu.setName("networkContextualMenu");
        
        return networkContextualMenu;
    }
    
    /**
     * Creates and registers a node contextual menu for the specified visual node.
     *
     * @param selectedNode the visual node that was right-clicked
     * @param panel        the editor panel containing the node
     *
     * @return the node contextual menu
     */
    private ContextualMenu getNodeContextualMenu(VisualNode selectedNode, NetworkEditorPanel panel) {
        
        nodeContextualMenu = new NodeContextualMenu(listener, selectedNode, panel);
        nodeContextualMenu.setName("nodeContextualMenu");
        return nodeContextualMenu;
    }
    
    /**
     * Creates and registers a link contextual menu for the specified visual link.
     *
     * @param selectedLink the visual link that was right-clicked
     * @param panel        the editor panel containing the link
     *
     * @return the link contextual menu
     */
    private ContextualMenu getLinkContextualMenu(VisualLink selectedLink, NetworkEditorPanel panel) {
        
        linkContextualMenu = new LinkContextualMenu(listener, selectedLink, panel);
        linkContextualMenu.setName("linkContextualMenu");
        return linkContextualMenu;
    }
    
    /**
     * Creates and registers a contextual menu for decision tree nodes.
     *
     * @param decisionTreeEditor
     * @param selectionPath
     * @param enableShowCEP      whether the "Show CEP" option should be enabled
     *
     * @return the tree contextual menu
     */
    private ContextualMenu getStandardTreeContextualMenu(DecisionTreeEditor decisionTreeEditor, DecisionTreeElementPanel selectedComponent, TreePath selectionPath, boolean enableShowCEP) {
        treeContextualMenu = new TreeContextualMenu(decisionTreeEditor, selectedComponent, selectionPath, enableShowCEP);
        treeContextualMenu.setName("treeContextualMenu");
        return treeContextualMenu;
    }
    
    // TODO OOPN end
    
    
    
    
    
    /**
     * Creates and registers the contextual menu of a node or of a link, in place of the previous one of its kind.
     *
     * @return the contextual menu, or null if the element is neither a node nor a link.
     */
    public ContextualMenu getContextualMenu(VisualElement selectedElement, NetworkEditorPanel panel) {
        ContextualMenu contextualMenu = null;
        if (VisualNode.class.isAssignableFrom(selectedElement.getClass())) {
            contextualMenu = getNodeContextualMenu((VisualNode) selectedElement, panel);
        } else if (VisualLink.class.isAssignableFrom(selectedElement.getClass())) {
            contextualMenu = getLinkContextualMenu((VisualLink) selectedElement, panel);
        }
        return contextualMenu;
    }
    
    /**
     * Returns the tree contextual menu. Currently only one tree menu type is supported.
     *
     * @param decisionTreeEditor
     * @param selectionPath
     * @param enableShowCEP      whether the "Show CEP" option should be enabled
     *
     * @return the tree contextual menu
     */
    public ContextualMenu getTreeContextualMenu(DecisionTreeEditor decisionTreeEditor, DecisionTreeElementPanel selectedComponent, TreePath selectionPath, boolean enableShowCEP) {
        return getStandardTreeContextualMenu(decisionTreeEditor, selectedComponent, selectionPath, enableShowCEP);
    }
    
    
}
