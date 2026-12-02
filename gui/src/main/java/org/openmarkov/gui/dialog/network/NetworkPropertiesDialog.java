/*
 *  Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.network;

import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.gui.dialog.common.OkCancelDialog;
import org.openmarkov.gui.util.PropertyNames;
import org.openmarkov.gui.window.OMTabbedPane;
import org.openmarkov.java.swing.ComponentUtilities;

import javax.swing.JOptionPane;
import javax.swing.JTabbedPane;
import java.awt.Component;
import java.awt.Window;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import java.util.stream.IntStream;

/**
 * Dialog box to set the properties of a network, in tabs: definition, variables, decision criteria, agents, temporal
 * options and other properties. The tabs of decision criteria, agents and temporal options are shown only when they
 * apply to the network.
 * <p>
 * The changes made in the tabs are applied to the network as edits, most of them at once and the cycle length on OK;
 * Cancel undoes the edits made while the dialog was open.
 *
 * @author jmendoza
 * @version 1.2 jlgozalo new Group layout and semantic errors fixed
 */
public class NetworkPropertiesDialog extends OkCancelDialog implements PropertyNames {
    private static final long serialVersionUID = -8734100506781534551L;
    /**
     * String database
     */
    protected final StringDatabase stringDatabase = StringDatabase.getUniqueInstance();
    private ProbNet probNet = null;
    /**
     * Panel to tab the different options.
     */
    private OMTabbedPane tabbedPane = null;
    /**
     * Panel that contains the panel where definition fields are. It is used to
     * place the fields at the top of the panel.
     */
    private NetworkDefinitionPanel networkDefinitionPanel = null;
    /**
     * Panel that contains the panel where variables definition fields are. It
     * is used to place the fields at the top of the panel.
     */
    private NetworkVariablesPanel networkVariablesPanel = null;
    /**
     * Panel that contains the panel where a set of other additionalProperties
     * are. It is used to place the fields at the top of the panel.
     */
    private NetworkOtherPropertiesPanel networkOtherPropertiesPanel = null;
    /**
     * Panel containing 'Decision Criteria', shown only for networks that have nodes other than chance nodes.
     * It is used to place the fields at the top of the panel.
     */
    private NetworkDecisionCriteriaPanel networkDecisionCriteriaPanel = null;
    /**
     * Panel containing 'Agents' for a probNet.
     * It is used to place the fields at the top of the panel.
     */
    private NetworkAgentsPanel networkAgentsPanel;
    /**
     * Panel containing 'temporal Options', shown only for networks not restricted to atemporal variables.
     * It is used to place the fields at the top of the panel.
     */
    private NetworkTemporalOptionsPanel networkTemporalOptionsPanel;
    
    /**
     * Creates the dialog and opens, in the edit history of {@code probNet}, a group for the edits made in the dialog,
     * which OK closes and Cancel undoes.
     *
     * @param owner    window that owns the dialog.
     * @param probNet  network whose properties are shown
     * @param readOnly if true, the fields take no input and OK applies nothing
     */
    public NetworkPropertiesDialog(Window owner, ProbNet probNet, boolean readOnly) {
        super(owner);
        if (probNet != null) {
            probNet.getPNESupport().setWithUndo(true);
            probNet.getPNESupport().openNewSubEditHistory();
            this.probNet = probNet;
            initialize();
            setName("NetworkPropertiesDialog");
            setLocationRelativeTo(owner);
        }
        initialize();
        this.readOnly = readOnly;
        if (this.readOnly) {
            for (var tab : this.getTabbedPane().getComponents()) {
                ComponentUtilities.findComponents(tab, Component.class, ignored -> true)
                                  .forEach(ComponentUtilities::removeInputsFor);
            }
        }
        setName("NetworkPropertiesDialog");
        setLocationRelativeTo(owner);
    }
    
