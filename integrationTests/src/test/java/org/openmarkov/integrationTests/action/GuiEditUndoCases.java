/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.action;

import networks.Networks;
import org.openmarkov.core.action.base.StateAction;
import org.openmarkov.core.action.core.VariableTypeEdit;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.LinkOperations;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.PartitionedInterval;
import org.openmarkov.core.model.network.Point2D;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.StringWithProperties;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.DistributionTablePotential;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.TransitionTablePotential;
import org.openmarkov.core.model.network.potential.canonical.MaxPotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.model.network.type.DECPOMDPType;
import org.openmarkov.core.model.network.type.DESNetworkType;
import org.openmarkov.core.model.network.type.DecisionAnalysisNetworkType;
import org.openmarkov.gui.action.AugmentedPotentialValueEdit;
import org.openmarkov.gui.action.AutoArrangeEdit;
import org.openmarkov.gui.action.ChangeNodeTypeEdit;
import org.openmarkov.gui.action.EventTablePotentialValueEdit;
import org.openmarkov.gui.action.ICITablePotentialValueEdit;
import org.openmarkov.gui.action.ImposePolicyEdit;
import org.openmarkov.gui.action.LinkRestrictionPotentialValueEdit;
import org.openmarkov.gui.action.MoveNodeEdit;
import org.openmarkov.gui.action.NetworkAgentEdit;
import org.openmarkov.gui.action.NodeAgentEdit;
import org.openmarkov.gui.action.NodeDecisionCriteriaEdit;
import org.openmarkov.gui.action.NodePartitionedIntervalEdit;
import org.openmarkov.gui.action.OtherPropertyEdit;
import org.openmarkov.gui.action.PartitionedIntervalEdit;
import org.openmarkov.gui.action.PasteEdit;
import org.openmarkov.gui.action.RemoveLinkRestrictionEdit;
import org.openmarkov.gui.action.RemoveSelectedEdit;
import org.openmarkov.gui.action.RevelationIntervalEdit;
import org.openmarkov.gui.action.TablePotentialValueEdit;
import org.openmarkov.gui.window.edition.SelectedContent;
import org.openmarkov.gui.graphic.VisualNetwork;
import org.openmarkov.gui.graphic.VisualNode;
import org.openmarkov.integrationTests.io.ExactDistributions;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

/**
 * The cases of {@link UndoRestoresTheNetworkTest} for the edits of the gui module: for each one, a small network and
 * one edit built on it.
 *
 * @author Manuel Arias
 */
final class GuiEditUndoCases {

    /**
     * Edits of the gui module that have no case, each with the reason.
     */
    static final Map<String, String> WITHOUT_A_CASE = new LinkedHashMap<>();

    static {
        WITHOUT_A_CASE.put("AddFindingEdit", "changes the evidence, which the file of the network does not write: "
                                             + "RedoingAChangeOfFindingPutsTheNewFindingBackTest");
        WITHOUT_A_CASE.put("RemoveFindingEdit", "changes the evidence, which the file of the network does not write: "
                                                + "RedoingAChangeOfFindingPutsTheNewFindingBackTest");
    }

    private static EditUndoCases.Case edit(Class<? extends PNEdit> edit, String what, EditUndoCases.EditBuilder build) {
        return new EditUndoCases.Case(edit, what, build);
    }

