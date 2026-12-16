/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.treeadd;

import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.core.exception.ThereIsNoPotentialInNodeException;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.PartitionedInterval;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.UniformPotential;
import org.openmarkov.core.model.network.potential.treeadd.BranchEnd;
import org.openmarkov.core.model.network.potential.treeadd.Threshold;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDQuestion;
import org.openmarkov.core.model.network.type.DESNetworkType;
import org.openmarkov.gui.dialog.common.OkCancelDialog;
import org.openmarkov.gui.dialog.node.PotentialEditDialog;
import org.openmarkov.gui.exception.ChangeDomainOfTreeADDIsNotAllowedException;
import org.openmarkov.gui.exception.InvalidLimitInTreeADDException;
import org.openmarkov.gui.exception.RemovingAllStatesIsNotAllowedException;
import org.openmarkov.gui.exception.TriedToSplitIntervalOutsideBoundsException;
import org.openmarkov.gui.exception.UnexpectedMenuActionException;
import org.openmarkov.gui.exception.WrongClassException;
import org.openmarkov.gui.exception.WrongRoleException;
import org.openmarkov.gui.localize.LocalizedMenuItem;
import org.openmarkov.java.swing.ComponentUtilities;

import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTree;
import javax.swing.event.TreeExpansionEvent;
import javax.swing.event.TreeExpansionListener;
import javax.swing.event.TreeWillExpandListener;
import javax.swing.tree.ExpandVetoException;
import javax.swing.tree.TreePath;
import javax.swing.tree.TreeSelectionModel;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.Serial;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Scroll pane that shows a {@code TreeADDPotential} as a tree and lets the user change it through context menus: add
 * or remove subtrees, change the root variable of a tree, join or separate the states of branches, split or change
 * the intervals of a numeric variable, add variables to a leaf potential or remove them, edit a leaf potential, and
 * set or remove labels and references.
 *
 * @author jfernandez
 * @author myebra
 */
public class TreeADDEditorPanel extends JScrollPane implements ActionListener {
    @Serial
    private static final long serialVersionUID = -6230911169585766424L;
    protected final JPopupMenu contextualMenu = new JPopupMenu();
    // menu to start painting the treeADD with the panel in blank
    protected final JMenu submenuAddStartTree = new JMenu();
    protected final JMenuItem editPotential = new LocalizedMenuItem("TreeADD.EditPotential", ActionCommands.EDIT_POTENTIAL);
    protected final JMenuItem associateStates = new LocalizedMenuItem("TreeADD.JoinBranches", ActionCommands.JOIN_BRANCHES);
    protected final JMenuItem dissociateStates = new LocalizedMenuItem("TreeADD.DissociateStates",
                                                                 ActionCommands.REMOVE_STATES);
    protected final JMenuItem removeVariables = new LocalizedMenuItem("TreeADD.RemoveVariables",
                                                                ActionCommands.REMOVE_VARIABLES);
    protected final JMenuItem removeSubtree = new LocalizedMenuItem("TreeADD.RemoveSubtree", ActionCommands.REMOVE_SUBTREE);
    protected final JMenuItem addVariables = new LocalizedMenuItem("TreeADD.AddVariables", ActionCommands.ADD_VARIABLES);
    protected final JMenuItem splitInterval = new LocalizedMenuItem("TreeADD.SplitInterval", ActionCommands.SPLIT_INTERVAL);
    protected final JMenuItem changeInterval = new LocalizedMenuItem("TreeADD.ChangeInterval",
                                                               ActionCommands.CHANGE_INTERVAL);
    protected final JMenuItem setLabel = new LocalizedMenuItem("TreeADD.SetLabel", ActionCommands.SET_LABEL);
    protected final JMenuItem removeLabel = new LocalizedMenuItem("TreeADD.RemoveLabel", ActionCommands.REMOVE_LABEL);
    protected final JMenuItem setReference = new LocalizedMenuItem("TreeADD.SetReference", ActionCommands.SET_REFERENCE);
    protected final JMenuItem removeReference = new LocalizedMenuItem("TreeADD.RemoveReference",
                                                                ActionCommands.REMOVE_REFERENCE);
    protected final TreeADDPotential rootTreeADDPotential;
    protected JTree jTree;
    protected boolean readOnlyMode = true;
    // Variables of the treeADDPotential root of the tree
    protected List<Variable> treeVariables;
    private final StringDatabase stringDatabase = StringDatabase.getUniqueInstance();
    // when clicking a branch you can set a potential or add a subtree to that
    // branch
    protected final JMenu addSubtree = new JMenu(stringDatabase.getString("TreeADD.AddSubtree"));
    protected final JMenu changeRootVariable = new JMenu(stringDatabase.getString("TreeADD.ChangeVariable"));
    // Mouse event detection
    private int xx, yy;
    private final Node node;
    /** When this editor shows a subtree of a larger tree: the labels of the rest of that tree. */
    private Set<String> labelsAround = Set.of();
    /** When this editor shows a subtree of a larger tree: the variables its branches above leave with one state. */
    private Set<Variable> variablesAnsweredAbove = Set.of();
    
    /**
     * Creates the editor on a copy of the first potential of {@code node}, which must be a {@code TreeADDPotential}.
     *
     * @param readOnly whether the editor starts in read-only mode; see {@link #setReadOnly(boolean)}
     */
    public TreeADDEditorPanel(TreeADDCellRenderer cellRenderer, Node node, boolean readOnly) {
        // A copy of the potential
        this.node = node;
        this.rootTreeADDPotential = new TreeADDPotential((TreeADDPotential) node.getPotentials().getFirst());
        setupUserInterface(cellRenderer);
        
        setReadOnly(readOnly);
    }
    
    /**
     * Creates an editor that starts editable, on a copy of the first potential of {@code node}, which must be a
     * {@code TreeADDPotential}.
     */
    public TreeADDEditorPanel(TreeADDCellRenderer cellRenderer, Node node) {
        this(cellRenderer, node, false);
    }
    
    /**
     * Creates the editor on {@code treeADDPotential} itself, not on a copy, so the changes are made on it; {@code node}
     * gives the network of its variables.
     *
     * @param readOnly whether the editor starts in read-only mode; see {@link #setReadOnly(boolean)}
     */
    public TreeADDEditorPanel(TreeADDCellRenderer cellRenderer, Node node, TreeADDPotential treeADDPotential, boolean readOnly) {
        this.rootTreeADDPotential = treeADDPotential;
        this.node = node;
        setupUserInterface(cellRenderer);
        
        setReadOnly(readOnly);
    }
    
    /**
     * Creates an editor that starts editable, on {@code treeADDPotential} itself, not on a copy.
     */
    public TreeADDEditorPanel(TreeADDCellRenderer cellRenderer, Node node, TreeADDPotential treeADDPotential) {
        this(cellRenderer, node, treeADDPotential, false);
    }
    
    private void setupUserInterface(TreeADDCellRenderer cellRenderer) {
        TreeADDModel model = new TreeADDModel(rootTreeADDPotential);
        jTree = new JTree(model);
        jTree.getSelectionModel().setSelectionMode(TreeSelectionModel.SINGLE_TREE_SELECTION);
        jTree.addTreeExpansionListener(new TreeADDExpansionAdapter(this));
        jTree.addTreeWillExpandListener(new TreeADDWillExpandAdapter(this));
        // Allows JTree nodes to accept CR/LF codes
        jTree.setShowsRootHandles(true);
        jTree.setRowHeight(0);
        jTree.setCellRenderer(cellRenderer);
        jTree.setUI(new TreeADDUserInterface());
        for (int i = 0; i < jTree.getRowCount(); i++) {
            jTree.expandRow(i);
        }
        setViewportView(jTree);
        jTree.addMouseListener(new TreeADDMouseAdapter(this));
        contextualMenu.setInvoker(jTree);
        // menu to create the root treeADD start painting the tree
        submenuAddStartTree.setText(stringDatabase.getString("TreeADD.StartNode"));
    }
    
    /**
     * Returns the tree being edited, with the changes made so far.
     */
    public TreeADDPotential getTreePotential() {
        return rootTreeADDPotential;
    }
    
    /**
     * Expands the children of the node that the user has just expanded.
     */
    public void treeExpanded(TreeExpansionEvent event) {
        TreePath treepath = event.getPath();
        Object tn1 = treepath.getLastPathComponent();
        TreeADDModel model = (TreeADDModel) jTree.getModel();
        if (!model.isLeaf(tn1)) {// the object is a tree or a branch
            // Expand path adding branches to the treeADD path
            for (int i = 0; i < model.getChildCount(tn1); i++) {
                Object child = model.getChild(tn1, i);// a branch, or the potential of a branch
                jTree.expandPath(treepath.pathByAddingChild(child));
            }
        }
    }
    
