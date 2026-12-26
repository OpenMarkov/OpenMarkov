/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.window.edition.networkEditorPanel;


import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.PNEditListener;
import org.openmarkov.core.action.base.PNESupport;
import org.openmarkov.core.action.core.AbsorbNodeEdit;
import org.openmarkov.core.action.core.AbsorbParentsEdit;
import org.openmarkov.core.action.core.RemovePolicyEdit;
import org.openmarkov.core.exception.CannotNormalizePotentialException;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.ThereIsNoPotentialInNodeException;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.exception.WriterException;
import org.openmarkov.core.inference.InferenceProgress;
import org.openmarkov.core.inference.tasks.OptimalPolicies;
import org.openmarkov.core.io.ProbNetReader;
import org.openmarkov.core.io.ProbNetWriter;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.Point2D;
import org.openmarkov.core.model.network.PolicyType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.gui.action.AutoArrangeEdit;
import org.openmarkov.gui.action.PasteEdit;
import org.openmarkov.gui.configuration.GUIColors;
import org.openmarkov.gui.dialog.common.LongTask;
import org.openmarkov.gui.dialog.common.OkCancelDialog;
import org.openmarkov.gui.dialog.inference.temporalevolution.TemporalEvolutionDialog;
import org.openmarkov.gui.dialog.io.Redirections;
import org.openmarkov.gui.dialog.network.NetworkPropertiesDialog;
import org.openmarkov.gui.dialog.node.ImposePolicyDialog;
import org.openmarkov.gui.dialog.node.NodePropertiesDialog;
import org.openmarkov.gui.dialog.node.NodeTypeInfo;
import org.openmarkov.gui.dialog.node.PotentialEditDialog;
import org.openmarkov.gui.exception.NoSelectedNodeException;
import org.openmarkov.gui.exception.NotEnoughMemoryException;
import org.openmarkov.gui.exception.PreResolutionNodeInInferenceException;
import org.openmarkov.gui.graphic.FSVariableBox;
import org.openmarkov.gui.graphic.InnerBox;
import org.openmarkov.gui.graphic.NumericVariableBox;
import org.openmarkov.gui.graphic.VisualLink;
import org.openmarkov.gui.graphic.VisualNetwork;
import org.openmarkov.gui.graphic.VisualNode;
import org.openmarkov.gui.graphic.VisualState;
import org.openmarkov.gui.layout.bayesian.StressLayout;
import org.openmarkov.gui.loader.element.CursorLoader;
import org.openmarkov.gui.menutoolbar.common.ActionCommands;
import org.openmarkov.gui.menutoolbar.menu.ContextualMenuFactory;
import org.openmarkov.gui.util.GUIUtils;
import org.openmarkov.gui.window.EditorPanel;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.MainPanel;
import org.openmarkov.gui.window.MainPanelMenuAssistant;
import org.openmarkov.gui.window.decisiontree.DecisionTreeEditor;
import org.openmarkov.gui.window.edition.EditorPanelClipboardAssistant;
import org.openmarkov.gui.window.edition.ZoomManager;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEEvaluation;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEExpectedUtilityDecision;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEPropagation;
import org.openmarkov.java.initialization.Lazy;
import org.openmarkov.java.io.InputStreamUtils;
import org.openmarkov.java.swing.ComponentUtilities;
import org.openmarkov.java.swing.PointUtils;

import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.JScrollPane;
import javax.swing.JToolTip;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.ToolTipManager;
import javax.swing.event.AncestorEvent;
import javax.swing.event.AncestorListener;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.MouseEvent;
import java.awt.geom.Rectangle2D;
import java.io.File;
import java.io.IOException;
import java.io.Serial;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Panel that draws a network and lets the user edit it: its nodes and links, their
 * properties, relations and policies, the zoom, the clipboard and the automatic
 * layout. In inference mode it shows the findings of the evidence cases and the
 * results of their propagation in the nodes. Its mouse and keyboard input is
 * handled by {@link EditorCommandHandlerGenerator}.
 *
 * @author jmendoza
 * @author jlgozalo
 * @version 1.3
 */
public final class NetworkEditorPanel extends EditorPanel implements PNEditListener {
    /**
     * Static field for serializable class.
     */
    @Serial
    private static final long serialVersionUID = 2789011585460326400L;
    /**
     * Maximum width of the panel.
     */
    private static final double MAX_WIDTH = Toolkit.getDefaultToolkit().getScreenSize().getWidth() * 20;
    /**
     * Maximum height of the panel.
     */
    private static final double MAX_HEIGHT = Toolkit.getDefaultToolkit().getScreenSize().getHeight() * 20;
    /**
     * Constant that indicates the value of the Expansion Threshold by default.
     */
    // This should be in a future a configuration option that should be read on
    // start
    private static final int DEFAULT_THRESHOLD_VALUE = 5;
    
    
    private final EditorCommandHandlerGenerator editorInputHandler;
    private final EvidenceManager evidenceManager;
    private final InferencePresenter inferencePresenter;
    private final PNEditEventHandler editEventHandler;

    /** Whether another thread is changing the network, which then must not be painted. */
    private boolean networkIsChanging;

    private @NotNull BaseTool baseTool = BaseTool.SELECTION;

    /**
     * Tool chosen in the edition toolbar: selecting and moving elements, drawing links, or creating nodes.
     */
    public enum BaseTool {
        SELECTION, LINK, NODE,
    }

    /**
     * Object to convert coordinates of the screen to the panel and vice versa.
     */
    private final ZoomManager zoomManager;
    /**
     * Visual representation of the network
     */
    private final VisualNetwork visualNetwork;
    /**
     * Width, without zoom, of the area that holds the network, up to {@link #MAX_WIDTH}.
     */
    private double currentWidth = Toolkit.getDefaultToolkit().getScreenSize().getWidth() * 20;
    /**
     * Height, without zoom, of the area that holds the network, up to {@link #MAX_HEIGHT}.
     */
    private double currentHeight = Toolkit.getDefaultToolkit().getScreenSize().getHeight() * 20;

    /**
     * This variable indicates which is the expansion threshold of the network
     */
    private double currentExpansionThreshold = NetworkEditorPanel.DEFAULT_THRESHOLD_VALUE;

    /**
     * This variable indicates if the propagation mode is automatic or manual.
     */
    private boolean automaticPropagation;
    /**
     * This variable indicates if propagation should be done right now (if being
     * in Inference Mode).
     */
    private boolean propagationActive;
    /**
     * Object that assists this panel in the operations with the clipboard.
     */
    private static final EditorPanelClipboardAssistant CLIPBOARD_ASSISTANT = new EditorPanelClipboardAssistant();

    private NodeType preferredNodeToCreate = NodeType.CHANCE;

