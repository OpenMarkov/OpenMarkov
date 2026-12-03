/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.window;

import org.openmarkov.core.action.base.linkEdits.InvertLinkAndUpdatePotentialsEdit;
import org.openmarkov.core.action.core.AddNodeEdit;
import org.openmarkov.core.exception.CannotNormalizePotentialException;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.InferenceStoppedException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.ProbNetParserException;
import org.openmarkov.core.exception.ThereIsNoPotentialInNodeException;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.exception.WriterException;
import org.openmarkov.core.io.format.annotation.NoReaderForFileException;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.LinkOperations;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.Point2D;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.gui.action.RemoveLinkRestrictionEdit;
import org.openmarkov.gui.configuration.LastOpenFiles;
import org.openmarkov.gui.dialog.link.LinkRestrictionEditDialog;
import org.openmarkov.gui.dialog.link.RevelationArcEditDialog;
import org.openmarkov.gui.exception.CorruptNetworkFile;
import org.openmarkov.gui.exception.NotEnoughMemoryException;
import org.openmarkov.gui.graphic.VisualLink;
import org.openmarkov.gui.graphic.VisualNode;
import org.openmarkov.gui.menutoolbar.common.ActionCommands;
import org.openmarkov.gui.sensitivityAnalysis.SensitivityAnalysisPlugin;
import org.openmarkov.gui.util.GUIUtils;
import org.openmarkov.gui.util.PropertyNames;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;
import org.openmarkov.gui.window.settings.SettingsDialog;
import org.openmarkov.java.swing.ComponentUtilities;

import javax.swing.JButton;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Listener of the actions of the menus, toolbars and contextual menus of the main window, and of the closing of the
 * window. It passes each action to the handler in charge of it, or to the network editor of the selected tab.
 * <p>
 * Handlers:
 * <ul>
 *   <li>{@link NetworkFileHandler} — file I/O, open/save/close, evidence</li>
 *   <li>{@link InferenceHandler} — inference mode, evidence cases, propagation</li>
 *   <li>{@link EditAndViewHandler} — undo/redo, zoom, edition mode, dialogs</li>
 * </ul>
 */
