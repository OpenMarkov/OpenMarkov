/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.node;

import org.openmarkov.core.model.network.*;
import org.openmarkov.gui.dialog.common.OkCancelDialog;
import org.openmarkov.gui.graphic.VisualNode;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import javax.swing.*;
import java.awt.*;
import java.io.Serial;

/**
 * Dialog box to add a finding in a node: one radio button per state of a
 * finite-states variable, or a number box for any other variable. OK sets the
 * finding through the evidence manager of the network editor.
 *
 * @author asaez
 * @version 1.0
 */
public class AddFindingDialog extends OkCancelDialog {
    @Serial
    private static final long serialVersionUID = 5618641549380924577L;
    /**
     * Object where the finding will be set.
     */
    protected VisualNode visualNode;
    /**
     * Button group that holds the radio buttons that will be shown. There is a
     * radio button for each state of the node.
     */
    private ButtonGroup buttonGroup = null;
    
    private JSpinner evidenceSpinner;
    
    private final NetworkEditorPanel networkEditorPanel;
    
    private final StringDatabase stringDatabase = StringDatabase.getUniqueInstance();
    
    private final ProbNet probNet;
    private final Variable variable;
    
    private final Finding finding;
    

    private Finding newFinding;
    

    /**
     * Creates the dialog and opens a sub-history of edits in {@code probNet}, which OK closes and Cancel undoes.
     *
     * @param owner              window that owns the dialog.
     * @param probNet            network of the node.
     * @param variable           variable of the node.
     * @param visualNode         the node to which this dialog is associated.
     * @param finding            the current finding of the variable, or {@code null} if there is none
     * @param networkEditorPanel editor whose evidence manager receives the new finding.
     */
    public AddFindingDialog(Window owner, ProbNet probNet, Variable variable, VisualNode visualNode, Finding finding, NetworkEditorPanel networkEditorPanel) {
        super(owner);
        this.visualNode = visualNode;
        this.variable = variable;
        this.finding = finding;
        this.networkEditorPanel = networkEditorPanel;
        this.probNet = probNet;
        initialize();
        setMinimumSize(new Dimension(260, getHeight()));
        int posX = owner.getX() + (owner.getWidth() - this.getWidth()) / 2;
        int posY = owner.getY() + (owner.getHeight() - this.getHeight()) / 2;
        this.setLocation(posX, posY);
        setModal(true);
        setIconImage(null);
        
    }
    
    public ChosenOption requestValues() {
        setVisible(true);
        return getSelectedOption();
    }
    
    protected void initialize() {
        probNet.getPNESupport().setWithUndo(true);
        probNet.getPNESupport().openNewSubEditHistory();
        setTitle(stringDatabase.getString("AddFindingDialog.Title"));
        configureComponentsPanel();
        
        
        pack();
        
    }
    
    
    private void configureComponentsPanel() {
        getComponentsPanel().add(getPrincipalPanel());
    }
    
    
    private JPanel getPrincipalPanel() {
        JPanel principalPanel = new JPanel();
        JPanel textPanel = new JPanel();
        this.buttonGroup = new ButtonGroup();
        JPanel radioButtonsPanel = new JPanel();
        
        principalPanel.setLayout(new BorderLayout());
        textPanel.setLayout(new GridLayout(3, 1));
        textPanel.add(new JLabel(""));
        textPanel.add(new JLabel(this.variable.getName(), SwingConstants.CENTER));
        textPanel.add(new JLabel(""));
        principalPanel.add(textPanel, BorderLayout.NORTH);
        
        if (this.variable.getVariableType() == VariableType.FINITE_STATES) {
            State[] states = this.variable.getStates();
            radioButtonsPanel.setLayout(new GridLayout(states.length, 1));
            String initialState = initialState(states, finding);
            for (int i = states.length - 1; i >= 0; i--) {
                String stateName = states[i].getName();
                JRadioButton jRadioButton = new JRadioButton(stateName);
                jRadioButton.setSelected(stateName.equals(initialState));
                radioButtonsPanel.add(jRadioButton);
                jRadioButton.setActionCommand(stateName);
                
                buttonGroup.add(jRadioButton);
                jRadioButton.addActionListener(evt -> newFinding =
                        new Finding(this.variable, this.variable.getState((String) getSelectedState())));
            }
            principalPanel.add(radioButtonsPanel, BorderLayout.CENTER);
        } else {
            PartitionedInterval variableDomain = this.variable.getPartitionedInterval();
            double minValue = (variableDomain.isLeftClosed()) ?
                    variableDomain.getMin() :
                    variableDomain.getMin() + this.variable.getPrecision();
            double maxValue = (variableDomain.isRightClosed()) ?
                    variableDomain.getMax() :
                    variableDomain.getMax() - this.variable.getPrecision();
            double defaultValue = (finding != null) ? finding.getNumericalValue() : minValue;
            SpinnerNumberModel model = new SpinnerNumberModel(defaultValue, minValue, maxValue,
                                                              this.variable.getPrecision());
            evidenceSpinner = new JSpinner(model);
            evidenceSpinner.setPreferredSize(new Dimension(100, 20));
            JLabel valueLabel = new JLabel("Numeric value:");
            valueLabel.setLabelFor(evidenceSpinner);
            JPanel namelessPanel = new JPanel();
            namelessPanel.add(valueLabel);
            namelessPanel.add(evidenceSpinner);
            principalPanel.add(namelessPanel, BorderLayout.CENTER);
        }
        
        return principalPanel;
    }
    
    /**
     * Returns the name of the state the dialog starts on: that of the current finding, if there is one,
     * or else the first state.
     *
     * @param states  states of the variable
     * @param finding current finding of the variable, or {@code null} if there is none
     * @return the name of the state to select
     */
    static String initialState(State[] states, Finding finding) {
        return (finding != null) ? finding.getState() : states[0].getName();
    }
    
    /**
     * Returns the name of the selected state for a finite-states variable, or the {@code Double} in the number box
     * for any other variable.
     */
    public Object getSelectedState() {
        if (variable.getVariableType() == VariableType.FINITE_STATES) {
            return buttonGroup.getSelection().getActionCommand();
        }
        return evidenceSpinner.getValue();
    }
    
    @Override
    protected boolean doOkClickBeforeHide() throws Exception {
        if (this.variable.getVariableType() == VariableType.FINITE_STATES) {
            newFinding = new Finding(this.variable, this.variable.getState((String) getSelectedState()));
        } else {
            newFinding = new Finding(this.variable, (Double) getSelectedState());
        }
        if (!visualNode.isPreResolutionFinding()) {
            networkEditorPanel.getEvidenceManager().setNewFinding(visualNode, null, newFinding, false);
        } else {
            networkEditorPanel.getEvidenceManager().setNewFinding(visualNode, finding, newFinding, false);
        }
        probNet.getPNESupport().closeSubEditHistory();
        return super.doOkClickBeforeHide();
    }
    
    @Override protected void doCancelClickBeforeHide() {
        probNet.getPNESupport().cancelLastSubEditHistory();
    }
    
}
