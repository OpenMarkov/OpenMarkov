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
import org.openmarkov.core.exception.DoEditException;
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
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.Point2D;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.gui.action.RemoveLinkRestrictionEdit;
import org.openmarkov.gui.dialog.link.LinkRestrictionEditDialog;
import org.openmarkov.gui.dialog.link.RevelationArcEditDialog;
import org.openmarkov.gui.exception.CorruptNetworkFile;
import org.openmarkov.gui.exception.NotEnoughMemoryException;
import org.openmarkov.gui.graphic.VisualNode;
import org.openmarkov.gui.menutoolbar.common.ActionCommands;
import org.openmarkov.gui.toolplugin.ToolPluginManager;
import org.openmarkov.gui.util.GUIUtils;
import org.openmarkov.gui.util.PropertyNames;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;
import org.openmarkov.gui.window.settings.SettingsDialog;
import org.openmarkov.java.swing.ComponentUtilities;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Listener of the actions of the menus, toolbars and contextual menus of the main window, and of the closing of the
 * window. It keeps a table with what each command does, and gives each command the situation it acts on: that of the
 * tab in front for the menus and the toolbars, and its own for a contextual menu.
 * <p>
 * Handlers:
 * <ul>
 *   <li>{@link NetworkFileHandler} — file I/O, open/save/close, evidence</li>
 *   <li>{@link InferenceHandler} — inference mode, evidence cases, propagation</li>
 *   <li>{@link EditAndViewHandler} — undo/redo, zoom, edition mode, dialogs</li>
 * </ul>
 */
