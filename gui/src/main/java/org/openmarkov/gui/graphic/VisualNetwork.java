/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.graphic;

import io.github.jorgericovivas.rust_essentials.tuples.Tuple2Record;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.action.base.PNESupport;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.PNEditListener;
import org.openmarkov.core.action.base.linkEdits.AddLinkEdit;
import org.openmarkov.core.action.base.linkEdits.MultiAddLinkEdit;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.Point2D;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.constraint.NoSelfLoop;
import org.openmarkov.gui.action.RemoveSelectedEdit;
import org.openmarkov.gui.configuration.GUIColors;
import org.openmarkov.gui.util.MovedNodeInfo;
import org.openmarkov.gui.window.edition.EditorPanelClipboardAssistant;
import org.openmarkov.gui.window.edition.SelectedContent;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * This class implements the visual representation of a network.
 *
 * @author jmendoza 1.0
 * @author jlgozalo 1.1
 * @version 1.2 asaez - modified the constructor, the creation of
 * visual nodes and the order of painting nodes
 */
public class VisualNetwork implements PNEditListener {
    
    /**
     * Network whose visual representation is managed by this object.
     */
    private final ProbNet probNet;
    private final NetworkEditorPanel networkEditorPanel;
    
    /**
     * This variable indicates if nodes must be drawn by title.
     */
    // TODO este valor debe asignarse usando las preferencias de usuario de
    // visualización de redes
    private boolean byTitle = false;
    
    /**
     * List of visual nodes.
     */
    private List<VisualNode> visualNodes = new ArrayList<VisualNode>();
    
    /**
     * List of visual links.
     */
    private final List<VisualLink> visualLinks = new ArrayList<VisualLink>();
    
    /**
     * Selected nodes and links, in the order in which they were selected.
     */
    private final LinkedHashSet<VisualElement> selectedElements = new LinkedHashSet<>();
    
    
    record NewLinkInfo(VisualArrow arrow, VisualNode source) {
    }
    
    /**
     * The arrows painted while new links are being created, one per node the links start from.
     */
    private @Nullable List<NewLinkInfo> newLinks = new ArrayList<>();
    private LinkCreationSourceDirection newLinksSourceDirection;
    
    public LinkCreationSourceDirection newLinksSourceDirection() {
        return this.newLinksSourceDirection;
    }
    
    public Stream<VisualArrow> getNewLinksArrows() {
        return this.newLinks.stream().map(NewLinkInfo::arrow);
    }
    
    
    /**
     * Rectangle used to select various nodes.
     */
    protected SelectionRectangle selection = null;
    
    public SelectionRectangle getSelection() {
        return this.selection;
    }
    
    private boolean isPropagationActive = true;
    
    private NetworkEditorPanel.WorkingMode workingMode = NetworkEditorPanel.WorkingMode.EDITION;
    
    /**
     * Listener to the selection.
     */
    private final Set<SelectionListener> selectionListeners = new HashSet<SelectionListener>();
    
    
    //private LinkWrapper linkWrapper;
    
    /**
     * Creates the drawing of a network and registers it as a listener of the edits of the network, so
     * that it is brought up to date after each edit.
     *
     * @param probNet            object that has the information of the network.
     * @param networkEditorPanel panel where the network is painted.
     */
    public VisualNetwork(ProbNet probNet, NetworkEditorPanel networkEditorPanel) {
        this.probNet = probNet;
        this.networkEditorPanel = networkEditorPanel;
        this.probNet.getPNESupport().addListener(this);
        
        //network.addNetworkChangeListener(this);
        constructVisualInfo();
    }
    
    public ProbNet getProbNet() {
        return this.probNet;
    }
    
    /**
     * Returns the bounds of the shapes of all the nodes, widened by 2 on each side.
     *
     * @param g graphics where the network is painted.
     *
     * @return an array that contains the lowest and highest X coordinate and
     * the lowest and highest Y coordinate.
     */
    public double[] getNetworkBounds(Graphics2D g) {
        
        double[] networkBounds = {Double.MAX_VALUE, Double.MIN_VALUE, Double.MAX_VALUE, Double.MIN_VALUE};
        
        for (VisualNode node : this.visualNodes) {
            Rectangle2D nodeBounds = node.getShape(g).getBounds2D();
            networkBounds[0] = Math.min(nodeBounds.getMinX(), networkBounds[0]);
            networkBounds[1] = Math.max(nodeBounds.getMaxX(), networkBounds[1]);
            networkBounds[2] = Math.min(nodeBounds.getMinY(), networkBounds[2]);
            networkBounds[3] = Math.max(nodeBounds.getMaxY(), networkBounds[3]);
        }
        networkBounds[0] -= 2;
        networkBounds[1] += 2;
        networkBounds[2] -= 2;
        networkBounds[3] += 2;
        
        return networkBounds;
        
    }
    
    public NetworkEditorPanel networkEditorPanel() {
        return networkEditorPanel;
    }
    
    @FunctionalInterface
    interface NodeIsToKeep {
        boolean nodeIsToKeep(VisualNode visualNode, List<Node> currentNodesToAdd);
    }
    
