/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.node;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.ThereIsNoPotentialInNodeException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.gui.dialog.common.OkCancelDialog;
import org.openmarkov.gui.exception.BinomialPotentialWrongValueException;
import org.openmarkov.gui.graphic.VisualNode;
import org.openmarkov.gui.loader.element.IconBind;
import org.openmarkov.gui.window.OMTabbedPane;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;
import org.openmarkov.java.swing.ComponentUtilities;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Window;
import java.awt.event.ContainerEvent;
import java.awt.event.ContainerListener;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.stream.Stream;

/**
 * Dialog box to set the properties of a node, in tabs: definition, domain, the
 * relation (probability or utility, only for chance and utility nodes), parents
 * and other properties. The changes are made on the network inside a sub-history
 * of edits, which OK closes and Cancel undoes.
 *
 * @author jmendoza
 * @version 1.4
 */
public class NodePropertiesDialog extends OkCancelDialog {
    
    /**
     * Static field for serializable class.
     */
    private static final long serialVersionUID = 5777866419377968128L;
    
    /**
     * Creates the dialog for the node of {@code visualNode} and opens a sub-history of edits in its network.
     *
     * @param owner                  window that owns this dialog.
     * @param nodeNetworkEditorPanel editor of the network that holds the node.
     * @param newNode                if true, the node has just been created and the name field gets the focus; if
     *                               false, an existing node is being modified.
     * @param readOnly               if true, values inside the dialog will not be editable
     */
    public NodePropertiesDialog(Window owner, NetworkEditorPanel nodeNetworkEditorPanel, VisualNode visualNode, boolean newNode, boolean readOnly) throws ThereIsNoPotentialInNodeException {
        super(owner);
        this.nodeNetworkEditorPanel = nodeNetworkEditorPanel;
        this.visualNode = visualNode;
        this.node = visualNode.getNode();
        this.readOnly = readOnly;
        this.newNode = newNode;
        this.setName("NodePropertiesDialog");
        this.setName("NodePropertiesDialog");
        this.node.getProbNet().getPNESupport().openNewSubEditHistory();
        this.reinitialize();
        this.pack();
        this.setLocationRelativeTo(owner);
        this.setMinimumSize(this.getSize());
        this.setResizable(true);
    }
    
    /**
     * Object where all information will be saved.
     */
    protected Node node;
    /**
     * Panel to tab the different options.
     */
    private OMTabbedPane tabbedPane = null;
    /**
     * Tab with the definition of the node.
     */
    private NodeDefinitionPanel nodeDefinitionPanel = null;
    /**
     * Tab with the domain of the variable of the node.
     */
    private NodeDomainValuesTablePanel nodeDomainValuesTablePanel = null;
    /**
     * Tab with the parents of the node.
     */
    private NodeParentsPanel nodeParentsPanel = null;
    /**
     * Tab with the other properties of the node.
     */
    private NodeOtherPropsTablePanel nodeOtherPropsTablePanel = null;
    
    private final boolean readOnly;
    private final boolean newNode;
    private JPanel panelForPotentialEdit;
    
    /**
     * Makes {@code node} the node of the dialog and fills every tab with its data.
     *
     * @param node object from where load the information.
     */
    private void setFieldsFromProperties(Node node) throws ThereIsNoPotentialInNodeException {
        this.node = node;
        this.setTitle(this.stringDatabase.getString("NodePropertiesDialog.Title") + ": " + node.getName());
        this.nodeDefinitionPanel.setNodeProperties(node);
        if (node.getNodeType() == NodeType.CHANCE || node.getNodeType() == NodeType.DECISION || node.getNodeType() == NodeType.EVENT) {
            this.getNodeDomainValuesTablePanel().setFieldsFromProperties(node);
            if (node.getVariable().getVariableType() == VariableType.FINITE_STATES || node.getVariable()
                                                                                          .getVariableType() == VariableType.DISCRETIZED) {
                int indexOfTab = this.tabbedPane.indexOfTab(this.stringDatabase.getString("NodePropertiesDialog.DiscretizeValuesTab.Title"));
                this.tabbedPane.setEnabledAt(indexOfTab, true);
            }
            /*
             * TODO when Continuous variable will be included, remember to
             * include also in the previous two else if, the appropiate method
             * else if
             * (additionalProperties.getVariableType()==VariableType.CONTINUOUS)
             * { nodeContinuousValuesTablePanel.setFieldsFromProperties(
             * additionalProperties); }
             */
        }
        this.nodeParentsPanel.setNodeProperties(node);
        this.nodeOtherPropsTablePanel.setNodeProperties(node);
        this.nodeDefinitionPanel.setFieldsFromProperties(node);
        this.nodeParentsPanel.setFieldsFromProperties(node);
        this.nodeOtherPropsTablePanel.setFieldsFromProperties(node);
    }
    