    /**
     * Fills the context menu of a question with the entry to change the variable it asks for, which offers the other
     * variables the tree can ask for; the menu stays empty when there is none.
     */
    protected void setContextualMenuTreeADD(MouseEvent e, TreeADDQuestion question) {
        contextualMenu.removeAll();
        changeRootVariable.removeAll();
        List<Variable> newPosibleRootVariables = TreeADDPotential.variablesToAskFor(
                rootTreeADDPotential.getVariables(), rootTreeADDPotential.getConditionedVariable());
        newPosibleRootVariables.remove(question.getVariable());
        if (!newPosibleRootVariables.isEmpty()) {
            for (Variable variable : newPosibleRootVariables) {
                JMenuItem posibleRootVariable = new JMenuItem(variable.getName());
                posibleRootVariable.addActionListener(this);
                posibleRootVariable.setActionCommand(ActionCommands.CHANGE_ROOT_VARIABLE);
                changeRootVariable.add(posibleRootVariable);
            }
            contextualMenu.add(changeRootVariable);
        }
    }
    
    /**
     * Fills the context menu of a branch with the entries that apply to it: add a subtree, when the branch ends in a
     * leaf of its own and some variable can still be asked for; remove its own subtree; join states or, when it has
     * several, separate them, for a variable with states; split the interval or, when it is not the whole domain,
     * change it, for a numeric variable; set or remove its label; and set or remove a reference.
     */
    protected void setContextualMenuBranch(MouseEvent e, TreeADDBranch branch, TreePath branchPath) {
        contextualMenu.removeAll();
        addSubtree.removeAll();
        associateStates.removeAll();
        dissociateStates.removeAll();
        removeSubtree.removeAll();
        splitInterval.removeAll();
        changeInterval.removeAll();
        
        List<Variable> possibleRootVariables = possibleRootVariables(branch, branchPath, rootTreeADDPotential);
        possibleRootVariables.removeAll(variablesAnsweredAbove);
        Variable askedVariable = askedVariableOf(branchPath);
        
        boolean endsInASubtree = branch.getEnd() instanceof BranchEnd.Subtree;
        // if {variables}-{rootVariable}-{conditionedVariable} is not empty
        // so you can add also a subtree to the branch
        if (!possibleRootVariables.isEmpty() && !endsInASubtree && !branch.isReference()) {
            for (Variable variable : possibleRootVariables) {
                // To add possible rootVariables popups
                JMenuItem posibleRootVariable = new JMenuItem(variable.getName());
                posibleRootVariable.setActionCommand(ActionCommands.ADD_SUBTREE);
                posibleRootVariable.addActionListener(this);
                addSubtree.add(posibleRootVariable);
            }
            contextualMenu.add(addSubtree);
            contextualMenu.add(new JSeparator());
        }
        // remove subtree
        if (endsInASubtree) {
            contextualMenu.add(removeSubtree);
            contextualMenu.add(new JSeparator());
        }
        // dissociate branches
        if (askedVariable.getVariableType() == VariableType.FINITE_STATES
                || askedVariable.getVariableType() == VariableType.DISCRETIZED) {
            // joining branches
            contextualMenu.add(associateStates);
            if (branch.getBranchStates().size() > 1) {
                contextualMenu.add(dissociateStates);
            }
        } else if (askedVariable.getVariableType() == VariableType.NUMERIC) {
            // Split intervals
            contextualMenu.add(splitInterval);
            // Change interval
            double minDomainLimit = askedVariable.getPartitionedInterval().getMin();
            double maxDomainLimit = askedVariable.getPartitionedInterval().getMax();
            double min = branch.getLowerBound().getLimit();
            double max = branch.getUpperBound().getLimit();
            if (minDomainLimit != min || maxDomainLimit != max) {
                contextualMenu.add(changeInterval);
            }
        }
        if (!branch.isReference() && !branch.isLabeled()) {
            contextualMenu.add(new JSeparator());
            contextualMenu.add(setLabel);
        }
        if (branch.isLabeled()) {
            contextualMenu.add(new JSeparator());
            contextualMenu.add(removeLabel);
        }
        
        if (!SetReferenceDialog.labelsThatCanBeReferencedBy(branch, rootTreeADDPotential.getVariables(),
                                                             rootTreeADDPotential).isEmpty()) {
            contextualMenu.add(new JSeparator());
            contextualMenu.add(setReference);
        }
        if (branch.isReference()) {
            contextualMenu.add(new JSeparator());
            contextualMenu.add(removeReference);
        }
    }
    
    /**
     * Fills the context menu of the leaf potential of {@code branch} with the entries to edit it, to add variables to
     * it when some can be added, and to remove variables from it when it has more than one.
     */
    protected void setContextualMenuPotential(MouseEvent e, TreeADDBranch branch, TreePath branchPath) {
        contextualMenu.removeAll();
        addVariables.removeAll();
        removeVariables.removeAll();
        
        Potential potential = branch.getLeaf();
        List<Variable> addableVariables = branch.getAddableVariables(rootTreeADDPotential.getVariables(),
                                                                     askedVariableOf(branchPath));
        // Remove also those variables that a branch above has left with a single state
        addableVariables.removeAll(variablesLeftWithASingleState(branchPath, rootTreeADDPotential));
        addableVariables.removeAll(variablesAnsweredAbove);
        
        contextualMenu.add(editPotential);
        contextualMenu.add(new JSeparator());
        // Adding Variables to potential
        if (!addableVariables.isEmpty()) {
            contextualMenu.add(addVariables);
        }
        // remove potential variables
        if (potential.getVariables().size() > 1) {
            contextualMenu.add(removeVariables);
        }
    }
    
    /**
     * Returns the variables that can be the root variable of a subtree added to {@code branch}: those the tree can ask
     * for, except the root variable of the branch and those that a branch above has left with a single state.
     *
     * @param root the tree at the top of the path
     */
    static List<Variable> possibleRootVariables(TreeADDBranch branch, TreePath branchPath, TreeADDPotential root) {
        Potential leaf = branch.getLeaf();
        List<Variable> possibleRootVariables = TreeADDPotential.variablesToAskFor(
                root.getVariables(), leaf != null ? leaf.getConditionedVariable() : root.getConditionedVariable());
        // Except the current root variable
        possibleRootVariables.remove(askedVariableOf(branchPath));
        
        // Remove also those variables that a branch above has left with a single state
        possibleRootVariables.removeAll(variablesLeftWithASingleState(branchPath, root));
        
        return possibleRootVariables;
    }

    /** The question at the end of {@code path}: the one at the root of the tree, or a subtree. */
    static TreeADDQuestion questionAt(TreePath path) {
        Object node = path.getLastPathComponent();
        return node instanceof TreeADDPotential tree ? tree.getRoot() : (TreeADDQuestion) node;
    }
    
    /** The variable that the question the branch at {@code branchPath} hangs from asks for. */
    static Variable askedVariableOf(TreePath branchPath) {
        return questionAt(branchPath.getParentPath()).getVariable();
    }
    
    /** The variables of what {@code branch}, a branch of {@code tree}, ends in: those of the tree for a subtree. */
    static List<Variable> variablesOfTheEndOf(TreeADDBranch branch, TreeADDPotential tree) {
        return branch.getSubtree() != null ? tree.getVariables() : branch.getLeaf().getVariables();
    }
    
    /** A new branch with {@code states} that ends in a copy, for this tree, of what {@code branch} ends in. */
    private TreeADDBranch withACopyOfTheEndOf(TreeADDBranch branch, List<State> states) {
        return branch.getSubtree() != null
               ? new TreeADDBranch(states, rootTreeADDPotential.copyForThisTree(branch.getSubtree()))
               : new TreeADDBranch(states, rootTreeADDPotential.copyForThisTree(branch.getLeaf()));
    }
    
    /** A new branch from {@code lower} to {@code upper} that ends in a copy, for this tree, of what {@code branch} ends in. */
    private TreeADDBranch withACopyOfTheEndOf(TreeADDBranch branch, Threshold lower, Threshold upper) {
        return branch.getSubtree() != null
               ? new TreeADDBranch(lower, upper, rootTreeADDPotential.copyForThisTree(branch.getSubtree()))
               : new TreeADDBranch(lower, upper, rootTreeADDPotential.copyForThisTree(branch.getLeaf()));
    }
    
    /**
     * The variables with states, or discretized, that a branch above the one at {@code branchPath} has left with a
     * single state: asking for them again below adds nothing (error 160 of the pending list).
     *
     * @param root the tree at the top of the path
     */
    static Set<Variable> variablesLeftWithASingleState(TreePath branchPath, TreeADDPotential root) {
        Set<Variable> variables = new HashSet<>();
        TreePath parentPath = branchPath.getParentPath(); // treeADD
        while (parentPath.getLastPathComponent() != root) {
            TreePath grandParentPath = parentPath.getParentPath();// branch
            if (grandParentPath.getLastPathComponent() instanceof TreeADDBranch treeBranch
                    && (askedVariableOf(grandParentPath).getVariableType() == VariableType.FINITE_STATES
                        || askedVariableOf(grandParentPath).getVariableType() == VariableType.DISCRETIZED)
                    && treeBranch.getBranchStates().size() == 1) {
                variables.add(askedVariableOf(grandParentPath));
            }
            parentPath = grandParentPath;
        }
        return variables;
    }
    
