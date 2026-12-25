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
import org.openmarkov.core.action.base.linkEdits.MultiAddLinkEdit;
import org.openmarkov.core.action.base.linkEdits.OrientLinkEdit;
import org.openmarkov.core.action.base.linkEdits.RemoveLinkEdit;
import org.openmarkov.core.action.core.AbsorbNodeEdit;
import org.openmarkov.core.action.core.AddNodeEdit;
import org.openmarkov.core.action.core.AddPotentialEdit;
import org.openmarkov.core.action.core.CRemoveNodeEdit;
import org.openmarkov.core.action.core.ChangeNetworkTypeEdit;
import org.openmarkov.core.action.core.CycleLengthEdit;
import org.openmarkov.core.action.core.DecisionCriteriaEdit;
import org.openmarkov.core.action.core.DecisionCriterionUnitEdit;
import org.openmarkov.core.action.core.EventNodeAlwaysAppendEdit;
import org.openmarkov.core.action.core.MonteCarloOptionsEdit;
import org.openmarkov.core.action.core.MulticriteriaEdit;
import org.openmarkov.core.action.core.NetworkCommentEdit;
import org.openmarkov.core.action.core.NetworkCurrencyEdit;
import org.openmarkov.core.action.core.NetworkDefaultStatesEdit;
import org.openmarkov.core.action.core.NodeAlwaysObservedEdit;
import org.openmarkov.core.action.core.NodeBaseNameEdit;
import org.openmarkov.core.action.core.NodeCommentEdit;
import org.openmarkov.core.action.core.NodeReplaceStatesEdit;
import org.openmarkov.core.action.core.NodeStateEdit;
import org.openmarkov.core.action.core.PotentialChangeEdit;
import org.openmarkov.core.action.core.PrecisionEdit;
import org.openmarkov.core.action.core.PurposeEdit;
import org.openmarkov.core.action.core.RelevanceEdit;
import org.openmarkov.core.action.core.RemoveConstraintEdit;
import org.openmarkov.core.action.core.RemoveNodeEdit;
import org.openmarkov.core.action.core.RemovePolicyEdit;
import org.openmarkov.core.action.core.RevelationStateEdit;
import org.openmarkov.core.action.core.SetPotentialEdit;
import org.openmarkov.core.action.core.SetPotentialVariablesEdit;
import org.openmarkov.core.action.core.TemporalOptionsEdit;
import org.openmarkov.core.action.core.TimeSliceEdit;
import org.openmarkov.core.action.core.UnitEdit;
import org.openmarkov.core.action.core.VariableTypeConstraintEdit;
import org.openmarkov.core.action.core.VariableTypeEdit;
import org.openmarkov.core.inference.MonteCarloOptions;
import org.openmarkov.core.inference.MulticriteriaOptions;
import org.openmarkov.core.inference.TemporalOptions;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.CycleLength;
import org.openmarkov.core.model.network.NetworkCurrency;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.constraint.OnlyAtemporalVariables;
import org.openmarkov.core.model.network.constraint.OnlyDiscreteVariables;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.plugin.PotentialUtils;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDQuestion;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.model.network.type.NetworkType;
import org.openmarkov.core.model.network.type.DecisionAnalysisNetworkType;
import org.openmarkov.core.model.network.type.DECPOMDPType;
import org.openmarkov.core.model.network.type.DESNetworkType;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import java.net.URL;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The cases of {@link UndoRestoresTheNetworkTest}: for each edit of the core module, a small
 * network and one edit built on it.
 *
 * @author Manuel Arias
 */
final class EditUndoCases {

    /**
     * Edits of the core module that have no case yet, each with the reason.
     */
    static final Map<String, String> WITHOUT_A_CASE = new LinkedHashMap<>();

