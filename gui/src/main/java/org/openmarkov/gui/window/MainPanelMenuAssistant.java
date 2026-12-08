/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.window;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.PNEditListener;
import org.openmarkov.core.action.core.ChangeNetworkTypeEdit;
import org.openmarkov.core.exception.NotSupportedOperationException;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.StringWithProperties;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.constraint.NoEventNodes;
import org.openmarkov.core.model.network.constraint.OnlyAtemporalVariables;
import org.openmarkov.core.model.network.constraint.OnlyChanceNodes;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.SameAsPrevious;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.model.network.type.DESNetworkType;
import org.openmarkov.core.model.network.type.DecisionAnalysisNetworkType;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.core.model.network.type.NetworkType;
import org.openmarkov.gui.toolplugin.ToolPluginManager;
import org.openmarkov.gui.graphic.SelectionListener;
import org.openmarkov.gui.graphic.VisualLink;
import org.openmarkov.gui.graphic.VisualNode;
import org.openmarkov.gui.localize.MenuLocalizer;
import org.openmarkov.gui.menutoolbar.common.ActionCommands;
import org.openmarkov.gui.menutoolbar.common.MenuAssistant;
import org.openmarkov.gui.menutoolbar.common.MenuItemNames;
import org.openmarkov.gui.menutoolbar.common.MenuToolBarBasic;
import org.openmarkov.gui.menutoolbar.common.ZoomMenuToolBar;
import org.openmarkov.gui.window.decisiontree.DecisionTreeEditor;
import org.openmarkov.gui.window.edition.ZoomManager;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import java.awt.Component;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Keeps the options of the menus and toolbars of the main window in step with the selected tab: it enables, disables
 * and relabels them according to the open network, its working mode, the selected nodes and links, and the edits
 * done on the network.
 *
 * @author jmendoza
 * @version 1.2.1
 */
public class MainPanelMenuAssistant extends MenuAssistant implements PNEditListener, SelectionListener {
    /**
     * The File options that need an open network, except Save: save and reopen, save as, close, load and save
     * evidence, and network properties.
     */
    public static final ActionCommands[] FILING_ACTION_COMMANDS = {ActionCommands.SAVE_OPEN_NETWORK,
            ActionCommands.SAVEAS_NETWORK, ActionCommands.CLOSE_TAB, ActionCommands.LOAD_EVIDENCE,
            ActionCommands.SAVE_EVIDENCE, ActionCommands.NETWORK_PROPERTIES};
    /**
     * The edition tools: selection and the creation of chance, decision, utility and event nodes and of links.
     */
    public static final ActionCommands[] EDITING_ACTION_COMMANDS = {ActionCommands.OBJECT_SELECTION,
            ActionCommands.CHANCE_CREATION, ActionCommands.DECISION_CREATION, ActionCommands.UTILITY_CREATION,
            ActionCommands.EVENT_CREATION, ActionCommands.LINK_CREATION};
    /**
     * Composed action command that contains inference actions.
     */
    public static final ActionCommands[] INFERENCE_ACTION_COMMANDS = {ActionCommands.CREATE_NEW_EVIDENCE_CASE,
            ActionCommands.GO_TO_FIRST_EVIDENCE_CASE, ActionCommands.GO_TO_PREVIOUS_EVIDENCE_CASE,
            ActionCommands.GO_TO_NEXT_EVIDENCE_CASE, ActionCommands.GO_TO_LAST_EVIDENCE_CASE,
            ActionCommands.CLEAR_OUT_ALL_EVIDENCE_CASES, ActionCommands.PROPAGATE_EVIDENCE};
    
    /**
     * The view options: the zoom and the way nodes are shown.
     */
    public static final ActionCommands[] VIEWING_ACTION_COMMANDS = {ActionCommands.ZOOM, ActionCommands.ZOOM_IN,
            ActionCommands.ZOOM_OUT, ActionCommands.NODES};
    
    /**
     * Menus and toolbars that show the zoom.
     */
    private final ZoomMenuToolBar[] zoomMenus;
    /**
     * MainPanel from which this object depends.
     */
    private final MainPanel mainPanel;
    private NetworkEditorPanel currentNetworkEditorPanel = null;
    
    /**
     * Constructor that registers the arrays of menus.
     *
     * @param newBasicMenus array of basic menus and toolbars.
     * @param newZoomMenus  array of zoomManager menus and toolbars.
     * @param mainPanel     MainPanel that creates this MainPanelMenuAssistant.
     */
    public MainPanelMenuAssistant(MenuToolBarBasic[] newBasicMenus, ZoomMenuToolBar[] newZoomMenus,
                                  MainPanel mainPanel) {
        super(newBasicMenus);
        ZoomMenuToolBar[] menus = newZoomMenus;
        if (menus == null) {
            menus = new ZoomMenuToolBar[0];
        }
        zoomMenus = menus;
        this.mainPanel = mainPanel;
    }
    
    /**
     * Shows {@code value} as the zoom in the zoom menus and toolbars, and disables Zoom out at the minimum zoom and
     * Zoom in at the maximum.
     */
    public void setZoom(double value) {
        for (ZoomMenuToolBar menu : zoomMenus) {
            menu.setZoom(value);
        }
        setOptionEnabled(ActionCommands.ZOOM_OUT, value != ZoomManager.MIN_VALUE);
        setOptionEnabled(ActionCommands.ZOOM_IN, value != ZoomManager.MAX_VALUE);
    }
    
