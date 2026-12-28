/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.window;

import org.openmarkov.core.exception.NotSupportedOperationException;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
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
import org.openmarkov.gui.graphic.VisualNode;
import org.openmarkov.gui.localize.MenuLocalizer;
import org.openmarkov.gui.menutoolbar.common.ActionCommands;
import org.openmarkov.gui.menutoolbar.common.MenuItemNames;
import org.openmarkov.gui.toolplugin.ToolPluginManager;
import org.openmarkov.gui.window.edition.ZoomManager;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel.RelationDialog;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VariableElimination;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * The rule of each command of the main window: whether the command is offered in a situation, and the text of the
 * options whose text depends on the situation. A command without a rule is always offered.
 *
 * @author Manuel Arias
 */
public final class CommandRules {

    private static final Map<ActionCommands, Predicate<WindowSituation>> RULES = new EnumMap<>(ActionCommands.class);

    static {
        // File
        // A network that has never been saved, such as a learned one, can be saved though nothing has changed in it
        rule(ActionCommands.SAVE_NETWORK, s -> s.hasNetwork() && (s.network().getModified()
                || s.network().source() instanceof NetworkEditorPanel.NetworkSource.NoSource));
        rule(List.of(ActionCommands.SAVE_OPEN_NETWORK, ActionCommands.SAVEAS_NETWORK, ActionCommands.LOAD_EVIDENCE,
                     ActionCommands.SAVE_EVIDENCE, ActionCommands.NETWORK_PROPERTIES), WindowSituation::hasNetwork);
        rule(ActionCommands.CLOSE_TAB, s -> s.editor() != null);

        // Edit
        rule(ActionCommands.UNDO, s -> s.inEdition() && s.probNet().getPNESupport().getCanUndo());
        rule(ActionCommands.REDO, s -> s.inEdition() && s.probNet().getPNESupport().getCanRedo());
        rule(ActionCommands.CLIPBOARD_CUT, s -> s.inEdition() && !s.selectedNodes().isEmpty());
        rule(ActionCommands.CLIPBOARD_COPY, s -> s.hasNetwork() && !s.selectedNodes().isEmpty());
        rule(ActionCommands.CLIPBOARD_PASTE, s -> s.inEdition() && s.network().hasPasteContents());
        rule(ActionCommands.OBJECT_REMOVAL,
             s -> s.inEdition() && !(s.selectedNodes().isEmpty() && s.selectedLinks().isEmpty()));
        rule(List.of(ActionCommands.SELECT_ALL, ActionCommands.AUTO_ARRANGE), WindowSituation::hasNetwork);

        // The edition tools
        rule(List.of(ActionCommands.OBJECT_SELECTION, ActionCommands.CHANCE_CREATION, ActionCommands.LINK_CREATION),
             WindowSituation::inEdition);
        rule(List.of(ActionCommands.DECISION_CREATION, ActionCommands.UTILITY_CREATION),
             s -> s.inEdition() && !s.probNet().hasConstraintOfClass(OnlyChanceNodes.class));
        rule(ActionCommands.EVENT_CREATION, s -> s.inEdition() && !s.probNet().hasConstraintOfClass(OnlyChanceNodes.class)
                                                 && !s.probNet().hasConstraintOfClass(NoEventNodes.class));

        // The selected node or link
        rule(ActionCommands.NODE_PROPERTIES, s -> s.onlyNode() != null);
        rule(ActionCommands.EDIT_POTENTIAL, s -> s.onlyNode() != null
                && RelationDialog.of(s.onlyNode().getNode(), s.workingMode()) == RelationDialog.RELATION);
        rule(ActionCommands.LINK_PROPERTIES,
             s -> s.inEdition() && s.selectedNodes().isEmpty() && s.selectedLinks().size() == 1);
        rule(ActionCommands.NEXT_SLICE_NODE, s -> s.onlyNode() != null && isTemporal(s.onlyNode())
                && !s.onlyNode().getNode().getProbNet()
                     .containsShiftedVariable(s.onlyNode().getNode().getVariable(), 1));
        rule(ActionCommands.LOG,
             s -> s.onlyNode() != null && isTemporal(s.onlyNode()) && !isNumericChance(s.onlyNode().getNode()));
        rule(ActionCommands.TEMPORAL_EVOLUTION_ACTION,
             s -> s.onlyNode() != null && isTemporal(s.onlyNode()) && !isNumericChance(s.onlyNode().getNode())
                     && VariableElimination.evaluatesTheTypeOf(s.probNet()));
        rule(ActionCommands.TEMPORAL_EVOLUTION_BY_CRITERION,
             s -> s.hasNetwork() && VariableElimination.evaluatesTheTypeOf(s.probNet()));
        rule(ActionCommands.DECISION_IMPOSE_POLICY,
             s -> s.inEdition() && isDecision(s.onlyNode()) && s.onlyNode().getNode().getPotentials().isEmpty());
        rule(List.of(ActionCommands.DECISION_EDIT_POLICY, ActionCommands.DECISION_REMOVE_POLICY),
             s -> s.inEdition() && isDecision(s.onlyNode()) && !s.onlyNode().getNode().getPotentials().isEmpty());
        rule(List.of(ActionCommands.DECISION_SHOW_EXPECTED_UTILITY, ActionCommands.DECISION_SHOW_OPTIMAL_POLICY),
             s -> s.inInference() && isDecision(s.onlyNode()) && s.onlyNode().getNode().getPotentials().isEmpty());
        rule(ActionCommands.EVENT_EDIT_TIME_TO_EVENT,
             s -> s.onlyNode() != null && s.onlyNode().getNode().getNodeType() == NodeType.EVENT);

        // Findings and the view of the nodes in inference mode
        rule(ActionCommands.NODE_ADD_FINDING, CommandRules::canAddFinding);
        rule(ActionCommands.NODE_REMOVE_FINDING, s -> s.hasNetwork() && s.selectedLinks().isEmpty()
                && !s.selectedNodes().isEmpty() && hasFindingOfTheMode(s.selectedNodes().getLast(), s));
        rule(ActionCommands.NODE_REMOVE_ALL_FINDINGS, s -> s.hasNetwork() && s.network().areThereFindingsInCase());
        rule(ActionCommands.NODE_EXPANSION, s -> s.inInference() && s.selectedLinks().isEmpty()
                && s.selectedNodes().stream().anyMatch(node -> !node.isExpanded()));
        rule(ActionCommands.NODE_CONTRACTION, s -> s.inInference() && s.selectedLinks().isEmpty()
                && s.selectedNodes().stream().anyMatch(VisualNode::isExpanded));

        // The working mode and the evidence cases
        rule(ActionCommands.CHANGE_WORKING_MODE, s -> s.hasNetwork() && hasInferenceMode(s.probNet()));
        rule(ActionCommands.CREATE_NEW_EVIDENCE_CASE, WindowSituation::inInference);
        rule(List.of(ActionCommands.GO_TO_FIRST_EVIDENCE_CASE, ActionCommands.GO_TO_PREVIOUS_EVIDENCE_CASE),
             s -> s.inInference() && s.network().getNumberOfCases() > 1 && s.network().getCurrentCase() > 0);
        rule(List.of(ActionCommands.GO_TO_NEXT_EVIDENCE_CASE, ActionCommands.GO_TO_LAST_EVIDENCE_CASE),
             s -> s.inInference() && s.network().getNumberOfCases() > 1
                     && s.network().getCurrentCase() < s.network().getNumberOfCases() - 1);
        rule(ActionCommands.CLEAR_OUT_ALL_EVIDENCE_CASES, s -> s.inInference()
                && (s.network().getNumberOfCases() > 1 || s.network().areThereFindingsInCase()));
        rule(ActionCommands.PROPAGATE_EVIDENCE, s -> s.inInference() && !s.network().isPropagationActive());

        // Analyses and options
        rule(ActionCommands.DECISION_TREE, s -> s.hasNetwork() && canShowDecisionTree(s.probNet()));
        rule(ActionCommands.DECISION_SHOW_OPTIMAL_STRATEGY, s -> s.hasNetwork() && canShowOptimalStrategy(s.probNet()));
        rule(ActionCommands.COST_EFFECTIVENESS_DETERMINISTIC, s -> s.inEdition()
                && (s.probNet().getNetworkType() instanceof DESNetworkType
                    || hasCostEffectiveness(s.probNet()) && aToolAnswers(ActionCommands.COST_EFFECTIVENESS_DETERMINISTIC)));
        rule(ActionCommands.COST_EFFECTIVENESS_SENSITIVITY, s -> s.inEdition() && hasCostEffectiveness(s.probNet()));
        rule(ActionCommands.SENSITIVITY_ANALYSIS, s -> s.hasNetwork()
                && aToolAnswers(ActionCommands.SENSITIVITY_ANALYSIS) && hasUncertainty(s.probNet()));
        rule(ActionCommands.PROPAGATION_OPTIONS, WindowSituation::hasNetwork);
        rule(ActionCommands.INFERENCE_OPTIONS, s -> s.hasNetwork()
                && (!s.probNet().hasConstraintOfClass(OnlyAtemporalVariables.class)
                    || !s.probNet().hasConstraintOfClass(OnlyChanceNodes.class) && hasSeveralCriteria(s.probNet())));

        // View
        rule(ActionCommands.ZOOM, s -> s.editor() != null);
        rule(ActionCommands.ZOOM_IN, s -> s.editor() != null && s.editor().getZoom() != ZoomManager.MAX_VALUE);
        rule(ActionCommands.ZOOM_OUT, s -> s.editor() != null && s.editor().getZoom() != ZoomManager.MIN_VALUE);
    }