    static {
        WITHOUT_A_CASE.put("RemovePotentialsEdit", "nobody calls it");
        WITHOUT_A_CASE.put("ListPNEdit", "a container of other edits, not an edit of its own");
        WITHOUT_A_CASE.put("COrientLinksEdit", "a container of OrientLinkEdit, covered by that one");
        WITHOUT_A_CASE.put("UncertainValuesEdit", "needs a table of uncertain values; pending");
        WITHOUT_A_CASE.put("UncertainValuesRemoveEdit", "needs a table of uncertain values; pending");
        WITHOUT_A_CASE.put("RemoveMarkovNetNodeEdit", "only reached from a Markov network projection; pending");
        WITHOUT_A_CASE.put("ICIPotentialEdit", "needs a canonical model in the network; pending");
        WITHOUT_A_CASE.put("AbsorbParentsEdit", "absorbs intermediate utility nodes; needs a network with a "
                                                + "super-value node, pending");
    }

    /**
     * Builds an edit together with the network it works on.
     */
    @FunctionalInterface interface EditBuilder {
        PNEdit create() throws Exception;
    }

    /**
     * @param edit  the class of the edit, so that the census can find it
     * @param what  what this case does, to name the test
     * @param build builds the network and the edit on it
     */
    record Case(Class<? extends PNEdit> edit, String what, EditBuilder build) {
        @Override public String toString() {
            return edit.getSimpleName() + " — " + what;
        }
    }

    private static Case passes(Class<? extends PNEdit> edit, String what, EditBuilder build) {
        return new Case(edit, what, build);
    }

