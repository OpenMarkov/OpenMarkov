package org.openmarkov.java.swing;

import javax.swing.JTree;
import javax.swing.event.TreeExpansionEvent;
import javax.swing.event.TreeWillExpandListener;
import javax.swing.tree.TreeModel;
import javax.swing.tree.TreePath;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Enumeration;
import java.util.List;

public class JTreeUtils {
    
    public static TreeWillExpandListener generateTreeSingleExpand(final JTree tree) {
        return new TreeWillExpandListener() {
            private boolean collapsingDescendants = false;
            
            @Override
            public void treeWillExpand(TreeExpansionEvent event) {
            }
            
            @Override
            public void treeWillCollapse(TreeExpansionEvent event) {
                if (collapsingDescendants) {
                    return;
                }
                collapsingDescendants = true;
                try {
                    collapseDescendants(tree, event.getPath());
                } finally {
                    collapsingDescendants = false;
                }
            }
        };
    }
    
    
    public static void collapseDescendants(JTree tree, TreePath parentPath) {
        Object parentNode = parentPath.getLastPathComponent();
        Enumeration<?> expandedDescendants = tree.getExpandedDescendants(parentPath);
        if (expandedDescendants == null) {
            return;
        }
        java.util.List<TreePath> toCollapse = new java.util.ArrayList<>();
        while (expandedDescendants.hasMoreElements()) {
            TreePath path = (TreePath) expandedDescendants.nextElement();
            if (!path.equals(parentPath) && path.getLastPathComponent() != parentNode) {
                toCollapse.add(path);
            }
        }
        // Collapse deepest paths first to avoid redundant layout updates.
        toCollapse.sort((a, b) -> Integer.compare(b.getPathCount(), a.getPathCount()));
        for (TreePath path : toCollapse) {
            tree.collapsePath(path);
        }
    }
    
    public static void expandAllDescendants(JTree tree, TreePath selectionPath) {
        if (tree == null || selectionPath == null) {
            return;
        }
        
        Object node = selectionPath.getLastPathComponent();
        TreeModel model = tree.getModel();
        if (model == null || node == null || model.isLeaf(node)) {
            return;
        }
        
        tree.expandPath(selectionPath);
        
        int childCount = model.getChildCount(node);
        for (int i = 0; i < childCount; i++) {
            Object child = model.getChild(node, i);
            TreePath childPath = selectionPath.pathByAddingChild(child);
            expandAllDescendants(tree, childPath);
        }
    }
    
    /** @return whether the node of {@code parentPath} and every node with children below it are expanded; false for a leaf */
    public static boolean allDescendantsAreExpanded(JTree tree, TreePath parentPath) {
        if (tree == null || parentPath == null || !tree.isExpanded(parentPath)) {
            return false;
        }
        
        TreeModel model = tree.getModel();
        Object parent = parentPath.getLastPathComponent();
        if (model == null || parent == null || model.isLeaf(parent)) {
            return false;
        }
        
        int childCount = model.getChildCount(parent);
        if (childCount == 0) {
            return false;
        }
        
        for (int i = 0; i < childCount; i++) {
            Object child = model.getChild(parent, i);
            if (!model.isLeaf(child)) {
                TreePath childPath = parentPath.pathByAddingChild(child);
                if (!allDescendantsAreExpanded(tree, childPath)) {
                    return false;
                }
            }
        }
        
        return true;
    }
    
    public static boolean isLeaf(JTree tree, TreePath path) {
        if (tree == null || path == null) {
            return false;
        }
        Object node = path.getLastPathComponent();
        TreeModel model = tree.getModel();
        if (model == null || node == null) {
            return false;
        }
        return model.isLeaf(node);
    }
    
    public static void expandToLevel(JTree tree, int level) {
        TreeModel model = tree.getModel();
        Deque<TreePath> queue = new ArrayDeque<>();
        queue.add(new TreePath(model.getRoot()));
        
        while (!queue.isEmpty()) {
            TreePath path = queue.poll();
            if (path.getPathCount() - 1 >= level) {
                continue;
            }
            Object node = path.getLastPathComponent();
            if (model.isLeaf(node)) {
                continue;
            }
            tree.expandPath(path);
            int count = model.getChildCount(node);
            for (int i = 0; i < count; i++) {
                queue.add(path.pathByAddingChild(model.getChild(node, i)));
            }
        }
    }
    
    public static void collapseFromLevel(JTree tree, int level) {
        TreeModel model = tree.getModel();
        Deque<TreePath> queue = new ArrayDeque<>();
        queue.add(new TreePath(model.getRoot()));
        
        while (!queue.isEmpty()) {
            TreePath path = queue.poll();
            Object node = path.getLastPathComponent();
            if (model.isLeaf(node)) {
                continue;
            }
            if (path.getPathCount() - 1 >= level) {
                tree.collapsePath(path);
                continue; // descendants are hidden now, no need to visit them
            }
            int count = model.getChildCount(node);
            for (int i = 0; i < count; i++) {
                queue.add(path.pathByAddingChild(model.getChild(node, i)));
            }
        }
    }
    
    public sealed interface Expansion {
        record Level(int level) implements Expansion {
        }
        
        record AllExpanded() implements Expansion {
        }
    }
    
    public static Expansion getExpandedLevel(JTree tree) {
        TreeModel model = tree.getModel();
        Deque<TreePath> queue = new ArrayDeque<>();
        queue.add(new TreePath(model.getRoot()));
        
        while (!queue.isEmpty()) {
            TreePath path = queue.poll();
            Object node = path.getLastPathComponent();
            if (model.isLeaf(node)) {
                continue;
            }
            if (!tree.isExpanded(path)) {
                return new Expansion.Level(path.getPathCount() - 1);
            }
            int count = model.getChildCount(node);
            for (int i = 0; i < count; i++) {
                queue.add(path.pathByAddingChild(model.getChild(node, i)));
            }
        }
        return new Expansion.AllExpanded();
    }
    
    public static int getMaxDepth(TreeModel model) {
        List<Object> current = new ArrayList<>();
        current.add(model.getRoot());
        int depth = -1;
        
        while (!current.isEmpty()) {
            depth++;
            List<Object> next = new ArrayList<>();
            for (Object node : current) {
                if (model.isLeaf(node)) {
                    continue;
                }
                int count = model.getChildCount(node);
                for (int i = 0; i < count; i++) {
                    next.add(model.getChild(node, i));
                }
            }
            current = next;
        }
        return depth;
    }
    
}