    private CommandRules() {
    }

    private static void rule(ActionCommands command, Predicate<WindowSituation> isOffered) {
        if (RULES.put(command, isOffered) != null) {
            throw new IllegalStateException("Two rules for " + command);
        }
    }

    private static void rule(List<ActionCommands> commands, Predicate<WindowSituation> isOffered) {
        commands.forEach(command -> rule(command, isOffered));
    }

    /** The commands that have a rule. */
    public static Set<ActionCommands> commands() {
        return Collections.unmodifiableSet(RULES.keySet());
    }

    /** Whether {@code command} is offered in {@code situation}; always, if it has no rule. */
    public static boolean isOffered(ActionCommands command, WindowSituation situation) {
        Predicate<WindowSituation> rule = RULES.get(command);
        return rule == null || rule.test(situation);
    }

    /** The text of the option that opens the potential of the selected node. */
    public static String potentialText(WindowSituation situation) {
        VisualNode node = situation.onlyNode();
        return RelationDialog.menuText(node == null ? NodeType.CHANCE : node.getNode().getNodeType(),
                                       situation.workingMode());
    }

    /** The text of the option that adds a finding to the selected node, or changes the one it has. */
    public static String findingText(WindowSituation situation) {
        VisualNode node = situation.onlyNode();
        boolean change = node != null && hasFindingOfTheMode(node, situation);
        return StringDatabase.getUniqueInstance().getString(change ? "Inference.ChangeFinding" : "Inference.AddFinding");
    }

