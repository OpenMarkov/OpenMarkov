/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.window;

import org.apache.commons.io.FilenameUtils;
import org.openmarkov.core.exception.CannotNormalizePotentialException;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.core.exception.PotentialOperationException;
import org.openmarkov.core.exception.ThereIsNoPotentialInNodeException;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.inference.MulticriteriaOptions;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.TemporalNetOperations;
import org.openmarkov.core.model.network.constraint.OnlyAtemporalVariables;
import org.openmarkov.core.model.network.potential.StrategyTree;
import org.openmarkov.core.model.network.type.DESNetworkType;
import org.openmarkov.core.model.network.type.DecisionAnalysisNetworkType;
import org.openmarkov.gui.desnets.DESInference;
import org.openmarkov.gui.dialog.PropagationOptionsDialog;
import org.openmarkov.gui.dialog.common.OkCancelDialog;
import org.openmarkov.gui.dialog.inference.common.InferenceOptionsDialog;
import org.openmarkov.gui.dialog.network.OptimalStrategyDialog;
import org.openmarkov.gui.exception.NotEnoughMemoryException;
import org.openmarkov.gui.menutoolbar.common.ActionCommands;
import org.openmarkov.gui.window.decisiontree.DecisionTreeEditor;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;
import org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.evaluation.DANDecompositionIntoSymmetricDANsEvaluation;
import org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.evaluation.DANEvaluation;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEOptimalIntervention;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEPropagation;
import org.openmarkov.java.swing.ComponentUtilities;

import javax.swing.JOptionPane;
import javax.swing.ProgressMonitor;
import javax.swing.SwingUtilities;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;

/**
 * Handles inference mode switching, evidence case navigation, propagation,
 * network expansion, decision trees, optimal strategy display and cost-effectiveness analysis.
 * Package-private — only accessed from {@link MainPanelListenerAssistant}.
 *
 * @author Manuel Arias
 */
class InferenceHandler {

    private final MainPanel mainPanel;
    private final NetworkFileHandler fileHandler;

    InferenceHandler(MainPanel mainPanel, NetworkFileHandler fileHandler) {
        this.mainPanel = mainPanel;
        this.fileHandler = fileHandler;
    }

    // ── Working mode ──────────────────────────────────────────────
    
    /**
     * Switches the network editor of the selected tab between edition and inference mode, as
     * {@link #setWorkingMode} does. Before going into inference mode, checks that the network meets the constraints of
     * its type; in both directions, checks that every node except the decisions has a potential.
     *
     * @throws ConstraintViolatedException if the network breaks a constraint of its type
     * @throws ThereIsNoPotentialInNodeException if a node that is not a decision has no potential
     */
    void toggleWorkingMode() throws NotEvaluableNetworkException, NonProjectablePotentialException, NotEnoughMemoryException, IncompatibleEvidenceException, ConstraintViolatedException, CannotNormalizePotentialException, ThereIsNoPotentialInNodeException {
        if (getCurrentNetworkEditorPanel().getWorkingMode() == NetworkEditorPanel.WorkingMode.EDITION) {
            // A network that breaks the constraints of its type is not evaluated (error 37 of the pending list): the
            // message says which
            getCurrentNetworkEditorPanel().getProbNet().checkConstraints();
        }
       emptyPotentialChecker();
        NetworkEditorPanel.WorkingMode currentWorkingMode = getCurrentNetworkEditorPanel().getWorkingMode();
        NetworkEditorPanel.WorkingMode newWorkingMode = switch (currentWorkingMode) {
            case EDITION -> NetworkEditorPanel.WorkingMode.INFERENCE;
            case INFERENCE -> NetworkEditorPanel.WorkingMode.EDITION;
        };
        setWorkingMode(currentWorkingMode, newWorkingMode);
    }
    