    /**
     * This method configures the dialog box.
     */
    protected void reinitialize() throws ThereIsNoPotentialInNodeException {
        this.tabbedPane = null;
        this.nodeDefinitionPanel = null;
        this.nodeDomainValuesTablePanel = null;
        this.nodeParentsPanel = null;
        this.nodeOtherPropsTablePanel = null;
        this.panelForPotentialEdit = null;
        this.removeButtonFromButtonsPanel(this.editOrViewPotentialButton);
        this.removeButtonFromButtonsPanel(this.cancelEditPotentialButton);
        this.setTitle(this.stringDatabase.getString("NodePropertiesDialog.Title") + ": " + (
                this.node == null ? "" : this.node.getName()
        ));
        this.getComponentsPanel().setName("NodePropertiesDialogComponentPane");
        this.configureComponentsPanel();
        if (this.newNode) {
            this.getNodeDefinitionPanel().getJTextFieldNodeName().requestFocus();
        }
        if (this.readOnly) {
            for (var tab : this.getTabbedPane().getComponents()) {
                ComponentUtilities.findComponents(tab, Component.class, ignored -> true)
                                  .forEach(ComponentUtilities::removeInputsFor);
            }
        }
        this.setFieldsFromProperties(this.node);
        this.pack();
    }
    
    /**
     * Sets up the panel where all components, except the buttons of the buttons
     * panel, will be appear.
     */
    private void configureComponentsPanel() {
        this.getComponentsPanel().setLayout(new BorderLayout());
        this.getComponentsPanel().removeAll();
        this.getComponentsPanel().add(this.getTabbedPane(), BorderLayout.CENTER);
    }
    
    /**
     * This method initialises tabbedPane.
     *
     * @return a new tabbed pane.
     */
    private JTabbedPane getTabbedPane() {
        if (this.tabbedPane == null) {
            this.tabbedPane = new OMTabbedPane();
            this.tabbedPane.setName("NodePropertiesDialogTabbedPane");
            this.tabbedPane.addTab(this.stringDatabase.getString("NodePropertiesDialog.DefinitionTab.Title"), null,
                                   this.getNodeDefinitionPanel(), null);
            this.tabbedPane.addTab(this.stringDatabase.getString("NodePropertiesDialog.DiscretizeValuesTab.Title"), null,
                                   this.getNodeDomainValuesTablePanel(), null);
            this.tryAddEditPotentialTab();
            this.tabbedPane.addTab(this.stringDatabase.getString("NodePropertiesDialog.ParentsTab.Title"), null,
                                   this.getNodeParentsPanel(), null);
            this.tabbedPane.addTab(this.stringDatabase.getString("NodePropertiesDialog.OtherPropsTab.Title"), null,
                                   this.getNodeOtherPropsTablePanel(), null);
        }
        return this.tabbedPane;
    }
    
    private void tryAddEditPotentialTab() {
        if (!(this.node.getNodeType() == NodeType.CHANCE || this.node.getNodeType() == NodeType.UTILITY)) {
            return;
        }
        this.panelForPotentialEdit = new JPanel();
        this.panelForPotentialEdit.setLayout(new BorderLayout());
        this.editOrViewPotentialButton = new JButton();
        this.editOrViewPotentialButton.setIcon(IconBind.EDIT_PROBABILITIES_ENABLED.icon());
        this.editOrViewPotentialButton.addActionListener(_ -> {
            try {
                new PotentialEditDialog(this, this.node, this.readOnly).setVisible(true);
            } catch (ThereIsNoPotentialInNodeException e) {
                throw new UnrecoverableException(e);
            }
            this.updatePotentialTabTitleAndButton();
        });
        this.cancelEditPotentialButton = new JButton();
        this.cancelEditPotentialButton.setIcon(IconBind.UNDO_ENABLED.icon());
        this.cancelEditPotentialButton.addActionListener(_ -> {
            this.denyPotentialEditChanges();
            try {
                this.handleChangeTab();
            } catch (ThereIsNoPotentialInNodeException e) {
                throw new UnrecoverableException(e);
            }
            this.repaint();
            this.cancelEditPotentialButton.requestFocus();
        });
        this.tabbedPane.addChangeListener(_ -> {
            try {
                this.handleChangeTab();
            } catch (ThereIsNoPotentialInNodeException e) {
                throw new UnrecoverableException(e);
            }
        });
        this.tabbedPane.addTab("", null, this.panelForPotentialEdit, null);
        this.updatePotentialTabTitleAndButton();
    }
    