    /**
     * Brings the lists of visual nodes and visual links up to date with the network. A visual node is
     * kept only if its node is still in the network and it is drawn at the X coordinate stored in the
     * node; otherwise it is replaced by a new one. Visual links are kept or replaced in the same way.
     */
    private void constructVisualInfo() {
        reconstructVisualInfo((visualNode, currentNodesToAdd) ->
                                      currentNodesToAdd.contains(visualNode.getNode())
                                              && visualNode.getTemporalPosition().getX()
                                              == currentNodesToAdd.get(currentNodesToAdd.indexOf(visualNode.getNode()))
                                                                  .getCoordinateX()
                                              && visualNode.getTemporalPosition().getX()
                                              == currentNodesToAdd.get(currentNodesToAdd.indexOf(visualNode.getNode()))
                                                                  .getCoordinateX());
    }
    
    /**
     * Removes the visual nodes that {@code nodeIsToKeep} rejects and creates one for each node of the
     * network left without it. Then keeps the visual links whose link is still in the network and whose
     * ends were kept, and creates one for each link left without it.
     */
    private void reconstructVisualInfo(NodeIsToKeep nodeIsToKeep) {
        List<VisualNode> visualNodesToDelete = new ArrayList<VisualNode>();
        List<Node> nodesToAdd = this.probNet.getNodes();
        for (VisualNode visualNode : this.visualNodes) {
            if (nodeIsToKeep.nodeIsToKeep(visualNode, Collections.unmodifiableList(nodesToAdd))) {
                nodesToAdd.remove(visualNode.getNode());
            } else {
                visualNodesToDelete.add(visualNode);
            }
        }
        this.visualNodes.removeAll(visualNodesToDelete);
        for (Node node : nodesToAdd) {
            VisualNode visualNode = createVisualNode(node);
            this.visualNodes.add(visualNode);
            visualNode.setByTitle(this.byTitle);
        }
        List<Link<Node>> links = this.probNet.getLinks();
        List<VisualLink> vLinksToDelete = new ArrayList<VisualLink>();
        for (VisualLink vLink : this.visualLinks) {
            Link<Node> linkToCheck = vLink.getLink();
            if (links.contains(linkToCheck) && !containsNodeToDelete(linkToCheck, visualNodesToDelete)) {
                links.remove(linkToCheck);
            } else {
                vLinksToDelete.add(vLink);
            }
        }
        this.visualLinks.removeAll(vLinksToDelete);
        int visualNodesCount = this.visualNodes.size();
        for (Link<Node> link : links) {
            VisualNode vNode1 = null;
            VisualNode vNode2 = null;
            int i = 0;
            while ((i < visualNodesCount) && ((vNode1 == null) || (vNode2 == null))) {
                if (vNode1 == null) {
                    if (link.getFrom().equals(this.visualNodes.get(i).getNode())) {
                        vNode1 = this.visualNodes.get(i);
                    }
                }
                if (vNode2 == null) {
                    if (link.getTo().equals(this.visualNodes.get(i).getNode())) {
                        vNode2 = this.visualNodes.get(i);
                    }
                }
                i++;
            }
            if ((vNode1 != null) && (vNode2 != null)) {
                this.visualLinks.add(new VisualLink(link, vNode1, vNode2));
            }
        }
    }
    
    /**
     * Returns whether one of the ends of the link is the node of one of the given visual nodes.
     */
    private static boolean containsNodeToDelete(Link<Node> linkToCheck, List<VisualNode> vNodesToDelete) {
        
        for (VisualNode vNode : vNodesToDelete)
            if (linkToCheck.contains(vNode.getNode()))
                return true;
        
        return false;
    }
    
    /**
     * Returns whether the nodes are set to show their title instead of their name.
     */
    public boolean getByTitle() {
        return this.byTitle;
    }
    
    /**
     * Sets, here and in every visual node, whether the nodes are to show their title instead of their
     * name. Painting does not read this value: the nodes always show their name.
     *
     * @param value true for the title, false for the name.
     */
    public void setByTitle(boolean value) {
        
        if (this.byTitle != value) {
            this.byTitle = value;
        }
        for (VisualNode node : this.visualNodes) {
            node.setByTitle(value);
        }
        
    }
    
    /**
     * Replaces the list of visual nodes with a new one ordered by these criteria:
     * first, the selected nodes, and then the rest; within each group, the nodes
     * in descending order of relevance.
     */
    public void reorderVisualNodes() {
        ArrayList<VisualNode> nodesSelected = new ArrayList<VisualNode>();
        ArrayList<VisualNode> nodesUnselected = new ArrayList<VisualNode>();
        
        for (VisualNode node : this.visualNodes) {
            if (node.isSelected()) {
                nodesSelected.add(node);
            } else {
                nodesUnselected.add(node);
            }
        }
        
        int selected = nodesSelected.size();
        int counter1 = 0;
        ArrayList<VisualNode> newList = new ArrayList<VisualNode>();
        int selPos = 0;
        while (counter1 < selected) {
            VisualNode candidate = null;
            double highestRelevance = -1;
            for (int i = 0; i < nodesSelected.size(); i++) {
                double relevance = nodesSelected.get(i).getNode().getRelevance();
                if (relevance > highestRelevance) {
                    highestRelevance = relevance;
                    candidate = nodesSelected.get(i);
                }
            }
            newList.add(selPos, candidate);
            selPos++;
            nodesSelected.remove(candidate);
            counter1++;
        }
        
        int unselected = nodesUnselected.size();
        int counter2 = 0;
        while (counter2 < unselected) {
            VisualNode candidate = null;
            double highestRelevance = -1;
            for (int i = 0; i < nodesUnselected.size(); i++) {
                double relevance = nodesUnselected.get(i).getNode().getRelevance();
                if (relevance > highestRelevance) {
                    highestRelevance = relevance;
                    candidate = nodesUnselected.get(i);
                }
            }
            newList.add(selPos, candidate);
            selPos++;
            nodesUnselected.remove(candidate);
            counter2++;
        }
        this.visualNodes = newList;
    }
    