    static List<EditUndoCases.Case> all() {
        List<EditUndoCases.Case> cases = new ArrayList<>();

        // Tables of relations
        cases.add(edit(TablePotentialValueEdit.class, "writing a probability in a table", () -> {
            ProbNet net = EditUndoCases.bayesianNetwork();
            // C has the parents A and B: two rows of headers, and column 1 is the first configuration
            return new TablePotentialValueEdit(net.getNode("C"), 0.3, 2, 1, new LinkedList<>(), new Object[4][7]);
        }));
        cases.add(edit(TablePotentialValueEdit.class, "writing a utility in a table", () -> {
            ProbNet net = EditUndoCases.influenceDiagramWithTwoUtilities();
            Node utility = net.getNode("U1");
            utility.setPotential(new ExactDistrPotential(List.of(utility.getVariable(), net.getVariable("X")),
                                                         PotentialRole.UNSPECIFIED, new double[] { 10, 20 }));
            return new TablePotentialValueEdit(utility, 7.0, 1, 1, new LinkedList<>(), new Object[2][3]);
        }));
        cases.add(edit(AugmentedPotentialValueEdit.class, "writing a parameter of a distribution", () -> {
            Node effectiveness = effectivenessWithADistribution();
            return new AugmentedPotentialValueEdit(effectiveness, new VariableExpression(Collections.emptyList(), "2"),
                                                   1, 1, Collections.emptyList());
        }));
        cases.add(edit(AugmentedPotentialValueEdit.class, "choosing another distribution",
                       () -> new AugmentedPotentialValueEdit(effectivenessWithADistribution(), "Gamma")));
        cases.add(edit(EventTablePotentialValueEdit.class, "writing the time of an event", () -> {
            ProbNet net = eventsNetwork();
            Node onset = net.getNode("Onset");
            DistributionTablePotential time = (DistributionTablePotential) onset.getPotential();
            return new EventTablePotentialValueEdit(onset, time.getTableWithEvents(), 9.0, 1, 1, new ArrayList<>());
        }));
        cases.add(edit(EventTablePotentialValueEdit.class, "writing a probability of a transition", () -> {
            ProbNet net = eventsNetwork();
            Node ill = net.getNode("Ill");
            TransitionTablePotential transition = (TransitionTablePotential) ill.getPotential();
            return new EventTablePotentialValueEdit(ill, transition, 0.25, 1, 1, new ArrayList<>());
        }));
        cases.add(edit(ICITablePotentialValueEdit.class, "writing a parameter of a canonical model", () -> {
            ProbNet net = networkWithACanonicalModel();
            return new ICITablePotentialValueEdit(net.getNode("Y"), 0.4, 2, 1, new LinkedList<>());
        }));
        cases.add(edit(ICITablePotentialValueEdit.class, "writing the leak of a canonical model", () -> {
            ProbNet net = networkWithACanonicalModel();
            return new ICITablePotentialValueEdit(net.getNode("Y"), 0.4, 2, 3, new LinkedList<>());
        }));
        cases.add(edit(ImposePolicyEdit.class, "imposing a policy on a decision", () -> {
            ProbNet net = EditUndoCases.influenceDiagram();
            Node decision = net.getNode("D");
            TablePotential policy = new TablePotential(List.of(decision.getVariable(), net.getVariable("X")),
                                                       PotentialRole.POLICY, new double[] { 1, 0, 0, 1 });
            return new ImposePolicyEdit(decision, null, policy);
        }));

        // Links
        cases.add(edit(LinkRestrictionPotentialValueEdit.class, "marking a pair of states as incompatible", () -> {
            Link<Node> link = linkWithRestrictions();
            return new LinkRestrictionPotentialValueEdit(link, 0, 1, 1);
        }));
        cases.add(edit(RemoveLinkRestrictionEdit.class, "removing the restrictions of a link", () -> {
            Link<Node> link = linkWithRestrictions();
            new LinkRestrictionPotentialValueEdit(link, 0, 1, 1).executeEdit();
            VisualNetwork visualNetwork = new VisualNetwork(link.getFrom().getProbNet(), null);
            visualNetwork.setSelectedLink(link, true);
            return new RemoveLinkRestrictionEdit(visualNetwork);
        }));
        cases.add(edit(RevelationIntervalEdit.class, "adding a revealing interval", () -> {
            ProbNet net = new ProbNet(DecisionAnalysisNetworkType.getUniqueInstance());
            net.setName("undo");
            Node age = net.addNode(new Variable("Age", true, 0, 100, true, 1), NodeType.CHANCE);
            Node test = net.addNode(new Variable("Test", "negative", "positive"), NodeType.CHANCE);
            net.addLink(age, test, true);
            return new RevelationIntervalEdit(net.getLink(age, test, true), StateAction.ADD, 0, 0, false);
        }));

        // Variables
        cases.add(edit(NodePartitionedIntervalEdit.class, "changing the side a limit belongs to", () -> {
            ProbNet net = EditUndoCases.bayesianNetwork();
            Node node = net.getNode("A");
            new VariableTypeEdit(node, VariableType.DISCRETIZED, true).executeEdit();
            return new NodePartitionedIntervalEdit(node, StateAction.MODIFY_DELIMITER_INTERVAL, 0, true);
        }));
        cases.add(edit(PartitionedIntervalEdit.class, "changing the intervals of a variable", () -> {
            ProbNet net = EditUndoCases.bayesianNetwork();
            Node node = net.getNode("A");
            new VariableTypeEdit(node, VariableType.DISCRETIZED, true).executeEdit();
            return new PartitionedIntervalEdit(node, new PartitionedInterval(new double[] { 0, 5, 10 },
                                                                            new boolean[] { true, false, true }));
        }));
        cases.add(edit(OtherPropertyEdit.class, "adding a property to a node", () -> {
            ProbNet net = EditUndoCases.bayesianNetwork();
            return new OtherPropertyEdit(net.getNode("A"), "ADD", 0, new String[] { "Source", "a study" });
        }));
        cases.add(edit(OtherPropertyEdit.class, "adding a property to the network", () -> {
            ProbNet net = EditUndoCases.bayesianNetwork();
            return new OtherPropertyEdit(net, "ADD", 0, new String[] { "Source", "a study" });
        }));
        cases.add(edit(NodeDecisionCriteriaEdit.class, "giving a utility another criterion", () -> {
            ProbNet net = EditUndoCases.influenceDiagram();
            Criterion cost = new Criterion("cost");
            net.setDecisionCriteria(new ArrayList<>(List.of(net.getDecisionCriteria().getFirst(), cost)));
            return new NodeDecisionCriteriaEdit(net.getNode("U"), cost);
        }));
        cases.add(edit(ChangeNodeTypeEdit.class, "turning a chance node into a decision", () -> {
            ProbNet net = EditUndoCases.influenceDiagram();
            return new ChangeNodeTypeEdit(net.getNode("X"), NodeType.DECISION);
        }));

        // Agents
        cases.add(edit(NetworkAgentEdit.class, "removing an agent", () -> {
            ProbNet net = networkWithTwoAgents();
            return new NetworkAgentEdit(net, StateAction.REMOVE, "Agent 1", null);
        }));
        cases.add(edit(NetworkAgentEdit.class, "renaming an agent", () -> {
            ProbNet net = networkWithTwoAgents();
            return new NetworkAgentEdit(net, StateAction.RENAME, "Agent 1", new Object[][] { { "Doctor" }, { "Agent 2" } });
        }));
        cases.add(edit(NodeAgentEdit.class, "giving a decision to another agent", () -> {
            ProbNet net = networkWithTwoAgents();
            return new NodeAgentEdit(net.getNodes().getFirst(), new StringWithProperties("Agent 2"));
        }));

        // Several nodes at once
        cases.add(edit(AutoArrangeEdit.class, "arranging the nodes", () -> {
            ProbNet net = EditUndoCases.bayesianNetwork();
            return new AutoArrangeEdit(net, Map.of("A", new Point2D.Double(10, 20), "C", new Point2D.Double(300, 400)));
        }));
        cases.add(edit(MoveNodeEdit.class, "moving a node", () -> {
            ProbNet net = EditUndoCases.bayesianNetwork();
            VisualNode visualNode = new VisualNode(net.getNode("A"), null);
            visualNode.setTemporalPosition(new Point2D.Double(210, 160));
            return new MoveNodeEdit(List.of(visualNode));
        }));
        cases.add(edit(PasteEdit.class, "pasting a node and its parent", () -> {
            ProbNet net = EditUndoCases.bayesianNetwork();
            ProbNet copy = net.deepCopy();
            List<Node> nodes = List.of(copy.getNode("A"), copy.getNode("C"));
            List<Link<Node>> links = List.of(copy.getLink(copy.getNode("A"), copy.getNode("C"), true));
            return new PasteEdit(net, new SelectedContent(nodes, links), null);
        }));
        cases.add(edit(RemoveSelectedEdit.class, "removing a selected node and its links", () -> {
            ProbNet net = EditUndoCases.bayesianNetwork();
            VisualNetwork visualNetwork = new VisualNetwork(net, null);
            visualNetwork.setSelectedNode("A", true);
            return new RemoveSelectedEdit(visualNetwork);
        }));
        return cases;
    }