    /**
     * This method configures the dialog box.
     */
    private void initialize() {
        String title = stringDatabase.getString("NetworkPropertiesDialog.Title");
        if (probNet != null) {
            title += ": " + probNet.getName();
        }
        setTitle(title);
        configureComponentsPanel();
        pack();
    }
    
    /**
     * Sets up the panel where all components, except the buttons of the buttons
     * panel, will be appear.
     */
    private void configureComponentsPanel() {
        getComponentsPanel().add(getTabbedPane());
    }
    
    record Tab(String title, Supplier<Component> component, BooleanSupplier use) {
    }
    
    private final List<Tab> TABS = List.of(
            new Tab("NetworkPropertiesDialog.DefinitionTab", () -> getNetworkDefinitionPanel(), () -> true),
            new Tab("NetworkPropertiesDialog.VariablesTab", () -> getNetworkVariablesPanel(), () -> true),
            new Tab("NetworkPropertiesDialog.DecisionCriteriaTab", () -> getNetworkDecisionCriteriaPanel(), () -> getNetworkDecisionCriteriaPanel().update(probNet)),
            new Tab("NetworkPropertiesDialog.AgentsTab", () -> getNetworkAgentsPanel(), () -> getNetworkAgentsPanel().update(probNet)),
            new Tab("NetworkPropertiesDialog.TemporalOptionsTab", () -> getNetworkTemporalOptionsPanel(), () -> getNetworkTemporalOptionsPanel().update(probNet)),
            new Tab("NetworkPropertiesDialog.OtherPropertiesTab", () -> getNetworkOtherPropertiesPanel(), () -> true)
    );
    
    /**
     * Returns the tabbed pane; the first call creates it with the tabs that apply to the network.
     */
    private JTabbedPane getTabbedPane() {
        if (tabbedPane == null) {
            tabbedPane = new OMTabbedPane();
            tabbedPane.setName("tabbedPane");
            setOnlyNecesaryTabs();
        }
        return tabbedPane;
    }
    
    private void setOnlyNecesaryTabs() {
        for (int tabIndex = 0; tabIndex < TABS.size(); tabIndex++) {
            Tab tab = TABS.get(tabIndex);
            var shouldBePresent = tab.use.getAsBoolean();
            JTabbedPane jTabbedPane = getTabbedPane();
            var componentIndex = jTabbedPane.indexOfComponent(tab.component.get());
            if (!shouldBePresent) {
                if (componentIndex != -1) {
                    jTabbedPane.remove(componentIndex);
                }
                continue;
            }
            if (componentIndex != -1) {
                continue;
            }
            List<Component> prevComponents = IntStream
                    .range(0, tabIndex)
                    .mapToObj(TABS::get)
                    .map(Tab::component)
                    .map(Supplier::get)
                    .toList();
            var prevComponentIndex = prevComponents
                    .reversed()
                    .stream()
                    .map(jTabbedPane::indexOfComponent)
                    .filter(i -> i != -1)
                    .findFirst()
                    .orElse(-1);
            int insertionIndex = prevComponentIndex+1;
            jTabbedPane.insertTab(StringDatabase.getUniqueInstance()
                                                .getString(tab.title), null, tab.component.get(), null, insertionIndex);
        }
    }
    
    /**
     * Returns the decision criteria panel, creating it on the first call.
     */
    private NetworkDecisionCriteriaPanel getNetworkDecisionCriteriaPanel() {
        if (networkDecisionCriteriaPanel == null) {
            networkDecisionCriteriaPanel = new NetworkDecisionCriteriaPanel(this, probNet);
            networkDecisionCriteriaPanel.setName("networkDecisionCriteriaPanel");
        }
        return networkDecisionCriteriaPanel;
    }
    
    /**
     * Returns the agents panel, creating it on the first call.
     */
    private NetworkAgentsPanel getNetworkAgentsPanel() {
        if (networkAgentsPanel == null) {
            networkAgentsPanel = new NetworkAgentsPanel(probNet);
            networkAgentsPanel.setName("networkAgentsPanel");
        }
        return networkAgentsPanel;
    }
    