public class MainPanelListenerAssistant extends WindowAdapter
        implements ActionListener, PropertyNames {
    
    private final MainPanel mainPanel;
    private final List<NetworkEditorPanel> networkPanels;
    
    private final NetworkFileHandler fileHandler;
    private final InferenceHandler inferenceHandler;
    private final EditAndViewHandler editAndViewHandler;
    
    public MainPanelListenerAssistant(MainPanel mainPanel) {
        this.mainPanel = mainPanel;
        this.mainPanel.setName(mainPanel.getName());
        this.networkPanels = new ArrayList<>();
        StringDatabase stringDatabase = StringDatabase.getUniqueInstance();
        
        this.fileHandler = new NetworkFileHandler(mainPanel, networkPanels, stringDatabase);
        this.inferenceHandler = new InferenceHandler(mainPanel, fileHandler);
        this.editAndViewHandler = new EditAndViewHandler(mainPanel);
    }
    
    public NetworkFileHandler getFileHandler() {
        return this.fileHandler;
    }
    
    // ── Event dispatch ────────────────────────────────────────────
    
    /**
     * Closes the application, after asking the user whether to save each network with unsaved changes; the application
     * stays open if the user cancels.
     */
    @Override public void windowClosing(WindowEvent e) {
        try {
            fileHandler.closeApplication();
        } catch (WriterException ex) {
            throw new UnrecoverableException(ex);
        }
    }
    
    @Override public void actionPerformed(ActionEvent e) {
        String actionCommand = e.getActionCommand();
        ActionCommands actionCommandConstant = ActionCommands.of(actionCommand);
        switch (actionCommandConstant) {
            // ── File ──────────────────────────────────────────
            case ActionCommands.NEW_NETWORK -> fileHandler.createNewNetwork();
            case ActionCommands.OPEN_NETWORK -> GUIUtils.executeUIAction(() -> fileHandler.requestAndOpenNetwork());
            case ActionCommands.OPEN_NETWORK_URL -> GUIUtils.executeUIAction(() -> fileHandler.openNetworkURL());
            case ActionCommands.SAVE_NETWORK ->
                    GUIUtils.executeUIAction(() -> fileHandler.saveNetwork(getCurrentNetworkEditorPanel()));
            case ActionCommands.SAVE_OPEN_NETWORK ->
                    GUIUtils.executeUIAction(() -> fileHandler.saveOpenNetwork(getCurrentNetworkEditorPanel()));
            case ActionCommands.SAVEAS_NETWORK ->
                    GUIUtils.executeUIAction(() -> fileHandler.saveNetworkAs(getCurrentNetworkEditorPanel()));
            case ActionCommands.CLOSE_TAB -> GUIUtils.executeUIAction(() -> fileHandler.closeCurrentTab());
            case ActionCommands.LOAD_EVIDENCE ->
                    GUIUtils.executeUIAction(() -> fileHandler.loadEvidence(getCurrentNetworkEditorPanel()));
            case ActionCommands.SAVE_EVIDENCE -> fileHandler.saveEvidence(getCurrentNetworkEditorPanel());
            case ActionCommands.NETWORK_PROPERTIES -> getCurrentNetworkEditorPanel().changeNetworkProperties();
            case ActionCommands.EXIT_APPLICATION -> GUIUtils.executeUIAction(() -> fileHandler.closeApplication());
            
            // ── Edit ──────────────────────────────────────────
            case ActionCommands.CLIPBOARD_COPY -> {
                getCurrentNetworkEditorPanel().exportToClipboard(false);
                mainPanel.getMainPanelMenuAssistant()
                         .setOptionEnabled(ActionCommands.CLIPBOARD_PASTE.getCommandName(), true);
            }
            case ActionCommands.CLIPBOARD_CUT -> {
                getCurrentNetworkEditorPanel().exportToClipboard(true);
                mainPanel.getMainPanelMenuAssistant()
                         .setOptionEnabled(ActionCommands.CLIPBOARD_PASTE.getCommandName(), true);
            }
            case ActionCommands.CLIPBOARD_PASTE ->
                    GUIUtils.executeUIAction(() -> getCurrentNetworkEditorPanel().pasteFromClipboard(null));
            case ActionCommands.UNDO -> editAndViewHandler.undo();
            case ActionCommands.REDO -> editAndViewHandler.redo();
            case ActionCommands.SELECT_ALL -> {
                if (getCurrentNetworkEditorPanel() != null) {
                    getCurrentNetworkEditorPanel().selectAllObjects();
                }
            }
            case ActionCommands.AUTO_ARRANGE -> getCurrentNetworkEditorPanel().autoArrangeNodes();
            case ActionCommands.OBJECT_REMOVAL -> getCurrentNetworkEditorPanel().removeSelectedObjects();
            case ActionCommands.EDITION_MODE_PREFIX -> editAndViewHandler.activateEditionMode(actionCommand);
            case ActionCommands.NODE_PROPERTIES ->
                    GUIUtils.executeUIAction(() -> getCurrentNetworkEditorPanel().changeNodeProperties());
            case ActionCommands.EDIT_POTENTIAL ->
                    GUIUtils.executeUIAction(() -> getCurrentNetworkEditorPanel().changePotential());
            
            // ── Inference / working mode ──────────────────────
            case ActionCommands.CHANGE_WORKING_MODE, ActionCommands.CHANGE_TO_INFERENCE_MODE,
                 ActionCommands.CHANGE_TO_EDITION_MODE -> {
                NetworkEditorPanel.WorkingMode initialWorkingMode = getCurrentNetworkEditorPanel().getWorkingMode();
                try {
                    inferenceHandler.toggleWorkingMode();
                } catch (NotEnoughMemoryException | IncompatibleEvidenceException | ConstraintViolatedException |
                         RuntimeException | NotEvaluableNetworkException | NonProjectablePotentialException |
                         CannotNormalizePotentialException | ThereIsNoPotentialInNodeException ex) {
                    try {
                        inferenceHandler.setWorkingMode(initialWorkingMode, initialWorkingMode);
                    } catch (NotEvaluableNetworkException | NonProjectablePotentialException |
                             NotEnoughMemoryException | IncompatibleEvidenceException | ConstraintViolatedException |
                             CannotNormalizePotentialException exc) {
                        throw new UnreachableException(exc);
                    } catch (ThereIsNoPotentialInNodeException exception) {
                        throw new UnrecoverableException(exception);
                    }
                    if (ex instanceof InferenceStoppedException) {
                        return; // the user stopped the propagation: the mode is back as it was
                    }
                    throw new UnrecoverableException(ex);
                }
            }
            case ActionCommands.SET_NEW_EXPANSION_THRESHOLD ->
                    inferenceHandler.setNewExpansionThreshold((Double) e.getSource());
            case ActionCommands.CREATE_NEW_EVIDENCE_CASE ->
                    GUIUtils.executeUIAction(() -> inferenceHandler.evidenceCasesNavigationOption("CREATE_NEW_EVIDENCE_CASE"));
            case ActionCommands.GO_TO_FIRST_EVIDENCE_CASE ->
                    GUIUtils.executeUIAction(() -> inferenceHandler.evidenceCasesNavigationOption("GO_TO_FIRST_EVIDENCE_CASE"));
            case ActionCommands.GO_TO_PREVIOUS_EVIDENCE_CASE ->
                    GUIUtils.executeUIAction(() -> inferenceHandler.evidenceCasesNavigationOption("GO_TO_PREVIOUS_EVIDENCE_CASE"));
            case ActionCommands.GO_TO_NEXT_EVIDENCE_CASE ->
                    GUIUtils.executeUIAction(() -> inferenceHandler.evidenceCasesNavigationOption("GO_TO_NEXT_EVIDENCE_CASE"));
            case ActionCommands.GO_TO_LAST_EVIDENCE_CASE ->
                    GUIUtils.executeUIAction(() -> inferenceHandler.evidenceCasesNavigationOption("GO_TO_LAST_EVIDENCE_CASE"));
            case ActionCommands.CLEAR_OUT_ALL_EVIDENCE_CASES ->
                    GUIUtils.executeUIAction(() -> inferenceHandler.evidenceCasesNavigationOption("CLEAR_OUT_ALL_EVIDENCE_CASES"));
            case ActionCommands.PROPAGATE_EVIDENCE ->
                    GUIUtils.executeUIAction(() -> getCurrentNetworkEditorPanel().propagateEvidence(mainPanel.getMainPanelMenuAssistant()));
            case ActionCommands.PROPAGATION_OPTIONS -> inferenceHandler.setPropagationOptions();
            case ActionCommands.INFERENCE_OPTIONS ->
                    inferenceHandler.setInferenceOptions(getCurrentNetworkEditorPanel());
            case ActionCommands.EXPAND_NETWORK -> GUIUtils.executeUIAction(() ->
                                                                                   inferenceHandler.expandNetwork(getCurrentNetworkEditorPanel().getProbNet(),
                                                                                                                  getCurrentNetworkEditorPanel().getEditorPanel()
                                                                                                                                                .getEvidenceManager()
                                                                                                                                                .getPreResolutionEvidence()));
            case ActionCommands.TEMPORAL_EVOLUTION_BY_CRITERION, ActionCommands.TEMPORAL_EVOLUTION_ACTION ->
                    getCurrentNetworkEditorPanel().temporalEvolution();
            
            // ── View ──────────────────────────────────────────
            case ActionCommands.BYTITLE_NODES -> editAndViewHandler.activateByTitle(true);
            case ActionCommands.BYNAME_NODES -> editAndViewHandler.activateByTitle(false);
            case ActionCommands.ZOOM_IN -> editAndViewHandler.incrementZoom(getCurrentPanel());
            case ActionCommands.ZOOM_OUT -> editAndViewHandler.decrementZoom(getCurrentPanel());
            
            // ── Node expansion/contraction ────────────────────
            case ActionCommands.NODE_EXPANSION -> {
                NetworkEditorPanel networkPanel = getCurrentNetworkEditorPanel();
                List<VisualNode> selectedNodes = networkPanel.getEditorPanel().getVisualNetwork().getSelectedNodes();
                for (VisualNode visualNode : selectedNodes) {
                    if (!visualNode.isExpanded()) {
                        visualNode.setExpanded(true);
                        networkPanel.getEditorPanel().getVisualNetwork().setSelectedNode(visualNode, false);
                    }
                }
                networkPanel.getEditorPanel().repaint();
            }
            case ActionCommands.NODE_CONTRACTION -> {
                NetworkEditorPanel networkPanel = getCurrentNetworkEditorPanel();
                List<VisualNode> selectedNodes = networkPanel.getEditorPanel().getVisualNetwork().getSelectedNodes();
                for (VisualNode visualNode : selectedNodes) {
                    if (visualNode.isExpanded()) {
                        visualNode.setExpanded(false);
                        networkPanel.getEditorPanel().getVisualNetwork().setSelectedNode(visualNode, false);
                    }
                }
                networkPanel.getEditorPanel().repaint();
            }
            case ActionCommands.NODE_ADD_FINDING -> getCurrentNetworkEditorPanel().addFinding();
            case ActionCommands.NODE_REMOVE_FINDING ->
                    GUIUtils.executeUIAction(() -> getCurrentNetworkEditorPanel().removeFinding());
            case ActionCommands.NODE_REMOVE_ALL_FINDINGS ->
                    GUIUtils.executeUIAction(() -> getCurrentNetworkEditorPanel().removeAllFindings());
            case ActionCommands.ABSORB_NODE ->
                    GUIUtils.executeUIAction(() -> getCurrentNetworkEditorPanel().absorbNode());
            case ActionCommands.ABSORB_PARENTS ->
                    GUIUtils.executeUIAction(() -> getCurrentNetworkEditorPanel().absorbParents());
            
            // ── Link operations ───────────────────────────────
            case ActionCommands.INVERT_LINK_AND_UPDATE_POTENTIALS -> GUIUtils.executeUIAction(() -> {
                NetworkEditorPanel networkPanel = getCurrentNetworkEditorPanel();
                Link<Node> link = networkPanel.getEditorPanel().getVisualNetwork().getLastSelectedLink().getLink();
                new InvertLinkAndUpdatePotentialsEdit(networkPanel.getEditorPanel()
                                                                  .getVisualNetwork()
                                                                  .getProbNet(), link.getFrom()
                                                                                     .getVariable(), link.getTo()
                                                                                                         .getVariable())
                        .executeEdit();
            });
            case ActionCommands.LINK_RESTRICTION_EDIT_PROPERTIES -> {
                NetworkEditorPanel networkPanel = getCurrentNetworkEditorPanel();
                List<VisualLink> links = networkPanel.getEditorPanel().getVisualNetwork().getSelectedLinks();
                if (!links.isEmpty()) {
                    Link<Node> link = links.getFirst().getLink();
                    if (!link.hasRestrictions()) {
                        LinkOperations.initializesRestrictionsPotential(link);
                    }
                    new LinkRestrictionEditDialog(ComponentUtilities.getOwner(networkPanel.getEditorPanel()), link).requestValues();
                    link.tryResetRestrictionsPotential();
                    networkPanel.getEditorPanel().repaint();
                }
            }
            case ActionCommands.LINK_RESTRICTION_DISABLE_PROPERTIES -> GUIUtils.executeUIAction(() ->
                                                                                                        new RemoveLinkRestrictionEdit(getCurrentNetworkEditorPanel().getEditorPanel()
                                                                                                                                                                    .getVisualNetwork()).executeEdit());
            case ActionCommands.LINK_REVELATIONARC_PROPERTIES -> {
                NetworkEditorPanel networkPanel = getCurrentNetworkEditorPanel();
                Link<Node> link = networkPanel.getEditorPanel().getVisualNetwork().getLastSelectedLink().getLink();
                Window owner = ComponentUtilities.getOwner(networkPanel.getEditorPanel());
                new RevelationArcEditDialog(owner, link).requestValues();
            }
            
            // ── Decision operations ───────────────────────────
            case ActionCommands.DECISION_IMPOSE_POLICY ->
                    GUIUtils.executeUIAction(() -> getCurrentNetworkEditorPanel().imposePolicyInNode());
            case ActionCommands.DECISION_EDIT_POLICY ->
                    GUIUtils.executeUIAction(() -> getCurrentNetworkEditorPanel().editNodePolicy());
            case ActionCommands.DECISION_REMOVE_POLICY ->
                    GUIUtils.executeUIAction(() -> getCurrentNetworkEditorPanel().removePolicyFromNode());
            case ActionCommands.EVENT_EDIT_TIME_TO_EVENT ->
                    GUIUtils.executeUIAction(() -> getCurrentNetworkEditorPanel().changePotential());
            case ActionCommands.DECISION_SHOW_EXPECTED_UTILITY ->
                    GUIUtils.executeUIAction(() -> getCurrentNetworkEditorPanel().showExpectedUtilityOfNode());
            case ActionCommands.DECISION_SHOW_OPTIMAL_POLICY ->
                    GUIUtils.executeUIAction(() -> getCurrentNetworkEditorPanel().showOptimalPolicyOfNode());
            case ActionCommands.DECISION_TREE ->
                    GUIUtils.executeUIAction(() -> inferenceHandler.showDecisionTree(getCurrentNetworkEditorPanel()));
            case ActionCommands.DECISION_SHOW_OPTIMAL_STRATEGY ->
                    GUIUtils.executeUIAction(() -> inferenceHandler.showOptimalStrategy(getCurrentNetworkEditorPanel()));
            
            // ── Misc ──────────────────────────────────────────
            case ActionCommands.NEXT_SLICE_NODE -> GUIUtils.executeUIAction(() -> {
                NetworkEditorPanel networkPanel = getCurrentNetworkEditorPanel();
                Node selectedNode = networkPanel.getEditorPanel()
                                                .getVisualNetwork()
                                                .getLastSelectedNode()
                                                .getNode();
                Variable selectedVariable = selectedNode.getVariable();
                Variable newVariable = new Variable(selectedVariable);
                newVariable.setTimeSlice(selectedVariable.getTimeSlice() + 1);
                Point2D.Double position = new Point2D.Double(selectedNode.getCoordinateX() + 200,
                                                             selectedNode.getCoordinateY());
                new AddNodeEdit(networkPanel.getEditorPanel()
                                            .getVisualNetwork()
                                            .getProbNet(), newVariable, selectedNode.getNodeType(), position).executeEdit();
            });
            case ActionCommands.COST_EFFECTIVENESS_DETERMINISTIC -> {
                if (getCurrentNetworkEditorPanel() != null) {
                    GUIUtils.executeUIAction(() -> inferenceHandler.showCostEffectivenessDeterministic(getCurrentNetworkEditorPanel()));
                }
            }
            case ActionCommands.OPEN_SETTINGS ->
                    ComponentUtilities.showDialog(new SettingsDialog(this.mainPanel.getMainFrame()));
            case ActionCommands.HELP_CHANGE_LANGUAGE -> editAndViewHandler.showLanguageChangeDialog();
            case ActionCommands.HELP_SHORTCUTS -> editAndViewHandler.showShortcuts();
            case ActionCommands.HELP_ABOUT -> editAndViewHandler.showAbout();
            case ActionCommands.SENSITIVITY_ANALYSIS -> {
                GUIUtils.executeUIAction(() -> {
                    new SensitivityAnalysisPlugin().toMenuItem().doClick();
                });
            }
            
            // ── Default / no-op cases ─────────────────────────
            case ActionCommands.CHANCE_CREATION, ActionCommands.SET_NODE_MODE_CREATION,
                 ActionCommands.UNCERTAINTY_REMOVE, ActionCommands.UNCERTAINTY_EDIT,
                 ActionCommands.UNCERTAINTY_ASSIGN, ActionCommands.TEMPORAL_OPTIONS,
                 ActionCommands.SENSITIVITY_ANALYSIS_PROBABILISTIC,
                 ActionCommands.SENSITIVITY_ANALYSIS_DETERMINISTIC, ActionCommands.COST_EFFECTIVENESS_SENSITIVITY,
                 ActionCommands.LEARNING,
                 ActionCommands.VIEW_TOOLBARS, ActionCommands.LINK_PROPERTIES,
                 ActionCommands.TREE_SAVE_GRAPHVIZ, ActionCommands.TREE_EXPORT_AMUA, ActionCommands.TREE_SHOW_CEP,
                 ActionCommands.TREE_OPEN_NETWORK,
                 ActionCommands.TREE_EXPAND_ALL, ActionCommands.TREE_EXPAND_NEXT,
                 ActionCommands.LINK_CREATION, ActionCommands.UTILITY_CREATION,
                 ActionCommands.DECISION_CREATION, ActionCommands.EVENT_CREATION, ActionCommands.LOG,
                 ActionCommands.CHANGE_ACTIVE_CLASS,
                 ActionCommands.ZOOM_PREFIX, ActionCommands.NODES, ActionCommands.ZOOM,
                 ActionCommands.OBJECT_SELECTION,
                 ActionCommands.OPEN_LAST_1_FILE, ActionCommands.OPEN_LAST_2_FILE,
                 ActionCommands.OPEN_LAST_3_FILE, ActionCommands.OPEN_LAST_4_FILE,
                 ActionCommands.OPEN_LAST_5_FILE, ActionCommands.OPEN_LAST_6_FILE,
                 ActionCommands.OPEN_LAST_7_FILE, ActionCommands.OPEN_LAST_8_FILE,
                 ActionCommands.OPEN_LAST_9_FILE,
                 ActionCommands.SET_IMPOSSIBLE_CONFIGURATION, ActionCommands.UNSET_IMPOSSIBLE_CONFIGURATION,
                 ActionCommands.ADD_FUNCTION -> defaultActionOnCommand(e, actionCommand, actionCommandConstant);
            case null -> defaultActionOnCommand(e, actionCommand, actionCommandConstant);
        }
    }
    
    // ── Default action fallback ───────────────────────────────────
    
    private void defaultActionOnCommand(ActionEvent e, String actionCommand, ActionCommands actionCommandConstant) {
        if (actionCommand.startsWith(ActionCommands.EDITION_MODE_PREFIX.getCommandName())) {
            editAndViewHandler.activateEditionMode(actionCommand);
        } else if (actionCommand.startsWith(ActionCommands.VIEW_TOOLBARS.getCommandName())) {
            MainGUI.INSTANCE.mainPanel.getToolbarManager()
                                      .addToolbar(actionCommand.replace(ActionCommands.VIEW_TOOLBARS.getCommandName() + ".", ""));
        } else if (ActionCommands.isZoomActionCommand(actionCommand)) {
            editAndViewHandler.setZoom(getCurrentPanel(), ActionCommands.getValueZoomActionCommand(actionCommand));
        } else if (e.getSource() instanceof JButton source) {
            var listeners = source.getActionListeners();
        } else if (actionCommandConstant != null
                && actionCommandConstant.openRecentFileIndex().orElse(null) instanceof Integer recentFileIndex) {
            GUIUtils.executeUIAction(() -> fileHandler.openNetworkSource(LastOpenFiles.getSourceAt(recentFileIndex)));
        }
    }
    
    // ── Public API (delegates) ────────────────────────────────────
    
    /**
     * Returns the network editor of the selected tab, or {@code null} if no tab is selected or it shows a decision tree.
     */
    public NetworkEditorPanel getCurrentNetworkEditorPanel() {
        return mainPanel.getMainPanelMenuAssistant().getCurrentNetworkEditorPanel();
    }
    
    /**
     * Returns the editor of the selected tab, or {@code null} if no tab is selected.
     */
    public EditorPanel getCurrentPanel() {
        return (EditorPanel) mainPanel.getTabPanels().getSelectedComponent();
    }
    
    /**
     * Opens the network in the file {@code fileName}, as {@link MainPanel#openNetworkSource} does.
     */
    public void openNetwork(String fileName) throws ProbNetParserException, IOException, org.openmarkov.core.io.format.annotation.NoReaderForFileException, org.openmarkov.gui.exception.CorruptNetworkFile {
        fileHandler.openNetwork(fileName);
    }
    
    /**
     * Opens the network of {@code source}, as {@link MainPanel#openNetworkSource} does.
     */
    public void openNetworkSource(NetworkEditorPanel.NetworkSource source) throws NoReaderForFileException, ProbNetParserException, IOException, CorruptNetworkFile {
        fileHandler.openNetworkSource(source);
    }
    
    /**
     * Opens {@code probNet} in a new tab, without a file, and selects it.
     */
    public void openNetwork(ProbNet probNet) {
        fileHandler.openNetwork(probNet);
    }
    
    /**
     * Saves the network of {@code networkPanel} into its file, after copying that file to one with the extension
     * {@code .bak}. If the network has no file, or no format to write it in, asks for them as {@link #saveNetworkAs}
     * does.
     *
     * @return {@code false} if the user cancelled the choice of the file
     */
    public boolean saveNetwork(NetworkEditorPanel networkPanel) throws WriterException {
        return fileHandler.saveNetwork(networkPanel);
    }
    
    /**
     * Asks the user for a file and a format, and saves the network of {@code networkPanel} there. If the writing
     * fails, the editor keeps the format it had and the exception is thrown.
     *
     * @return {@code false} if the user cancelled the choice of the file
     */
    public boolean saveNetworkAs(NetworkEditorPanel networkPanel) throws WriterException {
        return fileHandler.saveNetworkAs(networkPanel);
    }
    
    /**
     * If the network of {@code networkPanel} has unsaved changes, asks the user whether to save them (and saves them if
     * so). When the result is {@code true}, it also takes {@code networkPanel} out of the list returned by
     * {@link #getNetworkEditorPanels()}; it does not remove its tab.
     *
     * @return {@code false} if the user cancelled the question or the choice of the file to save in
     */
    public boolean networkCanBeClosed(NetworkEditorPanel networkPanel) throws WriterException {
        return fileHandler.networkCanBeClosed(networkPanel);
    }
    
    /**
     * Opens {@code probNet} in a new tab, without a file, and selects it. Unlike {@link #openNetwork(ProbNet)}, it does
     * not add the editor to the list returned by {@link #getNetworkEditorPanels()}.
     *
     * @return the editor of the new tab
     */
    public NetworkEditorPanel createNewFrame(ProbNet probNet) {
        return fileHandler.createNewFrame(probNet, null);
    }
    
    /**
     * Returns the list, not a copy, of the network editors that this object has opened (except those of
     * {@link #createNewFrame}) and has not yet allowed to close (see {@link #networkCanBeClosed}).
     */
    public List<NetworkEditorPanel> getNetworkEditorPanels() {
        return networkPanels;
    }
    
    public boolean closePanel(EditorPanel panel) {
        return panel.close();
    }
    
    public NetworkFileHandler getNetworkFileHandler() {
        return this.fileHandler;
    }
}