    static List<Case> all() {
        List<Case> cases = new ArrayList<>();

        // Nodes and links
        cases.add(passes(AddNodeEdit.class, "adding a chance node",
                () -> new AddNodeEdit(bayesianNetwork(), new Variable("D", 2), NodeType.CHANCE, null)));
        cases.add(passes(RemoveNodeEdit.class, "removing a node with parents", () -> {
            ProbNet net = bayesianNetwork();
            return new RemoveNodeEdit(net, net.getNode("C"));
        }));
        cases.add(passes(CRemoveNodeEdit.class, "removing a node and its links", () -> {
            ProbNet net = bayesianNetwork();
            return new CRemoveNodeEdit(net, net.getNode("C"));
        }));
        cases.add(passes(AddLinkEdit.class, "adding a directed link", () -> {
            ProbNet net = bayesianNetwork();
            return new AddLinkEdit(net, net.getVariable("A"), net.getVariable("B"), true);
        }));
        cases.add(passes(AddLinkEdit.class, "adding a numeric parent to a utility with an exact value", () -> {
            ProbNet net = new ProbNet(InfluenceDiagramType.getUniqueInstance());
            net.setName("undo");
            new AddNodeEdit(net, new Variable("X"), NodeType.CHANCE, null).executeEdit();
            new AddNodeEdit(net, new Variable("U"), NodeType.UTILITY, null).executeEdit();
            Node utility = net.getNode("U");
            utility.setPotential(new ExactDistrPotential(List.of(utility.getVariable()), PotentialRole.UNSPECIFIED,
                                                         new double[] { 5 }));
            return new AddLinkEdit(net, net.getVariable("X"), net.getVariable("U"), true);
        }));
        cases.add(passes(AddLinkEdit.class, "adding a parent to a node whose relation is a tree", () -> {
            URL url = Networks.getNetworks()
                              .filter(network -> network.getPath().endsWith("/MID-Chancellor.pgmx"))
                              .findFirst()
                              .orElseThrow();
            ProbNet net = new PGMXReader().read(url).probNet();
            new AddNodeEdit(net, new Variable("Z", 2), NodeType.CHANCE, null).executeEdit();
            Node withATree = net.getNodes().stream().filter(node -> node.getName().equals("State [1]")).findFirst()
                                .orElseThrow();
            return new AddLinkEdit(net, net.getVariable("Z"), withATree.getVariable(), true);
        }));
        cases.add(passes(RemoveLinkEdit.class, "removing a directed link", () -> {
            ProbNet net = bayesianNetwork();
            return new RemoveLinkEdit(net, net.getVariable("A"), net.getVariable("C"), true);
        }));
        cases.add(passes(InvertLinkEdit.class, "inverting a directed link", () -> {
            ProbNet net = bayesianNetwork();
            return new InvertLinkEdit(net, net.getVariable("A"), net.getVariable("C"), true);
        }));
        cases.add(passes(InvertLinkAndUpdatePotentialsEdit.class, "inverting a link and its potentials", () -> {
            ProbNet net = bayesianNetwork();
            return new InvertLinkAndUpdatePotentialsEdit(net, net.getVariable("A"), net.getVariable("C"));
        }));
        cases.add(passes(InvertLinkAndUpdatePotentialsEdit.class, "inverting the first of two links that leave a node", () -> {
            ProbNet net = bayesianNetwork();
            new RemoveLinkEdit(net, net.getVariable("B"), net.getVariable("C"), true).executeEdit();
            new AddLinkEdit(net, net.getVariable("A"), net.getVariable("B"), true).executeEdit();
            return new InvertLinkAndUpdatePotentialsEdit(net, net.getVariable("A"), net.getVariable("C"));
        }));
        cases.add(passes(OrientLinkEdit.class, "orienting an undirected link", () -> {
            ProbNet net = bayesianNetwork();
            net.addLink(net.getVariable("A"), net.getVariable("B"), false);
            return new OrientLinkEdit(net, net.getVariable("A"), net.getVariable("B"), true);
        }));
        cases.add(passes(MultiAddLinkEdit.class, "adding two links at once", () -> {
            ProbNet net = bayesianNetwork();
            return new MultiAddLinkEdit(net, List.of(net.getNode("A")), List.of(net.getNode("B")), true);
        }));
        cases.add(passes(AbsorbNodeEdit.class, "absorbing a parent into its child", () -> {
            ProbNet net = bayesianNetwork();
            return new AbsorbNodeEdit(net, net.getVariable("A"));
        }));
        cases.add(passes(AbsorbNodeEdit.class, "absorbing a parent whose utility children merge", () -> {
            ProbNet net = influenceDiagramWithTwoUtilities();
            return new AbsorbNodeEdit(net, net.getVariable("X"));
        }));

        // Properties of a node
        cases.add(passes(NodeCommentEdit.class, "changing the comment",
                () -> new NodeCommentEdit(bayesianNetwork().getNode("A"), "a comment")));
        cases.add(passes(NodeBaseNameEdit.class, "renaming the variable",
                () -> new NodeBaseNameEdit(bayesianNetwork().getNode("A"), "Renamed")));
        cases.add(passes(PurposeEdit.class, "changing the purpose",
                () -> new PurposeEdit(bayesianNetwork().getNode("A"), "Symptom")));
        cases.add(passes(RelevanceEdit.class, "changing the relevance",
                () -> new RelevanceEdit(bayesianNetwork().getNode("A"), 7.0)));
        cases.add(passes(UnitEdit.class, "changing the unit",
                () -> new UnitEdit(influenceDiagram().getNode("U"), "kilogram")));
        cases.add(passes(PrecisionEdit.class, "changing the precision",
                () -> new PrecisionEdit(influenceDiagram().getNode("U"), 0.5)));
        cases.add(passes(TimeSliceEdit.class, "putting the node in a time slice",
                () -> new TimeSliceEdit(bayesianNetwork().getNode("A"), 1)));
        cases.add(passes(NodeAlwaysObservedEdit.class, "marking the node as always observed",
                () -> new NodeAlwaysObservedEdit(bayesianNetwork().getNode("A"), true)));
        // «Always append» and «always observed» have different values, so that undo cannot mix them
        cases.add(passes(EventNodeAlwaysAppendEdit.class, "no longer always appending an event",
                () -> new EventNodeAlwaysAppendEdit(eventNetwork(true, false).getNode("E"), false)));
        cases.add(passes(EventNodeAlwaysAppendEdit.class, "always appending an event that is always observed",
                () -> new EventNodeAlwaysAppendEdit(eventNetwork(false, true).getNode("E"), true)));
        cases.add(passes(NodeReplaceStatesEdit.class, "replacing the states",
                () -> new NodeReplaceStatesEdit(bayesianNetwork().getNode("A"),
                        new State[] { new State("low"), new State("high") })));
        cases.add(passes(NodeReplaceStatesEdit.class, "replacing the states of a parent asked for inside a subtree",
                () -> new NodeReplaceStatesEdit(bayesianNetworkWithATree().getNode("A"),
                        new State[] { new State("low"), new State("high") })));
        cases.add(passes(NodeStateEdit.class, "adding a state",
                () -> new NodeStateEdit(bayesianNetwork().getNode("A"), StateAction.ADD, 0, "another")));
        cases.add(passes(NodeStateEdit.class, "renaming a state",
                () -> new NodeStateEdit(bayesianNetwork().getNode("A"), StateAction.RENAME, 0, "renamed")));
        cases.add(passes(NodeStateEdit.class, "removing a state",
                () -> new NodeStateEdit(bayesianNetwork().getNode("A"), StateAction.REMOVE, 0, "absent")));
        cases.add(passes(NodeStateEdit.class, "moving a state up",
                () -> new NodeStateEdit(bayesianNetwork().getNode("A"), StateAction.UP, 1, "")));
        cases.add(passes(NodeStateEdit.class, "moving a state down",
                () -> new NodeStateEdit(bayesianNetwork().getNode("A"), StateAction.DOWN, 0, "")));
        cases.add(passes(VariableTypeEdit.class, "turning the variable into a numeric one",
                () -> new VariableTypeEdit(bayesianNetwork().getNode("A"), VariableType.NUMERIC, true)));
        cases.add(passes(VariableTypeEdit.class, "turning a numeric variable back into a finite states one", () -> {
            ProbNet net = bayesianNetwork();
            new VariableTypeEdit(net.getNode("A"), VariableType.NUMERIC, true).executeEdit();
            return new VariableTypeEdit(net.getNode("A"), VariableType.FINITE_STATES, true);
        }));

        // Potentials
        cases.add(passes(PotentialChangeEdit.class, "changing the potential of a node", () -> {
            ProbNet net = bayesianNetwork();
            Node node = net.getNode("A");
            return new PotentialChangeEdit(node, node.getPotential(), otherPotentialOf(node));
        }));
        cases.add(passes(SetPotentialVariablesEdit.class, "reordering the variables of a potential", () -> {
            ProbNet net = bayesianNetwork();
            Node node = net.getNode("C");
            List<Variable> variables = node.getPotentials().getFirst().getVariables();
            return new SetPotentialVariablesEdit(node,
                    List.of(variables.get(0), variables.get(2), variables.get(1)));
        }));
        cases.add(passes(SetPotentialEdit.class, "replacing the potential of a node", () -> {
            ProbNet net = bayesianNetwork();
            Node node = net.getNode("A");
            return new SetPotentialEdit(node, otherPotentialOf(node));
        }));
        cases.add(passes(AddPotentialEdit.class, "adding a potential", () -> {
            ProbNet net = bayesianNetwork();
            return new AddPotentialEdit(net, otherPotentialOf(net.getNode("A")));
        }));
        cases.add(passes(RemovePolicyEdit.class, "removing the imposed policy of a decision", () -> {
            ProbNet net = influenceDiagram();
            Node decision = net.getNode("D");
            decision.setPotential(new TablePotential(List.of(decision.getVariable()), PotentialRole.POLICY,
                                                     new double[]{0, 1}));
            return new RemovePolicyEdit(decision);
        }));
        cases.add(passes(RevelationStateEdit.class, "declaring a state that reveals a link", () -> {
            ProbNet net = decisionAnalysisNetwork();
            Node from = net.getNode("A");
            Node to = net.getNode("C");
            return new RevelationStateEdit(net.getLink(from, to, true),
                    from.getVariable().getStates()[0], true);
        }));

        // Properties of the network
        cases.add(passes(NetworkCommentEdit.class, "changing the comment of the network",
                () -> new NetworkCommentEdit(bayesianNetwork(), "a comment", false)));
        cases.add(passes(NetworkDefaultStatesEdit.class, "changing the default states",
                () -> new NetworkDefaultStatesEdit(bayesianNetwork(),
                        new State[] { new State("yes"), new State("no") })));
        cases.add(passes(ChangeNetworkTypeEdit.class, "turning a Bayesian network into an influence diagram",
                () -> new ChangeNetworkTypeEdit(bayesianNetwork(), InfluenceDiagramType.getUniqueInstance())));
        cases.add(passes(ChangeNetworkTypeEdit.class, "turning a temporal network into a multiagent one",
                () -> new ChangeNetworkTypeEdit(temporalNetwork(), DECPOMDPType.getUniqueInstance())));
        cases.add(passes(CycleLengthEdit.class, "changing the length of the cycle",
                () -> new CycleLengthEdit(temporalNetwork(), new CycleLength(CycleLength.Unit.MONTH, 3))));
        cases.add(passes(TemporalOptionsEdit.class, "changing the temporal options", () -> {
            TemporalOptions options = new TemporalOptions();
            options.setHorizon(30);
            return new TemporalOptionsEdit(temporalNetwork(), options);
        }));
        cases.add(passes(MonteCarloOptionsEdit.class, "changing the simulation options", () -> {
            MonteCarloOptions options = new MonteCarloOptions();
            options.setNumSimulations(7);
            return new MonteCarloOptionsEdit(eventNetwork(false, false), options);
        }));
        cases.add(passes(MulticriteriaEdit.class, "changing the criteria of the network", () -> {
            MulticriteriaOptions options = new MulticriteriaOptions();
            options.setMainUnit("euro");
            return new MulticriteriaEdit(influenceDiagram(), List.of(new Criterion("cost")), options);
        }));
        cases.add(passes(DecisionCriteriaEdit.class, "adding a decision criterion",
                         () -> new DecisionCriteriaEdit(influenceDiagram(), StateAction.ADD, new Criterion("new decision criteria"), "new decision criteria")));
        cases.add(passes(DecisionCriteriaEdit.class, "renaming a decision criterion", () -> {
            ProbNet net = influenceDiagram();
            return new DecisionCriteriaEdit(net, StateAction.RENAME, net.getDecisionCriteria().getFirst(), "renamed");
        }));
        cases.add(passes(DecisionCriterionUnitEdit.class, "changing the unit of a criterion", () -> {
            ProbNet net = influenceDiagram();
            return new DecisionCriterionUnitEdit(net, net.getDecisionCriteria().getFirst(), "euro");
        }));
        cases.add(passes(NetworkCurrencyEdit.class, "changing the currency of the network",
                () -> new NetworkCurrencyEdit(influenceDiagram(), new NetworkCurrency("USD", "$"))));

        // Constraints of the network
        cases.add(passes(RemoveConstraintEdit.class, "removing a constraint", () -> {
            ProbNet net = eventNetwork(false, false);
            OnlyAtemporalVariables constraint = new OnlyAtemporalVariables();
            net.addConstraint(constraint);
            return new RemoveConstraintEdit(net, constraint);
        }));
        cases.add(passes(VariableTypeConstraintEdit.class, "changing the constraint on the type of variable",
                () -> new VariableTypeConstraintEdit(bayesianNetwork(), new OnlyDiscreteVariables())));

        return cases;
    }