    /**
     * Checks if is there a node in a position. When several nodes are there, the first one in the list
     * of visual nodes is returned.
     *
     * @param position position to be checked.
     * @param g        graphics where the network is painted.
     *
     * @return if there is a node in the position, returns it,
     * else, returns null.
     */
    public VisualNode whatNodeInPosition(Point2D.Double position, Graphics2D g) {
        VisualNode nodeFound = null;
        int index = 0, length = this.visualNodes.size();
        while ((nodeFound == null) && (index < length)) {
            VisualNode node = this.visualNodes.get(index++);
            if (node.pointIsInsideShape(position, this.networkEditorPanel)) {
                nodeFound = node;
            }
        }
        return nodeFound;
    }
    
    /**
     * Checks if is there a inner box in a position.
     *
     * @param position position to be checked.
     * @param g        graphics where the network is painted.
     *
     * @return if there is a inner box in the position, returns it,
     * else, returns null.
     */
    public InnerBox whatInnerBoxInPosition(Point2D.Double position, Graphics2D g) {
        
        InnerBox innerBoxFound = null;
        int index = 0;
        int nodesLength = this.visualNodes.size();
        while ((innerBoxFound == null) && (index < nodesLength)) {
            VisualNode node = this.visualNodes.get(index++);
            if (node.pointIsInsideShape(position, this.networkEditorPanel)) {
                InnerBox innerBox = node.getInnerBox();
                if (innerBox.pointIsInsideShape(position, this.networkEditorPanel)) {
                    innerBoxFound = innerBox;
                }
            }
        }
        return innerBoxFound;
    }
    
    /**
     * Checks if is there a visual state in a position.
     *
     * @param position position to be checked.
     * @param g        graphics where the network is painted.
     *
     * @return if there is a visual state in the position, returns it,
     * else, returns null.
     */
    public @Nullable VisualState whatStateInPosition(Point2D.Double position, Graphics2D g) {
        for (VisualNode node : this.visualNodes) {
            if (node.pointIsInsideShape(position, this.networkEditorPanel) && node.getInnerBox() instanceof FSVariableBox fsVariableBox) {
                int numStates = node.getInnerBox().getNumStates();
                for (int i = 0; i < numStates; i++) {
                    VisualState state = fsVariableBox.getVisualState(i);
                    if (state.pointIsInsideShape(position, this.networkEditorPanel)) {
                        return state;
                    }
                }
            }
        }
        return null;
    }
    
    /**
     * Checks if is there a link in a position.
     *
     * @param position position to be checked.
     * @param g        graphics where the network is painted.
     *
     * @return if there is a link in the position, returns it,
     * else, returns null.
     */
    public @Nullable VisualLink whatLinkInPosition(Point2D.Double position, Graphics2D g) {
        int index = 0;
        int length = this.visualLinks.size();
        while (index < length) {
            VisualLink link = this.visualLinks.get(index++);
            if (link.pointIsInsideShape(position, this.networkEditorPanel)) {
                return link;
            }
        }
        return null;
        
    }
    
    /**
     * Checks if is there any element in a position: first a node, and then a link.
     *
     * @param position position to be checked.
     * @param g        graphics where the network is painted.
     *
     * @return the node in the position or, if there is none, the link in the
     * position; null if there is neither.
     */
    public VisualElement getElementInPosition(Point2D.Double position, Graphics2D g) {
        VisualElement elementSelected;
        if ((elementSelected = whatNodeInPosition(position, g)) == null) {
            elementSelected = whatLinkInPosition(position, g);
        }
        return elementSelected;
    }
    
    /**
     * Sets the selection state of an element. When the state changes, the selection listeners are
     * notified.
     *
     * @param element  element to be selected/deselected.
     * @param selected new selection state.
     */
    public void setSelectionOfElement(VisualElement element, boolean selected) {
        boolean selectionWasAlreadyDone = selected == element.isSelected();
        if (selected) {
            this.selectedElements.addLast(element);
        } else {
            this.selectedElements.remove(element);
        }
        if (selectionWasAlreadyDone) {
            return;
        }
        notifyObjectsSelected();
        element.setSelected(selected);
    }
    
    /**
     * Sets the selection state of a node.
     *
     * @param node     node to be selected/deselected.
     * @param selected new selection state.
     */
    public void setSelectedNode(VisualNode node, boolean selected) {
        
        setSelectionOfElement(node, selected);
        
    }
    