    /**
     * Disables the options that need an open network, for when no network is open.
     */
    public void updateOptionsAllNetworkClosed() {
        setOptionEnabled(FILING_ACTION_COMMANDS, false);
        setOptionEnabled(ActionCommands.SAVE_NETWORK, false);
        setOptionEnabled(EDITING_ACTION_COMMANDS, false);
        setOptionEnabled(INFERENCE_ACTION_COMMANDS, false);
        setOptionEnabled(ActionCommands.SELECT_ALL, false);
        sayWhyInferenceModeIsNotOffered();
        // Every network opens in edition mode
        mainPanel.getMainMenu().getSwitchWorkingMode().setText(
                MenuLocalizer.getLabel(MenuItemNames.EDIT_SWITCH_TO_INFERENCE_MODE_MENUITEM));
        setOptionEnabled(ActionCommands.CHANGE_WORKING_MODE, false);
        setOptionEnabled(ActionCommands.CHANGE_TO_INFERENCE_MODE, false);
        setOptionEnabled(ActionCommands.CHANGE_TO_EDITION_MODE, false);
        setOptionEnabled(ActionCommands.EDITION_MODE_PREFIX, false);
        setOptionEnabled(ActionCommands.EVENT_CREATION, false);

        setOptionEnabled(ActionCommands.NODE_EXPANSION, false);
        setOptionEnabled(ActionCommands.NODE_CONTRACTION, false);
        setOptionEnabled(ActionCommands.NODE_ADD_FINDING, false);
        setOptionEnabled(ActionCommands.NODE_REMOVE_FINDING, false);
        setOptionEnabled(ActionCommands.NODE_REMOVE_ALL_FINDINGS, false);
        setOptionEnabled(ActionCommands.UNDO, false);
        setOptionEnabled(ActionCommands.REDO, false);
        setOptionEnabled(ActionCommands.CLIPBOARD_CUT, false);
        setOptionEnabled(ActionCommands.CLIPBOARD_COPY, false);
        setOptionEnabled(ActionCommands.CLIPBOARD_PASTE, false);
        setOptionEnabled(ActionCommands.OBJECT_REMOVAL, false);
        setOptionEnabled(ActionCommands.NODE_PROPERTIES, false);
        setOptionEnabled(ActionCommands.EDIT_POTENTIAL, false);
        setOptionEnabled(ActionCommands.AUTO_ARRANGE, false);
        setOptionEnabled(ActionCommands.COST_EFFECTIVENESS_DETERMINISTIC, false);
        setOptionEnabled(ActionCommands.COST_EFFECTIVENESS_SENSITIVITY, false);
        setOptionEnabled(ActionCommands.SENSITIVITY_ANALYSIS, false);
        setOptionEnabled(ActionCommands.LINK_PROPERTIES, false);
        setOptionEnabled(ActionCommands.PROPAGATION_OPTIONS, false);
        setOptionEnabled(ActionCommands.INFERENCE_OPTIONS, false);
        setOptionEnabled(ActionCommands.TEMPORAL_OPTIONS, false);
        
        setOptionEnabled(ActionCommands.ZOOM_IN, false);
        setOptionEnabled(ActionCommands.ZOOM_OUT, false);
        setOptionEnabled(ActionCommands.ZOOM, false);
        
        setOptionEnabled(ActionCommands.DECISION_IMPOSE_POLICY, false);
        setOptionEnabled(ActionCommands.DECISION_EDIT_POLICY, false);
        setOptionEnabled(ActionCommands.DECISION_REMOVE_POLICY, false);
        setOptionEnabled(ActionCommands.DECISION_SHOW_EXPECTED_UTILITY, false);
        setOptionEnabled(ActionCommands.DECISION_SHOW_OPTIMAL_POLICY, false);
        setOptionEnabled(ActionCommands.TEMPORAL_EVOLUTION_ACTION, false);
        setOptionEnabled(ActionCommands.TEMPORAL_EVOLUTION_BY_CRITERION, false);
        setOptionEnabled(ActionCommands.DECISION_TREE, false);
        setOptionEnabled(ActionCommands.DECISION_SHOW_OPTIMAL_STRATEGY, false);
        setOptionEnabled(ActionCommands.NEXT_SLICE_NODE, false);
        
        //updateInferenceButtons();
    }
    
    /**
     * Enables the options that need an open network, according to the network of the selected tab and its working
     * mode, for when a network has just been opened.
     */
    public void updateOptionsNewNetworkOpen() {
        NetworkEditorPanel.WorkingMode workingMode = NetworkEditorPanel.WorkingMode.EDITION;
        NetworkEditorPanel currentNetworkEditorPanel = getCurrentNetworkEditorPanel();
        if (currentNetworkEditorPanel != null) {
            workingMode = currentNetworkEditorPanel.getWorkingMode();
            boolean enable = currentNetworkEditorPanel.getProbNet().getNetworkType() instanceof InfluenceDiagramType
                    || currentNetworkEditorPanel.getProbNet()
                                                .getNetworkType() instanceof MIDType || currentNetworkEditorPanel
                    .getProbNet().getNetworkType() instanceof DecisionAnalysisNetworkType;
            setOptionEnabled(ActionCommands.COST_EFFECTIVENESS_DETERMINISTIC, enable);
            setOptionEnabled(ActionCommands.COST_EFFECTIVENESS_SENSITIVITY, enable);
        }
        setOptionEnabled(FILING_ACTION_COMMANDS, true);
        setOptionEnabled(ActionCommands.ZOOM, true);
        if (workingMode == NetworkEditorPanel.WorkingMode.EDITION) {
            setOptionEnabled(EDITING_ACTION_COMMANDS, true);
            setOptionEnabled(INFERENCE_ACTION_COMMANDS, false);
        }
        sayWhyInferenceModeIsNotOffered();
        setOptionEnabled(ActionCommands.CHANGE_WORKING_MODE, getEnableWorkingModeButton());
        setOptionEnabled(ActionCommands.PROPAGATION_OPTIONS, true);
        
        
        setOptionEnabled(ActionCommands.TEMPORAL_EVOLUTION_BY_CRITERION, false);
        setOptionEnabled(ActionCommands.NEXT_SLICE_NODE, false);
        
        
        checkInferenceOptions();
    }
    
    private void checkInferenceOptions() {
        updateInferenceButtons();
        NetworkEditorPanel currentNetworkEditorPanel = getCurrentNetworkEditorPanel();
        if (currentNetworkEditorPanel == null) {
            setOptionEnabled(ActionCommands.INFERENCE_OPTIONS, false);
            return;
        }
        if (currentNetworkEditorPanel.getProbNet()
                                     .hasConstraintOfClass(OnlyChanceNodes.class) && currentNetworkEditorPanel.getProbNet()
                                                                                                              .hasConstraintOfClass(OnlyAtemporalVariables.class)) {
            setOptionEnabled(ActionCommands.INFERENCE_OPTIONS, false);
        } else {
            setOptionEnabled(ActionCommands.INFERENCE_OPTIONS, !currentNetworkEditorPanel.getProbNet()
                                                                                         .hasConstraintOfClass(OnlyAtemporalVariables.class) || (
                    currentNetworkEditorPanel.getProbNet().getDecisionCriteria() != null
                            && currentNetworkEditorPanel.getProbNet().getDecisionCriteria().size() > 1
            ));
        }
    }
    
