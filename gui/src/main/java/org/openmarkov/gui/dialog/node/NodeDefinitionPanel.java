/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.node;

import org.openmarkov.core.action.core.*;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.ThereIsNoPotentialInNodeException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.network.*;
import org.openmarkov.gui.action.ChangeNodeTypeEdit;
import org.openmarkov.core.action.core.NodeAgentEdit;
import org.openmarkov.gui.action.NodeDecisionCriteriaEdit;
import org.openmarkov.gui.commonComponents.JComboBoxFunctionRender;
import org.openmarkov.gui.dialog.CommentListener;
import org.openmarkov.gui.exception.MismatchedValueException;
import org.openmarkov.gui.dialog.common.CommentHTMLScrollPane;
import org.openmarkov.gui.util.Purpose;
import org.openmarkov.gui.validator.AlwaysObservedPropertyValidator;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import javax.swing.*;
import javax.swing.GroupLayout.Alignment;
import javax.swing.LayoutStyle.ComponentPlacement;
import java.awt.*;
import java.awt.event.*;
import java.text.MessageFormat;
import java.util.Arrays;
import java.util.List;

/**
 * Panel to set the definition of a node: name, node type, time slice, purpose,
 * relevance, comment and, depending on the type, the agent (decision), the
 * decision criterion (utility), "always observed" (chance) or "always append"
 * (event). Each change is made on the node at once, through an edit.
 *
 * @author jlgozalo
 * @version 1.5
 */
