/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.action.base.ConstraintChecker;
import org.openmarkov.core.action.base.PNESupport;
import org.openmarkov.core.action.base.StateAction;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.inference.InferenceOptions;
import org.openmarkov.core.localize.ClassLocalizable;
import org.openmarkov.core.model.graph.Graph;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.Criterion.CECriterion;
import org.openmarkov.core.model.network.constraint.ConstraintManager;
import org.openmarkov.core.model.network.constraint.OnlyUndirectedLinks;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.potential.CycleLengthShift;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.plugin.PotentialUtils;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.model.network.type.NetworkType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.ConcurrentModificationException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * A {@code ProbNet} stores {@code Node}s in an efficient manner.
 * It has the operations to manage {@code Variables, nodes} and {@code
 * Potentials}.
 *
 * @author Manuel Arias
 * @author fjdiez
 * @author mpalacios
 * @author mluque
 * @version 1.0
 * @see org.openmarkov.core.model.graph
 * @see Node
 */
public class ProbNet implements PotentialNetwork, Cloneable, ClassLocalizable {
    
    /** Internal graph that holds the topology (nodes, directed/undirected links). */
    private final Graph<Node> graph = new Graph<>();
    
    /**
     * Descriptive and configuration metadata (name, comment, criteria,
     * agents, inference options, etc.).
     */
    private final NetworkMetadata metadata = new NetworkMetadata();
    /**
     * Nodes are stored in several HashMaps to accelerate the access. The type
     * of node determines the {@code HashMap} in which the node is stored.
     */
    protected final NodeTypeDepot nodeDepot;
    /**
     * Network type of this {@code ProbNet}.
     */
    private NetworkType networkType;
    /**
     * {@code ArrayList} of {@code Constraints} that defines this
     * {@code ProbNet}. This attribute is not frozen to allow conversions
     */
    private final TreeSet<PNConstraint> constraints;
    private final PNESupport pNESupport;
    
    /**
     * Potentials that have no associated variables (i.e. constant potentials).
     * Copy-on-write so that {@code addPotential}, {@code removePotential}, and the various
     * {@code getPotentials*} getters can be called safely from different threads without
     * {@link ConcurrentModificationException}: iteration walks a snapshot.
     *
     * <p>A list and not a set, and held <em>by identity</em>. Two constant potentials that carry the
     * same number are two contributions to the utility of the network, not one, and merging them
     * loses a term of the sum.
     */
    private final List<Potential> constantPotentials;
    
    // Constructors
    
    /**
     * Creates a probabilistic network of the given type.
     *
     * <p>The constraints of the type are installed but not checked. A network is
     * born empty and is filled in afterwards, so there is nothing to check yet,
     * and some types demand content that an empty network cannot have: a Markov
     * decision process (MDP) requires a utility node. Every later edit is checked
     * as usual, and {@link #getUnsatisfiedConstraints()} reports what the network
     * is still missing.
     *
     * @param networkType the type that defines which constraints apply to this network
     */
    public ProbNet(NetworkType networkType) {
        this.pNESupport = new PNESupport(this);
        this.constraints = new TreeSet<>();
        this.nodeDepot = new NodeTypeDepot();
        this.constantPotentials = new CopyOnWriteArrayList<>();
        this.networkType = networkType;
        for (PNConstraint constraint : ConstraintManager.getUniqueInstance().buildConstraintList(networkType)) {
            addConstraint(constraint);
        }
    }
    
    /**
     * Creates an empty Bayesian network.
     */
    public ProbNet() {
        this(BayesianNetworkType.getUniqueInstance());
    }
    
    /**
     * @param nodes list of {@code Node}s; {@code null} gives an empty list
     *
     * @return the variables of the received nodes, in the same order
     */
    public static List<Variable> getVariables(Collection<Node> nodes) {
        List<Variable> variables = null;
        if (nodes != null) {
            variables = new ArrayList<>(nodes.size());
            for (Node node : nodes) {
                variables.add(node.getVariable());
            }
        }
        return variables != null ? variables : new ArrayList<>();
    }
    
    /**
     * Builds a new Markov network that holds the received potentials. Each variable of a potential gets a node,
     * with the type it has in this network (chance if it is not here); the variables of each potential are joined
     * by undirected links into a clique, and each potential is assigned to the node of its first variable. The new
     * network shares the inference options of this one, which is not modified.
     *
     * <p>Delegates to {@link ProbNetPotentialQueries#buildMarkovDecisionNetwork(ProbNet, Collection)}.
     *
     * @param projectedTablePotentials the potentials of the new network
     *
     * @return the new Markov network
     */
    public ProbNet buildMarkovDecisionNetwork(Collection<? extends Potential> projectedTablePotentials) {
        return ProbNetPotentialQueries.buildMarkovDecisionNetwork(this, projectedTablePotentials);
    }
    
    /**
     * Adds {@code constraint} to this network and registers it as a listener of the network's edits. The network is
     * not checked against it.
     */
    public void addConstraint(PNConstraint constraint) {
        constraints.add(constraint);
        pNESupport.addListener(constraint);
    }
    
    /**
     * Removes {@code constraint} from this network and from the listeners of its edits.
     */
    public void removeConstraint(PNConstraint constraint) {
        if (constraints.remove(constraint)) {
            pNESupport.removeListener(constraint);
        }
    }
    
    /**
     * Checks all constraints applied to this network.
     *
     * @throws ConstraintViolatedException if any constraint is violated
     */
    public void checkConstraints() throws ConstraintViolatedException {
        this.checkConstraints(this.constraints);
    }
    