    /** When the open network is of a type that cannot go into inference mode, the button and the menu item say so. */
    private void sayWhyInferenceModeIsNotOffered() {
        boolean offered = getCurrentNetworkEditorPanel() == null || getEnableWorkingModeButton();
        mainPanel.getStandardToolBar().setInferenceModeOffered(offered);
        mainPanel.getMainMenu().getSwitchWorkingMode().setToolTipText(offered ? null
                : StringDatabase.getUniqueInstance().getString(ActionCommands.CHANGE_WORKING_MODE + ".NotOffered"));
    }
    
    private boolean getEnableWorkingModeButton() {
        NetworkEditorPanel currentNetworkEditorPanel = getCurrentNetworkEditorPanel();
        if (currentNetworkEditorPanel == null) return false;
        NetworkType networkType = currentNetworkEditorPanel.getProbNet().getNetworkType();
        return networkType instanceof InfluenceDiagramType || networkType instanceof BayesianNetworkType
                || networkType instanceof DecisionAnalysisNetworkType || networkType instanceof MIDType;
    }
    
    /**
     * Enables or disables the option of a command on the menus and toolbars; the commands carried out by a tool stay
     * disabled when no tool answers them.
     */
    @Override public void setOptionEnabled(ActionCommands actionCommand, boolean b) {
        super.setOptionEnabled(actionCommand, b && canBeCarriedOut(actionCommand));
    }
    
    /**
     * Whether something carries out the command: the tool that answers it, or for cost-effectiveness also the
     * simulation of a network of events.
     */
    private boolean canBeCarriedOut(ActionCommands actionCommand) {
        boolean aToolAnswers = ToolPluginManager.getInstance().toolFor(actionCommand).isPresent();
        return switch (actionCommand) {
            case SENSITIVITY_ANALYSIS -> aToolAnswers;
            case COST_EFFECTIVENESS_DETERMINISTIC -> aToolAnswers || (getCurrentNetworkEditorPanel() != null
                    && getCurrentNetworkEditorPanel().getProbNet().getNetworkType() instanceof DESNetworkType);
            default -> true;
        };
    }
    
    /**
     * Enables cost-effectiveness analysis when the network of the selected tab has more than one decision criterion,
     * and sensitivity analysis when some of its potentials is uncertain; disables both when no network editor is
     * selected.
     */
    public void updateInferenceButtons() {
        NetworkEditorPanel currentNetworkEditorPanel = getCurrentNetworkEditorPanel();
        if (currentNetworkEditorPanel == null) {
            setOptionEnabled(ActionCommands.COST_EFFECTIVENESS_DETERMINISTIC, false);
            setOptionEnabled(ActionCommands.SENSITIVITY_ANALYSIS, false);
            return;
        }
        ProbNet probNet = currentNetworkEditorPanel.getProbNet();
        
        setOptionEnabled(ActionCommands.COST_EFFECTIVENESS_DETERMINISTIC,
                         probNet.getDecisionCriteria() != null && probNet.getDecisionCriteria().size() > 1);
        
        boolean hasUncertainty = false;
        for (Node node : probNet.getNodes()) {
            for (Potential potential : node.getPotentials()) {
                try {
                    if (potential instanceof SameAsPrevious) {
                        Potential originalPotential = ((SameAsPrevious) potential)
                                .getOriginalPotential(probNet);
                        // No earlier cycle to copy from: nothing uncertain
                        if (originalPotential != null && originalPotential.isUncertain()) {
                            hasUncertainty = true;
                        }
                    } else {
                        if (potential != null && potential.isUncertain()) {
                            hasUncertainty = true;
                        }
                    }
                } catch (NotSupportedOperationException e) {
                    throw new UnreachableException(e);
                }
            }
        }
        
        setOptionEnabled(ActionCommands.SENSITIVITY_ANALYSIS, hasUncertainty);
    }
    
    /**
     * Activates the corresponding options when a network has been modified: Save, Undo and Redo, and the inference
     * options.
     *
     * @param canUndo whether there is an edit to undo
     * @param canRedo whether there is an edit to redo
     */
    public void updateOptionsNetworkModified(boolean canUndo, boolean canRedo) {
        // updateUndoRedo(basicUndoManager);
        checkInferenceOptions();
        updateUndoRedo(canUndo, canRedo);
        // A network opened from an address has no file, so saving it asks where (error 171)
        setOptionEnabled(ActionCommands.SAVE_NETWORK, true);
    }
    
    /**
     * Disables Save, for when the network has just been saved.
     */
    public void updateOptionsNetworkSaved() {
        setOptionEnabled(ActionCommands.SAVE_NETWORK, false);
    }
    
    /**
     * Activates the options byTitle or byName.
     *
     * @param byTitleActive if true, the option 'byTitle' will be activated; if
     *                      false, the option 'byName' will be activated.
     */
    public void setByTitle(boolean byTitleActive) {
        if (byTitleActive) {
            setOptionSelected(ActionCommands.BYTITLE_NODES, true);
        } else {
            setOptionSelected(ActionCommands.BYNAME_NODES, true);
        }
    }
    
    /**
     * If the network of {@code networkPanel} is multiagent (it does not have the {@code OnlyOneAgent} constraint),
     * replaces its agents with two agents with default names.
     */
    public void updateNetworkAgents(NetworkEditorPanel networkPanel) {
        NetworkEditorPanel currentNetworkEditorPanel = networkPanel;
        if (currentNetworkEditorPanel.getProbNet().isMultiagent()) {
            ArrayList<StringWithProperties> agents = new ArrayList<StringWithProperties>();
            agents.add(new StringWithProperties(StringDatabase.getUniqueInstance().getString("Network.Agent1")));
            agents.add(new StringWithProperties(StringDatabase.getUniqueInstance().getString("Network.Agent2")));
            currentNetworkEditorPanel.getProbNet().setAgents(agents);
        }
    }
    