    // Networks

    /**
     * A → C ← B, with the default potentials.
     */
    static ProbNet bayesianNetwork() throws Exception {
        return threeChanceNodes(BayesianNetworkType.getUniqueInstance());
    }

    /** The nodes and links of {@link #bayesianNetwork()} in a network whose links admit restrictions and revelation. */
    static ProbNet decisionAnalysisNetwork() throws Exception {
        return threeChanceNodes(DecisionAnalysisNetworkType.getUniqueInstance());
    }

    private static ProbNet threeChanceNodes(NetworkType networkType) throws Exception {
        ProbNet net = new ProbNet(networkType);
        net.setName("undo");
        new AddNodeEdit(net, new Variable("A", 2), NodeType.CHANCE, null).executeEdit();
        new SetPotentialEdit(net.getNode(net.getVariable("A")), PotentialUtils.generateDefaultPotential(net.getNode(net.getVariable("A")))).executeEdit();

        new AddNodeEdit(net, new Variable("B", 3), NodeType.CHANCE, null).executeEdit();
        new SetPotentialEdit(net.getNode(net.getVariable("B")), PotentialUtils.generateDefaultPotential(net.getNode(net.getVariable("B")))).executeEdit();

        new AddNodeEdit(net, new Variable("C", 2), NodeType.CHANCE, null).executeEdit();
        new SetPotentialEdit(net.getNode(net.getVariable("C")), PotentialUtils.generateDefaultPotential(net.getNode(net.getVariable("C")))).executeEdit();

        new AddLinkEdit(net, net.getVariable("A"), net.getVariable("C"), true).executeEdit();
        new AddLinkEdit(net, net.getVariable("B"), net.getVariable("C"), true).executeEdit();
        return net;
    }