    private void handleChangeTab() throws ThereIsNoPotentialInNodeException {
        this.editOrViewPotentialButton.setVisible(this.panelForPotentialEdit != this.tabbedPane.getSelectedComponent());
        if (this.panelForPotentialEdit == this.tabbedPane.getSelectedComponent()) {
            // A panel still in the tab holds a value that could not be saved, which the user is to correct
            if (this.getPotentialEditPanel() == null) {
                PotentialEditPanel potentialEditPanel;
                potentialEditPanel = new PotentialEditPanel(this.node, this.readOnly, true);
                this.panelForPotentialEdit.add(potentialEditPanel, BorderLayout.CENTER);
                this.cancelEditPotentialButton.setEnabled(false);
                Stream.concat(Stream.of(potentialEditPanel), ComponentUtilities.findComponents(potentialEditPanel, Component.class, ignored -> true))
                      .forEach(c -> addReadListenersOfPotentialChanges(c));
            }
        } else {
            try {
                this.acceptPotentialEditChanges();
            } catch (BinomialPotentialWrongValueException.ThetaValueIsWrong |
                     BinomialPotentialWrongValueException.NValuesIsWrong | DoEditException e) {
                SwingUtilities.invokeLater(() -> {
                    this.tabbedPane.setSelectedComponent(this.panelForPotentialEdit);
                    throw new UnrecoverableException(e);
                });
            }
        }
        this.updatePotentialTabTitleAndButton();
    }
    
    private @Nullable PotentialEditPanel getPotentialEditPanel() {
        if (this.panelForPotentialEdit == null || this.panelForPotentialEdit.getComponents().length == 0) {
            return null;
        }
        if (!(this.panelForPotentialEdit.getComponent(0) instanceof PotentialEditPanel potentialEditPanel)) {
            return null;
        }
        return potentialEditPanel;
    }
    
    private void addReadListenersOfPotentialChanges(Component c) {
        if (c instanceof Container container) {
            container.addContainerListener(containerListenerOfPotentialChanges);
        }
        c.addFocusListener(focusListenerOfPotentialChanges);
        c.addMouseListener(mouseAdapterListenerOfPotentialChanges);
        c.addMouseMotionListener(mouseAdapterListenerOfPotentialChanges);
        c.addKeyListener(keyListenerOfPotentialChanges);
    }
    
    private void updatePotentialTabTitleAndButton() {
        if (this.panelForPotentialEdit == null) {
            return;
        }
        if (this.panelForPotentialEdit == this.tabbedPane.getSelectedComponent()) {
            this.removeButtonFromButtonsPanel(this.editOrViewPotentialButton);
            this.addButtonToButtonsPanel(this.cancelEditPotentialButton, 1);
        } else {
            this.removeButtonFromButtonsPanel(this.cancelEditPotentialButton);
            this.addButtonToButtonsPanel(this.editOrViewPotentialButton, 1);
        }
        String goal = stringDatabase.getString("NodePropertiesDialog.EditPotentialTab.Goal." +
                                                       (this.node.getNodeType() == NodeType.CHANCE ? "Probability": "Utility")
        );
        String tabTitle = (this.readOnly ? this.stringDatabase.getString("NodePropertiesDialog.EditPotentialTab.Action.View") :
                this.stringDatabase.getString("NodePropertiesDialog.EditPotentialTab.Action.Edit"))
                + " " + goal.toLowerCase();
        this.editOrViewPotentialButton.setText(tabTitle);
        this.cancelEditPotentialButton.setText(stringDatabase.getString("NodePropertiesDialog.EditPotentialTab.Action.Reset") + " " + goal);
        sizeAsTheLarger(this.editOrViewPotentialButton, this.cancelEditPotentialButton);
        this.tabbedPane.setTitleAt(this.tabbedPane.indexOfComponent(this.panelForPotentialEdit), goal);
    }
    
    
    /** Gives both buttons, which take turns in the same place, the size of the larger one. */
    private static void sizeAsTheLarger(JButton one, JButton other) {
        one.setPreferredSize(null);
        other.setPreferredSize(null);
        Dimension size = new Dimension(Math.max(one.getPreferredSize().width, other.getPreferredSize().width),
                                       Math.max(one.getPreferredSize().height, other.getPreferredSize().height));
        one.setPreferredSize(size);
        other.setPreferredSize(size);
    }
    