    /**
     * The states that {@code variable} has at the branch at {@code branchPath}: those of the nearest branch above
     * that splits on it, whatever their number.
     *
     * @param root the tree at the top of the path
     *
     * @return those states, or null if no branch above splits on {@code variable}
     */
    static List<State> statesLeftAbove(TreePath branchPath, Variable variable, TreeADDPotential root) {
        TreePath parentPath = branchPath.getParentPath(); // treeADD
        while (parentPath.getLastPathComponent() != root) {
            TreePath grandParentPath = parentPath.getParentPath();// branch
            if (grandParentPath.getLastPathComponent() instanceof TreeADDBranch treeADDBranch
                    && askedVariableOf(grandParentPath) == variable) {
                return treeADDBranch.getBranchStates();
            }
            parentPath = grandParentPath;
        }
        return null;
    }
    
    /**
     * Runs the action of the context menu entry chosen, or of a double click, on the row where the mouse was. An action
     * chosen on a potential acts on the branch above it, except changing the root variable of a tree. Afterwards, gives
     * a copy of the potential to the branches whose reference has lost its label.
     */
    @Override public void actionPerformed(ActionEvent ae) {
        String actionComand = ae.getActionCommand();
        TreePath path = jTree.getPathForLocation(xx, yy);
        if (path == null) {
            return;
        }
        Object node = path.getLastPathComponent();
        // Most actions target a branch, not the leaf Potential — navigate to the parent branch.
        // Skip this for CHANGE_ROOT_VARIABLE which operates on the root TreeADDPotential itself.
        if ((node instanceof Potential || node instanceof TreeADDQuestion)
                && !ActionCommands.CHANGE_ROOT_VARIABLE.equals(actionComand)) {
            path = path.getParentPath();
            if (path == null) {
                return;
            }
            node = path.getLastPathComponent();
        }
        switch (actionComand) {
            case ActionCommands.ADD_SUBTREE ->
                addSubtree(ae, (TreeADDBranch) node, path);
            case ActionCommands.EDIT_POTENTIAL -> {
                try {
                    editPotential(ae, (TreeADDBranch) node, path);
                } catch (ThereIsNoPotentialInNodeException e) {
                    throw new UnrecoverableException(e);
                }
            }
            case ActionCommands.CHANGE_ROOT_VARIABLE ->
                    changeRootVariable(ae, questionAt(path), path);
            case ActionCommands.JOIN_BRANCHES ->
                associateStates(ae, (TreeADDBranch) node, path);
            case ActionCommands.REMOVE_SUBTREE ->
                removeSubtree(ae, (TreeADDBranch) node, path);
            case ActionCommands.ADD_VARIABLES ->
                addVariablesToPotential(ae, (TreeADDBranch) node, path);
            case ActionCommands.REMOVE_STATES -> {
                try {
                    dissociateStates(ae, (TreeADDBranch) node, path);
                } catch (RemovingAllStatesIsNotAllowedException e) {
                    throw new UnrecoverableException(e);
                }
            }
            case ActionCommands.REMOVE_VARIABLES ->
                removeVariablesFromPotential(ae, (TreeADDBranch) node, path);
            case ActionCommands.SPLIT_INTERVAL -> {
                // node must be a branch
                try {
                    splitInterval(ae, (TreeADDBranch) node, path);
                } catch (InvalidLimitInTreeADDException | TriedToSplitIntervalOutsideBoundsException e) {
                    throw new UnrecoverableException(e);
                }
            }
            case ActionCommands.CHANGE_INTERVAL -> {
                try {
                    changeInterval(ae, (TreeADDBranch) node, path);
                } catch (InvalidArgumentException | ChangeDomainOfTreeADDIsNotAllowedException e) {
                    throw new UnrecoverableException(e);
                }
            }
            case ActionCommands.SET_LABEL -> setLabel(ae, (TreeADDBranch) node, path);
            case ActionCommands.REMOVE_LABEL -> removeLabel(ae, (TreeADDBranch) node, path);
            case ActionCommands.SET_REFERENCE -> setReference(ae, (TreeADDBranch) node, path);
            case ActionCommands.REMOVE_REFERENCE -> removeReference(ae, (TreeADDBranch) node, path);
            default -> throw new UnreachableException(new UnexpectedMenuActionException(actionComand));
        }
        copyThePotentialOfReferencesWithoutLabel();
    }
    
    /**
     * Gives each branch that references a label no longer in the tree, because the label or its branch has been
     * removed, its own copy of the potential it used.
     */
    private void copyThePotentialOfReferencesWithoutLabel() {
        if (rootTreeADDPotential.copyThePotentialOfReferencesWithoutLabel(labelsAround)) {
            ((TreeADDModel) jTree.getModel()).notifyTreeStructureChanged(new TreePath(rootTreeADDPotential));
            for (int i = 0; i < jTree.getRowCount(); i++) {
                jTree.expandRow(i);
            }
        }
    }
    