    /**
     * Selects the tab of {@code networkPanel} and sets the options of the menus and toolbars that depend on its
     * network: the working mode, the creation of nodes, the analyses, the findings, the selection, the zoom, and Save,
     * Undo and Redo. {@code networkPanel} must be in a tab of the main window.
     *
     * @param networkPanel information of the network panel.
     */
    public void updateOptionsNetworkDependent(NetworkEditorPanel networkPanel) {
        int tabCount = mainPanel.getTabPanels().getTabCount();
        var networkIndex = IntStream.range(0, tabCount)
                                    .filter(tabIndex -> {
                                        Component component = mainPanel.getTabPanels().getComponentAt(tabIndex);
                                        return component == networkPanel;
                                    })
                                    .findFirst().getAsInt();
        mainPanel.getTabPanels().setSelectedIndex(networkIndex);
        NetworkEditorPanel currentNetworkEditorPanel = networkPanel;
        ProbNet currentProbNet = currentNetworkEditorPanel.getProbNet();
        NetworkEditorPanel.WorkingMode workingMode = currentNetworkEditorPanel.getWorkingMode();
        if (currentNetworkEditorPanel.getByTitle()) {
            setOptionSelected(ActionCommands.BYTITLE_NODES, true);
        } else {
            setOptionSelected(ActionCommands.BYNAME_NODES, true);
        }
        var isInferenceEnabled = getEnableWorkingModeButton();
        mainPanel.getMainMenu().getSwitchWorkingMode().setText(MenuLocalizer.getLabel(
                switch (workingMode) {
                    case EDITION -> MenuItemNames.EDIT_SWITCH_TO_INFERENCE_MODE_MENUITEM;
                    case INFERENCE -> MenuItemNames.INFERENCE_SWITCH_TO_EDITION_MODE_MENUITEM;
                }));
        sayWhyInferenceModeIsNotOffered();
        setOptionEnabled(ActionCommands.CHANGE_WORKING_MODE, isInferenceEnabled);
        // In both modes: in inference mode the selected nodes can have their findings removed
        setOptionEnabled(ActionCommands.SELECT_ALL, true);
        setOptionEnabled(ActionCommands.AUTO_ARRANGE, true);
        setOptionEnabled(ActionCommands.CHANGE_TO_INFERENCE_MODE, isInferenceEnabled);
        setOptionEnabled(ActionCommands.CHANGE_TO_EDITION_MODE, isInferenceEnabled);
        setOptionEnabled(ActionCommands.OBJECT_SELECTION, false);
        setOptionEnabled(ActionCommands.CHANCE_CREATION, false);
        setOptionEnabled(ActionCommands.DECISION_CREATION, false);
        setOptionEnabled(ActionCommands.UTILITY_CREATION, false);
        setOptionEnabled(ActionCommands.LINK_CREATION, false);
        setOptionEnabled(ActionCommands.COST_EFFECTIVENESS_DETERMINISTIC, false);
        setOptionEnabled(ActionCommands.COST_EFFECTIVENESS_SENSITIVITY, false);
        setOptionEnabled(ActionCommands.DECISION_TREE, false);
        setOptionEnabled(ActionCommands.DECISION_SHOW_OPTIMAL_STRATEGY, false);
        switch (workingMode) {
            case EDITION -> {
                setOptionEnabled(ActionCommands.OBJECT_SELECTION, true);
                setOptionEnabled(ActionCommands.CHANCE_CREATION, true);
                setOptionEnabled(ActionCommands.LINK_CREATION, true);
                setOptionEnabled(INFERENCE_ACTION_COMMANDS, false);
                boolean isOnlyChanceNodes = currentProbNet.hasConstraintOfClass(OnlyChanceNodes.class);
                setOptionEnabled(ActionCommands.DECISION_CREATION, !isOnlyChanceNodes);
                setOptionEnabled(ActionCommands.UTILITY_CREATION, !isOnlyChanceNodes);
                setOptionEnabled(ActionCommands.COST_EFFECTIVENESS_DETERMINISTIC, isOnlyChanceNodes);
                setOptionEnabled(ActionCommands.COST_EFFECTIVENESS_SENSITIVITY, isOnlyChanceNodes);
                setOptionEnabled(ActionCommands.DECISION_SHOW_OPTIMAL_STRATEGY, canShowOptimalStrategy(currentProbNet));
                setOptionEnabled(ActionCommands.DECISION_TREE, canShowDecisionTree(currentProbNet));
                setOptionEnabled(ActionCommands.EVENT_CREATION, !isOnlyChanceNodes && !currentProbNet.hasConstraintOfClass(NoEventNodes.class));
                boolean canPerformCE = (
                        currentProbNet.getNetworkType() instanceof MIDType || currentProbNet
                                .getNetworkType() instanceof InfluenceDiagramType || currentProbNet
                                .getNetworkType() instanceof DecisionAnalysisNetworkType
                ) && currentProbNet.getDecisionCriteria() != null && currentProbNet.getDecisionCriteria().size() > 1;
                setOptionEnabled(ActionCommands.COST_EFFECTIVENESS_DETERMINISTIC, (canPerformCE || currentProbNet.getNetworkType() instanceof DESNetworkType));
                setOptionEnabled(ActionCommands.COST_EFFECTIVENESS_SENSITIVITY, canPerformCE);
            }
            case INFERENCE -> {
                setOptionEnabled(ActionCommands.CREATE_NEW_EVIDENCE_CASE, true);
                updateOptionsEvidenceCasesNavigation(currentNetworkEditorPanel);
                setOptionEnabled(ActionCommands.PROPAGATE_EVIDENCE, !currentNetworkEditorPanel.isPropagationActive());
                setOptionEnabled(ActionCommands.DECISION_TREE, canShowDecisionTree(currentNetworkEditorPanel.getProbNet()));
                setOptionEnabled(ActionCommands.DECISION_SHOW_OPTIMAL_STRATEGY,
                                 canShowOptimalStrategy(currentNetworkEditorPanel.getProbNet()));
            }
        }
        updateOptionsFindingsDependent(currentNetworkEditorPanel);
        updatePropagateEvidenceButton();
        mainPanel.changeWorkingModeButton(workingMode);
        mainPanel.getStandardToolBar().getDecisionTreeButton().setSelected(false);
        /*
         * for (NodeType type : networkPanel.getNetwork().getNetworkType()
         * .getNodeTypes()) { switch (type) { case CHANCE: {
         * setOptionEnabled(ActionCommands.CHANCE_CREATION, true); break; } case
         * DECISION: { setOptionEnabled(ActionCommands.DECISION_CREATION, true);
         * break; } case UTILITY: {
         * setOptionEnabled(ActionCommands.UTILITY_CREATION, true); break; }
         * default: { setOptionEnabled(ActionCommands.CHANCE_CREATION, true);
         * break; } } }
         */
        setOptionEnabled(ActionCommands.SAVE_NETWORK, currentNetworkEditorPanel.getModified());
        objectsSelected();
        setZoom(currentNetworkEditorPanel.getZoom());
        /*
         * updateUndoRedo(networkPanel.getUndoManager().canUndo(),
         * networkPanel.getUndoManager().canUndo());
         */
        updateUndoRedo(currentNetworkEditorPanel.getProbNet().getPNESupport().getCanUndo(),
                       currentNetworkEditorPanel.getProbNet().getPNESupport().getCanRedo());
        // updateUndoRedo(networkPanel.getUndoManager());
        mainPanel.updateFor(currentNetworkEditorPanel);
    }
    