    /**
     * Returns the temporal options panel, creating it on the first call.
     */
    private NetworkTemporalOptionsPanel getNetworkTemporalOptionsPanel() {
        if (networkTemporalOptionsPanel == null) {
            networkTemporalOptionsPanel = new NetworkTemporalOptionsPanel(probNet);
            networkTemporalOptionsPanel.setName("networkTemporalOptionsPanel");
        }
        return networkTemporalOptionsPanel;
    }
    
    /**
     * Returns the definition panel, creating it on the first call.
     */
    private NetworkDefinitionPanel getNetworkDefinitionPanel() {
        if (networkDefinitionPanel == null) {
            networkDefinitionPanel = new NetworkDefinitionPanel(this, probNet);
            networkDefinitionPanel.setName("networkDefinitionPanel");
        }
        return networkDefinitionPanel;
    }
    
    /**
     * Returns the variables panel, creating it on the first call.
     */
    private NetworkVariablesPanel getNetworkVariablesPanel() {
        if (networkVariablesPanel == null) {
            networkVariablesPanel = new NetworkVariablesPanel(probNet);
            networkVariablesPanel.setName("networkVariablesPanel");
        }
        return networkVariablesPanel;
    }
    
    /**
     * Returns the panel of other properties, creating it on the first call.
     */
    private NetworkOtherPropertiesPanel getNetworkOtherPropertiesPanel() {
        if (networkOtherPropertiesPanel == null) {
            networkOtherPropertiesPanel = new NetworkOtherPropertiesPanel();
            networkOtherPropertiesPanel.setName("networkOtherPropertiesPanel");
            if (probNet != null) {
                networkOtherPropertiesPanel.setProbNetProperties(probNet);
            }
        }
        return networkOtherPropertiesPanel;
    }
    
    /**
     * This method carries out the actions when the user press the Ok button
     * before hide the dialog: unless the dialog is read-only, it applies the cycle length; then it closes the group of
     * edits of the dialog.
     *
     * @return false, leaving the dialog open, if the cycle length written is not valid; true otherwise
     */
    @Override protected boolean doOkClickBeforeHide() {
        // Nothing can be changed in a dialog to read: none of its tabs is applied
        if (this.readOnly) {
            probNet.getPNESupport().closeSubEditHistory();
            return true;
        }
        if (networkTemporalOptionsPanel != null && !networkTemporalOptionsPanel.applyCycleLength()) {
            StringDatabase strings = StringDatabase.getUniqueInstance();
            JOptionPane.showMessageDialog(this, strings.getString("NetworkTemporalOptionsPanel.InvalidCycleLength"),
                                          strings.getString("ErrorWindow.Title"), JOptionPane.ERROR_MESSAGE);
            return false;
        }
        probNet.getPNESupport().closeSubEditHistory();
        return NetworkDefinitionPanel.checkName();
    }
    
    // ESCA-JAVA0025: allows an empty method to override another one
    
    /**
     * This method carries out the actions when the user press the Cancel button
     * before hide the dialog: it undoes the edits made while the dialog was open.
     */
    @Override protected void doCancelClickBeforeHide() {
        probNet.getPNESupport().cancelLastSubEditHistory();
        //Should cancel instead
    }
    
    /**
     * This method shows the dialog and requests the user the network
     * properties.
     *
     * @return {@link ChosenOption#Ok} if the user has pressed the 'OK' button or
     * {@link ChosenOption#Cancel} if the user has pressed the 'Cancel' button.
     */
    public ChosenOption showProperties() {
        setVisible(true);
        return getSelectedOption();
    }
    
    public ProbNet getProbNet() {
        return probNet;
    }
    
    /**
     * Shows or hides the tabs of decision criteria, agents and temporal options as they apply to the network, for
     * example after its type changes in the definition panel.
     */
    public void update() {
        setOnlyNecesaryTabs();
    }
    
    private final boolean readOnly;
}