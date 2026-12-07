/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.network;

import org.openmarkov.core.action.core.NetworkDefaultStatesEdit;
import org.openmarkov.core.action.core.RemoveConstraintEdit;
import org.openmarkov.core.action.core.VariableTypeConstraintEdit;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.constraint.OnlyContinuousVariables;
import org.openmarkov.core.model.network.constraint.OnlyDiscreteVariables;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.gui.util.GUIDefaultStates;

import javax.swing.DefaultListCellRenderer;
import javax.swing.GroupLayout;
import javax.swing.GroupLayout.Alignment;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.LayoutStyle.ComponentPlacement;
import javax.swing.SwingConstants;
import java.awt.Component;
import java.util.Arrays;
import java.util.List;

/**
 * Tab of {@link NetworkPropertiesDialog} that sets which kind of variables a network accepts (only discrete, or
 * discrete and continuous), with a drop-down list, and its default states, with another. For an existing network,
 * each change is applied to it at once, as an edit.
 *
 * @author jlgozalo
 * @version 1.0
 */
public class NetworkVariablesPanel extends JPanel {
    private static final long serialVersionUID = -5183671164848473079L;
    /**
     * String database
     */
    protected final StringDatabase stringDatabase = StringDatabase.getUniqueInstance();
    /**
     * Label of the variables Type checkboxes
     */
    private JLabel jLabelVariablesType = null;
    /**
     * Label of the default states field.
     */
    private JLabel jLabelDefaultStates = null;
    /**
     * Combobox where the user can choose the default states. Each item is a domain, the states it
     * is made of, so that reading the choice back does not depend on the position of the item nor
     * on undoing the text shown for it.
     */
    private JComboBox<List<String>> jComboBoxDefaultStates = null;
    /**
     * Specifies if the panel was given no network, as for a new one.
     */
    private final boolean newNetwork;
    private ProbNet probNet;
    private JComboBox<String> jComboBoxVariableType;
    
    /**
     * Creates the panel for {@code probNet}; with {@code null}, the fields are not filled and their changes are not
     * applied to any network.
     */
    public NetworkVariablesPanel(ProbNet probNet) {
        this.probNet = probNet;
        this.newNetwork = probNet == null;
        setName("NetworkVariablesPanel");
        initialize();
        fill();
    }
    
    /**
     * Creates the panel for a new network: the fields are not filled and their changes are not applied to any
     * network.
     */
    public NetworkVariablesPanel() {
        this.newNetwork = true;
        setName("NetworkVariablesPanel");
        initialize();
        fill();
    }
    