    /**
     * Sets the selection state of a node identified by its name.
     *
     * @param name     name of the node to be selected/deselected.
     * @param selected new selection state.
     */
    public void setSelectedNode(String name, boolean selected) {
        
        boolean found = false;
        int i = 0, l = this.visualNodes.size();
        
        while (!found && (i < l)) {
            if (this.visualNodes.get(i).getNode().getName().equals(name)) {
                setSelectionOfElement(this.visualNodes.get(i), selected);
                found = true;
            } else {
                i++;
            }
        }
        
    }
    
    /**
     * Sets the selection state of a link.
     *
     * @param link     link to be selected/deselected.
     * @param selected new selection state.
     */
    private void setSelectedLink(VisualLink link, boolean selected) {
        
        setSelectionOfElement(link, selected);
        
    }
    
    /**
     * Sets the selection state of a link.
     *
     * @param link     link to be selected/deselected.
     * @param selected new selection state.
     */
    public void setSelectedLink(Link<Node> link, boolean selected) {
        int i = 0;
        VisualLink visualLink = null;
        while (visualLink == null && i < this.visualLinks.size()) {
            if (this.visualLinks.get(i).getLink().equals(link)) {
                visualLink = this.visualLinks.get(i);
            }
            ++i;
        }
        if (visualLink != null) {
            setSelectionOfElement(visualLink, selected);
        }
    }
    
    /**
     * Selects or deselects all nodes.
     *
     * @param selected new selection state.
     */
    public void setSelectedAllNodes(boolean selected) {
        for (VisualNode node : this.visualNodes) {
            setSelectionOfElement(node, selected);
        }
        if (!selected) {
            this.selectedElements.removeIf(VisualNode.class::isInstance);
        }
        
    }
    
    /**
     * Selects or deselects all links.
     *
     * @param selected new selection state.
     */
    private void setSelectedAllLinks(boolean selected) {
        for (VisualLink link : this.visualLinks) {
            setSelectionOfElement(link, selected);
        }
        if (!selected) {
            this.selectedElements.removeIf(VisualLink.class::isInstance);
        }
    }
    
    /**
     * Selects or deselects all nodes and links.
     *
     * @param selected new selection state.
     */
    public void setSelectedAllObjects(boolean selected) {
        setSelectedAllNodes(selected);
        setSelectedAllLinks(selected);
    }
    
    /**
     * Moves the position where some nodes are drawn an amount in both axis, without
     * changing the coordinates stored in the nodes. A node is not moved when one of
     * its coordinates would go below zero, or further below zero if it already was.
     *
     * @param diffX    X-axis movement.
     * @param diffY    Y-axis movement.
     * @param selected if true, only the selected nodes are moved; if false, all
     *                 nodes are moved.
     */
    private void moveNodes(double diffX, double diffY, boolean selected) {
        for (VisualNode node : this.visualNodes) {
            if (!selected || (node.isSelected())) {
                Point2D.Double originalPosition = node.getTemporalPosition();
                double newPosX = originalPosition.getX() + diffX;
                double newPosY = originalPosition.getY() + diffY;
                boolean isValidPlace = newPosX >= Math.min(originalPosition.getX(), 0) && newPosY >= Math.min(originalPosition.getY(), 0);
                if (isValidPlace) {
                    node.setTemporalPosition(new Point2D.Double(newPosX, newPosY));
                    this.networkEditorPanel.repaint();
                }
            }
        }
        
    }
    
    /**
     * Moves the position where the selected nodes are drawn an amount in both axis,
     * without changing the coordinates stored in the nodes. A node is not moved when
     * one of its coordinates would go below zero, or further below zero if it already was.
     *
     * @param diffX X-axis movement.
     * @param diffY Y-axis movement.
     */
    public void moveSelectedElements(double diffX, double diffY) {
        moveSelectedNodes(diffX, diffY);
    }
    
    /**
     * Moves the position where the selected nodes are drawn an amount in both axis.
     *
     * @param diffX X-axis movement.
     * @param diffY Y-axis movement.
     */
    private void moveSelectedNodes(double diffX, double diffY) {
        
        moveNodes(diffX, diffY, true);
        
    }
    
    /**
     * Moves the position where all the nodes are drawn an amount in both axis, without
     * changing the coordinates stored in the nodes. A node is not moved when one of
     * its coordinates would go below zero, or further below zero if it already was.
     *
     * @param diffX X-axis movement.
     * @param diffY Y-axis movement.
     */
    protected void moveAllNodes(double diffX, double diffY) {
        
        moveNodes(diffX, diffY, false);
        
    }
    