    /**
     * Puts the network editor of the selected tab in {@code newWorkingMode} and updates the toolbars and menus. When
     * going from edition to inference mode with a temporal or multicriteria network, first shows the inference options
     * dialog; if the user cancels it, the editor stays in edition mode. In inference mode, the probabilities and
     * utilities of the nodes are computed. The editor changes its mode only if the list of network editors of the
     * {@link NetworkFileHandler} is not empty.
     */
    void setWorkingMode(NetworkEditorPanel.WorkingMode currentWorkingMode, NetworkEditorPanel.WorkingMode newWorkingMode) throws NotEvaluableNetworkException, NonProjectablePotentialException, NotEnoughMemoryException, IncompatibleEvidenceException, ConstraintViolatedException, CannotNormalizePotentialException, ThereIsNoPotentialInNodeException {
        boolean performInference = true;
        boolean isTemporal;
        boolean isMulticriteria = false;

        ProbNet probNet = getCurrentNetworkEditorPanel().getProbNet();

        isTemporal = !probNet.hasConstraintOfClass(OnlyAtemporalVariables.class);
        if (probNet.getDecisionCriteria() != null && probNet.getDecisionCriteria().size() > 1) {
            isMulticriteria = true;
        }
        boolean requiredInferenceOptions = isTemporal || isMulticriteria;

        if (currentWorkingMode == NetworkEditorPanel.WorkingMode.EDITION
                && newWorkingMode == NetworkEditorPanel.WorkingMode.INFERENCE && requiredInferenceOptions) {
            InferenceOptionsDialog dialog = new InferenceOptionsDialog(probNet, ComponentUtilities.getOwner(mainPanel), MulticriteriaOptions.Type.UNICRITERION);

            if (dialog.getSelectedOption() == OkCancelDialog.ChosenOption.Cancel) {
                newWorkingMode = NetworkEditorPanel.WorkingMode.EDITION;
                performInference = false;
            }
        }

        mainPanel.changeWorkingModeButton(newWorkingMode);
        if (!fileHandler.getNetworkEditorPanels().isEmpty()) {
            getCurrentNetworkEditorPanel().setWorkingMode(newWorkingMode);
            mainPanel.updateFor(getCurrentNetworkEditorPanel());
        }
        getCurrentNetworkEditorPanel().setSelectedAllObjects(false);
        mainPanel.getMainPanelMenuAssistant().updateOptionsNetworkDependent(getCurrentNetworkEditorPanel());

        try {
            if (performInference) {
                switch (newWorkingMode) {
                    case EDITION -> {
                    }
                    case INFERENCE -> {
                        getCurrentNetworkEditorPanel().updateIndividualProbabilitiesAndUtilities();
                        mainPanel.getInferenceToolBar()
                                 .setCurrentEvidenceCaseName(getCurrentNetworkEditorPanel().getCurrentCase());
                    }
                }
            }
        } finally {
            getCurrentNetworkEditorPanel().updateNodesExpansionState(newWorkingMode);
        }
        mainPanel.getMainPanelMenuAssistant().updateOptionsNewWorkingMode(newWorkingMode, getCurrentNetworkEditorPanel());
        mainPanel.getMainMenu().reInitialize();
        SwingUtilities.invokeLater(MainGUI.INSTANCE::revalidate);
    }
    void setNewExpansionThreshold(Double newValue) {
        getCurrentNetworkEditorPanel().setExpansionThreshold(newValue);
        getCurrentNetworkEditorPanel().setSelectedAllNodes(false);
        mainPanel.getMainPanelMenuAssistant()
                 .updateOptionsNewWorkingMode(NetworkEditorPanel.WorkingMode.INFERENCE, getCurrentNetworkEditorPanel());
        getCurrentNetworkEditorPanel().updateNodesExpansionState(NetworkEditorPanel.WorkingMode.INFERENCE);
    }

    // ── Evidence cases ────────────────────────────────────────────
    
    /**
     * Carries out, on the network editor of the selected tab, the evidence case action named by {@code command} (the
     * name of a constant of {@link ActionCommands}, such as {@code "GO_TO_NEXT_EVIDENCE_CASE"}), and updates the menus.
     * An unknown name only updates the menus.
     */
    void evidenceCasesNavigationOption(String command) throws NotEvaluableNetworkException, NonProjectablePotentialException, NotEnoughMemoryException, IncompatibleEvidenceException, ConstraintViolatedException, CannotNormalizePotentialException, ThereIsNoPotentialInNodeException {
        switch (command) {
            case "CREATE_NEW_EVIDENCE_CASE" -> getCurrentNetworkEditorPanel().createNewEvidenceCase();
            case "GO_TO_FIRST_EVIDENCE_CASE" -> getCurrentNetworkEditorPanel().goToFirstEvidenceCase();
            case "GO_TO_PREVIOUS_EVIDENCE_CASE" -> getCurrentNetworkEditorPanel().goToPreviousEvidenceCase();
            case "GO_TO_NEXT_EVIDENCE_CASE" -> getCurrentNetworkEditorPanel().goToNextEvidenceCase();
            case "GO_TO_LAST_EVIDENCE_CASE" -> getCurrentNetworkEditorPanel().goToLastEvidenceCase();
            case "CLEAR_OUT_ALL_EVIDENCE_CASES" -> getCurrentNetworkEditorPanel().clearOutAllEvidenceCases();
        }
        mainPanel.getMainPanelMenuAssistant().updateOptionsEvidenceCasesNavigation(getCurrentNetworkEditorPanel());
        mainPanel.getMainPanelMenuAssistant().updateOptionsPropagationTypeDependent(getCurrentNetworkEditorPanel());
    }