    /**
     * Asks the user for new bounds of the interval of {@code branch} and applies them to it and to the neighbouring
     * branches of the same tree. A bound outside the domain of the variable, or past the other current bound of the
     * branch, throws an {@link InvalidArgumentException}.
     *
     * @throws ChangeDomainOfTreeADDIsNotAllowedException if the new interval would include an end of the domain of the
     *                                                    variable that the domain leaves out
     */
    private void changeInterval(ActionEvent ae, TreeADDBranch branch, TreePath path) throws ChangeDomainOfTreeADDIsNotAllowedException {
        
        TreePath parentPath = path.getParentPath();
        TreeADDQuestion parentQuestion = questionAt(parentPath);
        Variable askedVariable = parentQuestion.getVariable();
        ChangeIntervalDialog dialog = new ChangeIntervalDialog(ComponentUtilities.getOwner(this), branch, parentQuestion);
        TreeADDModel model = (TreeADDModel) jTree.getModel();
        boolean minBelongsToLeft = false;
        boolean maxBelongsToLeft = false;
        double minDomainLimit = askedVariable.getPartitionedInterval().getMin();
        double maxDomainLimit = askedVariable.getPartitionedInterval().getMax();
        boolean isLeftClosed = askedVariable.getPartitionedInterval().isLeftClosed(); // true
        // ->
        // [)
        boolean isRightClosed = askedVariable.getPartitionedInterval().isRightClosed();
        boolean minBelongsToLeftDomain = !isLeftClosed;
        boolean maxBelongsToLeftDomain = isRightClosed;
        if (dialog.requestValues() != OkCancelDialog.ChosenOption.Ok) {
            return;
        }
        ChangeIntervalPanel panel = dialog.getChangeIntervalPanel();
        Double lowerBound = Double.parseDouble(panel.getMin().getText());
        Double upperBound = Double.parseDouble(panel.getMax().getText());
        JComboBox<String> minLimit = panel.minBelongsToLeft();// ( or [
        if (minLimit.getSelectedItem() == "(") {
            minBelongsToLeft = true;
        } else if (minLimit.getSelectedItem() == "[") {
            minBelongsToLeft = false;
        }
        JComboBox<String> maxLimit = panel.maxBelongsToLeft();// ) or ]
        if (maxLimit.getSelectedItem() == ")") {
            maxBelongsToLeft = false;
        } else if (maxLimit.getSelectedItem() == "]") {
            maxBelongsToLeft = true;
        }
        List<TreeADDBranch> parentBranches = parentQuestion.getBranches();
        int branchIndex = 0;
        for (int i = 0; i < parentBranches.size(); i++) {
            if (parentBranches.get(i).equals(branch)) {
                branchIndex = i;
            }
        }
        
        
        // limit situations
        if (lowerBound < minDomainLimit) {
            throw new InvalidArgumentException(lowerBound, "lower bound", "must be bigger or equal to the lower bound of the domain (" + minDomainLimit + ")");
        }
        if (upperBound > maxDomainLimit) {
            throw new InvalidArgumentException(upperBound, "upper bound", "must be less or equal to the upper bound of the domain (" + maxDomainLimit + ")");
        }
        if (lowerBound > branch.getUpperBound().getLimit()) {
            throw new InvalidArgumentException(lowerBound, "lower bound", "must be less or equal to the upper bound of the branch's upper bound (" + branch.getUpperBound()
                                                                                                                                                           .getLimit() + ")");
        }
        if (upperBound < branch.getLowerBound().getLimit()) {
            throw new InvalidArgumentException(lowerBound, "upper bound", "must be bigger or equal to the upper bound of the branch's lower bound (" + branch.getLowerBound()
                                                                                                                                                             .getLimit() + ")");
        }
        boolean triesToChangeDomain =
                upperBound > maxDomainLimit
                        || lowerBound < minDomainLimit
                        || (upperBound == maxDomainLimit && !maxBelongsToLeftDomain && maxBelongsToLeft)
                        || (lowerBound == minDomainLimit && minBelongsToLeftDomain && !minBelongsToLeft);
        if (triesToChangeDomain) {
            throw new ChangeDomainOfTreeADDIsNotAllowedException();
        }
        
        // max limit
        if (!(
                upperBound == branch.getUpperBound().getLimit() && maxBelongsToLeft == branch.getUpperBound()
                                                                                             .belongsToLeft()
        )) {
            List<TreeADDBranch> followingBranches = new ArrayList<TreeADDBranch>();
            parentBranches.get(branchIndex).setUpperBound(new Threshold(upperBound, maxBelongsToLeft));
            if (branchIndex != parentBranches.size()) {
                // branch selected to change interval is not the last
                // one
                for (int i = branchIndex + 1; i < parentBranches.size(); i++) {
                    followingBranches.add(parentBranches.get(i));
                }
                for (int i = 0; i < followingBranches.size(); i++) {
                    if (upperBound.equals(followingBranches.get(i).getUpperBound().getLimit())
                            && maxBelongsToLeft == followingBranches.get(i).getUpperBound().belongsToLeft()) {
                        for (int j = branchIndex + 1; j <= i + branchIndex + 1; j++) {
                            parentBranches.remove(branchIndex + 1);
                        }
                        break;
                    } else if (upperBound.equals(followingBranches.get(i).getUpperBound().getLimit())
                            && !followingBranches.get(i).getUpperBound().belongsToLeft() && maxBelongsToLeft) {
                        for (int j = branchIndex + 1; j <= i + branchIndex + 1; j++) {
                            parentBranches.remove(branchIndex + 1);
                        }
                        // Change the next
                        if (i + branchIndex + 1 <= parentBranches.size()) {
                            parentBranches.get(branchIndex + 1).getLowerBound().setBelongsToLeft(true);
                        }
                        break;
                    } else if (upperBound.equals(followingBranches.get(i).getUpperBound().getLimit())
                            && followingBranches.get(i).getUpperBound().belongsToLeft() && !maxBelongsToLeft) {
                        for (int j = branchIndex + 1; j <= i + branchIndex; j++) {
                            parentBranches.remove(branchIndex + 1);
                        }
                        // Change the next
                        if (i + branchIndex + 1 <= parentBranches.size()) {
                            parentBranches.get(branchIndex + 1).setLowerBound(new Threshold(upperBound, false));
                        }
                        break;
                    } else if (upperBound < followingBranches.get(i).getUpperBound().getLimit()) {
                        for (int j = branchIndex + 1; j <= i + branchIndex; j++) {
                            parentBranches.remove(branchIndex + 1);
                        }
                        parentBranches.get(branchIndex + 1)
                                      .setLowerBound(new Threshold(upperBound, maxBelongsToLeft));
                        break;
                    }
                }
            }
        }
        // min limit
        if (!(
                lowerBound == branch.getLowerBound().getLimit() && minBelongsToLeft == branch
                        .getLowerBound().belongsToLeft()
        )) {
            ArrayList<TreeADDBranch> previousBranches = new ArrayList<TreeADDBranch>();
            parentBranches.get(branchIndex).setLowerBound(new Threshold(lowerBound, minBelongsToLeft));
            if (branchIndex != 0) {// branch selected to change
                // interval is not the first
                // one
                for (int i = branchIndex - 1; i >= 0; i--) {
                    previousBranches.add(parentBranches.get(i));
                }
            }
            ArrayList<TreeADDBranch> aux = new ArrayList<TreeADDBranch>();
            int initialParentSize = parentBranches.size();
            for (int i = parentBranches.size() - 1; i >= 0; i--) {
                aux.add(parentBranches.get(i));
            }
            int auxIndex = parentBranches.size() - 1 - branchIndex;
            for (int i = 0; i < previousBranches.size(); i++) {
                if (lowerBound.equals(previousBranches.get(i).getLowerBound().getLimit())
                        && minBelongsToLeft == previousBranches.get(i).getLowerBound().belongsToLeft()) {
                    for (int j = auxIndex + 1; j <= i + (auxIndex + 1); j++) {
                        aux.remove(auxIndex + 1);
                    }
                    break;
                } else if (lowerBound.equals(previousBranches.get(i).getLowerBound().getLimit())
                        && !previousBranches.get(i).getLowerBound().belongsToLeft() && minBelongsToLeft) {
                    for (int j = auxIndex + 1; j <= i + (auxIndex + 1); j++) {
                        aux.remove(auxIndex + 1);
                    }
                    // Change the next
                    if (i + auxIndex + 1 <= parentBranches.size()) {
                        aux.get(auxIndex + 1).getUpperBound().setBelongsToLeft(true);
                    }
                    break;
                } else if (lowerBound.equals(previousBranches.get(i).getLowerBound().getLimit())
                        && previousBranches.get(i).getLowerBound().belongsToLeft() && !minBelongsToLeft) {
                    for (int j = auxIndex + 1; j <= i + (auxIndex + 1); j++) {
                        aux.remove(auxIndex + 1);
                    }
                    // Change the next
                    if (i + auxIndex + 1 <= parentBranches.size()) {
                        aux.get(auxIndex + 1).getUpperBound().setBelongsToLeft(false);
                    }
                    break;
                } else if (lowerBound > previousBranches.get(i).getLowerBound().getLimit()) {
                    for (int j = auxIndex + 1; j <= i + auxIndex; j++) {
                        aux.remove(auxIndex + 1);
                    }
                    aux.get(auxIndex + 1).setUpperBound(new Threshold(lowerBound, minBelongsToLeft));
                    break;
                }
            }
            for (int i = aux.size() - 1; i >= 0; i--) {
                parentBranches.set(i, aux.get(aux.size() - 1 - i));
            }
            for (int i = aux.size(); i < initialParentSize; i++) {
                parentBranches.remove(aux.size());
            }
        }
        model.notifyTreeStructureChanged(parentPath);
        for (int i = 0; i < jTree.getRowCount(); i++) {
            jTree.expandRow(i);
        }
    }
    
    private enum SplitSide {
        LEFT_SIDE_OF_FIRST,
        RIGHT_SIDE_OF_SECOND,
        IN_BETWEEN_FIRST_AND_SECOND,
    }
    