    /**
     * The network of {@link #bayesianNetwork()} with a tree as the relation of C: it asks for B, and the branch of the
     * first state of B goes on to ask for A.
     */
    static ProbNet bayesianNetworkWithATree() throws Exception {
        ProbNet net = bayesianNetwork();
        Variable a = net.getVariable("A");
        Variable b = net.getVariable("B");
        Variable c = net.getVariable("C");
        List<TreeADDBranch> onA = new ArrayList<>();
        for (State state : a.getStates()) {
            onA.add(new TreeADDBranch(new ArrayList<>(List.of(state)),
                                      new TablePotential(List.of(c), PotentialRole.CONDITIONAL_PROBABILITY)));
        }
        List<TreeADDBranch> onB = new ArrayList<>(List.of(
                new TreeADDBranch(new ArrayList<>(List.of(b.getStates()[0])), new TreeADDQuestion(a, onA)),
                new TreeADDBranch(new ArrayList<>(List.of(b.getStates()[1], b.getStates()[2])),
                                  new TablePotential(List.of(c), PotentialRole.CONDITIONAL_PROBABILITY))));
        new SetPotentialEdit(net.getNode(c), new TreeADDPotential(new ArrayList<>(List.of(c, a, b)), b,
                                                                  PotentialRole.CONDITIONAL_PROBABILITY, onB))
                .executeEdit();
        return net;
    }