    /**
     * Checks the given constraints against this network.
     *
     * @param constraints the constraints to check
     *
     * @throws ConstraintViolatedException if any constraint is violated
     */
    public void checkConstraints(Iterable<? extends PNConstraint> constraints) throws ConstraintViolatedException {
        ConstraintChecker checker = new ConstraintChecker(this);
        for (PNConstraint constraint : constraints) {
            constraint.checkProbNet(this, checker);
        }
        checker.buildAndThrow();
    }
    
    /** As {@link #checkConstraints()}, recording the violations in a checker instead of throwing. */
    public void checkConstraintsIn(ConstraintChecker constraintChecker) {
        for (PNConstraint constraint : this.constraints) {
            constraint.checkProbNet(this, constraintChecker);
        }
    }
    
    /**
     * Checks the constraints of this network except those it did not meet already, before an edit: what the edit
     * broke. A network read from a file may arrive breaking some, a cycle in a Bayesian network say (error 37 of the
     * pending list), and an edit is refused only for what it breaks, not for what was broken before it (error 31).
     *
     * @param unmetBefore the constraints that the network did not meet before the edit, as
     *                    {@link #getUnsatisfiedConstraints()} gave them
     *
     * @throws ConstraintViolatedException if the network breaks any other constraint
     */
    public void checkConstraintsExcept(Collection<PNConstraint> unmetBefore) throws ConstraintViolatedException {
        this.checkConstraints(this.constraintsExcept(unmetBefore));
    }
    
    /** As {@link #checkConstraintsExcept(Collection)}, recording the violations in a checker instead of throwing. */
    public void checkConstraintsIn(ConstraintChecker constraintChecker, Collection<PNConstraint> unmetBefore) {
        for (PNConstraint constraint : this.constraintsExcept(unmetBefore)) {
            constraint.checkProbNet(this, constraintChecker);
        }
    }
    
    private List<PNConstraint> constraintsExcept(Collection<PNConstraint> unmetBefore) {
        return this.constraints.stream().filter(constraint -> !unmetBefore.contains(constraint)).toList();
    }
    
    /**
     * Each breach of the constraints of this network, with the message that says where it is, in the order of those
     * messages; empty when the network meets them all.
     */
    public List<ConstraintViolatedException> getConstraintViolations() {
        ConstraintChecker checker = new ConstraintChecker(this);
        this.checkConstraintsIn(checker);
        return checker.getViolations().stream()
                      .sorted(Comparator.comparing(ConstraintViolatedException::toString))
                      .toList();
    }
    
    /**
     * Removes all constraints in the given collection.
     *
     * @param constraints the collection of {@code PNConstraint} instances to be removed
     */
    public void removeConstraints(Collection<PNConstraint> constraints) {
        for (PNConstraint constraint : constraints) {
            removeConstraint(constraint);
        }
    }
    
    /** Wipes all constraints and their listeners. Used by {@link ProbNetCopier}. */
    void clearConstraints() {
        new ArrayList<>(constraints).forEach(this::removeConstraint);
    }
    
    /**
     * Removes the constraints whose class is exactly {@code constraintClass}, not a subclass of it.
     */
    public void removeAllConstraints(Class<PNConstraint> constraintClass) {
        List<PNConstraint> constraintsToRemove = new ArrayList<>();
        for (PNConstraint constraint : constraints) {
            if (constraint.getClass() == constraintClass) {
                constraintsToRemove.add(constraint);
            }
        }
        constraintsToRemove.forEach(constraints::remove);
    }
    
    /**
     * @return a new list with the constraints of this network
     */
    public List<PNConstraint> getConstraints() {
        return new ArrayList<>(constraints);
    }
    
    /** Returns all constraints that are instances of a certain class */
    public <TargetConstraint extends PNConstraint> Stream<TargetConstraint>
    getConstraintsOfClass(Class<TargetConstraint> constraintClass) {
        return this.constraints.stream().filter(constraintClass::isInstance).map(constraintClass::cast);
    }
    
    /** Returns a constraint that is an instance of a certain class, or {@code null} if there is none */
    public <TargetConstraint extends PNConstraint> @Nullable TargetConstraint
    getConstraintOfClass(Class<TargetConstraint> constraintClass) {
        return this.getConstraintsOfClass(constraintClass).findFirst().orElse(null);
    }
    
    /** Returns whether this network has a constraint that is an instance of a certain class */
    public boolean hasConstraintOfClass(Class<? extends PNConstraint> constraintClass) {
        return this.getConstraintsOfClass(constraintClass).findAny().isPresent();
    }
    
    
    /**
     * @return the constraints of this network that its network type does not impose
     */
    public List<PNConstraint> getAdditionalConstraints() {
        List<PNConstraint> additionalConstraints = new ArrayList<>(constraints);
        List<PNConstraint> networkTypeConstraints = ConstraintManager.getUniqueInstance()
                                                                     .buildConstraintList(networkType);
        additionalConstraints.removeAll(networkTypeConstraints);
        return additionalConstraints;
    }
    
    public NetworkType getNetworkType() {
        return networkType;
    }
    
    /**
     * Changes the network type and updates the constraint set accordingly.
     *
     * <p>The method first verifies that the current network satisfies each
     * constraint required by {@code newNetworkType} that it does not have yet.
     * Only if every check passes are constraints added/removed and the type
     * committed. If any
     * constraint is violated the network type is rolled back to its previous
     * value and a {@link ConstraintViolatedException} is thrown, leaving the
     * network in its original state.
     *
     * @param newNetworkType the network type to switch to; must not be {@code null}
     *
     * @throws ConstraintViolatedException if the current network structure violates
     *                                     a constraint required by {@code newNetworkType}
     */
    public void setNetworkType(NetworkType newNetworkType) throws ConstraintViolatedException {
        NetworkType oldNetworkType = this.networkType;
        this.networkType = newNetworkType;
        List<PNConstraint> newConstraints = ConstraintManager.getUniqueInstance().buildConstraintList(newNetworkType);
        // Add new constraints implied by the network type
        newConstraints.removeIf(this.constraints::contains);
        try {
            for (PNConstraint newConstraint : newConstraints) {
                var checker = new ConstraintChecker(this);
                newConstraint.checkProbNet(this, checker);
                checker.buildAndThrow();
            }
        } catch (ConstraintViolatedException e) {
            this.networkType = oldNetworkType;
            throw e;
        }
        for (PNConstraint newConstraint : newConstraints) {
            addConstraint(newConstraint);
        }
        this.constraints.removeIf(constraint -> !newNetworkType.isApplicableConstraint(constraint));
    }
    
