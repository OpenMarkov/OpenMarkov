/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.action;

import networks.Networks;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.StateAction;
import org.openmarkov.core.action.base.linkEdits.AddLinkEdit;
import org.openmarkov.core.action.base.linkEdits.InvertLinkAndUpdatePotentialsEdit;
import org.openmarkov.core.action.base.linkEdits.InvertLinkEdit;
import org.openmarkov.core.action.base.linkEdits.OrientLinkEdit;
import org.openmarkov.core.action.base.linkEdits.RemoveLinkEdit;
import org.openmarkov.core.action.core.AddNodeEdit;
import org.openmarkov.core.action.core.DecisionCriteriaEdit;
import org.openmarkov.core.action.core.NetworkAgentEdit;
import org.openmarkov.core.action.core.NodeAgentEdit;
import org.openmarkov.core.action.core.NodeAlwaysObservedEdit;
import org.openmarkov.core.action.core.NodeBaseNameEdit;
import org.openmarkov.core.action.core.NodeReplaceStatesEdit;
import org.openmarkov.core.action.core.NodeStateEdit;
import org.openmarkov.core.action.core.PurposeEdit;
import org.openmarkov.core.action.core.SetPotentialEdit;
import org.openmarkov.core.action.core.TimeSliceEdit;
import org.openmarkov.core.action.core.VariableTypeEdit;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.PurposeType;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.StringWithProperties;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.constraint.MaxNumParents;
import org.openmarkov.core.model.network.constraint.ModelNetworkConstraint;
import org.openmarkov.core.model.network.constraint.OnlyContinuousVariables;
import org.openmarkov.core.model.network.constraint.OnlyDiscreteVariables;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.potential.plugin.PotentialUtils;
import org.openmarkov.core.model.network.type.DESNetworkType;
import org.openmarkov.core.model.network.type.MarkovNetworkType;
import org.openmarkov.io.probmodel.reader.PGMXReader;
import java.lang.reflect.Field;
import java.net.URL;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Many edits on the sample networks and on two networks made here, always the same and in the same order. A
 * subclass says what is done with each edit.
 *
 * @author Manuel Arias
 */
abstract class EditsOnSampleNetworks {

    private static final int MOST_NODES_TO_UPDATE_POTENTIALS = 25;
    private static final String NETWORKS_FOLDER = "/0_miscellaneous/networks/";

    /** The constraints added to each network, one at a time, because no network type has them. */
    static final Map<String, Function<ProbNet, PNConstraint>> ADDED = new LinkedHashMap<>();

    static {
        ADDED.put("MaxNumParents(2)", network -> new MaxNumParents(2));
        ADDED.put("OnlyDiscreteVariables", network -> new OnlyDiscreteVariables());
        ADDED.put("OnlyContinuousVariables", network -> new OnlyContinuousVariables());
        ADDED.put("ModelNetworkConstraint", network -> new ModelNetworkConstraint(network, false, false, false));
    }

    @FunctionalInterface interface Builder<Built> {
        Built build() throws Exception;
    }

    /** The networks, each with the name that tells it from the others, in the order of those names. */
    static Map<String, Builder<ProbNet>> networks() {
        Map<String, Builder<ProbNet>> networks = new TreeMap<>();
        for (URL url : Networks.getNetworks().filter(url -> url.getPath().endsWith(".pgmx")).toList()) {
            String path = url.getPath();
            networks.put(path.substring(path.indexOf(NETWORKS_FOLDER) + NETWORKS_FOLDER.length()),
                         () -> new PGMXReader().read(url).probNet());
        }
        networks.put("made here: events", EditsOnSampleNetworks::networkOfEvents);
        networks.put("made here: undirected links", EditsOnSampleNetworks::networkOfUndirectedLinks);
        return networks;
    }


    /** Receives each edit: its class, what tells it from the others of that class, and how to build it. */
    abstract void edit(String edit, String arguments, Builder<PNEdit> builder);

    /** As {@link #edit}, for an edit that is only good to ask about: the network has nothing for it to do. */
    void editOnlyToAsk(String edit, String arguments, Builder<PNEdit> builder) {
        edit(edit, arguments, builder);
    }

    static List<Node> sortedNodes(ProbNet network) {
        return network.getNodes().stream().sorted(Comparator.comparing(Node::getName)).toList();
    }

    /** Every edit of the list that is not about a link. */
    final void editsExceptThoseOfLinks(ProbNet network) {
        List<Node> nodes = sortedNodes(network);
        newNodeEdits(network, nodes);
        for (Node node : nodes) {
            nodeEdits(node, nodes);
        }
        agentAndCriterionEdits(network);
    }

