package org.openmarkov.costEffectiveness;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.PotentialOperationException;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.core.inference.MulticriteriaOptions;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.network.CEP;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.core.model.network.type.NetworkType;
import org.openmarkov.gui.componentBuilder.JMenuItemBuilder;
import org.openmarkov.gui.dialog.common.OkCancelDialog;
import org.openmarkov.gui.dialog.costeffectiveness.CEPDialog;
import org.openmarkov.gui.dialog.inference.common.InferenceOptionsDialog;
import org.openmarkov.gui.dialog.inference.common.ScopeSelectorPanel;
import org.openmarkov.gui.menutoolbar.common.ActionCommands;
import org.openmarkov.gui.toolplugin.ToolContext;
import org.openmarkov.gui.toolplugin.CommandTool;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.MainPanel;
import org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.ceanalysis.DANDecompositionIntoSymmetricDANsCEA;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VECEAnalysis;

import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JMenuItem;

/**
 * Tool plugin that registers the cost-effectiveness analysis option in the Tools menu.
 * Supports Influence Diagrams, Multi-criteria IDs, and Decision Analysis Networks.
 */
public final class CostEffectivenessPlugin implements CommandTool {

    @Override public @NotNull ToolPluginGroup pluginGroup() {
        return ToolPluginGroup.ANALYSIS;
    }

    @Override public int priorityInGroup() {
        return 0;
    }

    /**
     * The item sends the command of the button «Cost-effectiveness analysis» of the toolbar, so it does what the button
     * does, which with a network of events is the simulation, and is enabled when the button is.
     */
    @Override public JMenuItem toMenuItem(ToolContext context) {
        return new JMenuItemBuilder(StringDatabase.getUniqueInstance().getString("Tools.CostEffectiveness"))
                .withActionCommand(command().getCommandName())
                .build();
    }
    
    @Override public ActionCommands command() {
        return ActionCommands.COST_EFFECTIVENESS_DETERMINISTIC;
    }
    
    /**
     * What the button does with a network that is not of events. It runs the cost-effectiveness
     * analysis of the network of the selected tab with its pre-resolution evidence, after asking for the inference
     * options and the scope, and shows the results for the chosen decision or for the whole network. Nothing is shown
     * if the user cancels either dialog.
     *
     * @throws IncompatibleEvidenceException if the evidence is impossible
     */
    @Override public void run(ToolContext context) throws NonProjectablePotentialException, IncompatibleEvidenceException, NotEvaluableNetworkException.NotApplicableNetwork, NotEvaluableNetworkException.UnsatisfiedConstraints, ConstraintViolatedException, PotentialOperationException.DifferentSizesInPotentialsAndStates {
        JFrame parent = MainGUI.INSTANCE.mainPanel.getMainFrame();
        ProbNet probNet = MainPanel.getCurrentProbNet();
        EvidenceCase preResolutionEvidence = MainGUI.INSTANCE.mainPanel
                                                      .getMainPanelMenuAssistant()
                                                      .getCurrentNetworkEditorPanel()
                                                      .getEditorPanel()
                .getEvidenceManager()
                                                      .getPreResolutionEvidence();
        InferenceOptionsDialog inferenceOptionsDialog =
                new InferenceOptionsDialog(probNet, parent, MulticriteriaOptions.Type.COST_EFFECTIVENESS);
        if (inferenceOptionsDialog.getSelectedOption() != OkCancelDialog.ChosenOption.Ok) {
            return;
        }
        CostEffectivenessDialog costEffectivenessDialog = new CostEffectivenessDialog(parent, probNet, preResolutionEvidence);
        if ((costEffectivenessDialog.requestData() != OkCancelDialog.ChosenOption.Ok)) {
            return;
        }
        ScopeSelectorPanel scopeSelectorPanel = costEffectivenessDialog.getScopeSelectorPanel();
        JDialog dialog = switch (scopeSelectorPanel.getScopeType()) {
            case DECISION -> {
                EvidenceCase newPreResolutionEvidence = new EvidenceCase(preResolutionEvidence);
                for (Finding finding : scopeSelectorPanel.getSelectedFindings()) {
                    newPreResolutionEvidence.addFinding(finding);
                }
                yield new CEDecisionResults(parent, probNet, newPreResolutionEvidence,
                                            scopeSelectorPanel.getDecisionSelected());
            }
            case GLOBAL -> {
                CEP cep = switch (probNet.getNetworkType()) {
                    case NetworkType networkType when networkType instanceof InfluenceDiagramType || networkType instanceof MIDType -> {
                        try {
                            VECEAnalysis veGlobalCEA = new VECEAnalysis(probNet);
                            veGlobalCEA.setPreResolutionEvidence(preResolutionEvidence);
                            yield (CEP) veGlobalCEA.getUtility().elementTable.get(0);
                        } catch (IncompatibleEvidenceException e) {
                            throw new UnreachableException(e);
                        }
                    }
                    case null, default -> {
                        DANDecompositionIntoSymmetricDANsCEA decompositionAlgorithmArticleCEA = new DANDecompositionIntoSymmetricDANsCEA(
                                probNet, preResolutionEvidence);
                        yield (CEP) decompositionAlgorithmArticleCEA.getUtility().elementTable.get(0);
                    }
                };
                if (cep.isZero()) {
                    throw new IncompatibleEvidenceException.EvidenceIsImpossible();
                }
                yield new CEPDialog(parent, cep, probNet);
            }
        };
        dialog.setVisible(true);
    }
}
