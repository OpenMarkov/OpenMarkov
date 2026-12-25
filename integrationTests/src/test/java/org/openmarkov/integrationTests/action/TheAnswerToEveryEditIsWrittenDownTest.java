/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.action;

import networks.Networks;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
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
import org.openmarkov.core.model.network.NetworkSnapshot;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.PurposeType;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.StringWithProperties;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.constraint.ConstraintChecker;
import org.openmarkov.core.model.network.constraint.MaxNumParents;
import org.openmarkov.core.model.network.constraint.ModelNetworkConstraint;
import org.openmarkov.core.model.network.constraint.OnlyContinuousVariables;
import org.openmarkov.core.model.network.constraint.OnlyDiscreteVariables;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.potential.plugin.PotentialUtils;
import org.openmarkov.core.model.network.type.DESNetworkType;
import org.openmarkov.core.model.network.type.MarkovNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import java.io.Writer;
import java.lang.reflect.Field;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Writes to the file named by the system property {@code editDecisions.out} whether each of many edits on many
 * networks would be accepted, and otherwise what refuses it. No edit is done. The files written before and after a
 * change in the code are equal if the change alters no answer. Without the property it does nothing.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.SLOW)
@EnabledIfSystemProperty(named = "editDecisions.out", matches = ".+")
class TheAnswerToEveryEditIsWrittenDownTest {

    private static final int MOST_NODES = 60;
    private static final int MOST_NODES_TO_UPDATE_POTENTIALS = 25;
    private static final String NETWORKS_FOLDER = "/0_miscellaneous/networks/";

    /** The constraints added to each network, one at a time, because no network type has them. */
    private static final Map<String, Function<ProbNet, PNConstraint>> ADDED = new LinkedHashMap<>();

    static {
        ADDED.put("MaxNumParents(2)", network -> new MaxNumParents(2));
        ADDED.put("OnlyDiscreteVariables", network -> new OnlyDiscreteVariables());
        ADDED.put("OnlyContinuousVariables", network -> new OnlyContinuousVariables());
        ADDED.put("ModelNetworkConstraint", network -> new ModelNetworkConstraint(network, false, false, false));
    }

    @FunctionalInterface private interface Builder<Built> {
        Built build() throws Exception;
    }

    @Test void theAnswerToEveryEditIsWrittenDown() throws Exception {
        Map<String, Builder<ProbNet>> networks = networks();
        // In parallel, but written in the order of the names
        List<String> answers = networks.entrySet().stream().toList().parallelStream()
                                       .map(network -> new Questions().about(network.getKey(), network.getValue()))
                                       .toList();
        try (Writer writer = Files.newBufferedWriter(Path.of(System.getProperty("editDecisions.out")))) {
            for (String answer : answers) {
                writer.write(answer);
            }
        }
    }

    private static Map<String, Builder<ProbNet>> networks() {
        Map<String, Builder<ProbNet>> networks = new TreeMap<>();
        for (URL url : Networks.getNetworks().filter(url -> url.getPath().endsWith(".pgmx")).toList()) {
            String path = url.getPath();
            networks.put(path.substring(path.indexOf(NETWORKS_FOLDER) + NETWORKS_FOLDER.length()),
                         () -> new PGMXReader().read(url).probNet());
        }
        networks.put("made here: events", TheAnswerToEveryEditIsWrittenDownTest::networkOfEvents);
        networks.put("made here: undirected links", TheAnswerToEveryEditIsWrittenDownTest::networkOfUndirectedLinks);
        return networks;
    }

    /** The questions about one network and their answers. */
    private static final class Questions {

        private final StringBuilder out = new StringBuilder();
        private String networkName;

        String about(String name, Builder<ProbNet> source) {
            try {
                askAboutTheNetwork(name, source);
            } catch (Exception e) {
                throw new IllegalStateException("asking about " + name, e);
            }
            return this.out.toString();
        }