    /**
     * A simulation network with one event, E, with the given marks.
     */
    static ProbNet eventNetwork(boolean alwaysAppend, boolean alwaysObserved) throws Exception {
        ProbNet net = new ProbNet(DESNetworkType.getUniqueInstance());
        net.setName("undo");
        Variable event = new Variable("E", "no", "yes");
        event.setVariableType(VariableType.EVENT);
        new AddNodeEdit(net, event, NodeType.EVENT, null).executeEdit();
        Node node = net.getNode("E");
        new SetPotentialEdit(node, PotentialUtils.generateDefaultPotential(node)).executeEdit();
        node.setAlwaysAppend(alwaysAppend);
        node.setAlwaysObserved(alwaysObserved);
        return net;
    }

    /**
     * A network of temporal variables, which is what a multiagent network requires.
     */
    static ProbNet temporalNetwork() throws Exception {
        ProbNet net = new ProbNet(MIDType.getUniqueInstance());
        net.setName("undo");
        Variable variable = new Variable("A", 2);
        variable.setTimeSlice(0);
        new AddNodeEdit(net, variable, NodeType.CHANCE, null).executeEdit();
        return net;
    }

    /**
     * X → U1 and X → U2: absorbing X merges its two utility children into one. The utility nodes
     * carry table potentials, which is what the merge needs to add them up.
     */
    static ProbNet influenceDiagramWithTwoUtilities() throws Exception {
        ProbNet net = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        net.setName("undo");
        new AddNodeEdit(net, new Variable("X", 2), NodeType.CHANCE, null).executeEdit();
        new SetPotentialEdit(net.getNode(net.getVariable("X")), PotentialUtils.generateDefaultPotential(net.getNode(net.getVariable("X")))).executeEdit();

        new AddNodeEdit(net, new Variable("U1"), NodeType.UTILITY, null).executeEdit();
        new SetPotentialEdit(net.getNode(net.getVariable("U1")), PotentialUtils.generateDefaultPotential(net.getNode(net.getVariable("U1")))).executeEdit();

        new AddNodeEdit(net, new Variable("U2"), NodeType.UTILITY, null).executeEdit();
        new SetPotentialEdit(net.getNode(net.getVariable("U2")), PotentialUtils.generateDefaultPotential(net.getNode(net.getVariable("U2")))).executeEdit();

        new AddLinkEdit(net, net.getVariable("X"), net.getVariable("U1"), true).executeEdit();
        new AddLinkEdit(net, net.getVariable("X"), net.getVariable("U2"), true).executeEdit();
        tableUtilityOf(net.getNode("U1"), 10.0, 20.0);
        tableUtilityOf(net.getNode("U2"), 3.0, 7.0);
        return net;
    }