    /**
     * Checks all the constraints applied to this {@code probNet}.
     *
     * @return {@code true} when all the constraints are fullfilled,
     * otherwise {@code false}.
     */
    public boolean checkProbNet() {
        return getUnsatisfiedConstraints().isEmpty();
    }
    
    /**
     * Returns the list of constraints that are currently not satisfied by this network.
     *
     * @return list of unsatisfied constraints; empty if all are satisfied
     */
    public List<PNConstraint> getUnsatisfiedConstraints() {
        List<PNConstraint> unsatisfied = new ArrayList<>();
        for (PNConstraint constraint : this.constraints) {
            if (!constraint.isMetBy(this)) {
                unsatisfied.add(constraint);
            }
        }
        return unsatisfied;
    }
    
    /** Delegates to {@link ProbNetClassifier#variablesCouldBeTemporal(ProbNet)}. */
    public boolean variablesCouldBeTemporal() {
        return ProbNetClassifier.variablesCouldBeTemporal(this);
    }
    
    /** Delegates to {@link ProbNetClassifier#isMultiagent(ProbNet)}. */
    public boolean isMultiagent() {
        return ProbNetClassifier.isMultiagent(this);
    }
    
    /** Delegates to {@link ProbNetClassifier#getNumCriteria(PotentialNetwork)}. */
    public int getNumCriteria() {
        return ProbNetClassifier.getNumCriteria(this);
    }
    
    /** Delegates to {@link ProbNetClassifier#thereAreTemporalNodes(GraphNetwork)}. */
    public boolean thereAreTemporalNodes() {
        return ProbNetClassifier.thereAreTemporalNodes(this);
    }
    
    /** Delegates to {@link ProbNetClassifier#onlyTemporal(ProbNet)}. */
    public boolean onlyTemporal() {
        return ProbNetClassifier.onlyTemporal(this);
    }
    
    /** Delegates to {@link ProbNetClassifier#onlyChanceNodes(ProbNet)}. */
    public boolean onlyChanceNodes() {
        return ProbNetClassifier.onlyChanceNodes(this);
    }
    
    /**
     * Creates a shallow structural copy of {@code this ProbNet}: copies the
     * graph and the nodes but does not copy variables nor potentials.
     *
     * @return {@code this probNet} copied.
     *
     * @see ProbNetCopier#shallowCopy(ProbNet)
     */
    public ProbNet copy() {
        return ProbNetCopier.shallowCopy(this);
    }
    
    /**
     * Returns a shallow structural copy of this network, satisfying the
     * {@link Cloneable} contract. Delegates to {@link #copy()}.
     */
    @Override
    public ProbNet clone() {
        return copy();
    }
    
    /**
     * Inserts a link ({@code directed = true} or {@code false})
     * between the nodes associated to {@code variable1} and
     * {@code variable2} in {@code this} graph. Does nothing if either
     * variable has no node in this network.
     */
    public void addLink(Variable variable1, Variable variable2, boolean directed) {
        // Get nodes
        Node node1 = getNode(variable1);
        Node node2 = getNode(variable2);
        if (node1 != null && node2 != null) {
            addLink(node1, node2, directed);
        }
    }
    
    /**
     * Removes the directed link from the node of {@code variable1} to the node
     * of {@code variable2}, if there is one, and adds a directed link from the
     * node of {@code variable2} to the node of {@code variable1}.
     */
    public void invertLink(Variable variable1, Variable variable2) {
        removeLink(variable1, variable2, true);
        addLink(variable2, variable1, true);
    }
    
    public String getName() {
        return metadata.getName();
    }
    
    public void setName(String name) {
        metadata.setName(name);
    }
    
    /**
     * @return Number of nodes in {@code probNet}. {@code int}
     */
    public int getNumNodes() {
        return nodeDepot.getNumNodes();
    }
    
    /**
     * @return Number of nodes with {@code NodeType = nodeType}.
     */
    public int getNumNodes(NodeType nodeType) {
        return nodeDepot.getNumNodes(nodeType);
    }
    
    /**
     * Delegates to {@link ProbNetPotentialQueries#tableProjectPotentials(ProbNet, EvidenceCase)}.
     *
     * @param evidenceCase Evidence in that the potentials will be projected
     *
     * @return The potentials of the network projected on the evidence
     *
     * @throws NonProjectablePotentialException if a potential cannot be projected
     */
    public List<TablePotential> tableProjectPotentials(EvidenceCase evidenceCase) throws NonProjectablePotentialException {
        return ProbNetPotentialQueries.tableProjectPotentials(this, evidenceCase);
    }
    
    /**
     * Returns all non-null potentials in this network (from every node and from
     * the constant-potential set) that satisfy {@code predicate}.
     *
     * @param predicate filter applied to each non-null potential
     *
     * @return mutable list of matching potentials
     */
    public List<Potential> getPotentials(Predicate<Potential> predicate) {
        List<Potential> potentials = new ArrayList<>();
        for (Node node : getNodes()) {
            for (Potential potential : node.getPotentials()) {
                if (predicate.test(potential)) {
                    potentials.add(potential);
                }
            }
        }
        for (Potential potential : constantPotentials) {
            if (predicate.test(potential)) {
                potentials.add(potential);
            }
        }
        return potentials;
    }
    