    // Networks

    private static Node effectivenessWithADistribution() throws Exception {
        URL url = Networks.getNetworks()
                          .filter(network -> network.getPath().endsWith("/ID-CEA-minimal-1-0.pgmx"))
                          .findFirst()
                          .orElseThrow();
        ProbNet net = new PGMXReader().read(url).probNet();
        Node effectiveness = net.getNode("Effectiveness");
        ExactDistributions.inPlaceOfTheTableOf(effectiveness);
        return effectiveness;
    }

    /** Sex → Onset → Ill: the time to the onset depends on the sex, and the onset makes the patient ill. */
    private static ProbNet eventsNetwork() {
        ProbNet net = new ProbNet(DESNetworkType.getUniqueInstance());
        net.setName("undo");
        Variable sexVariable = new Variable("Sex", "male", "female");
        Variable onsetVariable = new Variable("Onset", "no", "yes");
        onsetVariable.setVariableType(VariableType.EVENT);
        Variable illVariable = new Variable("Ill", "no", "yes");
        Node sex = net.addNode(sexVariable, NodeType.CHANCE);
        Node onset = net.addNode(onsetVariable, NodeType.EVENT);
        Node ill = net.addNode(illVariable, NodeType.CHANCE);
        net.addLink(sex, onset, true);
        net.addLink(onset, ill, true);
        sex.setPotential(new TablePotential(List.of(sexVariable), PotentialRole.CONDITIONAL_PROBABILITY,
                                            new double[] { 0.5, 0.5 }));
        DistributionTablePotential timeToOnset = new DistributionTablePotential(
                new ArrayList<>(List.of(onsetVariable, sexVariable)), PotentialRole.CONDITIONAL_PROBABILITY, "Exact",
                "Nu");
        timeToOnset.getTableWithEvents().setValues(new double[] { 2, 5 });
        onset.setPotential(timeToOnset);
        TransitionTablePotential becomingIll = new TransitionTablePotential(
                new ArrayList<>(List.of(illVariable, onsetVariable)), PotentialRole.CONDITIONAL_PROBABILITY);
        becomingIll.setValues(new double[] { 0, 1 });
        ill.setPotential(becomingIll);
        return net;
    }