    /**
     * Asks the user for a threshold and splits the interval of {@code branch}, whose root variable is numeric, into two
     * branches at it; one of them gets a copy of the potential.
     *
     * @throws InvalidLimitInTreeADDException             if the threshold equals a bound of the interval and falls on
     *                                                    the same side as it
     * @throws TriedToSplitIntervalOutsideBoundsException if the threshold is outside the interval
     */
    private void splitInterval(ActionEvent ae, TreeADDBranch branch, TreePath path) throws InvalidLimitInTreeADDException, TriedToSplitIntervalOutsideBoundsException {
        TreePath parentPath = path.getParentPath();
        TreeADDQuestion parentQuestion = questionAt(parentPath);
        Variable askedVariable = parentQuestion.getVariable();
        SplitIntervalDialog dialog = new SplitIntervalDialog(ComponentUtilities.getOwner(this));
        TreeADDModel model = (TreeADDModel) jTree.getModel();
        if (dialog.requestValues() != OkCancelDialog.ChosenOption.Ok) {
            return;
        }
        boolean belongsToLeft = false;
        SplitIntervalPanel panel = dialog.getJPanelSplitInterval();
        if (panel.belongsToLeft().isSelected()) {
            belongsToLeft = true;
        } else if (panel.belongsToRight().isSelected()) {
            belongsToLeft = false;
        }
        double introducedLimit = Double.parseDouble(panel.getLimit().getText());
        Threshold minFirstInterval = branch.getLowerBound();
        Threshold maxSecondInterval = branch.getUpperBound();
        List<TreeADDBranch> parentBranches = parentQuestion.getBranches();
        List<TreeADDBranch> newBranches = new ArrayList<TreeADDBranch>();
        // Top variable domain
        double minDomainLimit = askedVariable.getPartitionedInterval().getMin();
        double maxDomainLimit = askedVariable.getPartitionedInterval().getMax();
        boolean isLeftClosed = askedVariable.getPartitionedInterval().isLeftClosed(); // true
        // ->
        // [)
        boolean isRightClosed = askedVariable.getPartitionedInterval().isRightClosed();
        boolean minBelongsToLeftDomain = !isLeftClosed;
        boolean maxBelongsToLeftDomain = isRightClosed;
        if (minFirstInterval.getLimit() == introducedLimit && minFirstInterval.belongsToLeft() == belongsToLeft) {
            throw new InvalidLimitInTreeADDException(minFirstInterval, introducedLimit);
        }
        if (maxSecondInterval.getLimit() == introducedLimit && maxSecondInterval.belongsToLeft() == belongsToLeft) {
            throw new InvalidLimitInTreeADDException(maxSecondInterval, introducedLimit);
        }
        SplitSide splitSide;
        if (minFirstInterval.getLimit() == introducedLimit && !minFirstInterval.belongsToLeft() && belongsToLeft) {
            splitSide = SplitSide.LEFT_SIDE_OF_FIRST;
        } else if (maxSecondInterval.getLimit() == introducedLimit && maxSecondInterval.belongsToLeft() && !belongsToLeft) {
            splitSide = SplitSide.RIGHT_SIDE_OF_SECOND;
        } else if (minFirstInterval.isBelow(introducedLimit) && maxSecondInterval.isAbove(introducedLimit)) {
            splitSide = SplitSide.IN_BETWEEN_FIRST_AND_SECOND;
        } else {
            throw new TriedToSplitIntervalOutsideBoundsException();
        }
        boolean isChangingVariableDomain = (minDomainLimit == minFirstInterval.getLimit() && introducedLimit == minFirstInterval
                .getLimit() && minBelongsToLeftDomain && belongsToLeft) || (maxDomainLimit == maxSecondInterval.getLimit()
                && introducedLimit == maxSecondInterval.getLimit() && !maxBelongsToLeftDomain
                && !belongsToLeft);
        TreeADDBranch leftBranchToAdd = null;
        TreeADDBranch rightBranchToAdd = null;
        switch (splitSide) {
            case LEFT_SIDE_OF_FIRST -> {
                minFirstInterval.setBelongsToLeft(true);
                leftBranchToAdd = withACopyOfTheEndOf(branch, new Threshold(minFirstInterval.getLimit(), false),
                                                      new Threshold(minFirstInterval.getLimit(), true));
                rightBranchToAdd = branch;
            }
            case RIGHT_SIDE_OF_SECOND -> {
                maxSecondInterval.setBelongsToLeft(false);
                leftBranchToAdd = branch;
                rightBranchToAdd = withACopyOfTheEndOf(branch, new Threshold(maxSecondInterval.getLimit(), false),
                                                       new Threshold(maxSecondInterval.getLimit(), true));
            }
            case IN_BETWEEN_FIRST_AND_SECOND -> {
                Threshold maxFirstInterval = new Threshold(introducedLimit, belongsToLeft);
                Threshold minSecondInterval = new Threshold(introducedLimit, belongsToLeft);
                // The end of a reference belongs to the branch it references: the left half gets a copy too
                if (branch.isReference()) {
                    leftBranchToAdd = withACopyOfTheEndOf(branch, minFirstInterval, maxFirstInterval);
                } else if (branch.getSubtree() != null) {
                    leftBranchToAdd = new TreeADDBranch(minFirstInterval, maxFirstInterval, branch.getSubtree());
                } else {
                    leftBranchToAdd = new TreeADDBranch(minFirstInterval, maxFirstInterval, branch.getLeaf());
                }
                rightBranchToAdd = withACopyOfTheEndOf(branch, minSecondInterval, maxSecondInterval);
            }
        }
        for (TreeADDBranch parentBranch : parentBranches) {
            if (branch == parentBranch) {
                newBranches.add(leftBranchToAdd);
                newBranches.add(rightBranchToAdd);
            } else {
                newBranches.add(parentBranch);
            }
        }
        parentQuestion.setBranches(newBranches);
        model.notifyTreeStructureChanged(parentPath);
        for (int i = 0; i < jTree.getRowCount(); i++) {
            jTree.expandRow(i);
        }
        if (isChangingVariableDomain) {
            JOptionPane.showMessageDialog(this.getParent(), "Be careful, you changed variable domain");
        }
    }
    
    /**
     * Replaces the subtree of {@code branch} with a uniform potential.
     */
    private void removeSubtree(ActionEvent ae, TreeADDBranch branch, TreePath path) {
        if (branch.getSubtree() == null) {
            Potential leaf = branch.getLeaf();
            throw new UnreachableException(new WrongClassException(TreeADDQuestion.class,
                                                                   leaf == null ? null : leaf.getClass()));
        }
        List<Variable> potentialVariables = new ArrayList<Variable>();
        if (rootTreeADDPotential.getPotentialRole() == PotentialRole.CONDITIONAL_PROBABILITY) {
            Variable conditionedVariable = rootTreeADDPotential.getVariables().get(0);
            potentialVariables.add(conditionedVariable);
            //Empty else
        /*    
        } else if (parentTreeADD.isUtility()) {
            // potentialVariables.add(parentTreeADD.getUtilityVariable());
        }
        */
        }
        //
        UniformPotential newPotential = new UniformPotential(potentialVariables, rootTreeADDPotential.getPotentialRole());
        /*
        if (parentTreeADD.getPotentialRole() == PotentialRole.UTILITY) {
            newPotential.setUtilityVariable(parentTreeADD.getUtilityVariable());
        }
        */
        //
        branch.setLeaf(newPotential);
        TreeADDModel model = (TreeADDModel) jTree.getModel();
        model.notifyTreeStructureChanged(path);
        for (int i = 0; i < jTree.getRowCount(); i++) {
            jTree.expandRow(i);
        }
    }
    
    private void addVariablesToPotential(ActionEvent ae, TreeADDBranch branch, TreePath path) {
        AddVariablesDialog dialog = new AddVariablesDialog(ComponentUtilities.getOwner(this), branch,
                                                           questionAt(path.getParentPath()),
                                                           rootTreeADDPotential.getVariables());
        TreeADDModel model = (TreeADDModel) jTree.getModel();
        if (dialog.requestValues() == OkCancelDialog.ChosenOption.Ok) {
            Potential potential = branch.getLeaf();
            for (Variable newVariable : dialog.getJPanelVariables().getSelectedVariables()) {
                potential = potential.addVariable(newVariable);
            }
            branch.setLeaf(potential);
            model.notifyTreeInsert(path, potential);
            model.notifyTreeStructureChanged(path);
            jTree.expandPath(path);
        }
    }
    
    /**
     * Removes the variables the user chooses from the potential of {@code branch}, which is replaced by a uniform
     * potential over the remaining ones.
     */
    private void removeVariablesFromPotential(ActionEvent ae, TreeADDBranch branch, TreePath path) {
        RemoveVariablesDialog dialog = new RemoveVariablesDialog(ComponentUtilities.getOwner(this), branch,
                                                                 questionAt(path.getParentPath()));
        TreeADDModel model = (TreeADDModel) jTree.getModel();
        if (dialog.requestValues() == OkCancelDialog.ChosenOption.Ok) {
            List<JCheckBox> checkBoxes = ((RemoveVariablesCheckBoxPanel) dialog.getJPanelVariables()).getCheckBoxes();
            List<Variable> variablesToEliminate = new ArrayList<Variable>();
            List<Variable> branchVariables = branch.getLeaf().getVariables();
            for (JCheckBox checkBox : checkBoxes) {
                if (checkBox.isSelected()) {
                    String variableName = checkBox.getText();
                    for (Variable variable : branchVariables) {
                        if (variable.getName() == variableName) {
                            variablesToEliminate.add(variable);
                        }
                    }
                }
            }
            for (Variable variable : variablesToEliminate) {
                branchVariables.remove(variable);
            }
            UniformPotential newPotential = new UniformPotential(branchVariables, rootTreeADDPotential.getPotentialRole());
            /*
            if (parentTreeADD.isUtility()) {
                newPotential.setUtilityVariable(parentTreeADD.getUtilityVariable());
            }
            */
            //
            branch.setLeaf(newPotential);
            model.notifyTreeInsert(path, newPotential);
            model.notifyTreeStructureChanged(path);
            jTree.expandPath(path);
        }
    }
    