    /**
     * Gives a utility node a table potential over itself and its parent.
     */
    private static void tableUtilityOf(Node node, double... values) {
        List<Variable> variables = new ArrayList<>();
        variables.add(node.getVariable());
        for (Node parent : node.getParents()) {
            variables.add(parent.getVariable());
        }
        TablePotential potential = new TablePotential(variables, PotentialRole.UNSPECIFIED, values);
        node.setPotentials(new ArrayList<>(List.of(potential)));
    }

    /**
     * X → D → U ← X, with one decision and one utility node.
     */
    static ProbNet influenceDiagram() throws Exception {
        ProbNet net = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        net.setName("undo");
        new AddNodeEdit(net, new Variable("X", 2), NodeType.CHANCE, null).executeEdit();
        new AddNodeEdit(net, new Variable("D", 2), NodeType.DECISION, null).executeEdit();
        new AddNodeEdit(net, new Variable("U"), NodeType.UTILITY, null).executeEdit();
        new AddLinkEdit(net, net.getVariable("X"), net.getVariable("D"), true).executeEdit();
        new AddLinkEdit(net, net.getVariable("D"), net.getVariable("U"), true).executeEdit();
        new AddLinkEdit(net, net.getVariable("X"), net.getVariable("U"), true).executeEdit();
        return net;
    }

    /**
     * A table potential over the same variables as the first potential of the node, with values
     * that differ from it.
     */
    private static TablePotential otherPotentialOf(Node node) {
        List<Variable> variables = node.getPotentials().getFirst().getVariables();
        TablePotential potential = new TablePotential(variables, PotentialRole.CONDITIONAL_PROBABILITY);
        double[] values = potential.getValues();
        for (int position = 0; position < values.length; position++) {
            values[position] = (position % 2 == 0) ? 0.25 : 0.75;
        }
        return potential;
    }

    private EditUndoCases() {
    }
}