    /** Every edit of the list that is about a link. */
    final void linkEdits(ProbNet network, List<Node> nodes) {
        for (Node from : nodes) {
            for (Node to : nodes) {
                Variable origin = from.getVariable();
                Variable destination = to.getVariable();
                String directed = from.getName() + " -> " + to.getName();
                String undirected = from.getName() + " -- " + to.getName();
                edit("AddLinkEdit", directed, () -> new AddLinkEdit(network, origin, destination, true));
                edit("AddLinkEdit", undirected, () -> new AddLinkEdit(network, origin, destination, false));
                Link<Node> arrow = network.getLink(from, to, true);
                Link<Node> line = network.getLink(from, to, false);
                if (arrow != null) {
                    edit("RemoveLinkEdit", directed, () -> new RemoveLinkEdit(network, origin, destination, true));
                    edit("InvertLinkEdit", directed, () -> new InvertLinkEdit(network, origin, destination, true));
                    if (nodes.size() <= MOST_NODES_TO_UPDATE_POTENTIALS) {
                        edit("InvertLinkAndUpdatePotentialsEdit", directed,
                            () -> new InvertLinkAndUpdatePotentialsEdit(network, origin, destination));
                    }
                }
                // Asked for the undirected link of a node with itself, the network gives one of its links
                boolean theLineJoinsThem = line != null && from != to;
                if (theLineJoinsThem) {
                    edit("RemoveLinkEdit", undirected, () -> new RemoveLinkEdit(network, origin, destination, false));
                } else if (line != null) {
                    editOnlyToAsk("RemoveLinkEdit", undirected,
                                  () -> new RemoveLinkEdit(network, origin, destination, false));
                }
                if (theLineJoinsThem) {
                    edit("OrientLinkEdit", directed, () -> new OrientLinkEdit(network, origin, destination, true));
                    edit("OrientLinkEdit", to.getName() + " -> " + from.getName(),
                        () -> new OrientLinkEdit(network, destination, origin, true));
                } else if (arrow != null || line != null) {
                    // A model network only holds directed links, so its constraint only answers about them
                    editOnlyToAsk("OrientLinkEdit", directed, () -> new OrientLinkEdit(network, origin, destination, true));
                    editOnlyToAsk("OrientLinkEdit", to.getName() + " -> " + from.getName(),
                            () -> new OrientLinkEdit(network, destination, origin, true));
                }
            }
        }
    }

    private void newNodeEdits(ProbNet network, List<Node> nodes) {
        List<String> names = nodes.isEmpty() ? List.of("new node", "new node [1]", "")
                                             : List.of("new node", "new node [1]", "", nodes.getFirst().getName());
        for (NodeType nodeType : NodeType.values()) {
            for (VariableType variableType : VariableType.values()) {
                for (String name : names) {
                    edit("AddNodeEdit", nodeType + " " + variableType + " '" + name + "'", () -> {
                        Variable variable = new Variable(name, 2);
                        variable.setVariableType(variableType);
                        return new AddNodeEdit(network, variable, nodeType, null);
                    });
                }
            }
        }
    }

    private void nodeEdits(Node node, List<Node> nodes) {
        String name = node.getName();
        Node other = nodes.getFirst() == node ? nodes.getLast() : nodes.getFirst();
        for (String newName : List.of("", other.getVariable().getBaseName(), "new name")) {
            edit("NodeBaseNameEdit", name + " '" + newName + "'", () -> new NodeBaseNameEdit(node, newName));
        }
        for (int timeSlice : new int[] { 0, 1, Variable.noTemporalTimeSlice }) {
            edit("TimeSliceEdit", name + " " + timeSlice, () -> new TimeSliceEdit(node, timeSlice));
        }
        for (VariableType type : VariableType.values()) {
            edit("VariableTypeEdit", name + " " + type, () -> new VariableTypeEdit(node, type, true));
        }
        for (boolean observed : new boolean[] { true, false }) {
            edit("NodeAlwaysObservedEdit", name + " " + observed, () -> new NodeAlwaysObservedEdit(node, observed));
        }
        for (PurposeType purpose : PurposeType.values()) {
            edit("PurposeEdit", name + " " + purpose.getName(), () -> new PurposeEdit(node, purpose.getName()));
        }
        edit("NodeAgentEdit", name + " new agent",
            () -> new NodeAgentEdit(node, new StringWithProperties("new agent")));
        edit("NodeAgentEdit", name + " none", () -> new NodeAgentEdit(node, null));
        State[] states = node.getVariable().getStates();
        if (states == null || states.length == 0) {
            return;
        }
        edit("NodeStateEdit", name + " add 'new state'",
            () -> new NodeStateEdit(node, StateAction.ADD, 0, "new state"));
        edit("NodeStateEdit", name + " add the first",
            () -> new NodeStateEdit(node, StateAction.ADD, 0, states[0].getName()));
        if (states.length > 1) {
            edit("NodeStateEdit", name + " rename the first as the second",
                () -> new NodeStateEdit(node, StateAction.RENAME, states.length - 1, states[1].getName()));
        }
        edit("NodeReplaceStatesEdit", name + " equal names",
            () -> new NodeReplaceStatesEdit(node, new State[] { new State("same"), new State("same") }));
        edit("NodeReplaceStatesEdit", name + " different names",
            () -> new NodeReplaceStatesEdit(node, new State[] { new State("low"), new State("high") }));
    }