    public void setPreferredNodeToCreate(NodeType preferredNodeToCreate) {
        this.preferredNodeToCreate = preferredNodeToCreate;
    }

    /** Returns the type of the nodes that the node tool creates. */
    public NodeType getPreferredNodeToCreate() {
        return this.preferredNodeToCreate;
    }

    private static final Lazy<JDialog> HELP_DIALOG = GUIUtils
            .generateHelpDialog("Help - Use of the Network editor",
                                InputStreamUtils.read(Objects.requireNonNull(NetworkEditorPanel.class.getResourceAsStream("/html/help/network_help.html"))));

    /**
     * Creates the panel for {@code probNet}, in edition mode and with automatic
     * propagation, with a zoom that fits the network in the tab area, and listens
     * to the edits of the network.
     *
     * @param probNet   network that will be edited.
     * @param mainPanel application main panel.
     */
    public NetworkEditorPanel(ProbNet probNet, MainPanel mainPanel) {
        this.mainPanel = mainPanel;
        this.onModificationListener = new ArrayList<>();
        probNet.getPNESupport().addListener(this);
        this.zoomManager = new ZoomManager();
        this.visualNetwork = new VisualNetwork(probNet, this);
        this.evidenceManager = new EvidenceManager(this);
        this.editEventHandler = new PNEditEventHandler(this);
        probNet.getPNESupport().addListener(this.editEventHandler);
        this.automaticPropagation = true;
        this.propagationActive = true;
        this.editorInputHandler = new EditorCommandHandlerGenerator(this);
        this.editorInputHandler.applyListeners();
        
        this.setZoomToFitNetwork();
        this.inferencePresenter = new InferencePresenter(this);
        this.setLayout(new BorderLayout());
        this.scrollPanel.setViewportView(this);
        this.scrollPanel.getVerticalScrollBar().setUnitIncrement(25);
        decisionTreeEditors = new ArrayList<>();
        GUIUtils.addHelp(this, NetworkEditorPanel.HELP_DIALOG);
    }


    @Override
    public void updateUI() {
        super.updateUI();
        this.setBackground(GUIColors.Network.BACKGROUND.getColor());
    }

    /**
     * Returns the width, without zoom, of the area from the left edge of the panel to the right edge of the
     * right-most node, as computed by the last {@link #adjustPanelDimension()}.
     */
    public double getCurrentWidth() {
        return this.currentWidth;
    }

    /**
     * Returns the height, without zoom, of the area from the top edge of the panel to the bottom edge of the
     * lowest node, as computed by the last {@link #adjustPanelDimension()}.
     */
    public double getCurrentHeight() {
        return this.currentHeight;
    }

    @Override
    protected void doPaint(Graphics2D graphics2D) {
        if (this.networkIsChanging) {
            return;
        }
        graphics2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics2D.scale(this.zoomManager.getZoom(), this.zoomManager.getZoom());
        for (VisualLink visualLink : this.visualNetwork.getVisualLinks()) {
            visualLink.paint(graphics2D);
        }
        this.visualNetwork.reorderVisualNodes();
        for (int i = (this.visualNetwork.getAllNodes().size() - 1); i >= 0; i--) {
            if (this.visualNetwork.getAllNodes().get(i).isVisible()) {
                this.visualNetwork.getAllNodes().get(i).paint(graphics2D);
            }
        }
        this.visualNetwork.getNewLinksArrows().forEach(arrow -> arrow.paint(graphics2D));
        if (this.visualNetwork.getSelection() != null) {
            this.visualNetwork.getSelection().paint(graphics2D);
        }
    }

    /**
     * Reader used to read this network.
     */
    private ProbNetReader reader;

    /**
     * Writer used to save this network
     */
    private ProbNetWriter writer;

    public ProbNetReader getReader() {
        return this.reader;
    }

    public void setReader(@Nullable ProbNetReader reader) {
        this.reader = reader;
    }

    public ProbNetWriter getWriter() {
        return this.writer;
    }

    public void setWriter(@Nullable ProbNetWriter writer) {
        this.writer = writer;
    }

    /**
     * Chooses the tool named by an action command: link creation, object selection
     * or node creation. Other commands are ignored.
     *
     * @param baseToolCommand name of the action command.
     */
    public void setBaseTool(String baseToolCommand) {
        ActionCommands command = ActionCommands.of(baseToolCommand);
        BaseTool tool = switch (command) {
            case LINK_CREATION -> BaseTool.LINK;
            case OBJECT_SELECTION -> BaseTool.SELECTION;
            case SET_NODE_MODE_CREATION -> BaseTool.NODE;
            case null -> null;
            default -> null;
        };
        if (tool != null) {
            setBaseTool(tool);
        }
    }

    /** Chooses the tool, updates the edition toolbar and sets the cursor of the tool. */
    public void setBaseTool(@NotNull BaseTool tool) {
        this.baseTool = tool;
        mainPanel.getEditionToolBar().updateFor(this);
        this.setCursor(switch (tool) {
            case SELECTION -> null;
            case LINK -> CursorLoader.CURSOR_LINK.get();
            case NODE -> NodeTypeInfo.of(this.preferredNodeToCreate).cursor.get();
        });
        this.repaint();
    }

    public @NotNull BaseTool getBaseTool() {
        return this.baseTool;
    }

    /**
     * Selects all nodes and links.
     */
    public void selectAllObjects() {
        this.visualNetwork.setSelectedAllObjects(true);
        this.repaint();
    }

    /**
     * Re-positions every node of the current network using stress-
     * majorization with a directional bias that keeps parents above
     * children (geared towards Bayesian DAGs). Wrapped in a single
     * undoable edit so Ctrl+Z restores the previous layout.
     */
    public void autoArrangeNodes() {
        ProbNet probNet = this.visualNetwork.getProbNet();
        if (probNet == null || probNet.getNodes().isEmpty()) return;
        var positions = new StressLayout().compute(probNet);
        if (positions.isEmpty()) return;
        var minX = positions.values().stream().mapToDouble(Point2D.Double::getX).min().getAsDouble();
        var minY = positions.values().stream().mapToDouble(Point2D.Double::getY).min().getAsDouble();
        if (minX < 0) {
            positions.values().forEach(position -> position.setX(position.getX() - minX));
        }
        if (minY < 0) {
            positions.values().forEach(position -> position.setY(position.getY() - minY));
        }
        try {
            new AutoArrangeEdit(probNet, positions).executeEdit();
        } catch (DoEditException e) {
            throw new UnreachableException(e);
        }
    }

    /**
     * Return the height of the panel after applying the zoomManager.
     *
     * @return height of the panel after applying the zoomManager.
     */
    private double getNewHeight() {
        return this.zoomManager.panelToScreen(this.currentHeight);
    }

