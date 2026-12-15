/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.treeadd;

import org.openmarkov.core.exception.NotSupportedOperationException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDQuestion;

import javax.swing.event.TreeModelEvent;
import javax.swing.event.TreeModelListener;
import javax.swing.tree.TreeModel;
import javax.swing.tree.TreePath;
import java.util.ArrayList;
import java.util.List;

/**
 * Tree model that shows a {@code TreeADDPotential} in a {@code JTree}: the children of the tree and of each subtree
 * are its branches, and the only child of a branch is its subtree, its potential or, when the branch is a reference,
 * the label it references.
 *
 * @author jfernandez
 * @author myebra
 */
public class TreeADDModel implements TreeModel {
    
    /**
     * This is the root of the tree, within it could exists another subtrees or other type of potentials
     */
    protected final TreeADDPotential treeADDPotentialRoot;
    
    /**
     * Tree model listeners
     */
    protected final List<TreeModelListener> treeModelListeners = new ArrayList<TreeModelListener>();
    
    /**
     * Constructor
     *
     * @param treeADDPotential The treeADDPotential represented by this model
     */
    public TreeADDModel(TreeADDPotential treeADDPotential) {
        this.treeADDPotentialRoot = treeADDPotential;
    }
    
    @Override public Object getRoot() {
        return treeADDPotentialRoot;
    }
    
    @Override public int getChildCount(Object node) {
        if (isLeaf(node)) {
            return 0;
        }
        if (node instanceof TreeADDPotential || node instanceof TreeADDQuestion) {
            return branchesOf(node).size();
        }
        if (node instanceof TreeADDBranch parentBranch) {
            return parentBranch.getSubtree() != null || parentBranch.getLeaf() != null ? 1 : 0;
        }
        return 0;
    }
    
    @Override public boolean isLeaf(Object node) {
        return !(node instanceof TreeADDPotential) && !(node instanceof TreeADDQuestion)
                && !(node instanceof TreeADDBranch);
    }
    
    /** The branches of {@code node}, which is the tree or one of its subtrees. */
    private static List<TreeADDBranch> branchesOf(Object node) {
        return node instanceof TreeADDPotential tree ? tree.getBranches() : ((TreeADDQuestion) node).getBranches();
    }
    
    /**
     * Returns the variable that the question {@code branch} hangs from asks for, looking for it from the root of the
     * tree; null if {@code branch} is not in the tree.
     */
    public Variable askedVariableOf(TreeADDBranch branch) {
        return askedVariableOf(branch, treeADDPotentialRoot.getRoot());
    }
    