    /**
     * Enables or disables the undo and redo operations in the menubar and in
     * the toolbar, according to the state of undo and redo of the network.
     */
    private void updateUndoRedo(boolean canUndo, boolean canRedo) {
        setOptionEnabled(ActionCommands.UNDO, canUndo);
        setOptionEnabled(ActionCommands.REDO, canRedo);
    }
    
    /**
     * Activates the options on the menus and toolbars that depend on the
     * working mode established on the network (edition or inference)
     *
     * @param workingMode  the working mode (edition or inference).
     * @param networkPanel information of the network panel.
     */
    public void updateOptionsNewWorkingMode(NetworkEditorPanel.WorkingMode workingMode, NetworkEditorPanel networkPanel) {
        switch (workingMode) {
            case EDITION -> {
                setOptionEnabled(EDITING_ACTION_COMMANDS, true);
                setOptionEnabled(ActionCommands.CHANGE_TO_EDITION_MODE, false);
                setOptionEnabled(ActionCommands.CHANGE_TO_INFERENCE_MODE, true);
                setOptionEnabled(ActionCommands.CHANGE_WORKING_MODE, true);
            }
            case INFERENCE -> {
                setOptionEnabled(EDITING_ACTION_COMMANDS, false);
                setOptionEnabled(ActionCommands.UNDO, false);
                setOptionEnabled(ActionCommands.REDO, false);
                setOptionEnabled(ActionCommands.CLIPBOARD_CUT, false);
                setOptionEnabled(ActionCommands.CLIPBOARD_COPY, false);
                setOptionEnabled(ActionCommands.CLIPBOARD_PASTE, false);
                setOptionEnabled(ActionCommands.OBJECT_REMOVAL, false);
                setOptionEnabled(ActionCommands.LINK_PROPERTIES, false);
                setOptionEnabled(ActionCommands.CHANGE_TO_INFERENCE_MODE, false);
                setOptionEnabled(ActionCommands.CHANGE_TO_EDITION_MODE, true);
                setOptionEnabled(ActionCommands.CREATE_NEW_EVIDENCE_CASE, true);
                updateOptionsEvidenceCasesNavigation(networkPanel);
                setOptionEnabled(ActionCommands.PROPAGATE_EVIDENCE, !networkPanel.isPropagationActive());
            }
        }
        objectsSelected();
    }
    
    /**
     * Activates the menu items and toolbar buttons for navigate among the set
     * of evidence cases.
     *
     * @param networkPanel information of the network panel.
     */
    public void updateOptionsEvidenceCasesNavigation(NetworkEditorPanel networkPanel) {
        if (networkPanel.getNumberOfCases() > 1) {
            setOptionEnabled(ActionCommands.CLEAR_OUT_ALL_EVIDENCE_CASES, true);
            if (networkPanel.getCurrentCase() > 0) {
                setOptionEnabled(ActionCommands.GO_TO_FIRST_EVIDENCE_CASE, true);
                setOptionEnabled(ActionCommands.GO_TO_PREVIOUS_EVIDENCE_CASE, true);
            } else {
                setOptionEnabled(ActionCommands.GO_TO_FIRST_EVIDENCE_CASE, false);
                setOptionEnabled(ActionCommands.GO_TO_PREVIOUS_EVIDENCE_CASE, false);
            }
            if (networkPanel.getCurrentCase() < (networkPanel.getNumberOfCases() - 1)) {
                setOptionEnabled(ActionCommands.GO_TO_NEXT_EVIDENCE_CASE, true);
                setOptionEnabled(ActionCommands.GO_TO_LAST_EVIDENCE_CASE, true);
            } else {
                setOptionEnabled(ActionCommands.GO_TO_NEXT_EVIDENCE_CASE, false);
                setOptionEnabled(ActionCommands.GO_TO_LAST_EVIDENCE_CASE, false);
            }
        } else {
            setOptionEnabled(ActionCommands.GO_TO_FIRST_EVIDENCE_CASE, false);
            setOptionEnabled(ActionCommands.GO_TO_PREVIOUS_EVIDENCE_CASE, false);
            setOptionEnabled(ActionCommands.GO_TO_NEXT_EVIDENCE_CASE, false);
            setOptionEnabled(ActionCommands.GO_TO_LAST_EVIDENCE_CASE, false);
            setOptionEnabled(ActionCommands.CLEAR_OUT_ALL_EVIDENCE_CASES, networkPanel.areThereFindingsInCase());
        }
        updateOptionsFindingsDependent(networkPanel);
    }
    
    /**
     * Activates the options on the menus and toolbars that depend on the
     * propagation type established on the network (automatic or manual).
     *
     * @param networkPanel information of the network panel.
     */
    public void updateOptionsPropagationTypeDependent(NetworkEditorPanel networkPanel) {
        if (networkPanel.isPropagationActive()) {
            setOptionEnabled(ActionCommands.PROPAGATE_EVIDENCE, false);
        } else {
            if (networkPanel.getWorkingMode() == NetworkEditorPanel.WorkingMode.INFERENCE) {
                setOptionEnabled(ActionCommands.PROPAGATE_EVIDENCE, true);
            }
        }
    }
    