    /**
     * Return the width of the panel after applying the zoomManager.
     *
     * @return width of the panel after applying the zoomManager.
     */
    private double getNewWidth() {
        return this.zoomManager.panelToScreen(this.currentWidth);
    }

    /**
     * Returns the zoom factor.
     */
    public double getZoom() {
        return this.zoomManager.getZoom();
    }

    /**
     * Sets the zoom factor and resizes and repaints the panel; does nothing if the factor does not change.
     */
    public void setZoom(double value) {
        if (Double.compare(this.zoomManager.getZoom(), value) != 0) {
            this.zoomManager.setZoom(value);
            Dimension newDimension = new Dimension((int) Math.round(this.getNewWidth()), (int) Math.round(this.getNewHeight()));
            this.setPreferredSize(newDimension);
            this.setSize(newDimension);
            this.readjustAndRepaint();
        }
    }

    /**
     * Sets a new contextual menu factory.
     *
     * @param newContextualMenuFactory contextual menu factory to be set.
     */
    public void setContextualMenuFactory(ContextualMenuFactory newContextualMenuFactory) {
        this.editorInputHandler.setContextualMenuFactory(newContextualMenuFactory);
    }


    /** Returns the node of the last selected visual node; throws {@link UnreachableException} if none is selected. */
    public Node getSelectedNode() {
        VisualNode selectedNode = this.visualNetwork.getLastSelectedNode();
        if (selectedNode == null) { // This never happens
            throw new UnreachableException(new NoSelectedNodeException(this.visualNetwork));
        }
        return selectedNode.getNode();
    }
    
    /**
     * Opens the properties dialog of {@code selectedNode}. If the user accepts it, resizes and repaints the panel and,
     * if the states of the node have changed, removes its findings from all the evidence cases.
     *
     * @param selectedNode the selected node
     * @param newNode      whether the node has just been created
     *
     * @return whether the user accepted the dialog
     */
    boolean changeNodeProperties(VisualNode selectedNode, boolean newNode) throws NotEvaluableNetworkException, NonProjectablePotentialException, NotEnoughMemoryException, IncompatibleEvidenceException, ConstraintViolatedException, CannotNormalizePotentialException, ThereIsNoPotentialInNodeException {
        Variable before = new Variable(selectedNode.getNode().getVariable());
        boolean userAcceptedChanges = NetworkEditorPanel.requestNodePropertiesToUser2(ComponentUtilities.getOwner(this), this, selectedNode, newNode);
        if (userAcceptedChanges) {
            this.adjustPanelDimension();
            if (newNode || !haveTheSameStates(before, selectedNode.getNode().getVariable())) {
                selectedNode.updateNumCases(this.evidenceManager.getPostResolutionEvidence().size());
                this.evidenceManager.removeNodeEvidenceInAllCases(selectedNode.getNode());
            }
            this.deselectAndRefresh();
        }
        return userAcceptedChanges;
    }

    private static boolean haveTheSameStates(Variable one, Variable other) {
        return one.getVariableType() == other.getVariableType()
                && Arrays.equals(one.getStates(), other.getStates())
                && Objects.equals(one.getPartitionedInterval(), other.getPartitionedInterval());
    }

    private void deselectAndRefresh() {
        this.visualNetwork.setSelectedAllNodes(false);
        this.getMainPanel().getMainPanelMenuAssistant().refresh();
        this.repaint();
    }

    /** Opens the properties dialog of the last selected node; does nothing if no node is selected. */
    public void changeNodeProperties() throws NotEvaluableNetworkException, NonProjectablePotentialException, NotEnoughMemoryException, IncompatibleEvidenceException, ConstraintViolatedException, CannotNormalizePotentialException, ThereIsNoPotentialInNodeException {
        var selectedNode = this.visualNetwork.getLastSelectedNode();
        if (selectedNode == null) {
            return;
        }
        this.changeNodeProperties(selectedNode, false);
    }

    /** The dialogs that «Edit relation» can open. */
    public enum RelationDialog {
        RELATION, POLICY, NONE;

        /**
         * The dialog that «Edit relation» opens for {@code node}, the one that the menus offer: for a decision, that
         * of its policy in edition mode and none in inference mode, where the menus do not offer its relation.
         */
        public static RelationDialog of(Node node, WorkingMode workingMode) {
            if (node.getNodeType() != NodeType.DECISION) {
                return RELATION;
            }
            return workingMode == WorkingMode.EDITION ? POLICY : NONE;
        }

        /** The text of the menu entry that opens the relation of a node of type {@code nodeType}. */
        public static String menuText(NodeType nodeType, WorkingMode workingMode) {
            boolean utility = nodeType == NodeType.UTILITY;
            return StringDatabase.getUniqueInstance().getString(switch (workingMode) {
                case EDITION -> utility ? "Edit.Utility" : "Edit.NodePotential";
                case INFERENCE -> utility ? "Edit.ViewUtility" : "Edit.ViewNodePotential";
            });
        }
    }

    /** «Edit relation» on the last selected node. */
    public void editRelationOfSelectedNode() throws IncompatibleEvidenceException, NotEvaluableNetworkException, NonProjectablePotentialException, NotEnoughMemoryException, ConstraintViolatedException, CannotNormalizePotentialException, ThereIsNoPotentialInNodeException {
        switch (RelationDialog.of(this.visualNetwork.getLastSelectedNode().getNode(), this.workingMode)) {
            case RELATION -> this.showPotentialDialog(this.workingMode != WorkingMode.EDITION);
            case POLICY -> this.imposePolicyInNode();
            case NONE -> {
            }
        }
    }

    /**
     * Opens the relation dialog of the last selected node. If the user accepts it, resizes and repaints the panel and,
     * unless the relation could only be seen, removes the findings of the node from all the evidence cases.
     */
    public void showPotentialDialog(boolean readOnly) throws IncompatibleEvidenceException, NotEvaluableNetworkException, NonProjectablePotentialException, NotEnoughMemoryException, ConstraintViolatedException, CannotNormalizePotentialException, ThereIsNoPotentialInNodeException {
        Node node = this.visualNetwork.getLastSelectedNode().getNode();
        if (this.requestPotentialValues(ComponentUtilities.getOwner(this), node, readOnly)) {
            // if the user has selected the ok button when closing the dialog
            this.readjustAndRepaint();
            if (!readOnly) {
                this.evidenceManager.removeNodeEvidenceInAllCases(node);
            }
            this.deselectAndRefresh();
        }
    }