    /**
     * Selects the nodes and links that are inside the selection rectangle and deselects
     * the ones that are outside. The links between two selected nodes are selected too.
     *
     * @param selection object that manages the selection.
     * @param g         graphics where the network is painted.
     */
    private void selectElementsInsideSelection(SelectionRectangle selection, Graphics2D g) {
        setSelectedAllNodes(false);
        setSelectedAllLinks(false);
        // Select nodes
        ArrayList<VisualNode> selectedVisualNodes = new ArrayList<VisualNode>();
        for (VisualNode node : this.visualNodes) {
            if (selection.containsNode(node, g)) {
                setSelectionOfElement(node, true);
                selectedVisualNodes.add(node);
            }
        }
        // Select links
        for (VisualLink link : this.visualLinks) {
            if (selection.containsShape(link.getShape(g))) {
                setSelectionOfElement(link, true);
            }
        }
        // Select links of nodes
        for (VisualLink selectedLink : getLinksOfNodes(selectedVisualNodes, true)) {
            setSelectionOfElement(selectedLink, true);
        }
    }
    
    /**
     * Returns a new list with, for each selected node, its node and the coordinates
     * stored in it.
     *
     * @return list where are the moved nodes information.
     */
    public List<MovedNodeInfo> fillActualNodesMovedInfo() {
        
        List<MovedNodeInfo> movedNodes = new ArrayList<MovedNodeInfo>();
        
        for (VisualNode node : this.visualNodes) {
            if (node.isSelected()) {
                movedNodes.add(new MovedNodeInfo(node.getNode(), node.getPosition()));
            }
        }
        
        return movedNodes;
        
    }
    
    /**
     * Replaces, in each element, the position filled by {@link #fillActualNodesMovedInfo()}
     * with the difference between the coordinates now stored in the node and that position.
     *
     * @param movedNodes list where is saved the moved nodes information.
     */
    public static void fillDifferencesNodesMovedInfo(List<MovedNodeInfo> movedNodes) {
        
        for (MovedNodeInfo movedNode : movedNodes) {
            Node node = movedNode.getNode();
            movedNode.setDiffPosition(new Point2D.Double(node.getCoordinateX() - movedNode.getDiffPosition().getX(),
                                                         node.getCoordinateY() - movedNode.getDiffPosition().getY()));
        }
        
    }
    
    /**
     * Returns a new list with the selected visual nodes, in the order of the list
     * of visual nodes.
     *
     * @return the selected visual nodes.
     */
    public List<VisualNode> selectedVisualNodes() {
        return this.visualNodes.stream()
                               .filter(VisualElement::isSelected)
                               .collect(Collectors.toList());
        
    }
    
    /**
     * This method returns a list containing all the nodes in the network.
     *
     * @return a list containing all the nodes in the network.
     */
    public List<VisualNode> getAllNodes() {
        return this.visualNodes;
    }
    
    /**
     * This method returns a list that contains all the links that leave of or
     * arrive in one node of the list of nodes passed as parameter.
     *
     * @param nodes        list of nodes whose links are returned.
     * @param onlyBothEnds returns only those links whose two ends are in the list
     *
     * @return a list of links related to the nodes.
     */
    private List<VisualLink> getLinksOfNodes(List<VisualNode> nodes, boolean onlyBothEnds) {
        ArrayList<VisualLink> links = new ArrayList<VisualLink>();
        int l = nodes.size();
        for (VisualLink visualLink : this.visualLinks) {
            boolean found = false;
            boolean foundSource = false;
            boolean foundDestination = false;
            int i = 0;
            while (!found && (i < l)) {
                foundSource |= visualLink.getSourceNode().equals(nodes.get(i));
                foundDestination |= visualLink.getDestinationNode().equals(nodes.get(i));
                found = (onlyBothEnds) ? foundSource && foundDestination : foundSource || foundDestination;
                if (found) {
                    links.add(visualLink);
                } else {
                    i++;
                }
            }
        }
        return links;
    }
    
    public List<VisualLink> getVisualLinks() {
        return this.visualLinks;
    }
    
    /**
     * This method returns a list that contains all the links that leave of or
     * arrive in one node of the list of nodes passed as parameter.
     *
     * @param nodes list of nodes whose links are returned.
     *
     * @return a list of links related to the nodes.
     */
    public List<VisualLink> getLinksOfNodes(List<VisualNode> nodes) {
        return getLinksOfNodes(nodes, false);
    }
    
    /**
     * Adds a listener that is notified each time a node or link is selected or deselected.
     *
     * @param listener listener to be added.
     */
    public void addSelectionListener(SelectionListener listener) {
        this.selectionListeners.add(listener);
    }
    
    /**
     * This method returns a new list containing the selected nodes, in the order in
     * which they were selected.
     *
     * @return a list containing the selected nodes.
     */
    public List<VisualNode> getSelectedNodes() {
        return new ArrayList<>(getSelectedElementsOf(VisualNode.class).toList());
    }
    
    /**
     * Returns the node selected last, or null if no node is selected.
     */
    public VisualNode getLastSelectedNode() {
        return getSelectedElementOf(VisualNode.class);
    }
    
    private <T extends VisualElement> Stream<T> getSelectedElementsOf(Class<? extends T> type) {
        return this.selectedElements.stream()
                                    .filter(type::isInstance)
                                    .map(type::cast);
    }
    
    private <T extends VisualElement> @Nullable T getSelectedElementOf(Class<T> type) {
        var selectedElements = this.getSelectedElementsOf(type).toList();
        if (selectedElements.isEmpty()) {
            return null;
        }
        return selectedElements.getLast();
    }
    