    /** Returns all non-null potentials in this network. */
    public List<Potential> getPotentials() {
        return getPotentials(p -> true);
    }
    
    /**
     * @return the potentials of the nodes of this network, following a topological order of the nodes.
     * Constant potentials, and the potentials of nodes in a directed cycle, are not included.
     */
    public List<Potential> getSortedPotentials() {
        List<Node> nodes = ProbNetOperations.sortTopologically(this);
        List<Potential> potentials = new ArrayList<>();
        for (Node node : nodes) {
            potentials.addAll(node.getPotentials());
        }
        return potentials;
    }
    
    /**
     * @return the nodes of {@code variables}, in the same order; {@code null} for a variable that is not in this
     * network
     */
    public List<Node> getNodes(List<Variable> variables) {
        List<Node> nodes = new ArrayList<>(variables.size());
        for (Variable variable : variables) {
            nodes.add(getNode(variable));
        }
        return nodes;
    }
    
    /**
     * @param nodeType nodetype filter
     *
     * @return All the nodes of certain kind
     */
    public List<Node> getNodes(NodeType nodeType) {
        return nodeDepot.getNodes(nodeType);
    }
    
    /**
     * Gets all utility nodes with the cECriterion
     *
     * @param cECriterion cost-effectiveness criterion filter
     *
     * @return All utility nodes with the cost effectiveness criterion
     */
    public List<Node> getNodes(CECriterion cECriterion) {
        List<Node> utilityNodes = getNodes(NodeType.UTILITY);
        List<Node> nodes = new ArrayList<>();
        
        for (Node utilityNode : utilityNodes) {
            if (utilityNode.getVariable().getDecisionCriterion().getCECriterion() == cECriterion) {
                nodes.add(utilityNode);
            }
        }
        return nodes;
    }
    
    /**
     * Returns the potentials that contain {@code variable}, looking for them in
     * its node, in the neighbors of that node and in the other parents of its
     * children. Constant potentials are not returned.
     *
     * @return the potentials found; empty if {@code variable} is not in this network
     */
    public List<Potential> getPotentials(Variable variable) {
        Node node = getNode(variable);
        if (node == null) {
            return new ArrayList<>();
        }
        
        // potentials associated to this node
        List<Potential> potentials = new ArrayList<>();
        
        // potentials in neighbors that contains variable
        Set<Node> semiNeighbors = new LinkedHashSet<>(getNeighbors(node));
        semiNeighbors.add(node);
        List<Node> children = getChildren(node);
        for (Node child : children) {
            semiNeighbors.addAll(child.getParents());
        }
        for (Node neighbor : semiNeighbors) {
            List<Potential> nodePotentials = neighbor.getPotentials();
            for (Potential potential : nodePotentials) {
                if (potential.contains(variable)) {
                    potentials.add(potential);
                }
            }
        }
        return potentials;
    }
    
    /**
     * Get all the potentials of a specific node type
     *
     * @param nodeType node type filter
     *
     * @return the potentials of the nodes of that type
     */
    public List<Potential> getPotentialsByType(NodeType nodeType) {
        return nodeDepot.getPotentialsByType(nodeType);
    }
    
    /**
     * Get all the potentials of a specific role
     *
     * @param role potential role filter
     *
     * @return All the potentials of a role.
     */
    public List<Potential> getPotentialsByRole(PotentialRole role) {
        return getPotentials(p -> p.getPotentialRole() == role);
    }
    
    /**
     * Get all the additive potentials
     *
     * @return All additive potentials. {@code List} of {@code Potential}
     */
    public List<Potential> getAdditivePotentials() {
        return getPotentials(Potential::isAdditive);
    }
    
    
    /**
     * Gets all the probability potentials that contain the
     * {@code Variable} received. The potentials that can contain that
     * variable are in the node associated to the variable and its neighbors.
     *
     * <p>Delegates to {@link ProbNetPotentialQueries#getProbPotentials(GraphNetwork, Variable)}.
     *
     * @param variable variable that belongs to this {@code ProbNet}
     *
     * @return {@code ArrayList} of potentials containing
     * {@code variable}.
     */
    public List<Potential> getProbPotentials(Variable variable) {
        return ProbNetPotentialQueries.getProbPotentials(this, variable);
    }
    
    /**
     * Gets all the utility potentials that contain the {@code variable}
     * received. Constant utility potentials are not returned.
     * <p>
     * The potentials that can contain that variable are in the node associated
     * to the variable and its neighbors.
     *
     * <p>Delegates to {@link ProbNetPotentialQueries#getUtilityPotentials(GraphNetwork, Variable)}.
     *
     * @param variable that belongs to this {@code ProbNet}
     *                 {@code Variable}.
     *
     * @return {@code ArrayList} of potentials containing
     * {@code variable}.
     */
    public List<Potential> getUtilityPotentials(Variable variable) {
        return ProbNetPotentialQueries.getUtilityPotentials(this, variable);
    }
    