    /**
     * Saves what the relation tab holds and takes its panel out. A value that cannot be saved leaves the panel in the
     * tab, with what the user wrote.
     */
    private void acceptPotentialEditChanges() throws BinomialPotentialWrongValueException.ThetaValueIsWrong,
            BinomialPotentialWrongValueException.NValuesIsWrong, DoEditException, ThereIsNoPotentialInNodeException {
        PotentialEditPanel panel = this.getPotentialEditPanel();
        if (panel == null) {
            return;
        }
        if (!panel.commitChanges()) {
            panel.uncommitChanges();
        }
        this.panelForPotentialEdit.removeAll();
    }
    
    /** Discards what the relation tab holds and takes its panel out. */
    private void denyPotentialEditChanges() {
        PotentialEditPanel panel = this.getPotentialEditPanel();
        if (panel == null) {
            return;
        }
        this.panelForPotentialEdit.removeAll();
        panel.uncommitChanges();
    }
    
    /**
     * This method initialises nodeDefinitionPanel.
     *
     * @return a new node definition panel.
     */
    private NodeDefinitionPanel getNodeDefinitionPanel() {
        if (this.nodeDefinitionPanel == null) {
            this.nodeDefinitionPanel = new NodeDefinitionPanel(this.nodeNetworkEditorPanel, this.node, this);
            this.nodeDefinitionPanel.setName("nodeDefinitionPanel");
            this.nodeDefinitionPanel.setNewNode(this.newNode);
            this.nodeDefinitionPanel.setNodeProperties(this.node);
        }
        return this.nodeDefinitionPanel;
    }
    
    /**
     * This method initializes nodeDomainValuesTablePanel.
     *
     * @return a new node discrete values table panel
     */
    private NodeDomainValuesTablePanel getNodeDomainValuesTablePanel() {
        if (this.nodeDomainValuesTablePanel == null) {
            this.nodeDomainValuesTablePanel = new NodeDomainValuesTablePanel(this.node);
            this.nodeDomainValuesTablePanel.getJLabelPrecision().setHorizontalAlignment(SwingConstants.LEFT);
            this.nodeDomainValuesTablePanel.setName("nodeDiscretizeValuesTablePanel");
            this.nodeDomainValuesTablePanel.setNewNode(this.newNode);
        }
        return this.nodeDomainValuesTablePanel;
    }
    
    /**
     * This method initialises nodeParentsPanel.
     *
     * @return a new node parents panel
     */
    private JPanel getNodeParentsPanel() {
        if (this.nodeParentsPanel == null) {
            this.nodeParentsPanel = new NodeParentsPanel(this.node);
            this.nodeParentsPanel.setName("nodeParentsPanel");
            this.nodeParentsPanel.setNewNode(this.newNode);
            // nodeParentsPanel.setNodeProperties(node);
        }
        return this.nodeParentsPanel;
    }
    
    /**
     * This method initializes nodeOtherPropsTablePanel.
     *
     * @return a new node other additionalProperties table panel
     */
    private JPanel getNodeOtherPropsTablePanel() {
        if (this.nodeOtherPropsTablePanel == null) {
            this.nodeOtherPropsTablePanel = new NodeOtherPropsTablePanel();
            this.nodeOtherPropsTablePanel.setName("nodeOtherPropsTablePanel");
            this.nodeOtherPropsTablePanel.setNewNode(this.newNode);
            this.nodeOtherPropsTablePanel.setNodeProperties(this.node);
        }
        return this.nodeOtherPropsTablePanel;
    }
    
    /** Discards what the relation tab holds and every edit made since the dialog opened. */
    @Override protected void doCancelClickBeforeHide() {
        this.denyPotentialEditChanges();
        this.node.getProbNet().getPNESupport().cancelLastSubEditHistory();
    }
    