    /**
     * This method returns a new list containing the selected links, in the order in
     * which they were selected.
     *
     * @return a list containing the selected links.
     */
    public List<VisualLink> getSelectedLinks() {
        return new ArrayList<VisualLink>(getSelectedElementsOf(VisualLink.class).toList());
    }
    
    /**
     * Returns the link selected last, or null if no link is selected.
     */
    public VisualLink getLastSelectedLink() {
        return getSelectedElementOf(VisualLink.class);
    }
    
    /**
     * Calls {@link SelectionListener#objectsSelected()} on every registered selection listener.
     */
    private void notifyObjectsSelected() {
        
        for (SelectionListener listener : this.selectionListeners) {
            listener.objectsSelected();
        }
    }
    
    /**
     * Returns the network that is painted by this object.
     *
     * @return network which is painted.
     */
    public ProbNet getNetwork() {
        return this.probNet;
    }
    
    public PNESupport getpNESupport() {
        //review method
        return this.probNet.getPNESupport();
        
    }
    
    @Override public void afterEditExecutes(PNEdit edit) {
        constructVisualInfo();
    }
    
    /**
     * Replaces the visual nodes of the decision nodes with new ones.
     */
    private void visualDecisionNodeRefresh() {
        reconstructVisualInfo((visualNode, currentNodesToAdd)
                                      -> visualNode.getNode().getNodeType() != NodeType.DECISION);
    }
    
    /**
     * Returns a new visual node for a chance, decision, utility or event node, and null for a
     * super-value node.
     *
     * @param node node whose visual representation is going to be returned.
     *
     * @return the visual representation of the node.
     */
    private VisualNode createVisualNode(Node node) {
        return switch (node.getNodeType()) {
            case CHANCE, DECISION, UTILITY, EVENT -> new VisualNode(node, this);
            default -> null;
        };
    }
    
    @Override public void afterUndoingEdit(PNEdit edit) {
        refreshUI();
    }
    
    @Override public void afterRedoingEdit(PNEdit edit) {
        refreshUI();
    }
    
    private void refreshUI() {
        constructVisualInfo();
        if (getWorkingMode() != NetworkEditorPanel.WorkingMode.INFERENCE) {
            visualDecisionNodeRefresh();
        }
    }
    
    /**
     * Inverts the selection state of the node in the position or, if there is no node, of the link in
     * the position. The rest of the selection does not change.
     *
     * @param cursorPosition the cursor position
     * @param g              graphics where the network is painted
     */
    public void addToSelection(Point2D.Double cursorPosition, Graphics2D g) {
        VisualNode node;
        VisualLink link;
        if ((node = whatNodeInPosition(cursorPosition, g)) != null) {
            setSelectedNode(node, !node.isSelected());
        } else if ((link = whatLinkInPosition(cursorPosition, g)) != null) {
            setSelectedLink(link, !link.isSelected());
        }
    }
    
    /**
     * Selects the node in the position or, if there is no node, the link in the position. If that
     * element was not selected, the rest of the selection is cleared first; if there is no element in
     * the position, the whole selection is cleared.
     *
     * @param cursorPosition the cursor position
     * @param g              graphics where the network is painted
     *
     * @return the element in the position, or null if there is none
     */
    public @Nullable VisualElement selectElementInPosition(Point2D.Double cursorPosition, Graphics2D g) {
        VisualNode node = whatNodeInPosition(cursorPosition, g);
        if (node != null) {
            if (!node.isSelected()) {
                setSelectedAllObjects(false);
                setSelectedNode(node, true);
            }
            return node;
        }
        VisualLink link = whatLinkInPosition(cursorPosition, g);
        if (link != null) {
            if (!link.isSelected()) {
                setSelectedAllObjects(false);
                setSelectedLink(link, true);
            }
            return link;
        }
        setSelectedAllObjects(false);
        return null;
    }
    
    /**
     * Returns the visual node of {@code node}, or null if it has none.
     */
    public VisualNode getVisualNodeOf(Node node) {
        return this.visualNodes.stream().filter(visualNode -> visualNode.getNode() == node).findFirst().orElse(null);
    }
    
    /**
     * The role of the nodes links are created from: {@code PARENT} when the new links go from them to
     * the node under the cursor, {@code CHILD} when they go from the node under the cursor to them.
     */
    public enum LinkCreationSourceDirection {
        PARENT, CHILD;
    }
    
    public boolean isLinkCreation() {
        return !this.newLinks.isEmpty();
    }
    