    /**
     * Removes {@code potential} from this {@code ProbNet}
     *
     * @return The node where the potential was located, or {@code null} if no
     * node held it; it is then removed from the constant potentials, if it is
     * one of them
     */
    public @Nullable Node removePotential(Potential potential) {
        List<Variable> variables = potential.getVariables();
        List<Node> candidateNodes = new ArrayList<>();
        // gets nodes that could contain the potential
        if (variables.isEmpty()) {// Constant potentials can be in any
            // node
            candidateNodes = this.getNodes();
        } else {
            for (Variable variable : variables) {
                Node node = getNode(variable);
                if (node != null) {
                    candidateNodes.add(getNode(variable));
                }
            }
        }
        
        // find in such nodes the potential to remove
        for (Node node : candidateNodes) {
            if (node != null) {
                List<Potential> potentialsNode = node.getPotentials();
                for (Potential potentialNode : potentialsNode) {
                    if (potentialNode == potential) {
                        if (node.removePotential(potentialNode)) {
                            return node;
                        }
                    }
                }
            }
        }
        //Couldn't find the potential in any node.
        // By identity, as the search through the nodes just above is: removing a different constant
        // potential that happens to hold the same number would be removing the wrong one.
        constantPotentials.removeIf(constant -> constant == potential);
        return null;
    }
    
    /**
     * Removes the potentials of {@code node} and of its siblings (the nodes
     * joined to it by undirected links) that contain the variable of
     * {@code node}. The potentials of its children are not removed.
     */
    public void removePotentials(Node node) {
        // get the nodes that contains potentials associated to the variable
        List<Node> nodes = new ArrayList<>();
        Variable variable = node.getVariable();
        nodes.add(node);
        // and its siblings
        nodes.addAll(getSiblings(node));
        // for each node extract its potentials ...
        for (Node otherNode : nodes) {
            for (Potential potential : new ArrayList<>(otherNode.getPotentials())) {
                // ... and removes the potentials that contains the variable
                if (potential.getVariables().contains(variable)) {
                    otherNode.removePotential(potential);
                }
            }
        }
    }
    
    /**
     * Removes all the potentials in the array of potentials received.
     *
     * @param toRemovePotentials {@code ArrayList} of {@code Potential}
     */
    public void removePotentials(List<Potential> toRemovePotentials) {
        for (Potential potential : toRemovePotentials) {
            this.removePotential(potential);
        }
    }
    
    /**
     * Adds a node of type {@code nodeType} for {@code variable}, unless the
     * network already has one, which is then returned instead.
     * Condition: the variable must not be in the ProbNet with another node type.
     *
     * @return The {@code node} that points to {@code variable} in
     * {@code this} network.
     */
    public Node addNode(Variable variable, NodeType nodeType) {
        Node node = nodeDepot.getNode(nodeType, variable);
        if (node == null) {
            node = new Node(this, variable, nodeType);
            addNode(node);
        }
        return node;
    }
    
    /**
     * Adds {@code node}, with the potentials it holds, to this network; used,
     * for instance, to reinsert a node that has been removed.
     * Condition: the variable of {@code node} must not be in the ProbNet.
     */
    public void addNode(Node node) {
        graph.addNode(node);
        nodeDepot.addNode(node);
    }
    
    /**
     * Adds a node without potentials, as {@link #addNode(Variable, NodeType)}
     * does, and places it at the given cursor position, whose coordinates are
     * truncated to whole numbers. A decision node gets an optimal policy type.
     *
     * @param variable       the variable for the new node
     * @param nodeType       the type of node to create
     * @param cursorPosition the screen position for the new node
     */
    public void addNodeConsistently(Variable variable, NodeType nodeType, Point2D.Double cursorPosition) {
        cursorPosition = cursorPosition.clone();
        Node newNode = addNode(variable, nodeType);
        if (nodeType == NodeType.DECISION) {
            newNode.setPolicyType(PolicyType.OPTIMAL);
        }
        newNode.setCoordinateX((int) cursorPosition.getX());
        newNode.setCoordinateY((int) cursorPosition.getY());
    }
    
    
    /**
     * @param nameOfVariable {@code String}
     *
     * @return The {@code Node} that matches the
     * {@code nameOfVariable}
     */
    public @Nullable Node getNode(String nameOfVariable) {
        return nodeDepot.getNode(nameOfVariable);
    }
    
    /**
     * @param nameOfVariable {@code String}
     * @param nodeType       {@code NodeType}
     *
     * @return The node with {@code nameOfVariable} and
     * {@code nodeType} if exists otherwise null
     */
    public @Nullable Node getNode(String nameOfVariable, NodeType nodeType) {
        return nodeDepot.getNode(nameOfVariable, nodeType);
    }
    
    /**
     * @param variable {@code Variable}
     *
     * @return The {@code Node} that matches the {@code Variable}
     */
    public @Nullable Node getNode(Variable variable) {
        return nodeDepot.getNode(variable);
    }
    
    /**
     * @param variableName name of the variable
     *                     . {@code String}
     *
     * @return variable that matches {@code variableName} if exists,
     * otherwise {@code null}. {@code Variable}
     */
    public @Nullable Variable getVariable(String variableName) {
        Node node = getNode(variableName);
        return node == null ? null : node.getVariable();
    }
    
    /**
     * Returns variable on a certain timeSlice
     *
     * @param baseName  base name of the variable
     * @param timeSlice time slice of the variable
     *
     * @return return variable with that basename and time slice
     */
    public @Nullable Variable getVariable(String baseName, int timeSlice) {
        return getVariable(baseName + " [" + timeSlice + "]");
    }
    
    /**
     * @param timeDifference time slice difference
     *
     * @return the variable of this network that has the same base name as
     * {@code variable} and is {@code timeDifference} slices after it, or
     * {@code null} if there is none
     */
    public @Nullable Variable getShiftedVariable(Variable variable, int timeDifference) {
        return getVariable(variable.getBaseName(), variable.getTimeSlice() + timeDifference);
    }
    
    // TODO Con este nuevo metodo podemos evitar la chapuza hecha en
    // varios lugares de invocar getVariable para ver si lanzaba una excepcion.
    // Revisar el uso de esa excepcion y evitarla en lo posible.
    