    /**
     * initialises the layout for this panel.
     */
    private void initialize() {
        final GroupLayout groupLayout = new GroupLayout(this);
        groupLayout.setHorizontalGroup(groupLayout.createParallelGroup(Alignment.LEADING).addGroup(
                groupLayout.createSequentialGroup()
                           .addGap(26)
                           .addGroup(
                                   groupLayout.createParallelGroup(Alignment.LEADING)
                                              .addGroup(groupLayout.createSequentialGroup()
                                                                   .addComponent(getJLabelVariablesType(), GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE,
                                                                                 GroupLayout.PREFERRED_SIZE)
                                                                   .addPreferredGap(ComponentPlacement.RELATED)
                                                                   .addComponent(getJComboBoxVariableType(), GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE,
                                                                                 GroupLayout.PREFERRED_SIZE))
                                              .addGroup(groupLayout.createSequentialGroup()
                                                                   .addComponent(getJLabelDefaultStates(), GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE,
                                                                                 GroupLayout.PREFERRED_SIZE)
                                                                   .addPreferredGap(ComponentPlacement.RELATED)
                                                                   .addComponent(getJComboBoxDefaultStates(), GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE,
                                                                                 GroupLayout.PREFERRED_SIZE)))
                           .addContainerGap(17, Short.MAX_VALUE)));
        groupLayout.setVerticalGroup(groupLayout.createParallelGroup(Alignment.LEADING).addGroup(
                groupLayout.createSequentialGroup()
                           .addGap(11)
                           .addGroup(
                                   groupLayout.createParallelGroup(Alignment.BASELINE)
                                              .addComponent(getJLabelVariablesType(), GroupLayout.PREFERRED_SIZE, 39,
                                                            GroupLayout.PREFERRED_SIZE)
                                              .addComponent(getJComboBoxVariableType(), GroupLayout.PREFERRED_SIZE,
                                                            GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                           .addGap(6)
                           .addGroup(
                                   groupLayout.createParallelGroup(Alignment.BASELINE)
                                              .addComponent(getJLabelDefaultStates())
                                              .addComponent(getJComboBoxDefaultStates(), GroupLayout.PREFERRED_SIZE,
                                                            GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                           .addContainerGap(224, Short.MAX_VALUE)));
        groupLayout.linkSize(SwingConstants.HORIZONTAL, getJLabelVariablesType(), getJLabelDefaultStates());
        setLayout(groupLayout);
    }
    
    /**
     * This method initialises jLabelVariablesType
     *
     * @return the Variables Type JLabel
     */
    private JLabel getJLabelVariablesType() {
        if (jLabelVariablesType == null) {
            jLabelVariablesType = new JLabel();
            jLabelVariablesType.setName("jLabelVariablesType");
            jLabelVariablesType.setText("a Label : ");
            jLabelVariablesType.setText(stringDatabase.getString("NetworkVariablesPanel.jLabelVariablesType.Text"));
        }
        return jLabelVariablesType;
    }
    
    /**
     * This method initialises jLabelDefaultStates.
     *
     * @return the Default States JLabel
     */
    private JLabel getJLabelDefaultStates() {
        if (jLabelDefaultStates == null) {
            jLabelDefaultStates = new JLabel();
            jLabelDefaultStates.setName("jLabelDefaultStates");
            jLabelDefaultStates.setText("a Label : ");
            jLabelDefaultStates.setText(stringDatabase.getString("NetworkVariablesPanel.jLabelDefaultStates.Text"));
            jLabelDefaultStates.setLabelFor(jComboBoxDefaultStates);
        }
        return jLabelDefaultStates;
    }
    
    /**
     * This method initialises jComboBoxDefaultStates.
     *
     * @return the Default States JCombo Box
     */
    private JComboBox<List<String>> getJComboBoxDefaultStates() {
        if (jComboBoxDefaultStates == null) {
            jComboBoxDefaultStates = new JComboBox<>();
            for (List<String> domain : GUIDefaultStates.getAllDomains()) {
                jComboBoxDefaultStates.addItem(domain);
            }
            jComboBoxDefaultStates.setRenderer(new DomainRenderer());
            jComboBoxDefaultStates.setName("jComboBoxDefaultStates");
            // jComboBoxDefaultStates.addItemListener(this);
        }
        return jComboBoxDefaultStates;
    }

    /**
     * Shows a domain as the language-dependent strings of its states separated by dashes.
     */
    @SuppressWarnings("serial") private static class DomainRenderer extends DefaultListCellRenderer {
        @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                               boolean isSelected, boolean cellHasFocus) {
            Object text = (value instanceof List<?> domain)
                    ? GUIDefaultStates.getString(domain.stream().map(String::valueOf).toList())
                    : value;
            return super.getListCellRendererComponent(list, text, index, isSelected, cellHasFocus);
        }
    }
    
    /**
     * This method initialises jComboBoxVariableType.
     *
     * @return the Variable Type JCombo Box
     */
    private JComboBox<String> getJComboBoxVariableType() {
        if (jComboBoxVariableType == null) {
            jComboBoxVariableType = new JComboBox<String>(getListOfTypes());
            jComboBoxVariableType.setName("jComboBoxVariableType");
        }
        return jComboBoxVariableType;
    }
    
    private String[] getListOfTypes() {
        // TODO only discrete variable are enabled
        String[] types = {
                stringDatabase.getString("NetworkVariablesPanel.ConstraintVariableType.Items." + "onlydiscrete"),
                stringDatabase.getString(
                        "NetworkVariablesPanel.ConstraintVariableType." + "Items.discreteandcontinuous")};
        return types;
    }
    
    /**
     * For an existing network, this method fills the fields from it and makes their changes
     * apply edits to it.
     */
    private void fill() {
        if (!newNetwork) {
            State[] states = probNet.getDefaultStates();
            // TODO modificar el indice a 2 cuando la creacion de variables
            // continuas este implementado
            int index = 1;
            for (PNConstraint constraint : probNet.getConstraints()) {
                if (constraint instanceof OnlyDiscreteVariables) {
                    index = 0;
                    break;
                }
                /*
                 * }else if (constraint instanceof OnlyContinuousVariables){
                 * index=1; break; }
                 */
            }
            jComboBoxVariableType.setSelectedIndex(index);
            selectDomain(states);
            jComboBoxVariableType.addActionListener(arg0 -> {
                try {
                    variableTypeChanged();
                } catch (DoEditException e) {
                    throw new UnrecoverableException(e);
                }
            });
            jComboBoxDefaultStates.addActionListener(arg0 -> {
                try {
                    defaultStatesChanged();
                } catch (DoEditException e) {
                    throw new UnrecoverableException(e);
                }
            });
        }
    }
    
    private void variableTypeChanged() throws DoEditException {
        VariableTypeConstraintEdit variableTypeCE = null;
        RemoveConstraintEdit removeCE;
        Object itemSelected = jComboBoxVariableType.getSelectedItem();
        if (itemSelected != null && itemSelected.equals(stringDatabase
                                                                .getString("NetworkVariablesPanel.ConstraintVariableType." + "Items.onlydiscrete"))) {
            
            variableTypeCE = new VariableTypeConstraintEdit(probNet, new OnlyDiscreteVariables());
            
        } else if (itemSelected != null && itemSelected.equals(stringDatabase
                                                                       .getString("NetworkVariablesPanel.ConstraintVariableType." + "Items.onlycontinuous"))) {
            
            variableTypeCE = new VariableTypeConstraintEdit(probNet, new OnlyContinuousVariables());
            
        } else if (itemSelected != null && itemSelected.equals(stringDatabase
                                                                       .getString("NetworkVariablesPanel.ConstraintVariableType." + "Items.discreteandcontinuous"))) {
            
            List<PNConstraint> constraints = probNet.getConstraints().stream()
                                                    .filter(o -> o.equals(new OnlyDiscreteVariables()) || o.equals(new OnlyContinuousVariables()))
                                                    .toList();
            if (!constraints.isEmpty()) {
                removeCE = new RemoveConstraintEdit(probNet, constraints.getFirst());
                removeCE.executeEdit();
            }
            
        }
        if (variableTypeCE != null) {
            variableTypeCE.executeEdit();
        }
    }
    
    /**
     * Leaves the default states of the network selected. A network may bring any states at all
     * ---it may come from a file written elsewhere---, and in that case they are added to the
     * list, so that the dialog shows the states the network really has instead of an unrelated
     * domain.
     *
     * @param states default states of the network.
     */
    private void selectDomain(State[] states) {
        List<String> stateNames = Arrays.stream(states).map(State::getName).toList();
        for (int index = 0; index < jComboBoxDefaultStates.getItemCount(); index++) {
            if (jComboBoxDefaultStates.getItemAt(index).equals(stateNames)) {
                jComboBoxDefaultStates.setSelectedIndex(index);
                return;
            }
        }
        jComboBoxDefaultStates.addItem(stateNames);
        jComboBoxDefaultStates.setSelectedItem(stateNames);
    }

    private void defaultStatesChanged() throws DoEditException {
        if (!(jComboBoxDefaultStates.getSelectedItem() instanceof List<?> selectedDomain)) {
            return;
        }
        State[] defaultStates = selectedDomain.stream().map(String::valueOf).map(State::new).toArray(State[]::new);
        NetworkDefaultStatesEdit networkDefaultStatesEdit = new NetworkDefaultStatesEdit(probNet, defaultStates);
        networkDefaultStatesEdit.executeEdit();
    }
    
}