    /**
     * Fills the tabs with the data of the node, shows the dialog and waits until the user closes it.
     *
     * @return {@link ChosenOption#Ok} if the user has pressed the 'Ok' button or
     * {@link ChosenOption#Cancel} if the user has pressed the 'Cancel' button.
     */
    public ChosenOption requestProperties() throws ThereIsNoPotentialInNodeException {
        this.setFieldsFromProperties(this.node);
        this.setVisible(true);
        return this.getSelectedOption();
    }
    
    /**
     * Stops the editing of the domain table, checks the name of the node and gives it to the node, saves the changes of
     * the relation tab and closes the sub-history of edits.
     *
     * @return always {@code true}.
     * @throws ConstraintViolatedException if the name of the node breaks a constraint of the network.
     * @throws BinomialPotentialWrongValueException.ThetaValueIsWrong if the relation tab holds a binomial whose
     *                                                                probability is not in [0, 1]; the dialog stays
     *                                                                open with what the user wrote
     * @throws BinomialPotentialWrongValueException.NValuesIsWrong    if it holds a binomial whose N is not positive
     */
    @Override protected boolean doOkClickBeforeHide() throws ConstraintViolatedException, ThereIsNoPotentialInNodeException,
            BinomialPotentialWrongValueException.ThetaValueIsWrong, BinomialPotentialWrongValueException.NValuesIsWrong,
            DoEditException {
        // If the is user is editing a cell, stop the edition to save the data
        this.nodeDomainValuesTablePanel.getDiscretizedStatesPanel().stopCellEditing();
        this.nodeDefinitionPanel.checkNameConstraints();
        this.nodeDefinitionPanel.applyName();
        this.acceptPotentialEditChanges();
        this.node.getProbNet().getPNESupport().closeSubEditHistory();
        return true;
    }
    
    public boolean isReadOnly() {
        return this.readOnly;
    }
    
    
    private final NetworkEditorPanel nodeNetworkEditorPanel;
    private final VisualNode visualNode;
    private JButton editOrViewPotentialButton;
    private JButton cancelEditPotentialButton;
    private FocusListener focusListenerOfPotentialChanges = new FocusListener() {
        @Override public void focusGained(FocusEvent e) {
            onActionTriggeredInPotential();
        }
        
        @Override public void focusLost(FocusEvent e) {
            onActionTriggeredInPotential();
        }
    };
    
    private MouseAdapter mouseAdapterListenerOfPotentialChanges = new MouseAdapter() {
        @Override public void mouseClicked(MouseEvent e) {
            onActionTriggeredInPotential();
        }
        
        @Override public void mousePressed(MouseEvent e) {
            onActionTriggeredInPotential();
        }
        
        @Override public void mouseReleased(MouseEvent e) {
            onActionTriggeredInPotential();
        }
        
        @Override public void mouseEntered(MouseEvent e) {
            onActionTriggeredInPotential();
        }
        
        @Override public void mouseExited(MouseEvent e) {
            onActionTriggeredInPotential();
        }
        
        @Override public void mouseDragged(MouseEvent e) {
            onActionTriggeredInPotential();
        }
        
        @Override public void mouseMoved(MouseEvent e) {
            onActionTriggeredInPotential();
        }
    };
    private KeyListener keyListenerOfPotentialChanges = new KeyListener() {
        @Override public void keyTyped(KeyEvent e) {
            onActionTriggeredInPotential();
        }
        
        @Override public void keyPressed(KeyEvent e) {
            onActionTriggeredInPotential();
        }
        
        @Override public void keyReleased(KeyEvent e) {
            onActionTriggeredInPotential();
        }
    };
    private ContainerListener containerListenerOfPotentialChanges = new ContainerListener() {
        @Override public void componentAdded(ContainerEvent e) {
            Stream.concat(Stream.of(e.getChild()), ComponentUtilities.findComponents(e.getChild(), Component.class, ignored -> true))
                  .forEach(c -> NodePropertiesDialog.this.addReadListenersOfPotentialChanges(c));
        }
        
        @Override public void componentRemoved(ContainerEvent e) {
        
        }
    };
    
    private void onActionTriggeredInPotential() {
        try {
            NodePropertiesDialog.this.cancelEditPotentialButton.setEnabled(getPotentialEditPanel()!=null && getPotentialEditPanel().potentialHasChanged() && NodePropertiesDialog.this.nodeNetworkEditorPanel.getWorkingMode() == NetworkEditorPanel.WorkingMode.EDITION);
        } catch (ThereIsNoPotentialInNodeException e) {
            throw new UnrecoverableException(e);
        }
    }
}