    /**
     * @param variableName the name to check
     *
     * @return {@code true} if this network contains a variable with the given name
     */
    public boolean containsVariable(String variableName) {
        return nodeDepot.getNode(variableName) != null;
    }
    
    /**
     * @param variable the variable to check
     *
     * @return {@code true} if this network contains the given variable
     */
    public boolean containsVariable(Variable variable) {
        return getNode(variable) != null;
    }
    
    /**
     * Returns true if this probNet contains the shifted variable
     *
     * @param variable       variable
     * @param timeDifference time difference
     *
     * @return if the probNet contains that shifted variable returns true, else in other case
     */
    public boolean containsShiftedVariable(Variable variable, int timeDifference) {
        int timeSlice = variable.getTimeSlice() + timeDifference;
        String baseName = variable.getBaseName();
        return containsVariable(baseName + " [" + timeSlice + "]");
    }
    
    /**
     * Adds the received potential to the list of potentials of the conditioned
     * variable (the first one); a potential with no variables is added to the
     * constant potentials. Each variable of the potential that is not in the
     * network is added as a chance node. If A is the first variable in the
     * potential and B<sub>0</sub> ... B<sub>n</sub> the remainders, a directed
     * link B<sub>i</sub> -&gt; A is added where missing; in a network with the
     * constraint {@link OnlyUndirectedLinks}, an undirected link is added
     * between every two variables of the potential instead.
     *
     * @return The {@code Node} in which the {@code potential}
     * received has been added, or {@code null} for a constant potential.
     */
    public Node addPotential(Potential potential) {
        return addPotential(potential, null);
    }
    
    /**
     * As {@link #addPotential(Potential)}, but a variable that is not in this network is added with the node type
     * it has in {@code originalProbNet}, or as a chance node if it is not there.
     *
     * @param originalProbNet the network from which this one is being built; may be {@code null}
     *
     * @return The {@code Node} in which the {@code potential}
     * received has been added, or {@code null} for a constant potential.
     */
    public @Nullable Node addPotential(Potential potential, ProbNet originalProbNet) {
        List<Variable> variables = potential.getVariables();
        List<Node> nodes = new ArrayList<>();
        for (Variable variable : variables) {
            // add the variables that are not yet in the network
            Node node = getNode(variable);
            if (node == null) {
                NodeType nodeType = (originalProbNet == null || originalProbNet.getNode(variable) == null) ?
                        NodeType.CHANCE : originalProbNet.getNode(variable).getNodeType();
                node = addNode(variable, nodeType);
            }
            nodes.add(node);
        }
        
        // add the potential
        if (variables.isEmpty()) {
            addConstantPotential(potential);
        } else {
            nodes.getFirst().addPotential(potential);
        }
        
        // draw links between the variables
        boolean isDirected = !this.hasConstraintOfClass(OnlyUndirectedLinks.class);
        if (isDirected) {
            // TODO - CHECK
            if (variables.isEmpty()) {
                return null;
            }
            Node conditionedNode = nodes.getFirst();
            for (int i = 1; i < nodes.size(); i++) {
                Node conditioningNode = nodes.get(i);
                if (!isParent(conditioningNode, conditionedNode)) {
                    addLink(conditioningNode, conditionedNode, true);
                }
            }
        } else {
            int potentialSize = nodes.size();
            for (int i = 0; i < potentialSize - 1; i++) {
                Node node1 = nodes.get(i);
                for (int j = i + 1; j < potentialSize; j++) {
                    Node node2 = nodes.get(j);
                    if (!isSibling(node1, node2)) {
                        addLink(node1, node2, false);
                    }
                }
            }
        }
        return nodes.isEmpty() ? null : nodes.getFirst();
    }
    
    /**
     * Returns all variables except those attached to UTILITY nodes.
     * This includes CHANCE, DECISION, EVENT, SV_PRODUCT and SV_SUM nodes.
     *
     * @return list of non-utility variables
     */
    public List<Variable> getNonUtilityVariables() {
        return new ArrayList<>(getNodes()
                                       .stream()
                                       .filter(node -> node.getNodeType() != NodeType.UTILITY)
                                       .map(Node::getVariable)
                                       .toList());
    }
    
    /**
     * @deprecated Use {@link #getNonUtilityVariables()} instead.
     * The name is misleading: it also returns EVENT, SV_PRODUCT
     * and SV_SUM variables, not just CHANCE and DECISION.
     */
    @Deprecated
    public List<Variable> getChanceAndDecisionVariables() {
        return getNonUtilityVariables();
    }
    
    /**
     * @return Variables corresponding to the node type received.
     */
    public List<Variable> getVariables(NodeType nodeType) {
        return new ArrayList<>(getNodes(nodeType).stream().map(Node::getVariable).toList());
    }
    
    /** @return all variables in this network */
    public ArrayList<Variable> getVariables() {
        return new ArrayList<>(getNodes().stream().map(Node::getVariable).toList());
    }
    
    /** @return the names of all variables in this network */
    public ArrayList<String> getVariablesNames() {
        return new ArrayList<>(getNodes().stream().map(Node::getVariable).map(Variable::getName).toList());
    }
    
    
    /**
     * Removes {@code node} from {@code this ProbNet} and removes
     * also the associated {@code node} from the associated
     * {@code Graph}.
     */
    public void removeNode(Node node) {
        graph.removeNode(node);
        nodeDepot.removeNode(node);
    }
    
    public void removeLink(Variable variable1, Variable variable2, boolean directed) {
        removeLink(getNode(variable1), getNode(variable2), directed);
    }
    
    /**
     * @return Number of potentials of the nodes, not counting the constant potentials.
     */
    public int getNumPotentials() {
        return nodeDepot.getNumPotentials();
    }
    