    /**
     * Starts creating links between each of {@code selectedNodes} and the node that will be under the
     * cursor, with an arrow painted between each node and the cursor. Does nothing if links are already
     * being created.
     *
     * @param cursorPosition              the cursor position
     * @param g                           graphics where the network is painted
     * @param linkSourceDirection         whether the selected nodes will be the parents or the children
     *                                    of the new links
     * @param preserveLinkSourceDirection if true, the direction of the previous link creation is kept and
     *                                    {@code linkSourceDirection} is ignored
     * @param selectedNodes               the nodes links are created from
     */
    public void startLinkCreation(Point2D.Double cursorPosition, Graphics2D g, LinkCreationSourceDirection linkSourceDirection, boolean preserveLinkSourceDirection, List<VisualNode> selectedNodes) {
        if (isLinkCreation()) {
            return;
        }
        if (!preserveLinkSourceDirection) {
            newLinksSourceDirection = linkSourceDirection;
        }
        selectedNodes.stream().map(node -> {
            Rectangle2D nodeBounds = node.getShape(g).getBounds2D();
            Point2D.Double nodePoint = new Point2D.Double(nodeBounds.getCenterX(), nodeBounds.getCenterY());
            return new NewLinkInfo(
                    new VisualArrow(switch (this.newLinksSourceDirection) {
                        case PARENT -> nodePoint;
                        case CHILD -> cursorPosition;
                    }, switch (this.newLinksSourceDirection) {
                        case PARENT -> cursorPosition;
                        case CHILD -> nodePoint;
                    }, true),
                    node
            );
        }).forEach(this.newLinks::add);
        updateLinkCreation(cursorPosition, g);
    }
    
    /**
     * Moves the arrows of the links being created to {@code position}, and colours each one according
     * to whether there is a node in the position and, if there is, whether adding the link would meet
     * the constraints of the network. An arrow from a node to itself is made transparent when the
     * network does not allow self-loops.
     */
    public void updateLinkCreation(Point2D.Double position, Graphics2D g) {
        if (this.newLinks.isEmpty()) {
            return;
        }
        @Nullable VisualNode destinationNode = whatNodeInPosition(position, g);
        var multiAddLinkEdit = generateMultiAddLinkInCreation(destinationNode);
        var addLinks = multiAddLinkEdit.getEdits()
                                       .filter(AddLinkEdit.class::isInstance)
                                       .map(AddLinkEdit.class::cast)
                                       .toList();
        for (NewLinkInfo newLink : this.newLinks) {
            var linkSource = newLink.source;
            var linkArrow = newLink.arrow;
            if (linkSource == destinationNode && probNet.hasConstraintOfClass(NoSelfLoop.class)) {
                linkArrow.setLinkColor(GUIColors.General.TRANSPARENT);
                continue;
            }
            try {
                Tuple2Record<Point2D.Double, Point2D.Double> points = VisualLink.shortenedPoints(g, linkSource, destinationNode, position);
                switch (this.newLinksSourceDirection) {
                    case PARENT -> {
                        linkArrow.setStartPoint(points.v0());
                        linkArrow.setEndPoint(points.v1());
                    }
                    case CHILD -> {
                        linkArrow.setStartPoint(points.v1());
                        linkArrow.setEndPoint(points.v0());
                    }
                }
                linkArrow.setSelfLoop(linkSource == destinationNode);
            } catch (VisualLink.LinkCannotBePaintedException e) {
                //Do not update positions
            }
            var addLinkEdit = addLinks.stream()
                                      .filter(switch (this.newLinksSourceDirection) {
                                          case PARENT ->
                                                  (Predicate<AddLinkEdit>) linkEdit -> linkEdit.getNodeFrom() == newLink.source.getNode();
                                          case CHILD ->
                                                  (Predicate<AddLinkEdit>) linkEdit -> linkEdit.getNodeTo() == newLink.source.getNode();
                                      })
                                      .findFirst()
                                      .orElse(null);
            linkArrow.setLinkColor(addLinkEdit == null ? GUIColors.Network.Link.Creation.FOREGROUND_ON_SELECTS_NOTHING : addLinkEdit.constraintsWillBeMet() ? GUIColors.Network.Link.Creation.FOREGROUND_ON_SELECTS_SUCCESS : GUIColors.Network.Link.Creation.FOREGROUND_ON_SELECTS_FAILURE);
        }
        
        
    }
    
    /**
     * Adds to the network, in one edit, the links being created to or from the node in {@code point},
     * and ends link creation. If there is no node in {@code point}, ends link creation without adding
     * anything.
     *
     * @param point the point where the mouse button was released
     * @param g     graphics where the network is painted
     *
     * @throws DoEditException if the edit fails; link creation then does not end and, in the
     *                         {@code PARENT} direction, the arrow of the link that failed is coloured
     *                         as a failure
     */
    public void finishLinkCreation(Point2D.Double point, Graphics2D g) throws DoEditException {
        @Nullable VisualNode newLinkDestination = whatNodeInPosition(point, g);
        if (this.newLinks.isEmpty() || newLinkDestination == null) {
            cancelLinkCreation();
            return;
        }
        try {
            MultiAddLinkEdit multiAddLinkEdit = generateMultiAddLinkInCreation(newLinkDestination);
            if (multiAddLinkEdit.getEdits().findFirst().isPresent()) {
                multiAddLinkEdit.executeEdit();
            }
        } catch (DoEditException e) {
            if (e.failedEdit instanceof AddLinkEdit failedAddLinkEdit) {
                var failedLink = this.newLinks.stream()
                                              .filter(newLinkInfo -> newLinkInfo.source.getNode() == failedAddLinkEdit.getNodeFrom())
                                              .findFirst()
                                              .get();
                failedLink.arrow.setLinkColor(GUIColors.Network.Link.Creation.FOREGROUND_ON_SELECTS_FAILURE);
            }
            throw e;
        }
        cancelLinkCreation();
    }
    