    /**
     * Opens the properties dialog of a node, read-only unless the panel is in
     * edition mode, while the main window is frozen.
     *
     * @param owner              owner window that shows the dialog box.
     * @param networkEditorPanel panel that shows the node.
     * @param node               object that contains the properties of the node
     *                           and where changes will be saved.
     * @param newNode            specifies if the node whose properties are going
     *                           to be edited is new.
     *
     * @return true, if the user save the changes on node; otherwise, false.
     */
    private static boolean requestNodePropertiesToUser2(Window owner, NetworkEditorPanel networkEditorPanel, VisualNode node, boolean newNode) throws ThereIsNoPotentialInNodeException {
        NodePropertiesDialog nodePropertiesDialog = new NodePropertiesDialog(owner, networkEditorPanel, node, newNode, networkEditorPanel.workingMode != WorkingMode.EDITION);
        return nodePropertiesDialog.requestProperties() == OkCancelDialog.ChosenOption.Ok;
    }

    private boolean requestPotentialValues(Window owner, Node node, boolean readOnly) throws ThereIsNoPotentialInNodeException {
        /*
         * Object Dialog for potentials edition
         */
        PotentialEditDialog potentialsDialog = new PotentialEditDialog(owner, node, readOnly);
        this.visualNetwork.cancelLinkCreation();
        return (
                potentialsDialog.requestValues()// to know if the user has
                        // selected the ok button when
                        // closing the dialog
                        == OkCancelDialog.ChosenOption.Ok
        );
    }

    /**
     * Does nothing: links have no properties dialog.
     *
     * @param link the link
     */
    void changeLinkProperties(VisualLink link) {
        /*
         * This method must be implemented to activate the possibility of
         * editing the additionalProperties of a link in future versions.
         */
    }

    /**
     * Opens the properties dialog of the network, read-only outside edition mode.
     */
    public void changeNetworkProperties() {
        // TODO be careful with local pNESupport and extern pNESupport
        Window owner = ComponentUtilities.getOwner(this);
        NetworkPropertiesDialog dialogProperties = new NetworkPropertiesDialog(owner, this.visualNetwork.getProbNet(), this.workingMode != WorkingMode.EDITION);
        dialogProperties.showProperties();
    }

    /**
     * Opens the dialog to impose a policy on the last selected node, then deselects all the nodes.
     */
    public void imposePolicyInNode() throws ThereIsNoPotentialInNodeException {
        VisualNode visualNode = this.visualNetwork.getLastSelectedNode();
        NetworkEditorPanel.requestImposePolicyValues(ComponentUtilities.getOwner(this), visualNode.getNode());
        this.visualNetwork.setSelectedAllNodes(false);
        this.repaint();
    }

    /**
     * Opens the dialog of the imposed policy of the last selected node, then deselects all the nodes.
     */
    public void editNodePolicy() throws ThereIsNoPotentialInNodeException {
        VisualNode visualNode = this.visualNetwork.getLastSelectedNode();
        NetworkEditorPanel.requestImposePolicyValues(ComponentUtilities.getOwner(this), visualNode.getNode());
        this.visualNetwork.setSelectedAllNodes(false);
        this.repaint();
    }

    /**
     * This method removes the imposed policy from the last selected node; it does nothing if the node has none.
     */
    public void removePolicyFromNode() {
        VisualNode visualNode = this.visualNetwork.getLastSelectedNode();
        if (visualNode.getNode().getPotentials().isEmpty()) {
            return;
        }
        try {
            new RemovePolicyEdit(visualNode.getNode()).executeEdit();
        } catch (DoEditException e) {
            throw new UnreachableException(e);
        }
        //setNetworkChangedWithOutEdit(true);
        this.visualNetwork.setSelectedAllNodes(false);
        this.repaint();
    }

    private static void requestImposePolicyValues(Window owner, Node node) throws ThereIsNoPotentialInNodeException {
        PotentialEditDialog imposePolicyDialog = new ImposePolicyDialog(owner, false, node);
        imposePolicyDialog.requestValues();
    }


    /**
     * This method shows the expected utility of a decision node.
     */
    public void showExpectedUtilityOfNode() throws IncompatibleEvidenceException, NonProjectablePotentialException, NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException, ThereIsNoPotentialInNodeException {
        VisualNode visualNode = this.visualNetwork.getLastSelectedNode();
        Node node = visualNode.getNode();
        VEPropagation.refuseImpossibleFindings(this.visualNetwork.getProbNet(),
                                               this.evidenceManager.getPreResolutionEvidence());
        VEExpectedUtilityDecision veExpectedUtilityDecision
                = new VEExpectedUtilityDecision(this.visualNetwork.getProbNet(), node.getVariable());
        veExpectedUtilityDecision.setPreResolutionEvidence(this.evidenceManager.getPreResolutionEvidence());
        Potential expectedUtility = veExpectedUtilityDecision.getExpectedUtility();
        Node dummyNode = new Node(new ProbNet(), node.getVariable(), node.getNodeType());
        dummyNode.setPotential(expectedUtility);
        PotentialEditDialog expectedUtilityDialog = new PotentialEditDialog(ComponentUtilities.getOwner(this), dummyNode, true);
        expectedUtilityDialog.setTitle(StringDatabase.getUniqueInstance().getString("ExpectedUtilityDialog.Title") + ": " + node.getName());
        expectedUtilityDialog.requestValues();
        this.visualNetwork.setSelectedAllNodes(false);
        this.repaint();
    }

    /**
     * This method shows the optimal policy for a decision node.
     */
    public void showOptimalPolicyOfNode() throws IncompatibleEvidenceException, NonProjectablePotentialException, NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException, ThereIsNoPotentialInNodeException {
        VisualNode visualNode = this.visualNetwork.getLastSelectedNode();
        ProbNet dummyProbNet = new ProbNet();
        VEPropagation.refuseImpossibleFindings(this.visualNetwork.getProbNet(),
                                               this.evidenceManager.getPreResolutionEvidence());
        OptimalPolicies veOptimalPolicy = new VEEvaluation(this.visualNetwork.getProbNet());
        veOptimalPolicy.setPreResolutionEvidence(this.evidenceManager.getPreResolutionEvidence());
        Potential optimalPolicy = veOptimalPolicy.getOptimalPolicy(visualNode.getNode().getVariable());
        dummyProbNet.addPotential(optimalPolicy);
        Variable conditionedVariable = optimalPolicy.getVariable(0);
        Node dummyNode = dummyProbNet.getNode(conditionedVariable);
        dummyNode.setNodeType(NodeType.DECISION);
        dummyNode.setPolicyType(PolicyType.OPTIMAL);
        for (Variable variable : optimalPolicy.getVariables()) {
            if (variable.equals(conditionedVariable)) {
                continue;
            }
            dummyProbNet.addLink(variable, conditionedVariable, true);
        }
        PotentialEditDialog optimalPolicyDialog =
                new PotentialEditDialog(ComponentUtilities.getOwner(this), dummyNode, true);
        optimalPolicyDialog.setTitle(StringDatabase.getUniqueInstance().getString("OptimalPolicyDialog.Title") + ": " + dummyNode.getName());
        optimalPolicyDialog.requestValues();
        this.visualNetwork.setSelectedAllNodes(false);
        this.repaint();
    }