    /** X → Y, where the relation of Y is a noisy maximum. */
    private static ProbNet networkWithACanonicalModel() {
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        net.setName("undo");
        Variable x = new Variable("X", "x0", "x1");
        Variable y = new Variable("Y", "y0", "y1");
        Node nodeX = net.addNode(x, NodeType.CHANCE);
        Node nodeY = net.addNode(y, NodeType.CHANCE);
        net.addLink(nodeX, nodeY, true);
        nodeX.setPotential(new TablePotential(List.of(x), PotentialRole.CONDITIONAL_PROBABILITY,
                                              new double[] { 0.3, 0.7 }));
        MaxPotential max = new MaxPotential(new ArrayList<>(List.of(y, x)));
        max.setNoisyParameters(x, new double[] { 1, 0, 0.2, 0.8 });
        max.setLeakyParameters(new double[] { 0.9, 0.1 });
        nodeY.setPotential(max);
        return net;
    }

    /** The link A → C of the Bayesian network of the cases, with a table of restrictions that forbids nothing. */
    private static Link<Node> linkWithRestrictions() throws Exception {
        ProbNet net = EditUndoCases.bayesianNetwork();
        Link<Node> link = net.getLink(net.getNode("A"), net.getNode("C"), true);
        LinkOperations.initializesRestrictionsPotential(link);
        return link;
    }

    /** Two agents, and one decision of each. */
    private static ProbNet networkWithTwoAgents() {
        ProbNet net = new ProbNet(DECPOMDPType.getUniqueInstance());
        net.setName("undo");
        StringWithProperties agent1 = new StringWithProperties("Agent 1");
        agent1.put("role", "doctor");
        net.setAgents(new ArrayList<>(List.of(agent1, new StringWithProperties("Agent 2"))));
        Variable first = new Variable("D1", 2);
        Variable second = new Variable("D2", 2);
        first.setTimeSlice(0);
        second.setTimeSlice(0);
        net.addNode(first, NodeType.DECISION);
        net.addNode(second, NodeType.DECISION);
        first.setAgent(new StringWithProperties("Agent 1"));
        second.setAgent(new StringWithProperties("Agent 2"));
        return net;
    }

    private GuiEditUndoCases() {
    }
}
