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
import org.openmarkov.gui.toolplugin.ToolPluginManager;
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
     * @throws ConstraintViolatedException       if the network breaks a constraint of its type
     * @throws ThereIsNoPotentialInNodeException if a node that is not a decision has no potential
     */
    void toggleWorkingMode(NetworkEditorPanel networkPanel) throws NotEvaluableNetworkException, NonProjectablePotentialException, NotEnoughMemoryException, IncompatibleEvidenceException, ConstraintViolatedException, CannotNormalizePotentialException, ThereIsNoPotentialInNodeException {
        if (networkPanel.getWorkingMode() == NetworkEditorPanel.WorkingMode.EDITION) {
            // A network that breaks the constraints of its type is not evaluated (error 37 of the pending list): the
            // message says which
            networkPanel.getProbNet().checkConstraints();
        }
        emptyPotentialChecker(networkPanel.getProbNet());
        NetworkEditorPanel.WorkingMode currentWorkingMode = networkPanel.getWorkingMode();
        NetworkEditorPanel.WorkingMode newWorkingMode = switch (currentWorkingMode) {
            case EDITION -> NetworkEditorPanel.WorkingMode.INFERENCE;
            case INFERENCE -> NetworkEditorPanel.WorkingMode.EDITION;
        };
        setWorkingMode(networkPanel, currentWorkingMode, newWorkingMode);
    }
    
    /**
     * Puts {@code networkPanel} in {@code newWorkingMode} and updates the toolbars and menus. When
     * going from edition to inference mode with a temporal or multicriteria network, first shows the inference options
     * dialog; if the user cancels it, the editor stays in edition mode. In inference mode, the probabilities and
     * utilities of the nodes are computed.
     */
    void setWorkingMode(NetworkEditorPanel networkPanel, NetworkEditorPanel.WorkingMode currentWorkingMode, NetworkEditorPanel.WorkingMode newWorkingMode) throws NotEvaluableNetworkException, NonProjectablePotentialException, NotEnoughMemoryException, IncompatibleEvidenceException, ConstraintViolatedException, CannotNormalizePotentialException, ThereIsNoPotentialInNodeException {
        boolean performInference = true;
        boolean isTemporal;
        boolean isMulticriteria = false;
        
        ProbNet probNet = networkPanel.getProbNet();
        
        isTemporal = !probNet.hasConstraintOfClass(OnlyAtemporalVariables.class);
        if (probNet.getDecisionCriteria() != null && probNet.getDecisionCriteria().size() > 1) {
            isMulticriteria = true;
        }
        boolean requiredInferenceOptions = isTemporal || isMulticriteria;
        
        if (currentWorkingMode == NetworkEditorPanel.WorkingMode.EDITION
                && newWorkingMode == NetworkEditorPanel.WorkingMode.INFERENCE && requiredInferenceOptions) {
            InferenceOptionsDialog dialog = new InferenceOptionsDialog(probNet, ComponentUtilities.getOwner(mainPanel), MulticriteriaOptions.Type.UNICRITERION);
            dialog.showIfNeccesary();
            if (dialog.getSelectedOption() == OkCancelDialog.ChosenOption.Cancel) {
                newWorkingMode = NetworkEditorPanel.WorkingMode.EDITION;
                performInference = false;
            }
        }
        
        networkPanel.setWorkingMode(newWorkingMode);
        networkPanel.setSelectedAllObjects(false);
        mainPanel.getMainPanelMenuAssistant().refresh();
        
        try {
            if (performInference) {
                switch (newWorkingMode) {
                    case EDITION -> {
                    }
                    case INFERENCE -> {
                        networkPanel.updateIndividualProbabilitiesAndUtilities();
                        mainPanel.getInferenceToolBar()
                                 .setCurrentEvidenceCaseName(networkPanel.getCurrentCase());
                    }
                }
            }
        } finally {
            networkPanel.updateNodesExpansionState(newWorkingMode);
        }
        mainPanel.getMainPanelMenuAssistant().refresh();
        SwingUtilities.invokeLater(MainGUI.INSTANCE::revalidate);
    }
    
    void setNewExpansionThreshold(NetworkEditorPanel networkPanel, Double newValue) {
        networkPanel.setExpansionThreshold(newValue);
        networkPanel.setSelectedAllNodes(false);
        networkPanel.updateNodesExpansionState(NetworkEditorPanel.WorkingMode.INFERENCE);
        mainPanel.getMainPanelMenuAssistant().refresh();
    }
    
    // ── Propagation & inference options ───────────────────────────
    
    void setPropagationOptions(NetworkEditorPanel networkPanel) {
        new PropagationOptionsDialog(ComponentUtilities.getOwner(networkPanel.getEditorPanel()), networkPanel.getEditorPanel(),
                                     networkPanel.getMainPanel().getInferenceToolBar())
                .setVisible(true);
        mainPanel.getMainPanelMenuAssistant().refresh();
    }
    
    /**
     * Shows the inference options dialog of the network of {@code networkPanel} when the network is temporal,
     * multicriteria or a discrete-event simulation network, and then makes the editor forget its optimal policies.
     */
    void setInferenceOptions(NetworkEditorPanel networkPanel) {
        new InferenceOptionsDialog(networkPanel.getProbNet(), ComponentUtilities.getOwner(mainPanel), null).showIfNeccesary();
        networkPanel.getEvidenceManager().forgetOptimalPolicies();
    }
    
    // ── Network expansion ─────────────────────────────────────────
    
    /**
     * Unless the user cancels the inference options dialog, opens in a new tab the influence diagram that expands the
     * network of {@code networkPanelMID}, a Markov influence diagram, with its pre-resolution findings as evidence. If
     * the network comes from a file, the new tab is given, as its file, one in the same folder named after that file;
     * nothing is written.
     */
    void expandNetwork(NetworkEditorPanel networkPanelMID) throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException, ThereIsNoPotentialInNodeException {
        ProbNet probNet = networkPanelMID.getProbNet();
        EvidenceCase preResolutionEvidence = networkPanelMID.getEditorPanel().getEvidenceManager()
                                                            .getPreResolutionEvidence();
        emptyPotentialChecker(probNet);
        InferenceOptionsDialog costEffectivenessDialog = new InferenceOptionsDialog(probNet,
                                                                                    ComponentUtilities.getOwner(mainPanel), null);
        costEffectivenessDialog.showIfNeccesary();
        costEffectivenessDialog.getMulticriteriaPanel().setEnabled(false);
        if (costEffectivenessDialog.getSelectedOption() == OkCancelDialog.ChosenOption.Cancel) {
            return;
        }
        
        String fileName = expandedFileName(probNet.getName(), nameSourceOf(networkPanelMID.source()));
        
        TemporalNetOperations.ExpandedNetwork expanded =
                TemporalNetOperations.expandNetwork(probNet, preResolutionEvidence, fileName);
        
        NetworkEditorPanel networkPanel = fileHandler.createNewFrame(expanded.probNet(), null);
        
        if (networkPanelMID.source() instanceof NetworkEditorPanel.NetworkSource.SourceFile sourceFile) {
            networkPanel.setSource(new NetworkEditorPanel.NetworkSource.SourceFile(sourceFile.file()
                                                                                             .toPath()
                                                                                             .resolveSibling(fileName)
                                                                                             .toFile()));
        }
        networkPanel.getEditorPanel()
                    .getEvidenceManager()
                    .setEvidence(expanded.evidence(), new ArrayList<>());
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
     * inference options dialog first when the network is temporal or multicriteria, and does nothing if the user
     * cancels it.
     *
     * @throws ConstraintViolatedException if the network breaks a constraint of its type
     * @throws NotEnoughMemoryException    if the memory runs out while building the tree
     */
    void showDecisionTree(NetworkEditorPanel networkPanel) throws IncompatibleEvidenceException, NotEvaluableNetworkException, NonProjectablePotentialException, PotentialOperationException.DifferentSizesInPotentialsAndStates, NotEnoughMemoryException, ThereIsNoPotentialInNodeException, ConstraintViolatedException {
        networkPanel.getProbNet().checkConstraints();
        emptyPotentialChecker(networkPanel.getProbNet());
        try {
            InferenceOptionsDialog costEffectivenessDialog = new InferenceOptionsDialog(networkPanel.getProbNet(),
                                                                                        ComponentUtilities.getOwner(mainPanel), null);
            costEffectivenessDialog.showIfNeccesary();
            if (costEffectivenessDialog.getSelectedOption() == OkCancelDialog.ChosenOption.Cancel) {
                return;
            }
            DecisionTreeEditor decisionTree = new DecisionTreeEditor(networkPanel);
            mainPanel.addCloseableTab("Decision tree for " + networkPanel.getProbNet().getName(), decisionTree);
            mainPanel.getTabPanels().setSelectedComponent(decisionTree);
            mainPanel.getMainPanelMenuAssistant().refresh();
        } catch (OutOfMemoryError e) {
            throw new NotEnoughMemoryException(e);
        }
    }
    
    /**
     * Shows a dialog with the optimal strategy of the network of {@code networkPanel}, given its pre-resolution
     * evidence. For a decision analysis network with nothing to decide, tells the user so instead.
     *
     * @throws ConstraintViolatedException if the network breaks a constraint of its type
     */
    void showOptimalStrategy(NetworkEditorPanel networkPanel) throws IncompatibleEvidenceException, NonProjectablePotentialException, NotEvaluableNetworkException.NotApplicableNetwork, NotEvaluableNetworkException.UnsatisfiedConstraints, PotentialOperationException.DifferentSizesInPotentialsAndStates, ThereIsNoPotentialInNodeException, ConstraintViolatedException {
        networkPanel.getProbNet().checkConstraints();
        emptyPotentialChecker(networkPanel.getProbNet());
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
     * Starts the cost-effectiveness analysis of the network of {@code networkPanel}: a simulation for a discrete-event
     * simulation network, and otherwise the tool that answers the command of the cost-effectiveness button, which
     * works on the network of the selected tab.
     *
     * @throws ConstraintViolatedException if the network, not being of events, breaks a constraint of its type
     */
    void showCostEffectivenessDeterministic(NetworkEditorPanel networkPanel) throws Exception {
        emptyPotentialChecker(networkPanel.getProbNet());
        
        if (networkPanel.getProbNet().getNetworkType() instanceof DESNetworkType) {
            monteCarloSimulation(networkPanel);
            return;
        }
        
        networkPanel.getProbNet().checkConstraints();
        ToolPluginManager.getInstance().toolFor(ActionCommands.COST_EFFECTIVENESS_DETERMINISTIC).orElseThrow()
                         .run(this.mainPanel.toolContext(networkPanel));
    }
    
    // ── Helpers ───────────────────────────────────────────────────
    
    /**
     * Unless the user cancels the inference options dialog, runs in another thread the simulation of the network of
     * {@code networkPanel}, with a progress monitor.
     */
    protected void monteCarloSimulation(NetworkEditorPanel networkPanel) {
        boolean performInference = true;
        
        InferenceOptionsDialog dialog = new InferenceOptionsDialog(networkPanel.getProbNet(), SwingUtilities.getWindowAncestor(mainPanel), MulticriteriaOptions.Type.COST_EFFECTIVENESS);
        dialog.showIfNeccesary();
        if (dialog.getSelectedOption() == OkCancelDialog.ChosenOption.Cancel) {
            performInference = false;
        }
        
        if (performInference) {
            
            
            ProgressMonitor simulationProgressMonitor = new ProgressMonitor(SwingUtilities.getWindowAncestor(mainPanel), "Running simulation", null, 0, 0);
            
            simulationProgressMonitor.setMillisToDecideToPopup(100);
            simulationProgressMonitor.setMillisToPopup(100);
            ProbNet probNet = networkPanel.getProbNet();
            new Thread(() -> {
                try {
                    new DESInference(probNet, simulationProgressMonitor);
                } catch (OpenMarkovException e) {
                    throw new UnrecoverableException(e);
                } finally {
                    simulationProgressMonitor.close();
                }
            }).start();
        }
    }
    
    /**
     * Throws {@link ThereIsNoPotentialInNodeException} for the first node of {@code probNet} that is
     * not a decision and has no potential.
     */
    private static void emptyPotentialChecker(ProbNet probNet) throws ThereIsNoPotentialInNodeException {
        for (Node node : probNet.getNodes()) {
            if (node.getPotential() == null && node.getNodeType() != NodeType.DECISION)
                throw new ThereIsNoPotentialInNodeException(node.getName());
        }
    }
}