    /**
     * This method returns true if propagation type currently set is automatic;
     * false if manual.
     *
     * @return true if the current propagation type is automatic.
     */
    public boolean isAutomaticPropagation() {
        return this.automaticPropagation;
    }

    /**
     * This method sets the current propagation type.
     *
     * @param automaticPropagation new value of the propagation type.
     */
    public void setAutomaticPropagation(boolean automaticPropagation) {
        this.automaticPropagation = automaticPropagation;
    }

    /**
     * This method sets the propagation status.
     *
     * @param propagationActive new value of the propagation status.
     */
    public void setPropagationActive(boolean propagationActive) {
        this.propagationActive = propagationActive;
        this.visualNetwork.setPropagationActive(propagationActive);
    }

    /**
     * This method returns the associated network panel.
     *
     * @return the associated network panel.
     */
    public NetworkEditorPanel getNetworkEditorPanel() {
        return this;
    }

    /**
     * This method returns the current expansion threshold.
     *
     * @return the value of the current expansion threshold.
     */
    public double getExpansionThreshold() {
        return this.currentExpansionThreshold;
    }

    /**
     * This method changes the current expansion threshold.
     *
     * @param expansionThreshold new value of the expansion threshold.
     */
    public void setExpansionThreshold(double expansionThreshold) {
        this.currentExpansionThreshold = expansionThreshold;
    }

    /**
     * This method updates the expansion state (expanded/contracted) of the
     * nodes: in edition mode every node is contracted; in inference mode the
     * nodes whose relevance is at least the expansion threshold are expanded and
     * the others contracted. It is used in transitions from edition to inference
     * mode and vice versa, and also when the user modifies the current expansion
     * threshold in the Inference tool bar
     *
     * @param newWorkingMode new value of the working mode.
     */
    public void updateNodesExpansionState(WorkingMode newWorkingMode) {
        switch (newWorkingMode) {
            case EDITION -> {
                List<VisualNode> allNodes = this.visualNetwork.getAllNodes();
                if (!allNodes.isEmpty()) {
                    for (VisualNode visualNode : allNodes) {
                        if (visualNode.isExpanded()) {
                            visualNode.setExpanded(false);
                        }
                    }
                    this.repaint();
                }
            }
            case INFERENCE -> {
                List<VisualNode> allNodes = this.visualNetwork.getAllNodes();
                if (!allNodes.isEmpty()) {
                    for (VisualNode visualNode : allNodes) {
                        visualNode.setExpanded(visualNode.getNode().getRelevance() >= this.currentExpansionThreshold);
                    }
                    this.repaint();
                }
            }
        }
    }

    /**
     * Opens the temporal evolution dialog of the selected node, or of the whole network when no node is selected;
     * does nothing when several nodes are selected.
     */
    public void temporalEvolution() {
        List<VisualNode> selectedNode = this.visualNetwork.getSelectedNodes();
        if (selectedNode.size() == 1) {
            VisualNode node = this.visualNetwork.getLastSelectedNode();
            new TemporalEvolutionDialog(ComponentUtilities.getOwner(this), node.getNode(), this.evidenceManager.getPreResolutionEvidence());
            this.visualNetwork.setSelectedAllNodes(false);
            this.repaint();
            // TODO - Change code
        } else if (selectedNode.isEmpty()) {
            new TemporalEvolutionDialog(ComponentUtilities.getOwner(this), this
                    .getProbNet(), this.evidenceManager.getPreResolutionEvidence());
        }
    }


    /**
     * This method updates all visual states of all visual nodes when it is
     * needed for a navigation operation among the existing evidence cases, a
     * creation of a new case or when all cases are cleared out, and repaints.
     *
     * @param option     the operation: {@code "new"} adds a value for a new case,
     *                   {@code "clear"} leaves the value of a single case, and any
     *                   other value only changes the case shown.
     * @param caseNumber the evidence case that the nodes show afterwards.
     */
    public void updateAllVisualStates(String option, int caseNumber) {
        List<VisualNode> allVisualNodes = this.visualNetwork.getAllNodes();
        for (VisualNode visualNode : allVisualNodes) {
            InnerBox innerBox = visualNode.getInnerBox();
            VisualState visualState = null;
            for (int i = 0; i < innerBox.getNumStates(); i++) {
                if (innerBox instanceof FSVariableBox) {
                    visualState = ((FSVariableBox) innerBox).getVisualState(i);
                } else if (innerBox instanceof NumericVariableBox) {
                    visualState = ((NumericVariableBox) innerBox).getVisualState();
                }
                if ("new".equals(option)) {
                    visualState.createNewStateValue();
                } else if ("clear".equals(option)) {
                    visualState.clearAllStateValues();
                }
                visualState.setCurrentStateValue(caseNumber);
            }
        }
        this.repaint();
    }

    /**
     * Returns the visualNetwork.
     *
     * @return the visualNetwork.
     */
    public VisualNetwork getVisualNetwork() {
        return this.visualNetwork;
    }

    /**
     * Sets the working mode; changing to inference mode also chooses the selection tool.
     *
     * @param newWorkingMode the new working mode
     */
    public void setWorkingMode(WorkingMode newWorkingMode) {
        this.workingMode = newWorkingMode;
        this.visualNetwork.setWorkingMode(newWorkingMode);
        if (newWorkingMode == WorkingMode.INFERENCE) {
            this.setBaseTool(BaseTool.SELECTION);
        }
    }

    private static final int EXTRA_PIXELS_SPACE_ON_RIGHT_SIDE = 300;
    private static final int EXTRA_PIXELS_SPACE_ON_BOTTOM_SIDE = 140;

    /**
     * Resizes the panel to hold the whole network, with a margin on the right and
     * at the bottom, and never smaller than the visible area of its scroll pane.
     */
    public void adjustPanelDimension() {
        double[] bounds = this.visualNetwork.getNetworkBounds((Graphics2D) this.getGraphics());
        this.currentWidth = Math.min(NetworkEditorPanel.MAX_WIDTH, bounds[1]);
        this.currentHeight = Math.min(NetworkEditorPanel.MAX_HEIGHT, bounds[3]);
        int width = (int) (Math.round(this.getNewWidth()) + NetworkEditorPanel.EXTRA_PIXELS_SPACE_ON_RIGHT_SIDE * zoomManager.getZoom());
        int height = (int) (Math.round(this.getNewHeight()) + NetworkEditorPanel.EXTRA_PIXELS_SPACE_ON_BOTTOM_SIDE * zoomManager.getZoom());
        Dimension newDimension = new Dimension(
                Math.max(width, scrollPanel.getViewport().getWidth()),
                Math.max(height, scrollPanel.getViewport().getHeight())
        );

        this.setPreferredSize(newDimension);
        this.setSize(newDimension);
    }