    /** @return the edit support that manages undo/redo and listeners */
    public PNESupport getPNESupport() {
        return pNESupport;
    }
    
    /** Package-private accessor to the metadata object (for copiers and serializers). */
    NetworkMetadata getMetadata() {
        return metadata;
    }
    
    public String getComment() {
        return metadata.getComment();
    }
    
    public void setComment(String comment) {
        metadata.setComment(comment);
    }
    
    public State[] getDefaultStates() {
        return metadata.getDefaultStates();
    }
    
    public void setDefaultStates(State[] defaultStates) {
        metadata.setDefaultStates(defaultStates);
    }
    
    /**
     * Adds a node of the same type as {@code oldNode} whose variable is a copy of the old one moved
     * {@code timeDifference} slices, with the same decision criterion, and with the properties of
     * {@code oldNode}; it is placed at the coordinates of {@code oldNode} plus the offsets. Potentials and links
     * are not copied.
     * Condition: oldNode belongs to this probNet
     *
     * @return the new node
     */
    public Node addShiftedNode(Node oldNode, int timeDifference, double coordinateXOffset, double coordinateYOffset) {
        Variable oldVariable = oldNode.getVariable();
        Variable newVariable = oldVariable.clone();
        newVariable.setTimeSlice(oldVariable.getTimeSlice() + timeDifference);
        // The same criterion as the variable it comes from, not a copy
        newVariable.setDecisionCriterion(oldVariable.getDecisionCriterion());
        Node newNode = addNode(newVariable, oldNode.getNodeType());
        // The coordinates go afterwards because this node is not placed on top of the one it comes
        // from but shifted to another slice.
        oldNode.copyPropertiesTo(newNode);
        newNode.setCoordinateX(oldNode.getCoordinateX() + coordinateXOffset);
        newNode.setCoordinateY(oldNode.getCoordinateY() + coordinateYOffset);
        return newNode;
    }
    
    public List<StringWithProperties> getAgents() {
        return metadata.getAgents();
    }
    
    public void setAgents(List<StringWithProperties> agents) {
        metadata.setAgents(agents);
    }
    
    public List<Criterion> getDecisionCriteria() {
        return metadata.getDecisionCriteria();
    }
    
    public void setDecisionCriteria(List<Criterion> decisionCriteria) {
        metadata.setDecisionCriteria(decisionCriteria);
    }
    
    /** @return whether the network comment should be displayed when the file is opened */
    public boolean getShowCommentWhenOpening() {
        return metadata.getShowCommentWhenOpening();
    }
    
    public void setShowCommentWhenOpening(boolean show) {
        metadata.setShowCommentWhenOpening(show);
    }
    
    /**
     * Node calls this method when its variable instance has been changed, so
     * that probNet updates its reference too.
     *
     * @param oldVariable old variable to be updated
     */
    public void updateVariable(Variable oldVariable) {
        Node node = nodeDepot.getNode(oldVariable);
        nodeDepot.removeNode(oldVariable);
        nodeDepot.addNode(node);
    }
    
    public InferenceOptions getInferenceOptions() {
        return metadata.getInferenceOptions();
    }
    
    public void setInferenceOptions(InferenceOptions inferenceOptions) {
        metadata.setInferenceOptions(inferenceOptions);
    }
    
    public CycleLength getCycleLength() {
        return metadata.getCycleLength();
    }
    
    /** Sets the cycle length of the network, which every cycle length shift of the network also takes. */
    public void setCycleLength(CycleLength cycleLength) {
        metadata.setCycleLength(cycleLength);
        if (cycleLength != null) {
            for (Potential potential : getPotentials()) {
                for (CycleLengthShift shift : CycleLengthShift.allIn(potential)) {
                    shift.setCycleLength(cycleLength);
                }
            }
        }
    }
    
    /**
     * Creates a full deep copy of {@code this ProbNet}: all mutable objects
     * (criteria, cycle length, inference options, nodes, potentials, link
     * intervals) are cloned into independent instances.
     *
     * @see ProbNetCopier#deepCopy(ProbNet)
     */
    public ProbNet deepCopy() {
        return ProbNetCopier.deepCopy(this);
    }
    
    /**
     * Returns an unmodifiable view of the constant potentials (those with no
     * associated variables). Use {@link #addPotential(Potential)} to add new
     * constant potentials and {@link #removePotential(Potential)} to remove them.
     *
     * @return unmodifiable view of the constant potentials
     */
    public List<Potential> getConstantPotentials() {
        return Collections.unmodifiableList(constantPotentials);
    }

    /**
     * Adds a constant potential unless that very object is already there. Identity, not equality: two
     * constants holding the same number are two utilities to be added up, and only the same object
     * added twice is a repetition.
     */
    private void addConstantPotential(Potential potential) {
        for (Potential constant : constantPotentials) {
            if (constant == potential) {
                return;
            }
        }
        constantPotentials.add(potential);
    }
    
    
    /** @return unmodifiable view of format-specific additional properties */
    public Map<String, String> getAdditionalProperties() {
        return metadata.getAdditionalProperties();
    }
    
    public void setAdditionalProperties(Map<String, String> additionalProperties) {
        metadata.setAdditionalProperties(additionalProperties);
    }
    
    public void putAdditionalProperty(String key, String value) {
        metadata.putAdditionalProperty(key, value);
    }
    