    /**
     * Moves the states the user chooses out of {@code branch} into a new branch of the same tree, which gets a copy of
     * the potential.
     *
     * @throws RemovingAllStatesIsNotAllowedException if the user chooses all the states of the branch
     */
    private void dissociateStates(ActionEvent ae, TreeADDBranch branch, TreePath path) throws RemovingAllStatesIsNotAllowedException {
        if (!(branch instanceof TreeADDBranch)) {
            throw new UnreachableException(new WrongClassException(TreeADDBranch.class, branch == null ? null : branch.getClass()));
        }
        TreeADDQuestion parentQuestion = questionAt(path.getParentPath());
        RemoveStatesDialog dialog = new RemoveStatesDialog(ComponentUtilities.getOwner(this), branch, parentQuestion);
        TreeADDModel model = (TreeADDModel) jTree.getModel();
        if (dialog.requestValues() != OkCancelDialog.ChosenOption.Ok) {
            return;
        }
        List<JCheckBox> checkBoxes = ((RemoveStatesCheckBoxPanel) dialog.getJPanelRemoveStates()).getCheckBoxes();
        List<State> statesToEliminate = new ArrayList<State>();
        for (JCheckBox checkBox : checkBoxes) {
            if (checkBox.isSelected()) {
                String stateName = checkBox.getText();
                for (State state : parentQuestion.getVariable().getStates()) {
                    if (state.getName().equals(stateName)) {
                        statesToEliminate.add(state);
                    }
                }
            }
        }
        // Check if all checkboxes has been selected, it is an inconsistency
        if (checkBoxes.size() == statesToEliminate.size()) {
            throw new RemovingAllStatesIsNotAllowedException(parentQuestion);
        }
        List<TreeADDBranch> newTreeADDBranches = new ArrayList<TreeADDBranch>();
        for (TreeADDBranch treeParentBranch : parentQuestion.getBranches()) {
            List<State> states = treeParentBranch.getBranchStates();
            if (!branch.getBranchStates().containsAll(states)) {
                newTreeADDBranches.add(treeParentBranch);
            }
        }
        // Updating branches
        List<State> branchStates = branch.getBranchStates();
        for (State state : statesToEliminate) {
            branchStates.remove(state);
        }
        branch.setStates(branchStates);
        List<Variable> variables = new ArrayList<Variable>();
        //
                /*
                if (parentTreeADD.isUtility()) {
                    variables.add(parentTreeADD.getUtilityVariable());
                } else if (parentTreeADD.getPotentialRole() == PotentialRole.CONDITIONAL_PROBABILITY) {
                    variables.add(parentTreeADD.getVariables().get(0));
                }
                */
        
        if ((rootTreeADDPotential.isAdditive()) || (
                rootTreeADDPotential.getPotentialRole() == PotentialRole.CONDITIONAL_PROBABILITY
        )) {
            variables.add(rootTreeADDPotential.getVariables().get(0));
        }
        //
        TreeADDBranch newBranch = withACopyOfTheEndOf(branch, statesToEliminate);
        newTreeADDBranches.add(branch);
        newTreeADDBranches.add(newBranch);
        // Updating tree
        parentQuestion.setBranches(newTreeADDBranches);
        model.notifyTreeStructureChanged(path.getParentPath());
        jTree.expandPath(path.getParentPath());
        for (int i = 0; i < jTree.getRowCount(); i++) {
            jTree.expandRow(i);
        }
    }
    
    /**
     * Adds to {@code branch} the states the user chooses, taking them out of the other branches of the same tree; the
     * branches left without states are removed.
     */
    private void associateStates(ActionEvent ae, TreeADDBranch branch, TreePath path) {
        TreePath parentPath = path.getParentPath();
        TreeADDQuestion parentQuestion = questionAt(parentPath);
        AddStatesToBranchDialog dialog = new AddStatesToBranchDialog(ComponentUtilities.getOwner(this), branch, parentQuestion);
        TreeADDModel model = (TreeADDModel) jTree.getModel();
        // This must be a treeADD
        if (dialog.requestValues() == OkCancelDialog.ChosenOption.Ok) {
            List<JCheckBox> checkBoxes = ((AddStatesCheckBoxPanel) dialog.getJPanelBranchStates()).getCheckBoxes();
            List<State> newBranchStates = new ArrayList<State>(branch.getBranchStates());
            for (JCheckBox checkBox : checkBoxes) {
                if (checkBox.isSelected()) {
                    String stateName = checkBox.getText();
                    for (State state : parentQuestion.getVariable().getStates()) {
                        if (state.getName() == stateName) {
                            newBranchStates.add(state);
                        }
                    }
                }
            }
            // Reorder new states
            List<State> newOrderedStates = new ArrayList<State>();
            State[] correctOrderStates = parentQuestion.getVariable().getStates();
            for (State state : correctOrderStates) {
                for (State newState : newBranchStates) {
                    if (state == newState) {
                        newOrderedStates.add(state);
                    }
                }
            }
            // Updating branches
            List<TreeADDBranch> newTreeADDBranches = new ArrayList<TreeADDBranch>();
            branch.setStates(newOrderedStates);
            newTreeADDBranches.add(branch);
            for (TreeADDBranch treeBranch : parentQuestion.getBranches()) {
                List<State> states = treeBranch.getBranchStates();
                if (!newBranchStates.containsAll(states)) {
                    for (State state : newBranchStates) {
                        states.remove(state);
                    }
                    treeBranch.setStates(states);
                    newTreeADDBranches.add(treeBranch);
                }
            }
            // Updating tree
            parentQuestion.setBranches(newTreeADDBranches);
            model.notifyTreeStructureChanged(parentPath);
            jTree.expandPath(path);
            for (int i = 0; i < jTree.getRowCount(); i++) {
                jTree.expandRow(i);
            }
        }
    }
    
    /**
     * Makes the variable of the chosen menu entry the one {@code question} asks for, whose branches are replaced by one
     * branch for each state, or by one branch over the whole domain for a numeric variable, all with a uniform
     * potential.
     */
    private void changeRootVariable(ActionEvent ae, TreeADDQuestion question, TreePath path) {
        List<Variable> variables = rootTreeADDPotential.getVariables();
        JMenuItem menuRootVariable = (JMenuItem) ae.getSource();
        // to get the variable
        Variable newRootVariable = null;
        for (Variable variable : variables) {
            if (variable.getName().equals(menuRootVariable.getText())) {
                newRootVariable = variable;
            }
        }
        List<Variable> potentialVariables = new ArrayList<Variable>();
        if (rootTreeADDPotential.getPotentialRole() == PotentialRole.CONDITIONAL_PROBABILITY) {
            potentialVariables.add(rootTreeADDPotential.getVariables().get(0));
            // Empty else
        /*    
        } else if (treeADDPotential.isUtility()) {
            // potentialVariables.add(treeADDPotential.getUtilityVariable());
        }
        */
        }
        //
        UniformPotential potential = new UniformPotential(potentialVariables, rootTreeADDPotential.getPotentialRole());
        /*
        if (treeADDPotential.getPotentialRole() == PotentialRole.UTILITY) {
            potential.setUtilityVariable(treeADDPotential.getUtilityVariable());
        }
        */
        //
        question.setVariable(newRootVariable);
        List<TreeADDBranch> newBranches = new ArrayList<TreeADDBranch>();
        if (newRootVariable.getVariableType() == VariableType.FINITE_STATES
                || newRootVariable.getVariableType() == VariableType.DISCRETIZED) {
            // for (State state : newTopVariable.getStates()) {
            for (int i = newRootVariable.getStates().length - 1; i >= 0; i--) {
                List<State> branchStates = new ArrayList<State>();
                // branchStates.add(state);
                branchStates.add(newRootVariable.getStates()[i]);
                newBranches.add(new TreeADDBranch(branchStates, potential));
            }
        } else if (newRootVariable.getVariableType() == VariableType.NUMERIC) {
            // Top variable domain
            double minDomainLimit = newRootVariable.getPartitionedInterval().getMin();
            double maxDomainLimit = newRootVariable.getPartitionedInterval().getMax();
            // true -> [)
            boolean isLeftClosed = newRootVariable.getPartitionedInterval().isLeftClosed();
            boolean isRightClosed = newRootVariable.getPartitionedInterval().isRightClosed();
            boolean minBelongsToLeftDomain = !isLeftClosed;
            boolean maxBelongsToLeftDomain = isRightClosed;
            newBranches.add(new TreeADDBranch(new Threshold(minDomainLimit, minBelongsToLeftDomain),
                                              new Threshold(maxDomainLimit, maxBelongsToLeftDomain), potential));
        }
        question.setBranches(newBranches);
        // treeADDPotential = newTree;
        TreeADDModel model = (TreeADDModel) jTree.getModel();
        // model.fireNodesChanged(path);
        model.notifyTreeStructureChanged(path);
        jTree.expandPath(path);
        for (int i = 0; i < jTree.getRowCount(); i++) {
            jTree.expandRow(i);
        }
    }
    