    /**
     * Lowers the zoom from 1 in steps of 0.1 until the network fits in the tab area of the main panel.
     */
    private void setZoomToFitNetwork() {
        double[] networkBounds = this.visualNetwork.getNetworkBounds((Graphics2D) this.getGraphics());
        Dimension panelBounds = this.getMainPanel().getTabPanels().getSize();
        double zoom = 1;

        while (((networkBounds[1] * zoom) > panelBounds.getWidth())
                || ((networkBounds[3] * zoom) > panelBounds.getHeight()) && zoom > 0.1) {
            zoom -= 0.1;
        }
        this.setZoom(zoom);
    }

    // The key listener needs a focusable object to listen
    @Override
    public boolean isFocusable() {
        return true;
    }

    /**
     * Runs a work that changes the network, in another thread as {@link LongTask#run} does. Until it ends, this panel
     * neither paints the network nor follows its edits; then it shows the network as the work has left it.
     */
    public <T, E extends Exception> T runChangingTheNetwork(Window owner, String title, InferenceProgress progress,
                                                            LongTask.Work<T, E> work) throws E {
        PNESupport edits = this.getProbNet().getPNESupport();
        List<PNEditListener> followers = List.of(this, this.visualNetwork, this.editEventHandler);
        followers.forEach(edits::removeListener);
        this.networkIsChanging = true;
        try {
            return LongTask.run(owner, title, progress, work);
        } finally {
            this.networkIsChanging = false;
            followers.forEach(edits::addListener);
            this.visualNetwork.refreshUI();
            this.readjustAndRepaint();
            this.tellTheNetworkMayHaveChanged();
            this.mainPanel.getMainPanelMenuAssistant().refresh();
        }
    }

    public EvidenceManager getEvidenceManager() {
        return this.evidenceManager;
    }

    public void readjustAndRepaint() {
        this.adjustPanelDimension();
        this.revalidate();
        this.repaint();
    }

    public InferencePresenter getInferencePresenter() {
        return inferencePresenter;
    }

    public ZoomManager getZoomManager() {
        return this.zoomManager;
    }
    
    /** Sets the name of this component to {@code "NetworkEditorOf"} followed by {@code baseName}. */
    public void updateName(String baseName) {
        this.setName("NetworkEditorOf" + baseName);
    }

    /**
     * Application main panel.
     */
    private final MainPanel mainPanel;
    /**
     * Name of the file where the network is saved (updated or not).
     */
    private String networkFile = null;

    /**
     * This variable indicates in which mode is the network currently working It
     * is initially set to Edition Mode
     */
    private WorkingMode workingMode = WorkingMode.EDITION;

    private final ArrayList<DecisionTreeEditor> decisionTreeEditors;

    /**
     * Whether the panel is used to edit the network or to enter findings and see the results of the inference.
     */
    public enum WorkingMode {
        EDITION, INFERENCE
    }

    private final List<Consumer<NetworkEditorPanel>> onModificationListener;

    /**
     * Returns this panel.
     */
    public NetworkEditorPanel getEditorPanel() {
        return this;
    }

    /**
     * Returns the network which is edited.
     *
     * @return network which is edited.
     */
    public ProbNet getProbNet() {
        return visualNetwork.getProbNet();
    }

    /**
     * Returns the application main panel.
     *
     * @return the application main panel.
     */
    public MainPanel getMainPanel() {
        return mainPanel;
    }

    /**
     * Returns whether the network has been edited since it was last saved, as its edit history says.
     */
    public boolean getModified() {
        return this.getProbNet().getPNESupport().networkIsModified();
    }

    /** Adds an action that runs after every edit, undo or redo of the network, and after saving it. */
    public void addOnModification(Consumer<NetworkEditorPanel> action) {
        this.onModificationListener.add(action);
    }

    private void tellTheNetworkMayHaveChanged() {
        for (Consumer<NetworkEditorPanel> onModification : this.onModificationListener) {
            onModification.accept(this);
        }
    }
    
    /**
     * Marks the network as saved: records the save in the edit history and runs the actions added with
     * {@link #addOnModification(Consumer)}.
     */
    public void onSave() {
        this.getProbNet().getPNESupport().onSave();
        tellTheNetworkMayHaveChanged();
    }
    
    /**
     * Returns {@code null}: nothing sets this file name. The file or address of
     * the network is given by {@link #source()}.
     */
    public String getNetworkFile() {
        return networkFile;
    }
    
    
    /**
     * Returns the current working mode.
     *
     * @return the value of the current working mode (Edition or Inference).
     */
    public WorkingMode getWorkingMode() {
        return workingMode;
    }

    /**
     * Returns a tooltip that shows the tooltip text as HTML in a scrollable area of at most 500 × 250 pixels, and
     * that does not disappear while it is shown.
     */
    @Override
    public JToolTip createToolTip() {
        JToolTip customTip = new JToolTip();
        if (this.getToolTipText() == null || this.getToolTipText().isBlank()) {
            return customTip;
        }
        customTip.addAncestorListener(new AncestorListener() {
            private int originalDismissDelay;

            @Override
            public void ancestorAdded(AncestorEvent event) {
                originalDismissDelay = ToolTipManager.sharedInstance().getDismissDelay();
                ToolTipManager.sharedInstance().setDismissDelay(Integer.MAX_VALUE);
            }

            @Override
            public void ancestorRemoved(AncestorEvent event) {
                ToolTipManager.sharedInstance().setDismissDelay(originalDismissDelay);
            }

            @Override
            public void ancestorMoved(AncestorEvent event) {
            }
        });

        JEditorPane htmlPane = new JEditorPane();
        htmlPane.setContentType("text/html");
        htmlPane.setText(this.getToolTipText());
        htmlPane.setEditable(false);
        htmlPane.setBackground(customTip.getBackground());

        JScrollPane scrollPane = new JScrollPane(htmlPane);
        scrollPane.setBorder(null);
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        SwingUtilities.invokeLater(() -> scrollPane.getVerticalScrollBar().setValue(0));

        customTip.setLayout(new BorderLayout());
        customTip.add(scrollPane, BorderLayout.CENTER);
        customTip.setPreferredSize(new Dimension(
                (int) Math.min(500, htmlPane.getPreferredSize().getWidth() + 22),
                (int) Math.min(250, htmlPane.getPreferredSize().getHeight() + 12)
        ));
        return customTip;

    }
    