    private @NotNull MultiAddLinkEdit generateMultiAddLinkInCreation(@Nullable VisualNode destinationNode) {
        List<Node> sources = this.newLinks.stream()
                                          .map(newLinkInfo -> newLinkInfo.source()
                                                                         .getNode())
                                          .toList();
        List<Node> destinations = destinationNode == null ? Collections.emptyList() : List.of(destinationNode.getNode());
        var multiAddLinkEdit = new MultiAddLinkEdit(this.probNet, switch (this.newLinksSourceDirection) {
            case PARENT -> sources;
            case CHILD -> destinations;
        }, switch (this.newLinksSourceDirection) {
            case PARENT -> destinations;
            case CHILD -> sources;
        }, true);
        return multiAddLinkEdit;
    }
    
    /**
     * Swaps the direction of the links being created between {@code PARENT} and {@code CHILD}, and
     * repaints their arrows for the cursor in {@code point}.
     */
    public void toggleLinkCreationSource(Point2D.Double point) {
        this.newLinksSourceDirection = switch (this.newLinksSourceDirection) {
            case PARENT -> LinkCreationSourceDirection.CHILD;
            case CHILD -> LinkCreationSourceDirection.PARENT;
        };
        updateLinkCreation(point, (Graphics2D) this.networkEditorPanel.getGraphics());
    }
    
    public void cancelLinkCreation() {
        this.newLinks.clear();
        this.networkEditorPanel.repaint();
    }
    
    
    public void startSelectionRectangle(Point2D.Double position) {
        this.selection = new SelectionRectangle();
        this.selection.initSelection(position, 0, 0);
    }
    
    /**
     * Gives the selection rectangle a size of zero, so that it is not painted; the selection made with
     * it remains.
     */
    public void finishSelectionRectangle(Point2D.Double position) {
        this.selection.clearSelectionSquare();
    }
    
    /**
     * Grows the selection rectangle by the given amounts and selects exactly the nodes and links inside
     * it, together with the links between two selected nodes.
     */
    public void updateSelectionRectangle(double diffX, double diffY, Graphics2D g) {
        this.selection.setSize(this.selection.getWidth() + diffX, this.selection.getHeight() + diffY);
        selectElementsInsideSelection(this.selection, g);
    }
    
    boolean isPropagationActive() {
        return this.isPropagationActive;
    }
    
    public void setPropagationActive(boolean isPropagationActive) {
        this.isPropagationActive = isPropagationActive;
    }
    
    public NetworkEditorPanel.WorkingMode getWorkingMode() {
        return this.workingMode;
    }
    
    public void setWorkingMode(NetworkEditorPanel.WorkingMode workingMode) {
        this.workingMode = workingMode;
    }
    
    //TODO OOPN end
    
    public boolean isSelected(VisualElement element) {
        return this.selectedElements.contains(element);
    }
    
    /**
     * This method copies the selected nodes, and the selected links between two of them, to the
     * clipboard. They are taken from a deep copy of the network, so that later changes to the network do
     * not reach the clipboard. Does nothing if no node is selected.
     *
     * @param cut if true, all the selected nodes and links are then removed from the network.
     * @param clipboardAssistant the clipboard the content is copied to.
     */
    public void exportToClipboard(boolean cut, EditorPanelClipboardAssistant clipboardAssistant) {
        List<Node> selectedNodes = this
                .getSelectedNodes().stream().map(VisualNode::getNode).toList();
        List<Link<Node>> selectedLinks = this
                .getSelectedLinks().stream().map(VisualLink::getLink)
                .filter(link -> selectedNodes.contains(link.getFrom()) && selectedNodes.contains(link.getTo()))
                .toList();
        SelectedContent copiedContent = new SelectedContent(selectedNodes, selectedLinks);
        if (!copiedContent.isEmpty()) {
            clipboardAssistant.copyToClipboard(this.takenFromACopyOfTheNetwork(copiedContent));
            if (cut) {
                this.removeSelectedObjects();
            }
        }
    }

    /**
     * The same nodes and links, taken from a deep copy of the network, so that what is done to the network
     * after copying does not reach the clipboard.
     */
    private SelectedContent takenFromACopyOfTheNetwork(SelectedContent content) {
        ProbNet copy = this.probNet.deepCopy();
        List<Node> nodes = content.nodes().stream().map(node -> copy.getNode(node.getName())).toList();
        List<Link<Node>> links = content.links().stream()
                .map(link -> copy.getLink(copy.getNode(link.getFrom().getName()), copy.getNode(link.getTo().getName()),
                                          link.isDirected()))
                .toList();
        return new SelectedContent(nodes, links);
    }
    
    /**
     * Removes the selected nodes and links from the network in one edit, which also removes the links of
     * the removed nodes, and deselects everything.
     *
     * @throws UnrecoverableException if the edit fails.
     */
    public void removeSelectedObjects() {
        try {
            new RemoveSelectedEdit(this).executeEdit();
            this.setSelectedAllObjects(false);
        } catch (DoEditException e) {
            throw new UnrecoverableException(e);
        }
    }
    
}