    /**
     * Activates the options on the menus and toolbars that depend on the
     * existence of findings in the current evidence case.
     *
     * @param networkPanel information of the network panel.
     */
    public void updateOptionsFindingsDependent(NetworkEditorPanel networkPanel) {
        setOptionEnabled(ActionCommands.NODE_REMOVE_ALL_FINDINGS, networkPanel.areThereFindingsInCase());
        if (networkPanel.getNumberOfCases() == 1) {
            setOptionEnabled(ActionCommands.CLEAR_OUT_ALL_EVIDENCE_CASES, networkPanel.areThereFindingsInCase());
        }
    }
    
    /**
     * Activates an edition option on the menus and toolbars according to the
     * edition state.
     *
     * @param newEditionMode new edition mode.
     * @param canPaste       if the state is SELECTION, this parameter says if there
     *                       is data in the clipboard.
     */
    public void setEditionOption(String newEditionMode, boolean canPaste) {
        setOptionSelected(newEditionMode, true);
        setOptionEnabled(ActionCommands.CLIPBOARD_PASTE, canPaste);
    }
    
    /**
     * This method activates o desactivates some options depending on the
     * numbers of nodes or links selected or the expanded state of the specific
     * nodes selected
     */
    @Override public void objectsSelected() {
        NetworkEditorPanel.WorkingMode workingMode = NetworkEditorPanel.WorkingMode.EDITION;
        NetworkEditorPanel currentNetworkEditorPanel = getCurrentNetworkEditorPanel();
        if (currentNetworkEditorPanel != null) {
            workingMode = currentNetworkEditorPanel.getWorkingMode();
        }
        List<VisualNode> selectedNodes = currentNetworkEditorPanel == null ? Collections.emptyList()
                : currentNetworkEditorPanel.getVisualNetwork().getSelectedNodes();
        List<VisualLink> selectedLinks = currentNetworkEditorPanel == null ? Collections.emptyList()
                : currentNetworkEditorPanel.getVisualNetwork().getSelectedLinks();
        boolean thereAreSelectedElements = !selectedNodes.isEmpty() || !selectedLinks.isEmpty();
        boolean onlyLinksAreSelected = selectedNodes.isEmpty() && !selectedLinks.isEmpty();
        boolean canCreateNextSliceNode = false;
        boolean canTemporalEvolution = false;
        boolean canShowOptimalPolicy = false;
        boolean canShowExpectedUtility = false;
        boolean canRemovePolicy = false;
        boolean canAddTimeToEvent = false;
        boolean canEditPolicy = false;
        boolean canImposePolicy = false;
        boolean canLog = false;
        boolean canRemoveFinding = false;
        boolean canAddFinding = false;
        boolean canContract = false;
        boolean canExpand = false;
        boolean canLinkProperties = false;
        boolean canNodeTable = false;
        boolean canNodeProperties = false;
        boolean canRemove = false;
        boolean canCopy = false;
        boolean canCut = false;
        if (onlyLinksAreSelected) {
            if (workingMode == NetworkEditorPanel.WorkingMode.EDITION) {
                canRemove = thereAreSelectedElements;
            }
            if (selectedLinks.size() == 1) {
                if (workingMode == NetworkEditorPanel.WorkingMode.EDITION) {
                    canLinkProperties = thereAreSelectedElements;
                }
            }
        } else {
            canCopy = thereAreSelectedElements;
            if (workingMode == NetworkEditorPanel.WorkingMode.EDITION) {
                canRemove = thereAreSelectedElements;
                canCut = thereAreSelectedElements;
            }
            if (selectedLinks.isEmpty()) {
                // if we are in Inference Mode, options about expansion and
                // contraction must be activated
                if (workingMode == NetworkEditorPanel.WorkingMode.INFERENCE) {
                    for (VisualNode selectedNode : selectedNodes) {
                        // if at least one selected node is expanded,
                        // 'contract node(s)' option must be active
                        if (selectedNode.isExpanded()) {
                            canContract = true;
                        }
                        // if at least one selected node is contracted,
                        // 'expand node(s)' option must be active
                        if (!(selectedNode.isExpanded())) {
                            canExpand = true;
                        }
                    }
                }
                // 'remove finding' follows the last selected node: whether it has a pre-resolution finding in
                // edition mode, or a post-resolution one in inference mode
                for (VisualNode vNode : selectedNodes) {
                    switch (workingMode) {
                        case EDITION -> canRemoveFinding = vNode.isPreResolutionFinding();
                        case INFERENCE -> canRemoveFinding = vNode.isPostResolutionFinding();
                    }
                }
                if (selectedNodes.size() == 1) {
                    canNodeProperties = true;
                    VisualNode visualNode = selectedNodes.getFirst();
                    if (visualNode.getNode().getVariable().isTemporal()) {
                        canCreateNextSliceNode = !visualNode.getNode().getProbNet()
                                                            .containsShiftedVariable(visualNode.getNode()
                                                                                               .getVariable(), 1);
                        
                        if (!(
                                visualNode.getNode().getNodeType() == NodeType.CHANCE &&
                                        visualNode.getNode()
                                                  .getVariable()
                                                  .getVariableType() != VariableType.FINITE_STATES
                        )) {
                            canLog = true;
                            canTemporalEvolution = true;
                        }
                    }
                    canNodeTable = NetworkEditorPanel.RelationDialog.of(visualNode.getNode(), workingMode)
                            == NetworkEditorPanel.RelationDialog.RELATION;
                    switch (visualNode.getNode().getNodeType()) {
                        case DECISION -> {
                            switch (workingMode) {
                                case EDITION -> {
                                    if (!visualNode.getNode().getPotentials().isEmpty()) {
                                        canEditPolicy = true;
                                        canRemovePolicy = true;
                                    } else {
                                        canImposePolicy = true;
                                    }
                                }
                                case INFERENCE -> {
                                    if (visualNode.getNode()
                                                  .getPotentials()
                                                  .isEmpty()) { // ...asaez...if network compiled...currently
                                        // not needed
                                        // ...because if not compiled, those options
                                        // are not shown.
                                        canShowExpectedUtility = true;
                                        canShowOptimalPolicy = true;
                                    }
                                }
                            }
                        }
                        case EVENT -> {
                            canAddTimeToEvent = true;
                        }
                        case CHANCE, UTILITY, SV_SUM, SV_PRODUCT -> {
                        }
                    }
                    setText(ActionCommands.EDIT_POTENTIAL.getCommandName(),
                            NetworkEditorPanel.RelationDialog.menuText(visualNode.getNode().getNodeType(), workingMode));
                    canAddFinding = !visualNode.hasAnyFinding() || (workingMode == NetworkEditorPanel.WorkingMode.EDITION)
                            || (
                            workingMode == NetworkEditorPanel.WorkingMode.INFERENCE && visualNode.isPostResolutionFinding()
                    );
                    canAddFinding &= visualNode.getNode().getNodeType() != NodeType.UTILITY;
                    boolean addOrChange =
                            (workingMode == NetworkEditorPanel.WorkingMode.EDITION && !visualNode.isPreResolutionFinding())
                                    || (
                                    workingMode == NetworkEditorPanel.WorkingMode.INFERENCE && !visualNode
                                            .isPostResolutionFinding()
                            );
                    if (visualNode.getNode().getVariable().isTemporal() &&
                            visualNode.getNode()
                                      .getParents()
                                      .stream()
                                      .anyMatch(node -> node.getVariable()
                                                            .getBaseName()
                                                            .equals(visualNode.getNode().getVariable().getBaseName())))
                        canAddFinding = false;
                    
                    setText(ActionCommands.NODE_ADD_FINDING.getCommandName(), StringDatabase.getUniqueInstance()
                                                                                            .getString((addOrChange) ? "Inference.AddFinding" : "Inference.ChangeFinding"));
                }
            }
        }
        
        
        setOptionEnabled(ActionCommands.CLIPBOARD_CUT, canCut);
        setOptionEnabled(ActionCommands.CLIPBOARD_COPY, canCopy);
        setOptionEnabled(ActionCommands.OBJECT_REMOVAL, canRemove);
        setOptionEnabled(ActionCommands.NODE_PROPERTIES, canNodeProperties);
        setOptionEnabled(ActionCommands.EDIT_POTENTIAL, canNodeTable);
        setOptionEnabled(ActionCommands.LINK_PROPERTIES, canLinkProperties);
        setOptionEnabled(ActionCommands.NODE_EXPANSION, canExpand);
        setOptionEnabled(ActionCommands.NODE_CONTRACTION, canContract);
        setOptionEnabled(ActionCommands.NODE_ADD_FINDING, canAddFinding);
        setOptionEnabled(ActionCommands.NODE_REMOVE_FINDING, canRemoveFinding);
        setOptionEnabled(ActionCommands.LOG, canLog);
        setOptionEnabled(ActionCommands.DECISION_IMPOSE_POLICY, canImposePolicy);
        setOptionEnabled(ActionCommands.DECISION_EDIT_POLICY, canEditPolicy);
        setOptionEnabled(ActionCommands.DECISION_REMOVE_POLICY, canRemovePolicy);
        setOptionEnabled(ActionCommands.DECISION_SHOW_EXPECTED_UTILITY, canShowExpectedUtility);
        setOptionEnabled(ActionCommands.DECISION_SHOW_OPTIMAL_POLICY, canShowOptimalPolicy);
        setOptionEnabled(ActionCommands.EVENT_EDIT_TIME_TO_EVENT, canAddTimeToEvent);
        setOptionEnabled(ActionCommands.TEMPORAL_EVOLUTION_ACTION, canTemporalEvolution);
        setOptionEnabled(ActionCommands.NEXT_SLICE_NODE, canCreateNextSliceNode);
    }