    /** The text of the option that switches between edition and inference mode. */
    public static String switchModeText(WindowSituation situation) {
        return MenuLocalizer.getLabel(situation.inInference() ? MenuItemNames.INFERENCE_SWITCH_TO_EDITION_MODE_MENUITEM
                                              : MenuItemNames.EDIT_SWITCH_TO_INFERENCE_MODE_MENUITEM);
    }

    /** Whether a network of the type of {@code probNet} can go into inference mode. */
    public static boolean hasInferenceMode(ProbNet probNet) {
        NetworkType type = probNet.getNetworkType();
        return type instanceof InfluenceDiagramType || type instanceof BayesianNetworkType
               || type instanceof DecisionAnalysisNetworkType || type instanceof MIDType;
    }

    /**
     * @return whether the optimal strategy of {@code probNet} can be asked for: it admits decisions and has one
     */
    public static boolean canShowOptimalStrategy(ProbNet probNet) {
        return !probNet.hasConstraintOfClass(OnlyChanceNodes.class) && !probNet.getNodes(NodeType.DECISION).isEmpty();
    }

    /**
     * @return whether the decision tree of {@code probNet} can be asked for: it admits decisions and is an
     * influence diagram or a decision analysis network
     */
    public static boolean canShowDecisionTree(ProbNet probNet) {
        return !probNet.hasConstraintOfClass(OnlyChanceNodes.class)
               && (probNet.getNetworkType() instanceof InfluenceDiagramType
                   || probNet.getNetworkType() instanceof DecisionAnalysisNetworkType);
    }