    // ── Propagation & inference options ───────────────────────────

    void setPropagationOptions() {
        NetworkEditorPanel networkPanel = getCurrentNetworkEditorPanel();
        new PropagationOptionsDialog(ComponentUtilities.getOwner(networkPanel.getEditorPanel()), networkPanel.getEditorPanel(),
                                     networkPanel.getMainPanel().getInferenceToolBar())
                .setVisible(true);
        mainPanel.getMainPanelMenuAssistant().updatePropagateEvidenceButton();
    }

    /**
     * Shows the inference options dialog of the network of {@code networkPanel} when the network is temporal,
     * multicriteria or a discrete-event simulation network, and then makes the editor forget its optimal policies.
     */
    void setInferenceOptions(NetworkEditorPanel networkPanel) {
        InferenceOptionsDialog dialog = new InferenceOptionsDialog(networkPanel.getProbNet(),
                                                                   ComponentUtilities.getOwner(mainPanel), null);
        networkPanel.getEvidenceManager().forgetOptimalPolicies();
    }

    // ── Network expansion ─────────────────────────────────────────

    /**
     * Unless the user cancels the inference options dialog, opens in a new tab the influence diagram that expands
     * {@code probNet}, a Markov influence diagram, with the findings of {@code preResolutionEvidence} on its variables
     * as evidence. If the network of the selected tab comes from a file, the new tab is given, as its file, one in the
     * same folder named after that file; nothing is written.
     */
    void expandNetwork(ProbNet probNet, EvidenceCase preResolutionEvidence) throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException, ThereIsNoPotentialInNodeException {
        emptyPotentialChecker();
        NetworkEditorPanel networkPanelMID = getCurrentNetworkEditorPanel();
        InferenceOptionsDialog costEffectivenessDialog = new InferenceOptionsDialog(probNet,
                                                                                    ComponentUtilities.getOwner(mainPanel), null);
        costEffectivenessDialog.getMulticriteriaPanel().setEnabled(false);
        if (costEffectivenessDialog.getSelectedOption() == OkCancelDialog.ChosenOption.Cancel) {
            return;
        }
        
        String fileName = expandedFileName(probNet.getName(), nameSourceOf(networkPanelMID.source()));

        TemporalNetOperations.ExpandedNetwork expanded =
                TemporalNetOperations.expandNetwork(probNet, preResolutionEvidence, fileName);
        
        NetworkEditorPanel networkPanel = fileHandler.createNewFrame(expanded.probNet(), null);
        mainPanel.getMainPanelMenuAssistant()
                 .setOptionEnabled(ActionCommands.SAVE_OPEN_NETWORK.getCommandName(), false);
        
        if (networkPanelMID.source() instanceof NetworkEditorPanel.NetworkSource.SourceFile sourceFile) {
            networkPanel.setSource(new NetworkEditorPanel.NetworkSource.SourceFile(sourceFile.file()
                                                                                             .toPath()
                                                                                             .resolveSibling(fileName)
                                                                                             .toFile()));
        }
        networkPanel.getEditorPanel()
                    .getEvidenceManager()
                    .setEvidence(expanded.evidence(), new ArrayList<>());
        fileHandler.getNetworkEditorPanels().add(networkPanel);
    }

    /** @return the path the name of an expanded network is taken from: that of the file or of the address, or null */
    static String nameSourceOf(NetworkEditorPanel.NetworkSource source) {
        return switch (source) {
            case NetworkEditorPanel.NetworkSource.SourceFile sourceFile -> sourceFile.file().getAbsolutePath();
            case NetworkEditorPanel.NetworkSource.NoSource noSource -> null;
            case NetworkEditorPanel.NetworkSource.SourceURL sourceURL -> sourceURL.url().getPath();
        };
    }