    @Override public void afterEditExecutes(PNEdit edit) {
        NetworkEditorPanel currentNetworkEditorPanel = getCurrentNetworkEditorPanel();
        if (currentNetworkEditorPanel == null) return;
        ProbNet probNet = currentNetworkEditorPanel.getProbNet();
        // update menu options when network type has been
        // modified
        if (edit instanceof ChangeNetworkTypeEdit) {
            updateOptionsNetworkDependent(currentNetworkEditorPanel);
            // updateNetworkAgents(currentNetworkEditorPanel);
        }
        NetworkEditorPanel.WorkingMode workingMode = currentNetworkEditorPanel.getEditorPanel()
                                                                              .getVisualNetwork()
                                                                              .getWorkingMode();
        boolean workingModeIsNotInference = workingMode != NetworkEditorPanel.WorkingMode.INFERENCE;
        updateOptionsNetworkModified(probNet.getPNESupport().getCanUndo() && workingModeIsNotInference,
                                     probNet.getPNESupport().getCanRedo() && workingModeIsNotInference);
        setOptionEnabled(ActionCommands.DECISION_SHOW_OPTIMAL_STRATEGY, canShowOptimalStrategy(probNet));
    }
    
    @Override public void afterUndoingEdit(PNEdit edit) {
        ProbNet probNet = getCurrentNetworkEditorPanel().getProbNet();
        NetworkEditorPanel.WorkingMode workingMode = getCurrentNetworkEditorPanel().getEditorPanel()
                                                                                   .getVisualNetwork()
                                                                                   .getWorkingMode();
        boolean workingModeIsNotInference = workingMode != NetworkEditorPanel.WorkingMode.INFERENCE;
        updateOptionsNetworkModified(probNet.getPNESupport().getCanUndo() && workingModeIsNotInference,
                                     probNet.getPNESupport().getCanRedo() && workingModeIsNotInference);
        setOptionEnabled(ActionCommands.DECISION_SHOW_OPTIMAL_STRATEGY, canShowOptimalStrategy(probNet));
    }
    
    @Override public void afterRedoingEdit(PNEdit edit) {
        ProbNet probNet = getCurrentNetworkEditorPanel().getProbNet();
        NetworkEditorPanel.WorkingMode workingMode = getCurrentNetworkEditorPanel().getEditorPanel()
                                                                                   .getVisualNetwork()
                                                                                   .getWorkingMode();
        boolean workingModeIsNotInference = workingMode != NetworkEditorPanel.WorkingMode.INFERENCE;
        updateOptionsNetworkModified(probNet.getPNESupport().getCanUndo() && workingModeIsNotInference,
                                     probNet.getPNESupport().getCanRedo() && workingModeIsNotInference);
        setOptionEnabled(ActionCommands.DECISION_SHOW_OPTIMAL_STRATEGY, canShowOptimalStrategy(probNet));
    }