    public EditorCommandHandlerGenerator editorInputHandler() {
        return this.editorInputHandler;
    }
    
    @Override
    public Point getToolTipLocation(MouseEvent event) {
        if (this.editorInputHandler.getVisualNodeOfToolTip() instanceof VisualNode visualNodeOfToolTip) {
            JToolTip tempTip = this.createToolTip();
            tempTip.setTipText(this.getToolTipText(event));
            Dimension size = tempTip.getPreferredSize();
            Rectangle2D nodeBounds = visualNodeOfToolTip.getShape((Graphics2D) this.getGraphics()).getBounds2D();
            Point thisLocation = this.getLocationOnScreen();
            Point nodeLocation = new Point(
                    (int) ((nodeBounds.getX() / 2 + nodeBounds.getWidth() / 3.4) * this.getZoomManager().getZoom()),
                    (int) ((nodeBounds.getY() / 2 + nodeBounds.getHeight() / 2) * this.getZoomManager().getZoom())
            );
            return PointUtils.sumPoints(
                    thisLocation,
                    nodeLocation,
                    new Point((int) (-size.width / 3.65), 0)
            );
        }

        return super.getToolTipLocation(event);
    }

    /**
     * Absorbs the last selected node into its utility child and removes it, with an {@link AbsorbNodeEdit}.
     */
    public void absorbNode() throws DoEditException {
        Node node = this.getSelectedNode();
        new AbsorbNodeEdit(this.getVisualNetwork().getProbNet(), node.getVariable()).executeEdit();
    }

    /**
     * Absorbs the parents of the last selected node into it, with an {@link AbsorbParentsEdit}.
     */
    public void absorbParents() throws DoEditException {
        Node node = this.getSelectedNode();
        new AbsorbParentsEdit(this.getVisualNetwork().getProbNet(), node).executeEdit();
    }

    /**
     * Opens the relation dialog of the last selected node, read-only outside edition mode.
     */
    public void changePotential() throws IncompatibleEvidenceException, NotEvaluableNetworkException, NonProjectablePotentialException, NotEnoughMemoryException, ConstraintViolatedException, CannotNormalizePotentialException, ThereIsNoPotentialInNodeException {
        this.showPotentialDialog(workingMode != WorkingMode.EDITION);
    }

    /**
     * This method adds a finding in a node.
     */
    public void addFinding() {
        this.getEvidenceManager().addFinding();
    }

    /**
     * This method removes findings from selected nodes.
     */
    public void removeFinding() throws PreResolutionNodeInInferenceException {
        this.getEvidenceManager().removeFinding();
    }

    /**
     * This method updates the value of each state for each node in the network
     * with the current individual probabilities.
     */
    public void updateIndividualProbabilitiesAndUtilities() throws NotEvaluableNetworkException, NonProjectablePotentialException, NotEnoughMemoryException, IncompatibleEvidenceException, ConstraintViolatedException, CannotNormalizePotentialException {
        this.getEvidenceManager().updateIndividualProbabilitiesAndUtilities();
    }

    /**
     * This method removes all the findings established in the current evidence
     * case.
     */
    public void removeAllFindings() throws NotEvaluableNetworkException, NonProjectablePotentialException, NotEnoughMemoryException, IncompatibleEvidenceException, ConstraintViolatedException, CannotNormalizePotentialException, ThereIsNoPotentialInNodeException {
        this.getEvidenceManager().removeAllFindings();
    }

    /**
     * This method returns true if there are any finding in the current evidence
     * case.
     *
     * @return true if the current evidence case has at least one finding.
     */
    public boolean areThereFindingsInCase() {
        return this.getEvidenceManager().areThereFindingsInCase();
    }

    /**
     * This method copies the selected nodes, and the selected links between them,
     * to the clipboard.
     *
     * @param cut if true, the selected nodes and links are also removed.
     */
    public void exportToClipboard(boolean cut) {
        this.getVisualNetwork().exportToClipboard(cut, NetworkEditorPanel.CLIPBOARD_ASSISTANT);
    }


    public EditorPanelClipboardAssistant getClipboardAssistant() {
        return NetworkEditorPanel.CLIPBOARD_ASSISTANT;
    }

    /**
     * This method imports the content from the clipboard and creates it in the
     * network, centred at {@code centerNodesTo}. It does nothing outside edition
     * mode or when the clipboard is empty.
     */
    public void pasteFromClipboard(Point2D.Double centerNodesTo) throws DoEditException {
        if (!NetworkEditorPanel.CLIPBOARD_ASSISTANT.isThereDataStored() || this.getWorkingMode() != WorkingMode.EDITION) {
            return;
        }
        new PasteEdit(this.getProbNet(), NetworkEditorPanel.CLIPBOARD_ASSISTANT.paste(), centerNodesTo).executeEdit();
    }

    public boolean hasPasteContents() {
        return this.getClipboardAssistant().isThereDataStored();
    }

    /**
     * This method says if there is data stored in the clipboard.
     *
     * @return true if there is data stored in the clipboard; otherwise, false.
     */
    public boolean isThereDataStored() {
        return NetworkEditorPanel.CLIPBOARD_ASSISTANT.isThereDataStored();
    }

    /**
     * This method removes the selected objects. First removes the selected
     * links and then removes the selected nodes. Also notifies that there
     * aren't selected elements and creates a new undo point.
     */
    public void removeSelectedObjects() {
        this.getVisualNetwork().removeSelectedObjects();
    }

    /**
     * Selects or deselects all nodes of the network.
     *
     * @param selected new selection state.
     */
    public void setSelectedAllNodes(boolean selected) {
        this.getVisualNetwork().setSelectedAllNodes(selected);
    }

    /**
     * Selects or deselects all objects of the network.
     *
     * @param selected new selection state.
     */
    public void setSelectedAllObjects(boolean selected) {
        this.getVisualNetwork().setSelectedAllObjects(selected);
    }

    @Override
    public void afterEditExecutes(PNEdit edit) {
        this.repaint();
        tellTheNetworkMayHaveChanged();
    }

    @Override
    public void beforeEditExecutes(PNEdit edit) {
        this.repaint();
    }

    @Override
    public void afterUndoingEdit(PNEdit edit) {
        this.repaint();
        tellTheNetworkMayHaveChanged();
    }

    @Override
    public void afterRedoingEdit(PNEdit edit) {
        this.repaint();
        tellTheNetworkMayHaveChanged();
    }

    /**
     * This method returns the number of the current Evidence Case.
     *
     * @return the number of the current Evidence Case.
     */
    public int getCurrentCase() {
        return this.getEvidenceManager().getCurrentCase();
    }