    private static Variable askedVariableOf(TreeADDBranch branch, TreeADDQuestion question) {
        for (TreeADDBranch child : question.getBranches()) {
            if (child == branch) {
                return question.getVariable();
            }
            if (!child.isReference() && child.getSubtree() != null) {
                Variable found = askedVariableOf(branch, child.getSubtree());
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
    
    @Override public void addTreeModelListener(TreeModelListener listener) {
        treeModelListeners.add(listener);
    }
    
    @Override public void removeTreeModelListener(TreeModelListener listener) {
        treeModelListeners.remove(listener);
    }
    
    /**
     * Returns, for the tree or a subtree, its branch at {@code index}; for a branch, whatever {@code index} is, its
     * subtree, its potential or, when the branch is a reference, the label it references; and {@code null} for a leaf
     * or for a branch that ends in nothing.
     */
    @Override public Object getChild(Object parent, int index) {
        if (isLeaf(parent)) {
            return null;
        }
        if (parent instanceof TreeADDBranch parentBranch) {
            // HACK for interventions
            if (parentBranch.getSubtree() == null && parentBranch.getLeaf() == null)
                return null;
            if (parentBranch.isReference()) {
                return parentBranch.getReference();
            }
            return parentBranch.getSubtree() != null ? parentBranch.getSubtree() : parentBranch.getLeaf();
        }
        if (parent instanceof TreeADDPotential || parent instanceof TreeADDQuestion) {
            return branchesOf(parent).get(index);
        }
        return null;
    }
    
    /**
     * Returns the position of {@code objChild} among the children of {@code parent}: -1 when either is {@code null} or
     * {@code objChild} is not a child of {@code parent}, and 0 when {@code parent} is a leaf.
     *
     * @param parent   It is usually a TreeADDPotential or a TreeADDQuestion
     * @param objChild It is usually a TreeADDBranch
     */
    @Override public int getIndexOfChild(Object parent, Object objChild) {
        if (parent == null || objChild == null) {
            return -1;//If either parent or child is null, returns -1
        }
        if (isLeaf(parent)) {//getChildrenCount(parent)=0
            return 0;
        }
        for (int i = 0; i < getChildCount(parent); i++) {
            if (getChild(parent, i) == objChild) {
                return i;
            }
        }
        return -1;//If either parent or child don't belong to this tree model, returns -1.
    }
    
    /**
     * Alerts tree model listeners that a node (or a set of siblings) has changed in some way
     * node´s attributes have changed and may affect presentation
     * The node(s) have not changed locations in the tree or altered their children
     *
     * @param path the path of the node that changed
     */
    public void notifyNodesChanged(TreePath path) {
        TreeModelEvent e = new TreeModelEvent(this, path);
        
        for (TreeModelListener treeModelListener : treeModelListeners) {
            treeModelListener.treeNodesChanged(e);
        }
    }
    
    /**
     * Alerts tree model listeners that the tree has drastically changed structure from a given node down
     *
     * @param path the path of the node below which the structure changed
     */
    public void notifyTreeStructureChanged(TreePath path) {
        TreeModelEvent e = new TreeModelEvent(this, path);
        
        for (TreeModelListener treeModelListener : treeModelListeners) {
            treeModelListener.treeStructureChanged(e);
        }
    }
    
    /**
     * Alerts tree model listeners that a node has been inserted in the tree
     * Tree nodes could be treeADDs or potentials
     *
     * @param path the path of the parent of the inserted node
     * @param child the inserted node, which must already be in the tree
     */
    public void notifyTreeInsert(TreePath path, Object child) {
        int index = this.getIndexOfChild(path.getLastPathComponent(), child);
        TreeModelEvent e = new TreeModelEvent(this, path, new int[]{index}, new Object[]{child});
        
        for (TreeModelListener treeModelListener : treeModelListeners) {
            treeModelListener.treeNodesInserted(e);
        }
    }
    
    /**
     * Alerts tree model listeners that a node has been removed in the tree
     *
     * @param path the path of the parent of the removed node
     * @param child the removed node, which must still be in the tree, since its position is looked up in it
     */
    public void notifyTreeRemove(TreePath path, Object child) {
        int index = this.getIndexOfChild(path.getLastPathComponent(), child);
        TreeModelEvent e = new TreeModelEvent(this, path, new int[]{index}, new Object[]{child});
        
        for (TreeModelListener treeModelListener : treeModelListeners) {
            treeModelListener.treeNodesRemoved(e);
        }
    }
    
    @SuppressWarnings("unused") private void notifyRecursiveNodeChanged(Object obj, Object goal, TreePath path) {
        TreePath newPath = path.pathByAddingChild(obj);
        
        if (obj == goal) {
            notifyNodesChanged(
                    path);        // maybe the leaf is contracted: we might need to refresh the summarybox node
            notifyNodesChanged(newPath);
            return;
        }
        
        for (int i = 0; i < getChildCount(obj); i++) {
            Object child = getChild(obj, i);
            notifyRecursiveNodeChanged(child, goal, newPath);
        }
    }
    
    /*
     *
     * @param goal the goal
     */
	/*public void fireRecursiveNodeChanged (Node goal) {
		Node root= (Node) getRoot();
		
		TreePath path= new TreePath (root);

		if (root==goal) {
			fireNodesChanged (path);
			return;
		}
		
		for (int i=0; i< getChildCount(root); i++) {
			Object child= getChild (root, i);
			fireRecursiveNodeChanged (child, goal, path);
		}
	}*/
    
    /**
     * Not supported: always throws an {@link UnrecoverableException}.
     */
    @Override public void valueForPathChanged(TreePath path, Object newValue) {
        throw new UnrecoverableException(new NotSupportedOperationException());
    }
}