    /**
     * @return whether the optimal strategy of {@code probNet} can be asked for: it admits decisions and has one
     */
    static boolean canShowOptimalStrategy(ProbNet probNet) {
        return !probNet.hasConstraintOfClass(OnlyChanceNodes.class) && !probNet.getNodes(NodeType.DECISION).isEmpty();
    }

    /**
     * @return whether the decision tree of {@code probNet} can be asked for: it admits decisions and is an
     * influence diagram or a decision analysis network
     */
    static boolean canShowDecisionTree(ProbNet probNet) {
        return !probNet.hasConstraintOfClass(OnlyChanceNodes.class)
                && (probNet.getNetworkType() instanceof InfluenceDiagramType
                        || probNet.getNetworkType() instanceof DecisionAnalysisNetworkType);
    }

    /**
     * Returns the network editor of the selected tab, or {@code null} if no tab is selected or it shows a decision tree.
     */
    public @Nullable NetworkEditorPanel getCurrentNetworkEditorPanel() {
        Component componentAt = getCurrentEditor();
        if (componentAt == null) return null;
        if (componentAt instanceof NetworkEditorPanel networkPanel) {
            return networkPanel;
        }
        return null;
    }

    /**
     * Returns the editor of the selected tab, or {@code null} if no tab is selected.
     */
    public @Nullable EditorPanel getCurrentEditor() {
        int selectedIndex = mainPanel.getTabPanels().getSelectedIndex();
        if (selectedIndex <= -1 || selectedIndex >= mainPanel.getTabPanels().getTabCount()) return null;
        Component componentAt = mainPanel.getTabPanels().getComponentAt(selectedIndex);
        if (componentAt instanceof EditorPanel editorPanel) {
            return editorPanel;
        }
        return null;
    }


    /**
     * Enables or disables options on 'File' menu depending on the type of
     * window selected.
     *
     * @param value indicates if options should be enabled or disabled.
     */
    public void updateOptionsWindowSelected(boolean value) {
        setOptionEnabled(ActionCommands.SAVE_OPEN_NETWORK, value);
        setOptionEnabled(ActionCommands.SAVEAS_NETWORK, value);
        setOptionEnabled(ActionCommands.NETWORK_PROPERTIES, value);
        setOptionEnabled(ActionCommands.LOAD_EVIDENCE, value);
        setOptionEnabled(ActionCommands.SAVE_EVIDENCE, value);
    }
    
    /**
     * Shows or hides 'Propagate evidence' option from menu and toolbar.
     */
    public void updatePropagateEvidenceButton() {
        NetworkEditorPanel currentNetworkEditorPanel = getCurrentNetworkEditorPanel();
        if (currentNetworkEditorPanel == null) return;
        if (currentNetworkEditorPanel.isAutomaticPropagation()) {
            mainPanel.getInferenceToolBar().removePropagateNowButton();
            mainPanel.getMainMenu().removePropagateNowItem();
        } else {
            mainPanel.getInferenceToolBar().addPropagateNowButton();
            mainPanel.getMainMenu().addPropagateNowItem();
        }
        updateOptionsEvidenceCasesNavigation(getCurrentNetworkEditorPanel());
        updateOptionsPropagationTypeDependent(getCurrentNetworkEditorPanel());
    }
    
    /**
     * Disables the options that act on a network, those of the selected objects included, for when the tab of
     * {@code decisionTreeEditor} is selected, shows its zoom and leaves only the standard toolbar.
     */
    public void updateOptionsDecisionTree(DecisionTreeEditor decisionTreeEditor) {
        setOptionEnabled(EDITING_ACTION_COMMANDS, false);
        setOptionEnabled(INFERENCE_ACTION_COMMANDS, false);
        // setOptionEnabled(VIEWING_ACTION_COMMANDS, false);
        setOptionEnabled(ActionCommands.SAVE_NETWORK, false);
        setOptionEnabled(ActionCommands.PROPAGATION_OPTIONS, false);
        setOptionEnabled(ActionCommands.INFERENCE_OPTIONS, false);
        setOptionEnabled(ActionCommands.CHANGE_WORKING_MODE, false);
        setOptionEnabled(ActionCommands.CHANGE_TO_INFERENCE_MODE, false);
        setOptionEnabled(ActionCommands.CHANGE_TO_EDITION_MODE, false);
        setOptionEnabled(ActionCommands.DECISION_SHOW_OPTIMAL_STRATEGY, false);
        setOptionEnabled(ActionCommands.DECISION_SHOW_OPTIMAL_POLICY, false);
        setOptionEnabled(ActionCommands.DECISION_TREE, false);
        setOptionEnabled(ActionCommands.UNDO, false);
        setOptionEnabled(ActionCommands.REDO, false);
        setOptionEnabled(ActionCommands.CLIPBOARD_CUT, false);
        setOptionEnabled(ActionCommands.CLIPBOARD_COPY, false);
        setOptionEnabled(ActionCommands.CLIPBOARD_PASTE, false);
        setOptionEnabled(ActionCommands.OBJECT_REMOVAL, false);
        setOptionEnabled(ActionCommands.OBJECT_SELECTION, false);
        setOptionEnabled(ActionCommands.CHANCE_CREATION, false);
        setOptionEnabled(ActionCommands.DECISION_CREATION, false);
        setOptionEnabled(ActionCommands.UTILITY_CREATION, false);
        setOptionEnabled(ActionCommands.LINK_CREATION, false);
        setOptionEnabled(ActionCommands.SELECT_ALL, false);
        setOptionEnabled(ActionCommands.AUTO_ARRANGE, false);
        setOptionEnabled(ActionCommands.COST_EFFECTIVENESS_DETERMINISTIC, false);
        setOptionEnabled(ActionCommands.SENSITIVITY_ANALYSIS, false);
        objectsSelected();
        
        //mainPanel.getStandardToolBar().getDecisionTreeButton().setSelected(true);
        setZoom(decisionTreeEditor.getZoom());
        mainPanel.updateFor(currentNetworkEditorPanel);
    }
    
}