    /**
     * This method returns the number of Evidence Cases that the ArrayList is
     * currently holding .
     *
     * @return the number of Evidence Cases in the ArrayList.
     */
    public int getNumberOfCases() {
        return this.getEvidenceManager().getNumberOfCases();
    }

    /**
     * This method creates a new evidence case
     */
    public void createNewEvidenceCase() throws NotEvaluableNetworkException, NonProjectablePotentialException, NotEnoughMemoryException, IncompatibleEvidenceException, ConstraintViolatedException, CannotNormalizePotentialException, ThereIsNoPotentialInNodeException {
        this.getEvidenceManager().createNewEvidenceCase();
    }

    /**
     * This method makes the first evidence case to be the current
     */
    public void goToFirstEvidenceCase() throws NotEvaluableNetworkException, NonProjectablePotentialException, NotEnoughMemoryException, IncompatibleEvidenceException, ConstraintViolatedException, CannotNormalizePotentialException, ThereIsNoPotentialInNodeException {
        this.getEvidenceManager().goToFirstEvidenceCase();
    }

    /**
     * This method makes the previous evidence case to be the current
     */
    public void goToPreviousEvidenceCase() throws NotEvaluableNetworkException, NonProjectablePotentialException, NotEnoughMemoryException, IncompatibleEvidenceException, ConstraintViolatedException, CannotNormalizePotentialException, ThereIsNoPotentialInNodeException {
        this.getEvidenceManager().goToPreviousEvidenceCase();
    }

    /**
     * This method makes the next evidence case to be the current
     */
    public void goToNextEvidenceCase() throws NotEvaluableNetworkException, NonProjectablePotentialException, NotEnoughMemoryException, IncompatibleEvidenceException, ConstraintViolatedException, CannotNormalizePotentialException, ThereIsNoPotentialInNodeException {
        this.getEvidenceManager().goToNextEvidenceCase();
    }

    /**
     * This method makes the last evidence case to be the current
     */
    public void goToLastEvidenceCase() throws NotEvaluableNetworkException, NonProjectablePotentialException, NotEnoughMemoryException, IncompatibleEvidenceException, ConstraintViolatedException, CannotNormalizePotentialException, ThereIsNoPotentialInNodeException {
        this.getEvidenceManager().goToLastEvidenceCase();
    }

    /**
     * This method clears out all the evidence cases. It returns to an 'initial
     * state' in which there is only an initial evidence case with no findings
     * (corresponding to prior probabilities)
     */
    public void clearOutAllEvidenceCases() throws NotEvaluableNetworkException, NonProjectablePotentialException, NotEnoughMemoryException, IncompatibleEvidenceException, ConstraintViolatedException, CannotNormalizePotentialException, ThereIsNoPotentialInNodeException {
        this.getEvidenceManager().clearOutAllEvidenceCases();
    }

    /**
     * This method does the propagation of the evidence for all the evidence
     * cases in memory.
     *
     * @param mainPanelMenuAssistant the menu assistant associated to the main
     *                               panel.
     */
    public void propagateEvidence(MainPanelMenuAssistant mainPanelMenuAssistant) throws NotEvaluableNetworkException, NonProjectablePotentialException, NotEnoughMemoryException, IncompatibleEvidenceException, ConstraintViolatedException, CannotNormalizePotentialException, ThereIsNoPotentialInNodeException {
        this.getEvidenceManager().propagateEvidence(mainPanelMenuAssistant);
    }

    /**
     * This method returns the propagation status: true if propagation should be
     * done right now; false otherwise.
     *
     * @return true if propagation should be done right now.
     */
    public boolean isPropagationActive() {
        return this.propagationActive;
    }

    private final ArrayList<Consumer<NetworkEditorPanel>> onNetworkClose = new ArrayList<>();

    /** Adds an action that runs when this panel is closed. */
    public void onNetworkClose(Consumer<NetworkEditorPanel> onNetworkClose) {
        this.onNetworkClose.add(onNetworkClose);
    }

    /**
     * Asks whether to save the network if it has unsaved changes, and closes the panel as
     * {@link #closeWithoutAsking()} does unless the user cancels or the network is not saved. Returns whether the
     * panel was closed.
     */
    @Override
    public boolean close() {
        try {
            if (!MainGUI.INSTANCE.mainPanel.getMainPanelListenerAssistant().networkCanBeClosed(this)) {
                return false;
            }
        } catch (WriterException e) {
            throw new UnrecoverableException(e);
        }
        this.closeWithoutAsking();
        return true;
    }
    
    /**
     * Closes the panel without asking whether to save its network: removes its tab, closes its decision tree windows
     * and runs the actions added with {@link #onNetworkClose(Consumer)}.
     */
    public void closeWithoutAsking() {
        super.close();
        new ArrayList<>(this.decisionTreeEditors).forEach(DecisionTreeEditor::close);
        this.onNetworkClose.forEach(action -> action.accept(this));
    }

    // TODO OOPN end

    /** Registers a decision tree window, so that it is closed with this panel. */
    public void addDecisionTreeWindows(DecisionTreeEditor decisionTreeWindows) {
        this.decisionTreeEditors.add(decisionTreeWindows);
    }

    public void removeDecisionTreeWindows(DecisionTreeEditor decisionTreeWindows) {
        this.decisionTreeEditors.remove(decisionTreeWindows);
    }
    
    /**
     * Where the network of the panel was read from or last saved to: a file, an address, or none.
     */
    public sealed interface NetworkSource {
        
        /** A network kept in a file. */
        public record SourceFile(File file) implements NetworkSource {
            
            @Override public boolean equals(Object other) {
                return other instanceof SourceFile otherSource && Objects.equals(this.file, otherSource.file);
            }
        }
        
        /** A network read from an address. */
        public record SourceURL(URL url) implements NetworkSource {
            
            @Override public boolean equals(Object other) {
                return other instanceof SourceURL otherSource && Objects.equals(this.url, otherSource.url);
            }
            
            public URL finalUrl() throws IOException {
                return Redirections.finalAddressOf(this.url);
            }
        }
        
        /** A network with no file or address, such as a new one. */
        public record NoSource() implements NetworkSource {
            
            @Override public boolean equals(Object other) {
                return other instanceof SourceURL NoSource;
            }
        }
        
        /** Returns whether there is a file or an address. */
        public default boolean isSpecific() {
            return switch (this) {
                case NoSource noSource -> false;
                case SourceFile sourceFile -> true;
                case SourceURL sourceURL -> true;
            };
        }
    }
    
    private @NotNull NetworkSource source = new NetworkSource.NoSource();
    
    public @NotNull NetworkSource source() {
        return source;
    }
    
    public void setSource(@Nullable NetworkSource source) {
        this.source = source;
    }
    
}