        private void askAboutTheNetwork(String name, Builder<ProbNet> source) throws Exception {
            ProbNet network;
            try {
                network = source.build();
            } catch (Exception e) {
                this.out.append(name + "\tNOT READ\t" + e.getClass().getSimpleName() + "\n");
                return;
            }
            if (network.getNumNodes() > MOST_NODES) {
                return;
            }
            this.networkName = name;
            askEveryEdit(network);
            for (Map.Entry<String, Function<ProbNet, PNConstraint>> added : ADDED.entrySet()) {
                ProbNet constrained = source.build();
                constrained.addConstraint(added.getValue().apply(constrained));
                this.networkName = name + " + " + added.getKey();
                if (added.getKey().equals("OnlyDiscreteVariables") || added.getKey().equals("OnlyContinuousVariables")) {
                    askEveryEditExceptThoseOfLinks(constrained); // these two constraints look at no link
                } else {
                    askEveryEdit(constrained);
                }
            }
        }

        private void askEveryEdit(ProbNet network) {
            NetworkSnapshot before = NetworkSnapshot.of(network);
            askAboutLinks(network, sortedNodes(network));
            assertUnchanged(before);
            askEveryEditExceptThoseOfLinks(network);
        }

        private void askEveryEditExceptThoseOfLinks(ProbNet network) {
            NetworkSnapshot before = NetworkSnapshot.of(network);
            List<Node> nodes = sortedNodes(network);
            askAboutNewNodes(network, nodes);
            for (Node node : nodes) {
                askAboutTheNode(node, nodes);
            }
            askAboutAgentsAndCriteria(network);
            assertUnchanged(before);
        }

        private static List<Node> sortedNodes(ProbNet network) {
            return network.getNodes().stream().sorted(Comparator.comparing(Node::getName)).toList();
        }

        private void assertUnchanged(NetworkSnapshot before) {
            assertTrue(before.takeAgain().changeSince(before).isEmpty(), "asking has changed " + this.networkName);
        }

        private void askAboutLinks(ProbNet network, List<Node> nodes) {
            for (Node from : nodes) {
                for (Node to : nodes) {
                    Variable origin = from.getVariable();
                    Variable destination = to.getVariable();
                    String directed = from.getName() + " -> " + to.getName();
                    String undirected = from.getName() + " -- " + to.getName();
                    ask("AddLinkEdit", directed, () -> new AddLinkEdit(network, origin, destination, true));
                    ask("AddLinkEdit", undirected, () -> new AddLinkEdit(network, origin, destination, false));
                    Link<Node> arrow = network.getLink(from, to, true);
                    Link<Node> line = network.getLink(from, to, false);
                    if (arrow != null) {
                        ask("RemoveLinkEdit", directed, () -> new RemoveLinkEdit(network, origin, destination, true));
                        ask("InvertLinkEdit", directed, () -> new InvertLinkEdit(network, origin, destination, true));
                        if (nodes.size() <= MOST_NODES_TO_UPDATE_POTENTIALS) {
                            ask("InvertLinkAndUpdatePotentialsEdit", directed,
                                () -> new InvertLinkAndUpdatePotentialsEdit(network, origin, destination));
                        }
                    }
                    if (line != null) {
                        ask("RemoveLinkEdit", undirected, () -> new RemoveLinkEdit(network, origin, destination, false));
                    }
                    // A model network only holds directed links, so its constraint only answers about them
                    if (arrow != null || line != null) {
                        ask("OrientLinkEdit", directed, () -> new OrientLinkEdit(network, origin, destination, true));
                        ask("OrientLinkEdit", to.getName() + " -> " + from.getName(),
                            () -> new OrientLinkEdit(network, destination, origin, true));
                    }
                }
            }
        }

        private void askAboutNewNodes(ProbNet network, List<Node> nodes) {
            List<String> names = nodes.isEmpty() ? List.of("new node", "new node [1]", "")
                                                 : List.of("new node", "new node [1]", "", nodes.getFirst().getName());
            for (NodeType nodeType : NodeType.values()) {
                for (VariableType variableType : VariableType.values()) {
                    for (String name : names) {
                        ask("AddNodeEdit", nodeType + " " + variableType + " '" + name + "'", () -> {
                            Variable variable = new Variable(name, 2);
                            variable.setVariableType(variableType);
                            return new AddNodeEdit(network, variable, nodeType, null);
                        });
                    }
                }
            }
        }