public final class NodeDefinitionPanel extends JPanel
        implements FocusListener, ItemListener, CommentListener, ActionListener {
    /** Smallest size the panel prefers; it grows when its content needs more. */
    private static final Dimension SMALLEST_PREFERRED_SIZE = new Dimension(500, 245);

    @Override public Dimension getPreferredSize() {
        Dimension preferred = super.getPreferredSize();
        return new Dimension(Math.max(preferred.width, SMALLEST_PREFERRED_SIZE.width),
                             Math.max(preferred.height, SMALLEST_PREFERRED_SIZE.height));
    }

    /**
     * serial uid
     */
    private static final long serialVersionUID = 1047978130482205148L;
    /**
     * String database
     */
    private final StringDatabase stringDatabase = StringDatabase.getUniqueInstance();
    private JComboBox<String> jComboBoxNetworkAgents;
    private JLabel jLabelNodeType;
    private JPanel jPanelNodeTypes;
    private JLabel jLabelTimeSlice;
    private JComboBox<String> jComboBoxTimeSlice;
    private JLabel jLabelDecisionCriteria;
    private JComboBox<Criterion> jComboBoxDecisionCriteria;
    /**
     * Variable to store the previous selectd item in the combobox
     */
    private Object comboBoxPreviousSelectedItem = null;
    /**
     * The Node Name Label
     */
    private JLabel jLabelNodeName = null;
    /**
     * The Node Name Text Field
     */
    private JTextField jTextFieldNodeName = null;
    /**
     * The always observed property label
     */
    private JLabel jLabelAlwaysObserved = null;
    /**
     * The always observed checkbox
     */
    private JCheckBox jCheckboxAlwaysObserved = null;
    /**
     * Network agents label
     */
    private JLabel jLabelNetworkAgents = null;
    /**
     * internal node type item for convenience purpose
     */
    private final VariableType variableType = null;
    /**
     * the Node Relevance Label
     */
    private JLabel jLabelNodeRelevance = null;
    /**
     * The Node Relevance Combo Box
     */
    private JComboBox<Double> jComboBoxNodeRelevance = null;
    /**
     * The Node Purpose Label
     */
    private JLabel jLabelNodePurpose = null;
    /**
     * The Node Purpose Combo Box
     */
    private JComboBox<String> jComboBoxNodePurpose = null;
    /**
     * The Node Definition Comment Label
     */
    private JTextArea jTextAreaLabelNodeDefinitionComment;
    /**
     * The Node Comment Scroll Panel box
     */
    private CommentHTMLScrollPane commentHTMLScrollPaneNodeDefinitionComment = null;
    /**
     * Object where all information will be saved.
     */
    private Node node = null;
    /**
     * Specifies if the node whose additionalProperties are edited is new.
     */
    private boolean newNode;
    
    private JCheckBox jCheckboxAlwaysAppend;
    
    private final NetworkEditorPanel networkEditorPanel;
    private final NodePropertiesDialog nodePropertiesDialog;
    
    /**
     * Creates the panel; the fields of agent, time slice and decision criterion are shown only when the network and
     * the type of the node admit them.
     *
     * @param networkEditorPanel   editor of the network; its network decides which node types can be chosen
     * @param node                 node whose definition is shown and edited
     * @param nodePropertiesDialog dialog that holds this panel; it is rebuilt when the user changes the type of the node
     */
    public NodeDefinitionPanel(NetworkEditorPanel networkEditorPanel, Node node, NodePropertiesDialog nodePropertiesDialog) {
        this.networkEditorPanel = networkEditorPanel;
        this.nodePropertiesDialog = nodePropertiesDialog;
        this.newNode = true;
        this.node = node;
        initialize();
        boolean admitsAgents = node.getProbNet().isMultiagent() && node.getProbNet().getAgents() != null;
        getJComboBoxNetworkAgents().setEnabled(admitsAgents);
        getJComboBoxNetworkAgents().setVisible(admitsAgents);
        getJLabelNetworkAgents().setVisible(admitsAgents);
        // Check if the network has associated Only
        // AtemporalVariablesConstranint
        if (node.getProbNet().variablesCouldBeTemporal()) {
            getJComboBoxTimeSlice().setEnabled(true);
            getJComboBoxTimeSlice().setVisible(true);
            getJLabelTimeSlice().setVisible(true);
        } else {
            getJComboBoxTimeSlice().setEnabled(false);
            getJComboBoxTimeSlice().setVisible(false);
            getJLabelTimeSlice().setVisible(false);
        }
        if (node.getNodeType() == NodeType.UTILITY) {
            getJComboBoxDecisionCriteria().setEnabled(true);
            getJComboBoxDecisionCriteria().setVisible(true);
            getJLabelDecisionCriteria().setVisible(true);
        } else {
            getJComboBoxDecisionCriteria().setEnabled(false);
            getJComboBoxDecisionCriteria().setVisible(false);
            getJLabelDecisionCriteria().setVisible(false);
        }
        getJComboBoxNodePurpose().setEnabled(true);
        getJComboBoxNodeRelevance().setEnabled(true);
        if (!AlwaysObservedPropertyValidator.validate(node)) {
            getJLabelAlwaysObserved().setVisible(false);
            getJCheckBoxAlwaysObserved().setVisible(false);
        }
    }
    
    /**
     * Sets the node whose definition this panel edits; the fields are not refreshed.
     *
     * @param nodeProperties the nodeProperties to set
     */
    public void setNodeProperties(final Node nodeProperties) {
        this.node = nodeProperties;
    }
    
    public boolean isNewNode() {
        return newNode;
    }
    
    public void setNewNode(boolean newNode) {
        this.newNode = newNode;
    }
    
    /**
     * {@code Initialize}
     * <p>
     * initialize the layout for this panel
     */
    private void initialize() {
        this.getCommentHTMLScrollPaneNodeDefinitionComment();
        setName("NodeDefinitionPanel");
        setFocusable(false);
        setDoubleBuffered(false);
        setMinimumSize(new Dimension(500, 245));
        setMaximumSize(new Dimension(500, 245));
        setFocusCycleRoot(true);
        GroupLayout groupLayout = new GroupLayout(this);
        groupLayout.setHorizontalGroup(groupLayout.createParallelGroup(Alignment.LEADING).addGroup(
                groupLayout.createSequentialGroup().addContainerGap().addGroup(
                        groupLayout.createParallelGroup(Alignment.LEADING)
                                   .addGroup(
                                           groupLayout.createSequentialGroup()
                                                      .addGroup(groupLayout.createParallelGroup(Alignment.LEADING, false)
                                                                           .addGroup(
                                                                                   groupLayout.createSequentialGroup()
                                                                                              .addComponent(getJLabelNodeName())
                                                                                              .addPreferredGap(ComponentPlacement.RELATED)
                                                                                              .addComponent(getJTextFieldNodeName(), GroupLayout.PREFERRED_SIZE, 203,
                                                                                                            GroupLayout.PREFERRED_SIZE)
                                                                                              .addGap(18)
                                                                                              .addPreferredGap(ComponentPlacement.RELATED)
                                                                                              .addComponent(getJLabelNodeType())
                                                                                              .addPreferredGap(ComponentPlacement.RELATED)
                                                                                              .addComponent(getJPanelNodeTypes(), GroupLayout.PREFERRED_SIZE, GroupLayout.PREFERRED_SIZE,
                                                                                                            GroupLayout.PREFERRED_SIZE)
                                                                                              .addGap(18)
                                                                                              .addPreferredGap(ComponentPlacement.RELATED)
                                                                                              .addComponent(getJLabelTimeSlice())
                                                                                              .addPreferredGap(ComponentPlacement.RELATED)
                                                                                              .addComponent(getJComboBoxTimeSlice(), GroupLayout.PREFERRED_SIZE, 85,
                                                                                                            GroupLayout.PREFERRED_SIZE)
                                                                           )
                                                                           .addGroup(
                                                                                   groupLayout.createSequentialGroup()
                                                                                              .addComponent(getJLabelNodePurpose())
                                                                                              .addPreferredGap(ComponentPlacement.RELATED)
                                                                                              .addComponent(getJComboBoxNodePurpose(), GroupLayout.PREFERRED_SIZE,
                                                                                                            203, GroupLayout.PREFERRED_SIZE)
                                                                                              .addGap(18)
                                                                                              .addPreferredGap(ComponentPlacement.RELATED)
                                                                                              .addComponent(getJLabelNodeRelevance())
                                                                                              .addPreferredGap(ComponentPlacement.RELATED)
                                                                                              .addComponent(getJComboBoxNodeRelevance(), GroupLayout.PREFERRED_SIZE,
                                                                                                            85, GroupLayout.PREFERRED_SIZE))
                                                                           .addGroup(
                                                                                   groupLayout.createSequentialGroup()
                                                                                              .addComponent(getAgentsOrDecisionCriteriaOrObservedLabel())
                                                                                              .addPreferredGap(ComponentPlacement.RELATED)
                                                                                              .addComponent(getAgentsOrDecisionCriteriaOrObserved(),
                                                                                                            GroupLayout.PREFERRED_SIZE, 203, GroupLayout.PREFERRED_SIZE)
                                                                           
                                                                           )
                                                                           .addGroup(groupLayout.createSequentialGroup()
                                                                                                .addComponent(getJTextAreaLabelNodeDefinitionComment())
                                                                                                .addComponent(getCommentHTMLScrollPaneNodeDefinitionComment(), 30, 560,
                                                                                                              Short.MAX_VALUE)))
                                                      .addContainerGap()))));
        groupLayout.setVerticalGroup(groupLayout.createParallelGroup(Alignment.LEADING).addGroup(
                groupLayout.createSequentialGroup()
                           .addContainerGap()
                           .addGroup(
                                   groupLayout.createParallelGroup(Alignment.BASELINE)
                                              .addComponent(getJLabelNodeName())
                                              .addComponent(getJTextFieldNodeName(), GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                              .addComponent(getJLabelNodeType())
                                              .addComponent(getJPanelNodeTypes(), Alignment.TRAILING, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                              .addComponent(getJLabelTimeSlice())
                                              .addComponent(getJComboBoxTimeSlice())
                           )
                           .addPreferredGap(ComponentPlacement.RELATED)
                           .addGroup(
                                   groupLayout.createParallelGroup(Alignment.BASELINE)
                                              .addComponent(getJComboBoxNodePurpose(), GroupLayout.PREFERRED_SIZE,
                                                            GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                              .addComponent(getJLabelNodePurpose())
                                              .addComponent(getJLabelNodeRelevance(), GroupLayout.PREFERRED_SIZE, /* 25 */
                                                            GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE)
                                              .addComponent(getJComboBoxNodeRelevance()))
                           .addPreferredGap(ComponentPlacement.RELATED)
                           .addGroup(groupLayout.createParallelGroup(Alignment.BASELINE)
                                                .addComponent(getAgentsOrDecisionCriteriaOrObservedLabel())
                                                .addComponent(getAgentsOrDecisionCriteriaOrObserved(), GroupLayout.PREFERRED_SIZE,
                                                              GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                           .addGap(21)
                           .addGroup(groupLayout.createParallelGroup(Alignment.BASELINE)
                                                .addComponent(getJTextAreaLabelNodeDefinitionComment())
                                                .addComponent(getCommentHTMLScrollPaneNodeDefinitionComment(), GroupLayout.DEFAULT_SIZE,
                                                              62, 150))
                           .addContainerGap(77, Short.MAX_VALUE)));
        Component[] components = new Component[3];
        components[0] = getJComboBoxNodePurpose();
        components[1] = getJTextFieldNodeName();
        components[2] = getAgentsOrDecisionCriteriaOrObserved();
        groupLayout.linkSize(components);
        Component[] components2 = new Component[5];
        components2[0] = getAgentsOrDecisionCriteriaOrObservedLabel();
        components2[1] = getJLabelNodeName();
        components2[2] = getJLabelNodePurpose();
        components2[3] = getJLabelNodeRelevance();
        components2[4] = getJLabelTimeSlice();
        groupLayout.linkSize(components2);
        Component[] components3 = new Component[2];
        components3[0] = getJComboBoxNodeRelevance();
        components3[1] = getJComboBoxTimeSlice();
        groupLayout.linkSize(components3);
        setLayout(groupLayout);
    }

    private Component getJPanelNodeTypes() {
        if (jPanelNodeTypes == null) {
            jPanelNodeTypes = new JPanel();
            jPanelNodeTypes.setLayout(new FlowLayout(FlowLayout.LEFT, 2, 0));
            ProbNet probNet = this.networkEditorPanel.getProbNet();
            var nodeTypesDesc = Arrays.stream(NodeType.values()).map(NodeTypeInfo::of).toList();
            for (NodeTypeInfo nodeTypeInfo : nodeTypesDesc) {
                if (!nodeTypeInfo.isVisuallyRepresented) {
                    continue;
                }
                var nodeTypeButton = new JToggleButton(nodeTypeInfo.iconBind.icon());
                nodeTypeButton.setEnabled(nodeTypeInfo.canBeUsedInProbnet(probNet));
                nodeTypeButton.setContentAreaFilled(false);
                nodeTypeButton.setBorderPainted(false);
                nodeTypeButton.addItemListener(e -> {
                    boolean isSelected = (e.getStateChange() == ItemEvent.SELECTED);
                    nodeTypeButton.setContentAreaFilled(isSelected);
                    nodeTypeButton.setBorderPainted(isSelected);
                });
                boolean isCurrentNodeType = this.node.getNodeType() == nodeTypeInfo.nodeType;
                nodeTypeButton.setSelected(isCurrentNodeType);
                nodeTypeButton.addActionListener(_ -> {
                    if(isCurrentNodeType) {
                        return;
                    }
                    try {
                        new ChangeNodeTypeEdit(this.node, nodeTypeInfo.nodeType).executeEdit();
                    } catch (DoEditException e) {
                        nodeTypeButton.setSelected(false);
                        throw new UnrecoverableException(e);
                    }
                    try {
                        nodePropertiesDialog.reinitialize();
                    } catch (ThereIsNoPotentialInNodeException e) {
                        throw new UnrecoverableException(e);
                    }
                });
                jPanelNodeTypes.add(nodeTypeButton);
            }
        }
        return jPanelNodeTypes;
    }
    
    /**
     * This method initialises jLabelTimeSlice
     *
     * @return the label of the time slice.
     */
    private JLabel getJLabelTimeSlice() {
        if (jLabelTimeSlice == null) {
            jLabelTimeSlice = new JLabel();
            jLabelTimeSlice.setHorizontalAlignment(SwingConstants.LEFT);
            jLabelTimeSlice.setHorizontalTextPosition(SwingConstants.LEFT);
            jLabelTimeSlice.setName("jLabelTimeSlice");
            jLabelTimeSlice.setText("a Label");
            jLabelTimeSlice.setText(stringDatabase.getString("NodeDefinitionPanel.jLabelTimeSlice.Text"));
            jLabelTimeSlice.setLabelFor(getJComboBoxTimeSlice());
        }
        return jLabelTimeSlice;
    }
    
    private JLabel getJLabelNodeType() {
        if (jLabelNodeType == null) {
            jLabelNodeType = new JLabel();
            jLabelNodeType.setHorizontalAlignment(SwingConstants.LEFT);
            jLabelNodeType.setHorizontalTextPosition(SwingConstants.LEFT);
            jLabelNodeType.setName("jNodeType");
            jLabelNodeType.setText("Node Type");
            jLabelNodeType.setLabelFor(getJComboBoxTimeSlice());
        }
        return jLabelNodeType;
    }
    
    /**
     * initialize the content of the Combo box for the tme slice for temporal
     * variables
     *
     * @return the combo box of time slices
     */
    private JComboBox<String> getJComboBoxTimeSlice() {
        if (jComboBoxTimeSlice == null) {
            jComboBoxTimeSlice = new JComboBox<>();
            jComboBoxTimeSlice.setName("jComboBoxTimeSlice");
            jComboBoxTimeSlice.setEditable(false);
            jComboBoxTimeSlice.setSize(60, 40);
            if (!node.getProbNet().onlyTemporal()) {
                // It corresponds with no time slice, atemporal selection
                // timeSlice = Integer.MIN
                jComboBoxTimeSlice.addItem(stringDatabase.getString("NodeDefinitionPanel.Atemporal.Text"));
            }
            
            // Get max time slice in the network
            int maxTimeSlice = 0;
            for (Node otherNode : node.getProbNet().getNodes()) {
                if (otherNode.getVariable().isTemporal() && otherNode.getVariable().getTimeSlice() > maxTimeSlice) {
                    maxTimeSlice = otherNode.getVariable().getTimeSlice();
                }
            }
            for (int i = 0; i <= maxTimeSlice + 1; ++i) {
                jComboBoxTimeSlice.addItem(String.valueOf(i));
            }
            String timeSlice = String.valueOf(node.getVariable().getTimeSlice());
            jComboBoxTimeSlice.setSelectedItem(timeSlice);
            jComboBoxTimeSlice.addItemListener(this);
            // jComboBoxTimeSlice.setEnabled(false);
        }
        return jComboBoxTimeSlice;
    }
    
    /**
     * This method initialises jLabelNodeName
     *
     * @return a new name label.
     */
    private JLabel getJLabelNodeName() {
        if (jLabelNodeName == null) {
            jLabelNodeName = new JLabel();
            jLabelNodeName.setHorizontalAlignment(SwingConstants.LEFT);
            jLabelNodeName.setHorizontalTextPosition(SwingConstants.LEFT);
            jLabelNodeName.setName("jLabelNodeName");
            jLabelNodeName.setText("a Label");
            jLabelNodeName.setText(stringDatabase.getString("NodeDefinitionPanel.jLabelNodeName.Text"));
            jLabelNodeName.setDisplayedMnemonic(
                    stringDatabase.getString("NodeDefinitionPanel.jLabelNodeName.Mnemonic").charAt(0));
            jLabelNodeName.setLabelFor(getJTextFieldNodeName());
        }
        return jLabelNodeName;
    }
    
    /**
     * This method initialises jTextFieldNodeName
     *
     * @return a new name field.
     */
    public JTextField getJTextFieldNodeName() {
        int dis = 15;
        if (jTextFieldNodeName == null) {
            jTextFieldNodeName = new JTextField();
            jTextFieldNodeName.setName("jTextFieldNodeName");
            jTextFieldNodeName.setPreferredSize(new Dimension(50, dis));
            // jTextFieldNodeName.addActionListener( this );
            jTextFieldNodeName.addFocusListener(this);
        }
        return jTextFieldNodeName;
    }
    
    /**
     * This method initialises jLabelAlwaysObserved
     *
     * @return a new label for the always observed property.
     */
    private JLabel getJLabelAlwaysObserved() {
        if (jLabelAlwaysObserved == null) {
            jLabelAlwaysObserved = new JLabel();
            jLabelAlwaysObserved.setHorizontalAlignment(SwingConstants.LEFT);
            jLabelAlwaysObserved.setHorizontalTextPosition(SwingConstants.LEFT);
            jLabelAlwaysObserved.setVerticalAlignment(SwingConstants.CENTER);
            jLabelAlwaysObserved.setVerticalTextPosition(SwingConstants.CENTER);
            jLabelAlwaysObserved.setName("jLabelAlwaysObserved");
            jLabelAlwaysObserved.setText("a Label");
            jLabelAlwaysObserved.setText(stringDatabase.getString("NodeDefinitionPanel.jLabelAlwaysObserved.Text"));
            jLabelAlwaysObserved.setDisplayedMnemonic(
                    stringDatabase.getString("NodeDefinitionPanel.jLabelAlwaysObserved.Mnemonic").charAt(0));
            jLabelAlwaysObserved.setLabelFor(getJTextFieldNodeName());
        }
        return jLabelAlwaysObserved;
    }
    
    /**
     * This method initialises jCheckBoxAlwaysObserved
     *
     * @return a new checkbox
     */
    public JCheckBox getJCheckBoxAlwaysObserved() {
        if (jCheckboxAlwaysObserved == null) {
            jCheckboxAlwaysObserved = new JCheckBox();
            jCheckboxAlwaysObserved.setName("jCheckboxAlwaysObserved");
            jCheckboxAlwaysObserved.setVerticalAlignment(SwingConstants.CENTER);
            jCheckboxAlwaysObserved.addActionListener(this);
            jCheckboxAlwaysObserved.addFocusListener(this);
        }
        return jCheckboxAlwaysObserved;
    }
    
    /**
     * This method initialises jLabelNodeRelevance
     *
     * @return the label of the relevance.
     */
    private JLabel getJLabelNodeRelevance() {
        if (jLabelNodeRelevance == null) {
            jLabelNodeRelevance = new JLabel();
            jLabelNodeRelevance.setHorizontalTextPosition(SwingConstants.LEFT);
            jLabelNodeRelevance.setHorizontalAlignment(SwingConstants.LEFT);
            jLabelNodeRelevance.setName("jLabelNodeRelevance");
            jLabelNodeRelevance.setText("a Label");
            jLabelNodeRelevance.setText(stringDatabase.getString("NodeDefinitionPanel.jLabelNodeRelevance.Text"));
            jLabelNodeRelevance.setDisplayedMnemonic(
                    stringDatabase.getString("NodeDefinitionPanel.jLabelNodeRelevance.Mnemonic").charAt(0));
            jLabelNodeRelevance.setLabelFor(getJComboBoxNodeRelevance());
        }
        return jLabelNodeRelevance;
    }
    
    /**
     * This method initialises jLabelNetworkAgents
     *
     * @return the label of the agent.
     */
    private JLabel getJLabelNetworkAgents() {
        if (jLabelNetworkAgents == null) {
            jLabelNetworkAgents = new JLabel();
            jLabelNetworkAgents.setHorizontalTextPosition(SwingConstants.LEFT);
            jLabelNetworkAgents.setHorizontalAlignment(SwingConstants.LEFT);
            jLabelNetworkAgents.setName("jLabelNetworkAgent");
            jLabelNetworkAgents.setText("a Label");
            jLabelNetworkAgents.setText(stringDatabase.getString("NodeDefinitionPanel.jLabelNetworkAgents.Text"));
            /*
             * jLabelNetworkAgents.setDisplayedMnemonic(dialogStringResource
             * .getValuesInAString( "NodeDefinitionPanel.jLabelNodeRelevance.Mnemonic")
             * .charAt(0));
             */
            jLabelNetworkAgents.setLabelFor(getJComboBoxNetworkAgents());
        }
        return jLabelNetworkAgents;
    }
    
    /**
     * initialize the content of the Combo box for the Node Relevance
     *
     * @return the JComboBoxNodeRelevance
     */
    private JComboBox<Double> getJComboBoxNodeRelevance() {
        if (jComboBoxNodeRelevance == null) {
            jComboBoxNodeRelevance = new JComboBox<>();
            jComboBoxNodeRelevance.setName("jComboBoxNodeRelevance");
            jComboBoxNodeRelevance.setEditable(true);
            jComboBoxNodeRelevance.setSize(60, 40);
            fillJComboBoxNodeRelevanceWithoutDecimals();
            jComboBoxNodeRelevance.setEnabled(false);
        }
        return jComboBoxNodeRelevance;
    }
    
    /**
     * fill the jComboBoxNodeRelevance with the appropriate values with an
     * increment of 0.1. If not used, mathematical addition to avoid the
     * Precision problems with the proccesors Therefore, it is using a "string"
     * concatenation with integers and then a conversion to doubles
     */
    @SuppressWarnings("unused") private void fillJComboBoxNodeRelevance() {
        String number;
        if (jComboBoxNodeRelevance != null) {
            for (int realPart = 0; realPart < 10; realPart++) {
                for (int decimalPart = 0; decimalPart < 10; decimalPart++) {
                    number = Integer.toString(realPart) + "." + Integer.toString(decimalPart);
                    jComboBoxNodeRelevance.addItem(Double.valueOf(number));
                }
            }
        }
    }
    
    /**
     * fill the jComboBoxNodeRelevance with the appropriate values with an
     * increment of 1.0. The values appear in reverse order.
     */
    private void fillJComboBoxNodeRelevanceWithoutDecimals() {
        if (jComboBoxNodeRelevance != null) {
            for (int value = 10; value >= 0; value--) {
                jComboBoxNodeRelevance.addItem((double) value);
            }
        }
    }
    
    /**
     * This method initialises jLabelNodePurpose
     *
     * @return the label of the purpose.
     */
    private JLabel getJLabelNodePurpose() {
        if (jLabelNodePurpose == null) {
            jLabelNodePurpose = new JLabel();
            jLabelNodePurpose.setName("jLabelNodePurpose");
            jLabelNodePurpose.setHorizontalTextPosition(SwingConstants.LEFT);
            jLabelNodePurpose.setHorizontalAlignment(SwingConstants.LEFT);
            jLabelNodePurpose.setText("a Label");
            jLabelNodePurpose.setText(stringDatabase.getString("NodeDefinitionPanel.jLabelNodePurpose.Text"));
            jLabelNodePurpose.setDisplayedMnemonic(
                    stringDatabase.getString("NodeDefinitionPanel.jLabelNodePurpose.Mnemonic").charAt(0));
            jLabelNodePurpose.setLabelFor(getJTextFieldNodeName());
        }
        return jLabelNodePurpose;
    }
    
    /**
     * initialize the content of the Combo box for the Node Purpose
     *
     * @return the JComboBoxNodePurpose
     */
    private JComboBox<String> getJComboBoxNodePurpose() {
        if (jComboBoxNodePurpose == null) {
            jComboBoxNodePurpose = new JComboBox<>(Purpose.getListStringsFor(node));
            jComboBoxNodePurpose.setName("jComboBoxNodePurpose");
            jComboBoxNodePurpose.setSelectedIndex(0);
            jComboBoxNodePurpose.setMaximumRowCount(9);
            // jComboBoxNodePurpose.addItemListener( this );
        }
        return jComboBoxNodePurpose;
    }
    
    /**
     * initialize the content of the Combo box for the agents of the network, with an empty entry first
     *
     * @return the combo box of agents
     */
    private JComboBox<String> getJComboBoxNetworkAgents() {
        if (jComboBoxNetworkAgents == null) {
            // StringsWithProperties agents = node.getProbNet().getAgents();
            List<StringWithProperties> agents = node.getProbNet().getAgents();
            String[] agentNames;
            if (agents != null) {
                // Set<String> names = agents.getNames();
                // agentNames = names.toArray(new String[names.size()]);
                // String []auxAgentNames = names.toArray(new
                // String[names.size()]);
                // agentNames = new String [names.size()+1];
                agentNames = new String[agents.size() + 1];
                agentNames[0] = "";
                for (int i = 1; i < agents.size() + 1; i++) {
                    // agentNames[i] = auxAgentNames[i-1];
                    agentNames[i] = agents.get(i - 1).getString();
                }
            } else /*
             * else if (&& node.getVariable().getAgent() ==
             * null)
             */ {
                agentNames = new String[1];
                agentNames[0] = "";
            }/*
             * else if (agents == null && node.getVariable().getAgent() !=
             * null) { // Dec-POMDP --&gt; POMDP an agent has been already
             * assigned to current variable agentNames = new String[2];
             * agentNames[0] = ""; agentNames[1] =
             * node.getVariable().getAgent().getValuesInAString(); }
             */
            jComboBoxNetworkAgents = new JComboBox<>(agentNames);
            jComboBoxNetworkAgents.setName("jComboBoxAgents");
            jComboBoxNetworkAgents.setPreferredSize(new Dimension(50, 15));
            if (node.getVariable().getAgent() != null && agents != null) {
                jComboBoxNetworkAgents.setSelectedIndex(
                        indexOfAgent(node.getVariable().getAgent().getString(), agentNames));
            } else {
                jComboBoxNetworkAgents.setSelectedIndex(0);
            }
            jComboBoxNetworkAgents.setEditable(false);
            jComboBoxNetworkAgents.addItemListener(this);
        }
        return jComboBoxNetworkAgents;
    }
    
    /**
     * @return the position of {@code name} in {@code agentNames}, or 0, the empty entry, when it is not there
     */
    static int indexOfAgent(String name, String[] agentNames) {
        for (int i = 0; i < agentNames.length; i++) {
            if (agentNames[i].equals(name)) {
                return i;
            }
        }
        return 0;
    }
    
    // TODO decision criteria comboBox getter
    private JComponent getAgentsOrDecisionCriteriaOrObserved() {
        if (node.getNodeType() == NodeType.DECISION) {
            return getJComboBoxNetworkAgents();
        }
        if (node.getNodeType() == NodeType.UTILITY) {
            return getJComboBoxDecisionCriteria();
        }
        if (node.getNodeType() == NodeType.CHANCE) {
            return getJCheckBoxAlwaysObserved();
        }
        else if (node.getNodeType() == NodeType.EVENT) {
            return getJCheckboxAlwaysAppend();
        }
        // default
        return getJComboBoxNetworkAgents();
    }
    
    private JLabel getAgentsOrDecisionCriteriaOrObservedLabel() {
        if (node.getNodeType() == NodeType.DECISION) {
            return getJLabelNetworkAgents();
        }
        if (node.getNodeType() == NodeType.UTILITY) {
            return getJLabelDecisionCriteria();
        }
        if (node.getNodeType() == NodeType.CHANCE) {
            return getJLabelAlwaysObserved();
        }
        // default
        return getJLabelNetworkAgents();
    }
    
    private JLabel getJLabelDecisionCriteria() {
        if (jLabelDecisionCriteria == null) {
            jLabelDecisionCriteria = new JLabel();
            jLabelDecisionCriteria.setName("jLabelDecisionDriteria");
            jLabelDecisionCriteria.setHorizontalTextPosition(SwingConstants.LEFT);
            jLabelDecisionCriteria.setHorizontalAlignment(SwingConstants.LEFT);
            jLabelDecisionCriteria.setText("a Label");
            jLabelDecisionCriteria.setText(stringDatabase.getString("NodeDefinitionPanel.jLabelDecisionDriteria.Text"));
            /*
             * jLabelDecisionCriteria
             * .setDisplayedMnemonic(dialogStringResource.getValuesInAString(
             * "NodeDefinitionPanel.jLabelNodePurpose.Mnemonic") .charAt(0));
             */
            jLabelDecisionCriteria.setLabelFor(getJComboBoxDecisionCriteria());
        }
        return jLabelDecisionCriteria;
    }
    
    /**
     * Initialises jCheckboxAlwaysAppend, the "Always append" check box of event nodes
     *
     * @return the check box
     */
    public JCheckBox getJCheckboxAlwaysAppend() {
        if (jCheckboxAlwaysAppend == null) {
            jCheckboxAlwaysAppend = new JCheckBox(" Always append", false);
            jCheckboxAlwaysAppend.setVisible(true);
            jCheckboxAlwaysAppend.setName("jCheckboxOverrideTimeStamp");
            jCheckboxAlwaysAppend.setVerticalAlignment(SwingConstants.CENTER);
            jCheckboxAlwaysAppend.addActionListener(this);
            jCheckboxAlwaysAppend.addFocusListener(this);
        }
        return jCheckboxAlwaysAppend;
    }
    
    private JComboBox<Criterion> getJComboBoxDecisionCriteria() {
        if (jComboBoxDecisionCriteria == null) {
            List<Criterion> decisionCriteria = node.getProbNet().getDecisionCriteria();
            jComboBoxDecisionCriteria = new JComboBox<>();
            jComboBoxDecisionCriteria.setRenderer(new JComboBoxFunctionRender<>(Criterion::getCriterionName));
            
            for (Criterion criterion : decisionCriteria) {
                jComboBoxDecisionCriteria.addItem(criterion);
            }
            jComboBoxDecisionCriteria.setName("jComboBoxDecisionCriteria");
            jComboBoxDecisionCriteria.setPreferredSize(new Dimension(50, 15));
            if (node.getVariable().getDecisionCriterion() != null && decisionCriteria != null) {
                jComboBoxDecisionCriteria.setSelectedItem(node.getVariable().getDecisionCriterion());
                jComboBoxDecisionCriteria.addItemListener(this);
            } else {
                jComboBoxDecisionCriteria.setEnabled(false);
            }
            jComboBoxDecisionCriteria.addItemListener(this);
        }
        return jComboBoxDecisionCriteria;
    }
    
    /**
     * This method initialises jLabelNodeDefinitionComment
     *
     * @return a new label for the comment
     */
    private JTextArea getJTextAreaLabelNodeDefinitionComment() {
        if (jTextAreaLabelNodeDefinitionComment == null) {
            jTextAreaLabelNodeDefinitionComment = new JTextArea();
            jTextAreaLabelNodeDefinitionComment.setLineWrap(true);
            jTextAreaLabelNodeDefinitionComment.setOpaque(false);
            jTextAreaLabelNodeDefinitionComment.setName("jTextAreaLabelNodeDefinitionComment");
            jTextAreaLabelNodeDefinitionComment.setFocusable(false);
            jTextAreaLabelNodeDefinitionComment.setEditable(false);
            jTextAreaLabelNodeDefinitionComment.setFont(getJLabelNodeName().getFont());
            jTextAreaLabelNodeDefinitionComment.setText("an Extended Label");
            MessageFormat messageForm = new MessageFormat(
                    stringDatabase.getString("NodeDefinitionPanel.jTextAreaLabelNodeDefinitionComment.Text"));
            Object[] labelArgs = new Object[]{getJTextFieldNodeName().getText()};
            jTextAreaLabelNodeDefinitionComment.setText(messageForm.format(labelArgs));
        }
        return jTextAreaLabelNodeDefinitionComment;
    }
    
    /**
     * This method initialises commentHTMLScrollPaneNodeDefinitionComment
     *
     * @return a new comment HTML scroll pane.
     */
    private CommentHTMLScrollPane getCommentHTMLScrollPaneNodeDefinitionComment() {
        if (commentHTMLScrollPaneNodeDefinitionComment == null) {
            commentHTMLScrollPaneNodeDefinitionComment = new CommentHTMLScrollPane();
            commentHTMLScrollPaneNodeDefinitionComment.setName("commentHTMLScrollPaneNodeDefinitionComment");
            commentHTMLScrollPaneNodeDefinitionComment.addCommentListener(this);
        }
        return commentHTMLScrollPaneNodeDefinitionComment;
    }
    
    /**
     * @return always {@code null}: the panel holds no variable type
     */
    public VariableType getVariableType() {
        return variableType;
    }
    
    /**
     * Invoked when an item has been selected.
     *
     * @param e event information.
     */
    @Override @SuppressWarnings("unchecked") public void itemStateChanged(ItemEvent e) {
        int optionDeselected = 0;
        ItemSelectable itemSelectable = e.getItemSelectable();
        Object[] selected = itemSelectable.getSelectedObjects();
        String itemSelected = selected.length == 0 ? "null" : selected[0].toString();
        JComboBox<String> comboBox = (JComboBox<String>) e.getSource();
        if (e.getStateChange() == ItemEvent.DESELECTED) {
            comboBox.getSelectedIndex();
            comboBoxPreviousSelectedItem = e.getItem();
        }
        if (comboBox.equals(jComboBoxNodePurpose)) {
            if (itemSelected != null && e.getStateChange() == ItemEvent.SELECTED) {
                for (String purposeString : Purpose.getListStrings(true)) {
                    if (itemSelected.equals(Purpose.getString(purposeString))) {
                        try {
                            new PurposeEdit(node, purposeString).executeEdit();
                        } catch (DoEditException ex) {
                            showThePurposeOf(node);
                            jComboBoxNodePurpose.hidePopup();
                            throw new UnrecoverableException(ex);
                        }
                        break;
                    }
                }
                
            }
        } else if (comboBox.equals(jComboBoxNodeRelevance)) {
            if (itemSelected != null && e.getStateChange() == ItemEvent.SELECTED) {
                RelevanceEdit relevanceEdit = new RelevanceEdit(node, relevanceIn(itemSelected));
                try {
                    relevanceEdit.executeEdit();
                } catch (DoEditException e1) {
                    throw new UnrecoverableException(e1);
                }
            }
        } else if (comboBox.equals(jComboBoxTimeSlice)) {
            if (itemSelected != null && e.getStateChange() == ItemEvent.SELECTED) {
                TimeSliceEdit timeSliceEdit;
                if (itemSelected.equals(stringDatabase.getString("NodeDefinitionPanel.Atemporal.Text"))) {
                    timeSliceEdit = new TimeSliceEdit(node, Integer.MIN_VALUE);
                } else {
                    timeSliceEdit = new TimeSliceEdit(node, Integer.parseInt(itemSelected));
                }
                try {
                    ProbNet probNet = node.getProbNet();
                    timeSliceEdit.executeEdit();
                    // comboBox.setSelectedIndex(optionSelected);
                } catch (DoEditException e1) {
                    /*
                    Issue 203
                    https://bitbucket.org/cisiad/org.openmarkov.issues/issue/203/two-time-related-variables-with-identical
                    If the selected time slice already exists in the network, the previous selected item
                    is re-selected and an error is displayed
                     */
                    jComboBoxTimeSlice.setSelectedItem(comboBoxPreviousSelectedItem);
                    jComboBoxTimeSlice.hidePopup();
                    throw new UnrecoverableException(e1);
                }
            }
        } else if (comboBox.equals(jComboBoxNetworkAgents)) {
            if (itemSelected != null
                /* && e.getStateChange() == ItemEvent.SELECTED */) {
                StringWithProperties agent = new StringWithProperties(itemSelected);
                NodeAgentEdit nodeAgentEdit = new NodeAgentEdit(node, agent);
                try {
                    nodeAgentEdit.executeEdit();
                    // comboBox.setSelectedIndex(optionSelected);
                } catch (DoEditException e1) {
                    throw new UnrecoverableException(e1);
                }
            }
        } else if (comboBox.equals(jComboBoxDecisionCriteria)) {
            if (itemSelected != null) {
                
                // Search the criterion into probNets decision criteria
                Criterion decisionCriteria = (Criterion) jComboBoxDecisionCriteria.getSelectedItem();
                NodeDecisionCriteriaEdit nodeDecisionCriteriaEdit = new NodeDecisionCriteriaEdit(node,
                                                                                                 decisionCriteria);
                try {
                    ProbNet probNet = node.getProbNet();
                    nodeDecisionCriteriaEdit.executeEdit();
                } catch (DoEditException e1) {
                    throw new UnrecoverableException(e1);
                }
            }
        }
    }
    
    /**
     * Gives the node the name in the name field when the focus leaves the field for another place of the tabs of the
     * dialog, or because another tab is chosen. When it leaves for the buttons or another window, or because the
     * dialog closes, "OK" or "Cancel" decide.
     *
     * @param e - event information
     */
    @Override public void focusLost(FocusEvent e) {
        if (!e.getSource().equals(this.jTextFieldNodeName)) {
            return;
        }
        Component tabs = SwingUtilities.getAncestorOfClass(JTabbedPane.class, this.jTextFieldNodeName);
        Component destination = e.getOppositeComponent();
        Window window = SwingUtilities.getWindowAncestor(this.jTextFieldNodeName);
        boolean anotherPlaceOfTheTabs = tabs != null && destination != null && SwingUtilities.isDescendingFrom(destination, tabs);
        boolean anotherTab = window != null && window.isVisible() && !this.jTextFieldNodeName.isShowing();
        if (!anotherPlaceOfTheTabs && !anotherTab) {
            return;
        }
        // actionPerformedNodeNameChangeValue();
        try {
            applyName();
        } catch (DoEditException e1) {
            throw new UnrecoverableException(e1);
        }
    }
    
    /** Gives the node the name in the name field, if it is another one. */
    public void applyName() throws DoEditException {
        if (!node.getVariable().getBaseName().equals(this.jTextFieldNodeName.getText())) {
            new NodeBaseNameEdit(node, this.jTextFieldNodeName.getText()).executeEdit();
        }
    }
    
    /**
     * Invoked when a focus gained action occurs.
     *
     * @param e - event information
     */
    @Override public void focusGained(FocusEvent e) {
        if (e.getSource().equals(this.jTextFieldNodeName)) {
            this.getJTextFieldNodeName().selectAll();
        }
    }
    
    /**
     * Fills the fields with the name, relevance, purpose, comment, "always observed" and "always append" values of
     * the node, without editing it.
     *
     * @param node node to read; the node held by this panel does not change
     */
    public void setFieldsFromProperties(Node node) {
        jTextFieldNodeName.setText(node.getVariable().getBaseName());
        // node variable type
        // relevance
        // if (properties.getVariable().getVariableType() ==
        // VariableType.FINITE_STATES){
        showTheRelevanceOf(node);
        jComboBoxNodeRelevance.setEnabled(true);
        // purpose
        showThePurposeOf(node);
        jComboBoxNodePurpose.setEnabled(true);
        // }
        // node comment title
        MessageFormat messageForm = new MessageFormat(
                stringDatabase.getString("NodeDefinitionPanel.commentHTMLScrollPaneNodeDefinitionComment.Text"));
        String shortNodeName = getJTextFieldNodeName().getText();
        Object[] labelArgs = new Object[]{shortNodeName};
        commentHTMLScrollPaneNodeDefinitionComment.setTitle(messageForm.format(labelArgs));
        // node def comment
        commentHTMLScrollPaneNodeDefinitionComment.setCommentHTMLTextPaneText(node.getComment());
        jCheckboxAlwaysObserved.setSelected(node.isAlwaysObserved());
        if (node.getNodeType() == NodeType.EVENT) {
            jCheckboxAlwaysAppend.setSelected(node.isAlwaysAppend());
        }
    }
    
    /** Selects the purpose of the node in its list, without editing the node; the last one if it is not in the list. */
    private void showTheRelevanceOf(Node node) {
        jComboBoxNodeRelevance.removeItemListener(this);
        jComboBoxNodeRelevance.setSelectedItem(node.getRelevance());
        jComboBoxNodeRelevance.addItemListener(this);
    }
    
    /**
     * Returns the number that is written; if it is not a finite number, shows again the relevance of the node.
     *
     * @throws UnrecoverableException if it is not a finite number; its cause says it to the user
     */
    private double relevanceIn(String written) {
        double relevance;
        try {
            relevance = Double.parseDouble(written);
        } catch (NumberFormatException notANumber) {
            relevance = Double.NaN;
        }
        if (Double.isFinite(relevance)) {
            return relevance;
        }
        showTheRelevanceOf(node);
        jComboBoxNodeRelevance.hidePopup();
        throw new UnrecoverableException(new MismatchedValueException("a number", written));
    }
    
    private void showThePurposeOf(Node node) {
        jComboBoxNodePurpose.removeItemListener(this);
        String purpose = Purpose.getListStrings(false)[Purpose.getIndex(node.getPurpose())];
        jComboBoxNodePurpose.setSelectedItem(purpose);
        jComboBoxNodePurpose.addItemListener(this);
    }
    
    /**
     * This method checks the name in the name field against the constraints of
     * the network on names: depending on them, the name must not be empty, must
     * not be that of another node and must not have a character that a file
     * cannot keep.
     *
     * @throws ConstraintViolatedException if the name breaks one of those constraints.
     */
    public void checkNameConstraints() throws ConstraintViolatedException {
        new NodeBaseNameEdit(node, this.jTextFieldNodeName.getText()).tryConstraintsWillBeMet();
    }
    
    @Override public void commentHasChanged() throws DoEditException {
        
        // check if the comment is empty
        String comment = getCommentHTMLScrollPaneNodeDefinitionComment().isEmpty() ?
                "" :
                getCommentHTMLScrollPaneNodeDefinitionComment().getCommentText();
        
        NodeCommentEdit nodeCommentEdit = new NodeCommentEdit(node, comment);
        ProbNet probNet = node.getProbNet();
        nodeCommentEdit.executeEdit();
    }
    
    /****
     * Starts the edit event to change the alwaysObserved property
     */
    public void alwaysObservedPropertyHasChanged() throws DoEditException {
        new NodeAlwaysObservedEdit(this.node, this.jCheckboxAlwaysObserved.isSelected()).executeEdit();
    }
    
    private void alwaysAppendPropertyHasChanged() throws DoEditException {
        new EventNodeAlwaysAppendEdit(this.node, jCheckboxAlwaysAppend.isSelected()).executeEdit();
    }
    
    @Override public void actionPerformed(ActionEvent e) {
        try {
            if (e.getSource().equals(this.jCheckboxAlwaysObserved)) {
                alwaysObservedPropertyHasChanged();
            }
            if (e.getSource().equals(this.jCheckboxAlwaysAppend)) {
                alwaysAppendPropertyHasChanged();
            }
        } catch (DoEditException e1) {
            this.jCheckboxAlwaysObserved.setSelected(this.node.isAlwaysObserved());
            throw new UnrecoverableException(e1);
        }
    }
    
}