    // when clicking on a branch
    /**
     * Puts in {@code branch} a new subtree whose root variable is the one of the chosen menu entry; when a branch above
     * already splits on that variable, the subtree only covers the states or the interval that branch leaves.
     */
    private void addSubtree(ActionEvent ae, TreeADDBranch branch, TreePath path) {
        List<Variable> parentVariables = rootTreeADDPotential.getVariables();
        JMenuItem menuRootVariable = (JMenuItem) ae.getSource();
        // to get the variable
        Variable newRootVariable = null;
        for (Variable variable : parentVariables) {
            if (variable.getName() == menuRootVariable.getText()) {
                newRootVariable = variable;
            }
        }
        State[] branchingStates = null;
        PartitionedInterval partitionedInterval = null;
        if (isRootVariableUsedBefore(path, newRootVariable)) {
            // if the root variable has already appeared before in the tree,
            // restrict its number of states or the interval in which it is defined.
            if (newRootVariable.getVariableType() == VariableType.FINITE_STATES
                    || newRootVariable.getVariableType() == VariableType.DISCRETIZED) {
                // The states of the nearest branch of it above.
                List<State> groupedStates = statesLeftAbove(path, newRootVariable, rootTreeADDPotential);
                if (groupedStates != null) {
                    branchingStates = groupedStates.toArray(new State[0]);
                }
            } else if (newRootVariable.getVariableType() == VariableType.NUMERIC) {
                TreePath parentPath = path.getParentPath(); // treeADD
                while (parentPath.getLastPathComponent() != rootTreeADDPotential) {
                    TreePath grandParentPath = parentPath.getParentPath();// branch
                    if (grandParentPath.getLastPathComponent() instanceof TreeADDBranch treeADDBranch) {
                        // the interval of the nearest branch above that splits on this variable
                        // TreePath greatGrandFatherPath =
                        // grandParentPath.getParentPath();
                        if (askedVariableOf(grandParentPath) == newRootVariable) {
                            Threshold min = treeADDBranch.getLowerBound();
                            Threshold max = treeADDBranch.getUpperBound();
                            partitionedInterval = new PartitionedInterval(!min.belongsToLeft(), min.getLimit(),
                                                                          max.getLimit(), max.belongsToLeft());
                            break;
                        }
                    }
                    parentPath = grandParentPath;
                }
            }
        }
        TreeADDPotential newTreeADD = null;
        List<Variable> newTreeVariables = new ArrayList<Variable>(parentVariables);
       /*
        if (rootTreeADDPotential.getPotentialRole() == PotentialRole.CONDITIONAL_PROBABILITY) {
            if((branchingStates != null && branchingStates.length != 0) || partitionedInterval !=  null){
                newTreeADD = new TreeADDPotential(newTreeVariables,
                        newRootVariable,
                        branchingStates,
                        partitionedInterval,
                        rootTreeADDPotential.getPotentialRole());
            } else {
                newTreeADD = new TreeADDPotential(newTreeVariables,
                        newRootVariable,
                        rootTreeADDPotential.getPotentialRole());
            }
            
        } else if (rootTreeADDPotential.getPotentialRole() == PotentialRole.UTILITY) {
            if((branchingStates != null && branchingStates.length != 0) || partitionedInterval !=  null) {
                newTreeADD = new TreeADDPotential(rootTreeADDPotential.getUtilityVariable(),
                        newTreeVariables,
                        newRootVariable,
                        branchingStates,
                        partitionedInterval);
            } else {
                newTreeADD = new TreeADDPotential(rootTreeADDPotential.getUtilityVariable(),
                        newTreeVariables,
                        newRootVariable);
            }
        }
        */
        if ((rootTreeADDPotential.getPotentialRole() == PotentialRole.CONDITIONAL_PROBABILITY) || rootTreeADDPotential
                .isAdditive()) {
            if ((branchingStates != null && branchingStates.length != 0) || partitionedInterval != null) {
                newTreeADD = new TreeADDPotential(newTreeVariables, newRootVariable, branchingStates,
                                                  partitionedInterval, rootTreeADDPotential.getPotentialRole());
            } else {
                newTreeADD = new TreeADDPotential(newTreeVariables, newRootVariable,
                                                  rootTreeADDPotential.getPotentialRole());
            }
        }
        //
        // set the question of the new tree to its owner branch
        branch.setSubtree(newTreeADD == null ? null : newTreeADD.getRoot());
        // update the tree recursively bottom-up
        TreePath parentPath = path.getParentPath();
        Object previousParentPath = path.getLastPathComponent();
        TreeADDModel model = (TreeADDModel) jTree.getModel();
        while (parentPath != null) {
            previousParentPath = parentPath;
            parentPath = parentPath.getParentPath();
        }
        model.notifyTreeStructureChanged((TreePath) previousParentPath);
        for (int i = 0; i < jTree.getRowCount(); i++) {
            jTree.expandRow(i);
        }
        
        // parenthPath is always null
        //jTree.expandPath((TreePath) parentPath);
        
        // The notification is already done with the notifyTreeStructureChanged method
        //model.notifyTreeInsert(path, newTreeADD);
        
        // The tree is already expanded in the for clause
        //jTree.expandPath(path);
        
        // Same as above
        //jTree.expandPath(path.pathByAddingChild(newTreeADD));
    }
    
    /**
     * Returns whether a branch above the one at {@code path} splits on {@code rootVariable}.
     */
    private boolean isRootVariableUsedBefore(TreePath path, Variable rootVariable) {
        
        boolean rootVariableAlreadyUsed = false;
        TreePath parentPath = path.getParentPath(); // treeADD
        while (parentPath.getLastPathComponent() != rootTreeADDPotential && !rootVariableAlreadyUsed) {
            TreePath grandParentPath = parentPath.getParentPath();// branch
            if (grandParentPath.getLastPathComponent() instanceof TreeADDBranch treeADDBranch) {
                rootVariableAlreadyUsed = askedVariableOf(grandParentPath) == rootVariable;
            }
            parentPath = grandParentPath;
        }
        return rootVariableAlreadyUsed;
    }
    
    /**
     * Opens the potential editor on what {@code clicked} ends in, a subtree being shown as a tree with the variables of
     * this one, in a temporary network with its variables, and puts the edited potential, when the user accepts, in the
     * branch whose end it is: {@code clicked} or, when it is a reference, the labeled branch it references.
     */
    private void editPotential(ActionEvent ae, TreeADDBranch clicked, TreePath path) throws ThereIsNoPotentialInNodeException {
        TreeADDBranch branch = clicked.getBranchWithTheEnd();
        TreeADDQuestion subtree = branch.getSubtree();
        Potential potential = subtree == null ? branch.getLeaf()
                : new TreeADDPotential(rootTreeADDPotential.getVariables(), subtree.getVariable(),
                                       rootTreeADDPotential.getPotentialRole(), subtree.copy().getBranches());
        ProbNet probNet = node.getProbNet();
        ProbNet dummyProbNet = new ProbNet();
        for (Variable variable : potential.getVariables()) {
            dummyProbNet.addNode(variable, probNet.getNode(variable).getNodeType());
        }
        if(probNet.getNetworkType() instanceof DESNetworkType){
            dummyProbNet = new ProbNet(DESNetworkType.getUniqueInstance());
            dummyProbNet.addPotential(potential, probNet);
        }
        dummyProbNet.addPotential(potential);
        // So that a cycle length shift chosen for the leaf takes the cycle length of the network
        dummyProbNet.setCycleLength(probNet.getCycleLength());
        Variable conditionedVariable = rootTreeADDPotential.getConditionedVariable();
        Node dummy = dummyProbNet.getNode(conditionedVariable);
        for (Variable variable : potential.getVariables()) {
            if (variable.equals(conditionedVariable)) {
                continue;
            }
            List<Potential> originalPotentials = probNet.getNode(variable).getPotentials();
            dummyProbNet.getNode(variable).setPotentials(originalPotentials);
            dummyProbNet.addLink(variable, conditionedVariable, true);
        }
        PotentialEditDialog dialog = new PotentialEditDialog(ComponentUtilities.getOwner(this), dummy, false);
        if (subtree != null) {
            Set<String> labelsAroundTheSubtree = new HashSet<>(rootTreeADDPotential.getLabeledBranches().keySet());
            labelsAroundTheSubtree.removeAll(((TreeADDPotential) potential).getLabeledBranches().keySet());
            Set<Variable> answered = branch == clicked ? variablesAnsweredAt(path) : Set.of();
            treeEditorIn(dialog).forEach(editor -> editor.showsASubtree(labelsAroundTheSubtree, answered));
        }
        if (dialog.requestValues() == OkCancelDialog.ChosenOption.Ok) {
            Potential retPotential = dummy.getPotentials().get(0);
            /*
            if (potential.isUtility()) {
                retPotential.setUtilityVariable(parentTreeADD.getUtilityVariable());
            }
            */
            //
            if (rootTreeADDPotential.getPotentialRole() != retPotential.getPotentialRole()) {
                PotentialRole expected = rootTreeADDPotential.getPotentialRole();
                PotentialRole found = retPotential
                        .getPotentialRole();
                throw new UnreachableException(new WrongRoleException(expected, found));
            }
            if (retPotential instanceof TreeADDPotential editedTree) {
                branch.setSubtree(editedTree.getRoot());
                rootTreeADDPotential.updateReferences(rootTreeADDPotential.getLabeledBranches());
            } else {
                branch.setLeaf(retPotential);
            }
            TreeADDModel model = (TreeADDModel) jTree.getModel();
            if (branch == clicked) {
                model.notifyTreeStructureChanged(path);
                jTree.expandPath(path);
                jTree.expandRow(jTree.getRowForPath(path));
            } else {
                model.notifyTreeStructureChanged(new TreePath(rootTreeADDPotential));
                for (int i = 0; i < jTree.getRowCount(); i++) {
                    jTree.expandRow(i);
                }
            }
        }
    }
    
    /**
     * Makes this editor show a subtree of a larger tree: its references to {@code labelsAround} stay references, it
     * gives none of those labels to a branch, and it does not offer to ask again for {@code variablesAnsweredAbove}.
     */
    void showsASubtree(Set<String> labelsAround, Set<Variable> variablesAnsweredAbove) {
        this.labelsAround = Set.copyOf(labelsAround);
        this.variablesAnsweredAbove = Set.copyOf(variablesAnsweredAbove);
    }