    /**
     * @return the base name of {@code modelFile}, or {@code networkName} whole if the model has no file, followed by
     * the suffix of an expanded network and ".pgmx"
     */
    static String expandedFileName(String networkName, String modelFile) {
        String baseName = modelFile == null ? networkName : FilenameUtils.getBaseName(modelFile);
        return baseName + StringDatabase.getUniqueInstance().getString("CostEffectiveness.ExpandNetwork.FileName")
               + ".pgmx";
    }
    
    /**
     * @return the file {@code expandedFileName} in the folder of {@code modelFile}, or null if the model has no file
     */
    static String expandedFile(String modelFile, String expandedFileName) {
        return modelFile == null ? null : new File(new File(modelFile).getParent(), expandedFileName).getPath();
    }

    // ── Decision tree & optimal strategy ──────────────────────────

    /**
     * Opens in a new tab, and selects, the decision tree of the network of {@code networkPanel}. It shows the
     * inference options dialog first when the network is temporal or multicriteria, but goes on even if the user
     * cancels it.
     *
     * @throws NotEnoughMemoryException if the memory runs out while building the tree
     */
    void showDecisionTree(NetworkEditorPanel networkPanel) throws IncompatibleEvidenceException, NotEvaluableNetworkException, NonProjectablePotentialException, PotentialOperationException.DifferentSizesInPotentialsAndStates, NotEnoughMemoryException, ThereIsNoPotentialInNodeException {
        emptyPotentialChecker();
        try {
            InferenceOptionsDialog costEffectivenessDialog = new InferenceOptionsDialog(networkPanel.getProbNet(),
                                                                                        ComponentUtilities.getOwner(mainPanel), null);
            
            DecisionTreeEditor decisionTree = new DecisionTreeEditor(networkPanel);
            mainPanel.addCloseableTab("Decision tree for " + networkPanel.getProbNet().getName(), decisionTree);
            mainPanel.getMainPanelMenuAssistant().updateOptionsDecisionTree(decisionTree);
            mainPanel.getTabPanels().setSelectedComponent(decisionTree);
        } catch (OutOfMemoryError e) {
            throw new NotEnoughMemoryException(e);
        }
    }