    private void agentAndCriterionEdits(ProbNet network) {
        edit("NetworkAgentEdit", "add 'new agent'",
            () -> new NetworkAgentEdit(network, StateAction.ADD, "new agent", new Object[0][]));
        edit("DecisionCriteriaEdit", "add 'new criterion'",
            () -> new DecisionCriteriaEdit(network, StateAction.ADD, new Criterion("new criterion"), null));
        List<Criterion> criteria = network.getDecisionCriteria();
        if (criteria == null || criteria.isEmpty()) {
            return;
        }
        Criterion first = criteria.getFirst();
        edit("DecisionCriteriaEdit", "add the name of the first",
            () -> new DecisionCriteriaEdit(network, StateAction.ADD, new Criterion(first.getCriterionName()), null));
        edit("DecisionCriteriaEdit", "rename the first as ''",
            () -> new DecisionCriteriaEdit(network, StateAction.RENAME, first, ""));
    }

    /** The class of the violation, that of its constraint and the data it keeps, such as the nodes of a link. */
    static String described(ConstraintViolatedException violation) {
        String data = Arrays.stream(violation.getClass().getFields())
                            .filter(field -> field.getDeclaringClass() == violation.getClass())
                            .sorted(Comparator.comparing(Field::getName))
                            .map(field -> {
                                try {
                                    return field.getName() + "=" + named(field.get(violation));
                                } catch (IllegalAccessException e) {
                                    throw new IllegalStateException(e);
                                }
                            })
                            .collect(Collectors.joining(", "));
        return violation.getClass().getSimpleName() + "@" + violation.constraint.getClass().getSimpleName()
               + "(" + data + ")";
    }

    private static String named(Object value) {
        return switch (value) {
            case null -> "null";
            case Node node -> node.getName();
            case Variable variable -> variable.getName();
            case Criterion criterion -> criterion.getCriterionName();
            case ProbNet network -> "the network";
            case List<?> list -> list.stream().map(EditsOnSampleNetworks::named).toList().toString();
            default -> value.toString();
        };
    }

    /** Start → Middle → X → Y, with an event more, a decision and a utility node; Start is the initial event. */
    private static ProbNet networkOfEvents() throws Exception {
        ProbNet network = new ProbNet(DESNetworkType.getUniqueInstance());
        for (String name : List.of("Start", "Middle", "Other")) {
            Variable event = new Variable(name, "no", "yes");
            event.setVariableType(VariableType.EVENT);
            addNode(network, event, NodeType.EVENT);
        }
        addNode(network, new Variable("X", 2), NodeType.CHANCE);
        addNode(network, new Variable("Y", 2), NodeType.CHANCE);
        addNode(network, new Variable("D", 2), NodeType.DECISION);
        Variable utility = new Variable("U");
        utility.setDecisionCriterion(new Criterion("criterion"));
        addNode(network, utility, NodeType.UTILITY);
        network.getNode("Start").setPurpose(PurposeType.INITIAL_EVENT.getName());
        new AddLinkEdit(network, network.getVariable("Start"), network.getVariable("Middle"), true).executeEdit();
        new AddLinkEdit(network, network.getVariable("Middle"), network.getVariable("X"), true).executeEdit();
        new AddLinkEdit(network, network.getVariable("X"), network.getVariable("Y"), true).executeEdit();
        return network;
    }

    /** A – B – C, and D without links. */
    private static ProbNet networkOfUndirectedLinks() throws Exception {
        ProbNet network = new ProbNet(MarkovNetworkType.getUniqueInstance());
        for (String name : List.of("A", "B", "C", "D")) {
            addNode(network, new Variable(name, 2), NodeType.CHANCE);
        }
        network.addLink(network.getVariable("A"), network.getVariable("B"), false);
        network.addLink(network.getVariable("B"), network.getVariable("C"), false);
        return network;
    }

    private static void addNode(ProbNet network, Variable variable, NodeType nodeType) throws Exception {
        new AddNodeEdit(network, variable, nodeType, null).executeEdit();
        Node node = network.getNode(variable);
        new SetPotentialEdit(node, PotentialUtils.generateDefaultPotential(node)).executeEdit();
    }
}