    /** The variables that the branch at {@code branchPath} and the branches above it leave with a single state. */
    private Set<Variable> variablesAnsweredAt(TreePath branchPath) {
        Set<Variable> answered = new HashSet<>(variablesLeftWithASingleState(branchPath, rootTreeADDPotential));
        answered.addAll(variablesAnsweredAbove);
        Variable asked = askedVariableOf(branchPath);
        if ((asked.getVariableType() == VariableType.FINITE_STATES || asked.getVariableType() == VariableType.DISCRETIZED)
                && ((TreeADDBranch) branchPath.getLastPathComponent()).getBranchStates().size() == 1) {
            answered.add(asked);
        }
        return answered;
    }

    /** The tree editors inside {@code container}. */
    static List<TreeADDEditorPanel> treeEditorIn(Container container) {
        List<TreeADDEditorPanel> editors = new ArrayList<>();
        for (Component component : container.getComponents()) {
            if (component instanceof TreeADDEditorPanel editor) {
                editors.add(editor);
            } else if (component instanceof Container inner) {
                editors.addAll(treeEditorIn(inner));
            }
        }
        return editors;
    }

    /**
     * Asks the user for a label and gives it to {@code branch} without the blanks at its ends, unless another branch of
     * the tree has it, in which case it warns the user.
     */
    private void setLabel(ActionEvent ae, TreeADDBranch branch, TreePath path) {
        String typed = JOptionPane.showInputDialog(null, "Enter label name: ", "Set label", 1);
        String label = typed == null ? "" : typed.strip();
        if (!label.isEmpty() && (!rootTreeADDPotential.isLabelFreeFor(label, branch) || labelsAround.contains(label))) {
            JOptionPane.showMessageDialog(this, "Another branch of the tree has the label " + label + ".", "Set label",
                                          JOptionPane.WARNING_MESSAGE);
        } else if (!label.isEmpty()) {
            branch.setLabel(label);
            TreeADDModel model = (TreeADDModel) jTree.getModel();
            model.notifyTreeStructureChanged(path);
        }
    }
    
    /**
     * Removes the label from a branch
     */
    private void removeLabel(ActionEvent ae, TreeADDBranch branch, TreePath path) {
        branch.setLabel(null);
        TreeADDModel model = (TreeADDModel) jTree.getModel();
        model.notifyTreeStructureChanged(path);
    }
    
    /**
     * Lets the user choose a labeled branch for {@code branch} to reference.
     */
    private void setReference(ActionEvent ae, TreeADDBranch branch, TreePath path) {
        SetReferenceDialog dialog = new SetReferenceDialog(ComponentUtilities.getOwner(this), branch,
                                                           rootTreeADDPotential.getVariables(), rootTreeADDPotential);
        dialog.setVisible(true);
        if (dialog.getSelectedOption() == OkCancelDialog.ChosenOption.Ok) {
            TreeADDModel model = (TreeADDModel) jTree.getModel();
            model.notifyTreeStructureChanged(path);
        }
    }
    
    /**
     * Turns {@code branch} from a reference into a branch with its own copy of what it referenced.
     */
    private void removeReference(ActionEvent ae, TreeADDBranch branch, TreePath path) {
        rootTreeADDPotential.copyTheEndOf(branch, branch);
        TreeADDModel model = (TreeADDModel) jTree.getModel();
        model.notifyTreeStructureChanged(path);
    }
    
    /**
     * Turns read-only mode on or off by removing or adding this panel as listener of the fixed entries of the context
     * menus. The entries that add a subtree or change the root variable, and the double click that edits a leaf
     * potential, keep working in read-only mode.
     */
    public void setReadOnly(boolean readOnly) {
        
        if (!readOnlyMode && readOnly) {
            // menu to add a subtree to a branch
            addVariables.removeActionListener(this);
            editPotential.removeActionListener(this);
            associateStates.removeActionListener(this);
            dissociateStates.removeActionListener(this);
            removeVariables.removeActionListener(this);
            removeSubtree.removeActionListener(this);
            splitInterval.removeActionListener(this);
            changeInterval.removeActionListener(this);
            setLabel.removeActionListener(this);
            setReference.removeActionListener(this);
            removeLabel.removeActionListener(this);
            removeReference.removeActionListener(this);
        } else if (readOnlyMode && !readOnly) {
            // menu to add a subtree to a branch
            addVariables.addActionListener(this);
            editPotential.addActionListener(this);
            associateStates.addActionListener(this);
            dissociateStates.addActionListener(this);
            removeVariables.addActionListener(this);
            removeSubtree.addActionListener(this);
            splitInterval.addActionListener(this);
            changeInterval.addActionListener(this);
            setLabel.addActionListener(this);
            setReference.addActionListener(this);
            removeLabel.addActionListener(this);
            removeReference.addActionListener(this);
        }
        readOnlyMode = readOnly;
    }
    
    // TODO: Convert to Inner Class of the Viewer?
    private static class TreeADDExpansionAdapter implements TreeExpansionListener {
        private final TreeADDEditorPanel treeADDEditorPanel;
        
        TreeADDExpansionAdapter(TreeADDEditorPanel treeADDEditorPanel) {
            this.treeADDEditorPanel = treeADDEditorPanel;
        }
        
        @Override public void treeExpanded(TreeExpansionEvent event) {
            treeADDEditorPanel.treeExpanded(event);
        }
        
        @Override public void treeCollapsed(TreeExpansionEvent event) {
            // Ignore
        }
    }
    
    // TODO: Convert to Inner Class of the Viewer?
    private static class TreeADDWillExpandAdapter implements TreeWillExpandListener {
        private final TreeADDEditorPanel treeADDEditorPanel;
        
        TreeADDWillExpandAdapter(TreeADDEditorPanel treeADDEditorPanel) {
            this.treeADDEditorPanel = treeADDEditorPanel;
        }
        
        @Override public void treeWillExpand(TreeExpansionEvent event) {
            // Ignore
        }
        
        @Override public void treeWillCollapse(TreeExpansionEvent event) throws ExpandVetoException {
            Object triedToExpand = event.getPath().getLastPathComponent();
            if (!(triedToExpand instanceof TreeADDPotential) && !(triedToExpand instanceof TreeADDQuestion)
                    && !(triedToExpand instanceof TreeADDBranch)) {
                // Exception used to stop and expand/collapse from happening.
                throw new ExpandVetoException(event);
            }
        }
    }
    
    /**
     * Mouse listener of the tree: a double click edits the potential of the row under the pointer, and the popup
     * trigger opens the context menu of that row.
     *
     * @author jfernandez
     * @author myebra
     */
    private class TreeADDMouseAdapter extends MouseAdapter {
        private final TreeADDEditorPanel treeADDEditorPanel;
        
        TreeADDMouseAdapter(TreeADDEditorPanel adaptee) {
            this.treeADDEditorPanel = adaptee;
        }
        
        @Override public void mouseClicked(MouseEvent e) {
            if (e.getClickCount() == 2) {
                treeADDEditorPanel.xx = e.getX();
                treeADDEditorPanel.yy = e.getY();
                actionPerformed(new ActionEvent(this, 0, ActionCommands.EDIT_POTENTIAL));
            }
        }
        
        @Override public void mouseReleased(MouseEvent e) {
            if (e.isPopupTrigger()) {
                showContextualMenu(e);
            }
        }
        
        @Override public void mousePressed(MouseEvent e) {
            if (e.isPopupTrigger()) {
                showContextualMenu(e);
            }
        }
        
        private void showContextualMenu(MouseEvent e) {
            treeADDEditorPanel.xx = e.getX();
            treeADDEditorPanel.yy = e.getY();
            TreePath path = treeADDEditorPanel.jTree.getPathForLocation(treeADDEditorPanel.xx, treeADDEditorPanel.yy);
            if (path != null) {
                Object node = path.getLastPathComponent();
                if (node instanceof TreeADDBranch branch) {
                    treeADDEditorPanel.setContextualMenuBranch(e, branch, path);
                } else if (node instanceof TreeADDQuestion question) {
                    treeADDEditorPanel.setContextualMenuTreeADD(e, question);
                } else if (node instanceof Potential) {
                    if (node instanceof TreeADDPotential potential) {
                        treeADDEditorPanel.setContextualMenuTreeADD(e, potential.getRoot());
                    } else {
                        TreePath parentPath = path.getParentPath();
                        Object parent = parentPath.getLastPathComponent();
                        if (parent instanceof TreeADDBranch) {
                            treeADDEditorPanel.setContextualMenuPotential(e, (TreeADDBranch) parent, parentPath);
                        }
                    }
                }
                treeADDEditorPanel.contextualMenu.show(e.getComponent(), treeADDEditorPanel.xx, treeADDEditorPanel.yy);
            }
            
        }
    }
}