    /**
     * Moves the specified nodes to the given positions. A name with no node in
     * this network is skipped.
     *
     * @param namesNode    names of the nodes to move
     * @param newPositions corresponding new positions for each node
     *
     * @throws IllegalArgumentException if the lists have different sizes
     */
    public void moveNode(List<String> namesNode, List<Point2D.Double> newPositions) {
        if (namesNode.size() != newPositions.size()) {
            throw new IllegalArgumentException(
                    "namesNode and newPositions must have the same size: "
                            + namesNode.size() + " vs " + newPositions.size());
        }
        for (int i = 0; i < namesNode.size(); i++) {
            Node node = getNode(namesNode.get(i));
            if (node != null) {
                node.setCoordinateX(newPositions.get(i).getX());
                node.setCoordinateY(newPositions.get(i).getY());
            }
        }
    }
    
    /** Delegates to {@link ProbNetAgentManager#modifyAgent(ProbNet, StateAction, String, Object[][])}. */
    public void modifyAgent(StateAction stateAction, String agentName, Object[][] dataTable) {
        ProbNetAgentManager.modifyAgent(this, stateAction, agentName, dataTable);
    }
    
    // =========================================================
    // Graph structure — delegation to internal Graph<Node>
    // =========================================================
    
    public List<Node> getNodes() {
        return graph.getNodes();
    }
    
    public List<Node> getChildren(Node node) {
        return graph.getChildren(node);
    }
    
    public List<Node> getParents(Node node) {
        return graph.getParents(node);
    }
    
    public List<Node> getSiblings(Node node) {
        return graph.getSiblings(node);
    }
    
    public List<Node> getNeighbors(Node node) {
        return graph.getNeighbors(node);
    }
    
    public int getNumChildren(Node node) {
        return graph.getNumChildren(node);
    }
    
    public int getNumParents(Node node) {
        return graph.getNumParents(node);
    }
    
    public int getNumSiblings(Node node) {
        return graph.getNumSiblings(node);
    }
    
    public int getNumNeighbors(Node node) {
        return graph.getNumNeighbors(node);
    }
    
    /** Returns whether {@code node1} is a child of {@code node2}. */
    public boolean isChild(Node node1, Node node2) {
        return graph.isChild(node1, node2);
    }
    
    /** Returns whether {@code node1} is a parent of {@code node2}. */
    public boolean isParent(Node node1, Node node2) {
        return graph.isParent(node1, node2);
    }
    
    public boolean isSibling(Node node1, Node node2) {
        return graph.isSibling(node1, node2);
    }
    
    public boolean isNeighbor(Node node1, Node node2) {
        return graph.isNeighbor(node1, node2);
    }
    
    public Link<Node> addLink(Node node1, Node node2, boolean directed) {
        return graph.addLink(node1, node2, directed);
    }
    
    public void removeLink(Node node1, Node node2, boolean directed) {
        graph.removeLink(node1, node2, directed);
    }
    
    public void removeLink(Link<Node> link) {
        graph.removeLink(link);
    }

    /**
     * @return the order that the links, children and parents of {@code nodes} have now
     */
    public Graph.Order<Node> linkOrderOf(Collection<Node> nodes) {
        return graph.orderOf(nodes);
    }

    /**
     * Puts the links, children and parents of some nodes back in the order {@link #linkOrderOf} took, as
     * {@link Graph#restoreOrder} does.
     */
    public void restoreLinkOrder(Graph.Order<Node> order) {
        graph.restoreOrder(order);
    }
    
    public void removeLinks(Node node) {
        graph.removeLinks(node);
    }
    
    public Link<Node> getLink(Node node1, Node node2, boolean directed) {
        return graph.getLink(node1, node2, directed);
    }
    
    public List<Link<Node>> getLinks(Node node) {
        return graph.getLinks(node);
    }
    
    public List<Link<Node>> getLinks() {
        return graph.getLinks();
    }
    
    public int getNumLinks(Node node) {
        return graph.getNumLinks(node);
    }
    
    /**
     * @deprecated does nothing: the links of a network are explicit from the moment they are added.
     */
    @Deprecated @SuppressWarnings({ "unused", "removal" })
    public void makeLinksExplicit(boolean createLabelledLinks) {
        // Nothing to do: see Graph.
    }

    /**
     * @deprecated always {@code true}: the links of a network are always explicit.
     */
    @Deprecated public boolean hasExplicitLinks() {
        return true;
    }
    
    /** As {@link Graph#existsPath}: whether a path from {@code node1} to {@code node2} avoids {@code linksToIgnore}. */
    public boolean existsPath(Node node1, Node node2, boolean directed, List<Link<Node>> linksToIgnore) {
        return graph.existsPath(node1, node2, directed, linksToIgnore);
    }
    
    /** Adds an undirected link between each pair of nodes in {@code nodeList} that were not siblings yet. */
    public void marry(Collection<Node> nodeList) {
        graph.marry(nodeList);
    }
    
    @Override
    public String toString() {
        String out = "Type: " + networkType.toString() + "\n";
        List<Node> nodes = getNodes();
        int numPotentials = getNumPotentials();
        int numNodes = nodes.size();
        if (numNodes == 0) {
            out += "No nodes.\n";
        } else {
            out += "Nodes (" + numNodes + "): ";
            for (Node node : nodes) {
                out += ("\n  ") + node.toString();
            }
            out += "\n";
        }
        if (numPotentials == 0) {
            out += "No potentials.\n";
        } else {
            out += "Number of potentials: " + numPotentials + "\n";
        }
        if (constraints.isEmpty()) {
            out += "No constraints\n";
        } else {
            String constraintsAsStr = constraints.stream().map(constraint -> {
                String strConstraint = constraint.toString();
                return strConstraint.substring(strConstraint.lastIndexOf('.') + 1);
            }).collect(Collectors.joining(", "));
            out += "Constraints: " + constraintsAsStr + "\n";
        }
        if (getAgents() != null) {
            out += "\nAgents:\n" + getAgents();
        }
        return out;
    }
    
}