public class MainPanelListenerAssistant extends WindowAdapter
        implements ActionListener, CommandListener, PropertyNames {
    
    private final MainPanel mainPanel;
    private final List<NetworkEditorPanel> networkPanels;
    
    private final NetworkFileHandler fileHandler;
    private final InferenceHandler inferenceHandler;
    private final EditAndViewHandler editAndViewHandler;
    private final Map<ActionCommands, Command> commands = new EnumMap<>(ActionCommands.class);
    
    public MainPanelListenerAssistant(MainPanel mainPanel) {
        this.mainPanel = mainPanel;
        this.mainPanel.setName(mainPanel.getName());
        this.networkPanels = new ArrayList<>();
        StringDatabase stringDatabase = StringDatabase.getUniqueInstance();
        
        this.fileHandler = new NetworkFileHandler(mainPanel, networkPanels, stringDatabase);
        this.inferenceHandler = new InferenceHandler(mainPanel, fileHandler);
        this.editAndViewHandler = new EditAndViewHandler(mainPanel);
        registerCommands();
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
    
    /** Carries out the command that {@code e} names on the tab in front and what is selected in it. */
    @Override public void actionPerformed(ActionEvent e) {
        run(e, WindowSituation.of(mainPanel.getMainPanelMenuAssistant().getCurrentEditor()));
    }
    
    /** Carries out {@code command} on {@code situation}. */
    public void run(ActionCommands command, WindowSituation situation) {
        run(new ActionEvent(mainPanel, ActionEvent.ACTION_PERFORMED, command.getCommandName()), situation);
    }
    
    /**
     * Carries out the command that {@code event} names on {@code situation}. A command that needs a network, a node
     * or a link does nothing when the situation has none. A checked exception of the command is wrapped in an
     * {@link UnrecoverableException}; an unchecked one is thrown as it is.
     */
    @Override public void run(ActionEvent event, WindowSituation situation) {
        ActionCommands name = ActionCommands.of(event.getActionCommand());
        Command command = name == null ? null : commands.get(name);
        try {
            if (command != null) {
                command.run(situation, event);
            } else {
                runByPrefix(situation, event.getActionCommand());
            }
        } catch (RuntimeException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new UnrecoverableException(ex);
        }
    }
    
    /** Carries out the commands whose name is a prefix followed by a value: the edition tools and the zoom. */
    private void runByPrefix(WindowSituation situation, String actionCommand) {
        if (actionCommand.startsWith(ActionCommands.EDITION_MODE_PREFIX.getCommandName())) {
            if (situation.hasNetwork()) {
                editAndViewHandler.activateEditionMode(situation.network(), actionCommand);
            }
        } else if (ActionCommands.isZoomActionCommand(actionCommand) && situation.editor() != null) {
            editAndViewHandler.setZoom(situation.editor(), ActionCommands.getValueZoomActionCommand(actionCommand));
        }
    }
    
    // ── The commands ──────────────────────────────────────────────
    
    /** What a command does with the situation it is given and the event that asked for it. */
    @FunctionalInterface private interface Command {
        void run(WindowSituation situation, ActionEvent event) throws Exception;
    }
    
    /** What a command that needs a network does with the editor of that network. */
    @FunctionalInterface private interface NetworkCommand {
        void run(NetworkEditorPanel network) throws Exception;
    }
    
    /** What a command that needs a link does with it and with the editor of its network. */
    @FunctionalInterface private interface LinkCommand {
        void run(NetworkEditorPanel network, Link<Node> link) throws Exception;
    }
    
    private void always(ActionCommands name, GUIUtils.UIAction command) {
        commands.put(name, (situation, event) -> command.execute());
    }
    
    private void onNetwork(ActionCommands name, NetworkCommand command) {
        commands.put(name, (situation, event) -> {
            if (situation.hasNetwork()) {
                command.run(situation.network());
            }
        });
    }
    
    private void onLink(ActionCommands name, LinkCommand command) {
        commands.put(name, (situation, event) -> {
            if (situation.hasNetwork() && situation.link() != null) {
                command.run(situation.network(), situation.link().getLink());
            }
        });
    }
    
    /** Registers a command on the evidence cases of a network; the menus are refreshed after it. */
    private void onEvidenceCases(ActionCommands name, NetworkCommand command) {
        onNetwork(name, network -> {
            command.run(network);
            mainPanel.getMainPanelMenuAssistant().refresh();
        });
    }
    
    private void registerCommands() {
        // ── File ──────────────────────────────────────────
        always(ActionCommands.NEW_NETWORK, fileHandler::createNewNetwork);
        always(ActionCommands.OPEN_NETWORK, fileHandler::requestAndOpenNetwork);
        always(ActionCommands.OPEN_NETWORK_URL, fileHandler::openNetworkURL);
        onNetwork(ActionCommands.SAVE_NETWORK, fileHandler::saveNetwork);
        onNetwork(ActionCommands.SAVE_OPEN_NETWORK, fileHandler::saveOpenNetwork);
        onNetwork(ActionCommands.SAVEAS_NETWORK, fileHandler::saveNetworkAs);
        commands.put(ActionCommands.CLOSE_TAB, (situation, event) -> {
            if (situation.editor() != null) {
                situation.editor().close();
            }
        });
        onNetwork(ActionCommands.LOAD_EVIDENCE, fileHandler::loadEvidence);
        onNetwork(ActionCommands.SAVE_EVIDENCE, fileHandler::saveEvidence);
        onNetwork(ActionCommands.NETWORK_PROPERTIES, NetworkEditorPanel::changeNetworkProperties);
        always(ActionCommands.EXIT_APPLICATION, fileHandler::closeApplication);
        
        // ── Edit ──────────────────────────────────────────
        onNetwork(ActionCommands.CLIPBOARD_COPY, network -> {
            network.exportToClipboard(false);
            mainPanel.getMainPanelMenuAssistant().refresh();
        });
        onNetwork(ActionCommands.CLIPBOARD_CUT, network -> {
            network.exportToClipboard(true);
            mainPanel.getMainPanelMenuAssistant().refresh();
        });
        onNetwork(ActionCommands.CLIPBOARD_PASTE, network -> network.pasteFromClipboard(null));
        onNetwork(ActionCommands.UNDO, editAndViewHandler::undo);
        onNetwork(ActionCommands.REDO, editAndViewHandler::redo);
        onNetwork(ActionCommands.SELECT_ALL, NetworkEditorPanel::selectAllObjects);
        onNetwork(ActionCommands.AUTO_ARRANGE, NetworkEditorPanel::autoArrangeNodes);
        onNetwork(ActionCommands.OBJECT_REMOVAL, NetworkEditorPanel::removeSelectedObjects);
        onNetwork(ActionCommands.NODE_PROPERTIES, NetworkEditorPanel::changeNodeProperties);
        onNetwork(ActionCommands.EDIT_POTENTIAL, NetworkEditorPanel::changePotential);
        
        // ── Inference / working mode ──────────────────────
        onNetwork(ActionCommands.CHANGE_WORKING_MODE, this::changeWorkingMode);
        onNetwork(ActionCommands.CHANGE_TO_INFERENCE_MODE, this::changeWorkingMode);
        onNetwork(ActionCommands.CHANGE_TO_EDITION_MODE, this::changeWorkingMode);
        commands.put(ActionCommands.SET_NEW_EXPANSION_THRESHOLD, (situation, event) -> {
            if (situation.hasNetwork()) {
                inferenceHandler.setNewExpansionThreshold(situation.network(), (Double) event.getSource());
            }
        });
        onEvidenceCases(ActionCommands.CREATE_NEW_EVIDENCE_CASE, NetworkEditorPanel::createNewEvidenceCase);
        onEvidenceCases(ActionCommands.GO_TO_FIRST_EVIDENCE_CASE, NetworkEditorPanel::goToFirstEvidenceCase);
        onEvidenceCases(ActionCommands.GO_TO_PREVIOUS_EVIDENCE_CASE, NetworkEditorPanel::goToPreviousEvidenceCase);
        onEvidenceCases(ActionCommands.GO_TO_NEXT_EVIDENCE_CASE, NetworkEditorPanel::goToNextEvidenceCase);
        onEvidenceCases(ActionCommands.GO_TO_LAST_EVIDENCE_CASE, NetworkEditorPanel::goToLastEvidenceCase);
        onEvidenceCases(ActionCommands.CLEAR_OUT_ALL_EVIDENCE_CASES, NetworkEditorPanel::clearOutAllEvidenceCases);
        onNetwork(ActionCommands.PROPAGATE_EVIDENCE,
                  network -> network.propagateEvidence(mainPanel.getMainPanelMenuAssistant()));
        onNetwork(ActionCommands.PROPAGATION_OPTIONS, inferenceHandler::setPropagationOptions);
        onNetwork(ActionCommands.INFERENCE_OPTIONS, inferenceHandler::setInferenceOptions);
        onNetwork(ActionCommands.EXPAND_NETWORK, inferenceHandler::expandNetwork);
        onNetwork(ActionCommands.TEMPORAL_EVOLUTION_BY_CRITERION, NetworkEditorPanel::temporalEvolution);
        onNetwork(ActionCommands.TEMPORAL_EVOLUTION_ACTION, NetworkEditorPanel::temporalEvolution);
        
        // ── View ──────────────────────────────────────────
        onNetwork(ActionCommands.BYTITLE_NODES, network -> editAndViewHandler.activateByTitle(network, true));
        onNetwork(ActionCommands.BYNAME_NODES, network -> editAndViewHandler.activateByTitle(network, false));
        commands.put(ActionCommands.ZOOM_IN, (situation, event) -> {
            if (situation.editor() != null) {
                editAndViewHandler.incrementZoom(situation.editor());
            }
        });
        commands.put(ActionCommands.ZOOM_OUT, (situation, event) -> {
            if (situation.editor() != null) {
                editAndViewHandler.decrementZoom(situation.editor());
            }
        });
        
        // ── Nodes ─────────────────────────────────────────
        commands.put(ActionCommands.NODE_EXPANSION, (situation, event) -> setExpanded(situation, true));
        commands.put(ActionCommands.NODE_CONTRACTION, (situation, event) -> setExpanded(situation, false));
        onNetwork(ActionCommands.NODE_ADD_FINDING, NetworkEditorPanel::addFinding);
        onNetwork(ActionCommands.NODE_REMOVE_FINDING, NetworkEditorPanel::removeFinding);
        onNetwork(ActionCommands.NODE_REMOVE_ALL_FINDINGS, NetworkEditorPanel::removeAllFindings);
        onNetwork(ActionCommands.ABSORB_NODE, NetworkEditorPanel::absorbNode);
        onNetwork(ActionCommands.ABSORB_PARENTS, NetworkEditorPanel::absorbParents);
        commands.put(ActionCommands.NEXT_SLICE_NODE, (situation, event) -> {
            if (situation.hasNetwork() && situation.node() != null) {
                addTheNodeOfTheNextSlice(situation.network(), situation.node().getNode());
            }
        });
        
        // ── Links ─────────────────────────────────────────
        onLink(ActionCommands.INVERT_LINK_AND_UPDATE_POTENTIALS,
               (network, link) -> new InvertLinkAndUpdatePotentialsEdit(
                       network.getEditorPanel().getVisualNetwork().getProbNet(), link.getFrom().getVariable(),
                       link.getTo().getVariable()).executeEdit());
        onLink(ActionCommands.LINK_RESTRICTION_EDIT_PROPERTIES, (network, link) -> {
            new LinkRestrictionEditDialog(ComponentUtilities.getOwner(network.getEditorPanel()), link).requestValues();
            network.getEditorPanel().repaint();
        });
        onLink(ActionCommands.LINK_RESTRICTION_DISABLE_PROPERTIES,
               (network, link) -> new RemoveLinkRestrictionEdit(
                       network.getEditorPanel().getVisualNetwork().getNetwork(), link).executeEdit());
        onLink(ActionCommands.LINK_REVELATIONARC_PROPERTIES,
               (network, link) -> new RevelationArcEditDialog(ComponentUtilities.getOwner(network.getEditorPanel()),
                                                              link).requestValues());
        
        // ── Decisions ─────────────────────────────────────
        onNetwork(ActionCommands.DECISION_IMPOSE_POLICY, NetworkEditorPanel::imposePolicyInNode);
        onNetwork(ActionCommands.DECISION_EDIT_POLICY, NetworkEditorPanel::editNodePolicy);
        onNetwork(ActionCommands.DECISION_REMOVE_POLICY, NetworkEditorPanel::removePolicyFromNode);
        onNetwork(ActionCommands.EVENT_EDIT_TIME_TO_EVENT, NetworkEditorPanel::changePotential);
        onNetwork(ActionCommands.DECISION_SHOW_EXPECTED_UTILITY, NetworkEditorPanel::showExpectedUtilityOfNode);
        onNetwork(ActionCommands.DECISION_SHOW_OPTIMAL_POLICY, NetworkEditorPanel::showOptimalPolicyOfNode);
        onNetwork(ActionCommands.DECISION_TREE, inferenceHandler::showDecisionTree);
        onNetwork(ActionCommands.DECISION_SHOW_OPTIMAL_STRATEGY, inferenceHandler::showOptimalStrategy);
        
        // ── Tools and help ────────────────────────────────
        onNetwork(ActionCommands.COST_EFFECTIVENESS_DETERMINISTIC,
                  inferenceHandler::showCostEffectivenessDeterministic);
        always(ActionCommands.SENSITIVITY_ANALYSIS,
               () -> ToolPluginManager.getInstance().toolFor(ActionCommands.SENSITIVITY_ANALYSIS).orElseThrow().run());
        always(ActionCommands.OPEN_SETTINGS,
               () -> ComponentUtilities.showDialog(new SettingsDialog(this.mainPanel.getMainFrame())));
        always(ActionCommands.HELP_CHANGE_LANGUAGE, editAndViewHandler::showLanguageChangeDialog);
        always(ActionCommands.HELP_SHORTCUTS, editAndViewHandler::showShortcuts);
        always(ActionCommands.HELP_ABOUT, editAndViewHandler::showAbout);
    }
    
    /** Changes the working mode of {@code network}; if that fails, leaves it in the mode it was in. */
    private void changeWorkingMode(NetworkEditorPanel network) {
        NetworkEditorPanel.WorkingMode initialWorkingMode = network.getWorkingMode();
        try {
            inferenceHandler.toggleWorkingMode(network);
        } catch (NotEnoughMemoryException | IncompatibleEvidenceException | ConstraintViolatedException |
                 RuntimeException | NotEvaluableNetworkException | NonProjectablePotentialException |
                 CannotNormalizePotentialException | ThereIsNoPotentialInNodeException ex) {
            try {
                inferenceHandler.setWorkingMode(network, initialWorkingMode, initialWorkingMode);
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
    
    /** Expands or contracts the selected nodes that are not so already, and deselects them. */
    private static void setExpanded(WindowSituation situation, boolean expanded) {
        if (!situation.hasNetwork()) {
            return;
        }
        NetworkEditorPanel network = situation.network();
        for (VisualNode visualNode : situation.selectedNodes()) {
            if (visualNode.isExpanded() != expanded) {
                visualNode.setExpanded(expanded);
                network.getEditorPanel().getVisualNetwork().setSelectedNode(visualNode, false);
            }
        }
        network.getEditorPanel().repaint();
    }
    
    /** Adds to the network the node of {@code node} in the next time slice, 200 points to its right. */
    private static void addTheNodeOfTheNextSlice(NetworkEditorPanel network, Node node) throws DoEditException {
        Variable variable = node.getVariable();
        Variable newVariable = new Variable(variable);
        newVariable.setTimeSlice(variable.getTimeSlice() + 1);
        Point2D.Double position = new Point2D.Double(node.getCoordinateX() + 200, node.getCoordinateY());
        new AddNodeEdit(network.getEditorPanel().getVisualNetwork().getProbNet(), newVariable, node.getNodeType(),
                        position).executeEdit();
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
     * so). It does not close {@code networkPanel}.
     *
     * @return {@code false} if the user cancelled the question or the choice of the file to save in
     */
    public boolean networkCanBeClosed(NetworkEditorPanel networkPanel) throws WriterException {
        return fileHandler.networkCanBeClosed(networkPanel);
    }
    
    /**
     * Opens {@code probNet} in a new tab, without a file, and selects it.
     *
     * @return the editor of the new tab
     */
    public NetworkEditorPanel createNewFrame(ProbNet probNet) {
        return fileHandler.createNewFrame(probNet, null);
    }
    
    /** Returns the list, not a copy, of the network editors that are open. */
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