    /**
     * Shows a dialog with the optimal strategy of the network of {@code networkPanel}, given its pre-resolution
     * evidence. For a decision analysis network with nothing to decide, tells the user so instead.
     */
    void showOptimalStrategy(NetworkEditorPanel networkPanel) throws IncompatibleEvidenceException, NonProjectablePotentialException, NotEvaluableNetworkException.NotApplicableNetwork, NotEvaluableNetworkException.UnsatisfiedConstraints, PotentialOperationException.DifferentSizesInPotentialsAndStates, ThereIsNoPotentialInNodeException {
        emptyPotentialChecker();
        if (networkPanel.getModified()) {
        }

        ProbNet probNet = networkPanel.getProbNet();

        if (networkPanel.getProbNet().getNetworkType().equals(DecisionAnalysisNetworkType.getUniqueInstance())) {
            DANEvaluation eval = new DANDecompositionIntoSymmetricDANsEvaluation(probNet, networkPanel.getEditorPanel()
                                                                                                      .getEvidenceManager()
                                                                                                      .getPreResolutionEvidence());
            StrategyTree strategyTree = eval.getOptimalStrategyTree();
            if (strategyTree == null) {
                StringDatabase stringDatabase = StringDatabase.getUniqueInstance();
                JOptionPane.showMessageDialog(ComponentUtilities.getOwner(mainPanel),
                                              stringDatabase.getString("Decision.ShowOptimalStrategy.NothingToDecide"),
                                              stringDatabase.getString("Decision.ShowOptimalStrategy.Title"),
                                              JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            strategyTree.pruneAndGraftNode("OD");
            OptimalStrategyDialog optimalStrategyDialog = new OptimalStrategyDialog(ComponentUtilities.getOwner(mainPanel),
                                                                                    probNet, strategyTree);
            optimalStrategyDialog.setVisible(true);
        } else {
            VEOptimalIntervention veOptimalStrategy = null;
            try {
                VEPropagation.refuseImpossibleFindings(probNet, networkPanel.getEditorPanel().getEvidenceManager()
                                                                            .getPreResolutionEvidence());
            } catch (ConstraintViolatedException e) {
                throw new UnrecoverableException(e);
            }
            try {
                veOptimalStrategy = new VEOptimalIntervention(probNet,
                                                              networkPanel.getEditorPanel()
                                                                          .getEvidenceManager()
                                                                          .getPreResolutionEvidence());
            } catch (NotEvaluableNetworkException.NotApplicableNetwork | IncompatibleEvidenceException |
                     ConstraintViolatedException e) {
                throw new UnrecoverableException(e);
            }

            try {
                OptimalStrategyDialog optimalStrategyDialog = new OptimalStrategyDialog(ComponentUtilities.getOwner(mainPanel),
                                                                                        probNet, veOptimalStrategy);
                optimalStrategyDialog.setVisible(true);
            } catch (NonProjectablePotentialException e) {
                throw new UnrecoverableException(e);
            }
        }
    }

    /**
     * Starts the cost-effectiveness analysis of the network of the selected tab: a simulation for a discrete-event
     * simulation network, and the analysis of the {@code costEffectiveness} module otherwise. {@code networkPanel} is
     * not used.
     */
    void showCostEffectivenessDeterministic(NetworkEditorPanel networkPanel) throws ThereIsNoPotentialInNodeException {
        emptyPotentialChecker();

        if (getCurrentNetworkEditorPanel().getProbNet().getNetworkType() instanceof DESNetworkType){
            monteCarloSimulation();
            return;
        }

        try {
            Method ceMethod = Class.forName("org.openmarkov.costEffectiveness.CostEffectivenessPlugin")
                    .getDeclaredMethod("onClick");
            ceMethod.setAccessible(true);
            ceMethod.invoke(null);
        } catch (ClassNotFoundException | IllegalAccessException | NoSuchMethodException ex) {
            throw new UnreachableException(ex);
        } catch (InvocationTargetException ex) {
            switch (ex.getCause()) {
                case RuntimeException exc -> throw exc;
                case Exception exc -> throw new UnrecoverableException(exc);
                case null, default -> throw new UnreachableException(ex);
            }
        }
    }

    // ── Helpers ───────────────────────────────────────────────────

    private NetworkEditorPanel getCurrentNetworkEditorPanel() {
        return mainPanel.getMainPanelMenuAssistant().getCurrentNetworkEditorPanel();
    }
    /**
     * Unless the user cancels the inference options dialog, runs in another thread the simulation of the network of the
     * selected tab, with a progress monitor.
     */
    protected void monteCarloSimulation() {
        boolean performInference = true;

        InferenceOptionsDialog dialog = new InferenceOptionsDialog(getCurrentNetworkEditorPanel().getProbNet(), SwingUtilities.getWindowAncestor(mainPanel), MulticriteriaOptions.Type.COST_EFFECTIVENESS);
        ProbNet probNet = getCurrentNetworkEditorPanel().getProbNet();
        if (dialog.getSelectedOption() == OkCancelDialog.ChosenOption.Cancel) {
            performInference = false;
        }

        if (performInference) {


            ProgressMonitor simulationProgressMonitor = new ProgressMonitor(SwingUtilities.getWindowAncestor(mainPanel), "Running simulation", null, 0, 0);
            
            simulationProgressMonitor.setMillisToDecideToPopup(100);
            simulationProgressMonitor.setMillisToPopup(100);
            
            new Thread(() -> {
                try {
                    new DESInference(probNet, simulationProgressMonitor);
                } catch (IOException | OpenMarkovException e) {
                    throw new UnrecoverableException(e);
                }
            }).start();
        }
    }

    /**
     * Throws {@link ThereIsNoPotentialInNodeException} for the first node of the network of the selected tab that is
     * not a decision and has no potential.
     */
    private void emptyPotentialChecker() throws ThereIsNoPotentialInNodeException {
        getCurrentNetworkEditorPanel().getProbNet().getNodes();
        for (Node node : getCurrentNetworkEditorPanel().getProbNet().getNodes()) {
            if (node.getPotential() == null && node.getNodeType() != NodeType.DECISION)
                throw new ThereIsNoPotentialInNodeException(node.getName());
        }
    }
}