    private static boolean aToolAnswers(ActionCommands command) {
        return ToolPluginManager.getInstance().toolFor(command).isPresent();
    }

    private static boolean hasSeveralCriteria(ProbNet probNet) {
        return probNet.getDecisionCriteria() != null && probNet.getDecisionCriteria().size() > 1;
    }

    /** Whether {@code probNet} is of a type with decisions and has more than one criterion. */
    private static boolean hasCostEffectiveness(ProbNet probNet) {
        NetworkType type = probNet.getNetworkType();
        return (type instanceof MIDType || type instanceof InfluenceDiagramType
                || type instanceof DecisionAnalysisNetworkType) && hasSeveralCriteria(probNet);
    }

    /** Whether some potential of {@code probNet} is uncertain. */
    private static boolean hasUncertainty(ProbNet probNet) {
        for (Node node : probNet.getNodes()) {
            for (Potential potential : node.getPotentials()) {
                try {
                    // A potential that copies an earlier cycle is uncertain if the one it copies is
                    Potential original = potential instanceof SameAsPrevious sameAsPrevious
                            ? sameAsPrevious.getOriginalPotential(probNet) : potential;
                    if (original != null && original.isUncertain()) {
                        return true;
                    }
                } catch (NotSupportedOperationException e) {
                    throw new UnreachableException(e);
                }
            }
        }
        return false;
    }

    private static boolean isTemporal(VisualNode node) {
        return node.getNode().getVariable().isTemporal();
    }

    private static boolean isNumericChance(Node node) {
        return node.getNodeType() == NodeType.CHANCE
               && node.getVariable().getVariableType() != VariableType.FINITE_STATES;
    }

    private static boolean isDecision(VisualNode node) {
        return node != null && node.getNode().getNodeType() == NodeType.DECISION;
    }

    /** Whether {@code node} has a finding of the kind of the working mode: before resolution in edition, after it in inference. */
    private static boolean hasFindingOfTheMode(VisualNode node, WindowSituation situation) {
        return situation.workingMode() == NetworkEditorPanel.WorkingMode.EDITION ? node.isPreResolutionFinding()
                : node.isPostResolutionFinding();
    }

    private static boolean canAddFinding(WindowSituation situation) {
        VisualNode visualNode = situation.onlyNode();
        if (visualNode == null) {
            return false;
        }
        Node node = visualNode.getNode();
        if (node.getNodeType() == NodeType.UTILITY) {
            return false;
        }
        // A temporal node that depends on itself in an earlier slice takes no finding
        if (node.getVariable().isTemporal() && node.getParents().stream().anyMatch(
                parent -> parent.getVariable().getBaseName().equals(node.getVariable().getBaseName()))) {
            return false;
        }
        return !visualNode.hasAnyFinding() || situation.inEdition() || visualNode.isPostResolutionFinding();
    }
}