        private void askAboutTheNode(Node node, List<Node> nodes) {
            String name = node.getName();
            Node other = nodes.getFirst() == node ? nodes.getLast() : nodes.getFirst();
            for (String newName : List.of("", other.getVariable().getBaseName(), "new name")) {
                ask("NodeBaseNameEdit", name + " '" + newName + "'", () -> new NodeBaseNameEdit(node, newName));
            }
            for (int timeSlice : new int[] { 0, 1, Variable.noTemporalTimeSlice }) {
                ask("TimeSliceEdit", name + " " + timeSlice, () -> new TimeSliceEdit(node, timeSlice));
            }
            for (VariableType type : VariableType.values()) {
                ask("VariableTypeEdit", name + " " + type, () -> new VariableTypeEdit(node, type, true));
            }
            for (boolean observed : new boolean[] { true, false }) {
                ask("NodeAlwaysObservedEdit", name + " " + observed, () -> new NodeAlwaysObservedEdit(node, observed));
            }
            for (PurposeType purpose : PurposeType.values()) {
                ask("PurposeEdit", name + " " + purpose.getName(), () -> new PurposeEdit(node, purpose.getName()));
            }
            ask("NodeAgentEdit", name + " new agent",
                () -> new NodeAgentEdit(node, new StringWithProperties("new agent")));
            ask("NodeAgentEdit", name + " none", () -> new NodeAgentEdit(node, null));
            State[] states = node.getVariable().getStates();
            if (states == null || states.length == 0) {
                return;
            }
            ask("NodeStateEdit", name + " add 'new state'",
                () -> new NodeStateEdit(node, StateAction.ADD, 0, "new state"));
            ask("NodeStateEdit", name + " add the first",
                () -> new NodeStateEdit(node, StateAction.ADD, 0, states[0].getName()));
            if (states.length > 1) {
                ask("NodeStateEdit", name + " rename the first as the second",
                    () -> new NodeStateEdit(node, StateAction.RENAME, states.length - 1, states[1].getName()));
            }
            ask("NodeReplaceStatesEdit", name + " equal names",
                () -> new NodeReplaceStatesEdit(node, new State[] { new State("same"), new State("same") }));
            ask("NodeReplaceStatesEdit", name + " different names",
                () -> new NodeReplaceStatesEdit(node, new State[] { new State("low"), new State("high") }));
        }

        private void askAboutAgentsAndCriteria(ProbNet network) {
            ask("NetworkAgentEdit", "add 'new agent'",
                () -> new NetworkAgentEdit(network, StateAction.ADD, "new agent", new Object[0][]));
            ask("DecisionCriteriaEdit", "add 'new criterion'",
                () -> new DecisionCriteriaEdit(network, StateAction.ADD, new Criterion("new criterion"), null));
            List<Criterion> criteria = network.getDecisionCriteria();
            if (criteria == null || criteria.isEmpty()) {
                return;
            }
            Criterion first = criteria.getFirst();
            ask("DecisionCriteriaEdit", "add the name of the first",
                () -> new DecisionCriteriaEdit(network, StateAction.ADD, new Criterion(first.getCriterionName()), null));
            ask("DecisionCriteriaEdit", "rename the first as ''",
                () -> new DecisionCriteriaEdit(network, StateAction.RENAME, first, ""));
        }

        private void ask(String edit, String arguments, Builder<PNEdit> builder) {
            String line = this.networkName + "\t" + edit + "\t" + arguments + "\t" + answer(builder);
            this.out.append(line.replaceAll("\\R", " ")).append("\n");
        }

        private static String answer(Builder<PNEdit> builder) {
            try {
                PNEdit edit = builder.build();
                ConstraintChecker checker = new ConstraintChecker(edit.getProbNet());
                edit.checkConstraints(checker);
                if (checker.getViolations().isEmpty()) {
                    return "OK";
                }
                return checker.getViolations().stream()
                              .map(Questions::described)
                              .sorted()
                              .collect(Collectors.joining(" | "));
            } catch (Exception e) {
                return "THROWS " + e.getClass().getSimpleName();
            }
        }

        /** The class of the violation, that of its constraint and the data it keeps, such as the nodes of a link. */
        private static String described(ConstraintViolatedException violation) {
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
                case List<?> list -> list.stream().map(Questions::named).toList().toString();
                default -> value.toString();
            };
        }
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
