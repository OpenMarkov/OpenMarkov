package org.openmarkov.core.exception;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.localize.Localizable;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.AllChanceVariablesHaveChancePotentials;
import org.openmarkov.core.model.network.constraint.DistinctLinks;
import org.openmarkov.core.model.network.constraint.DistinctVariableNames;
import org.openmarkov.core.model.network.constraint.EveryCycleHasAnEvent;
import org.openmarkov.core.model.network.constraint.FixedNodes;
import org.openmarkov.core.model.network.constraint.MaxNumParents;
import org.openmarkov.core.model.network.constraint.ModelNetworkConstraint;
import org.openmarkov.core.model.network.constraint.NoAlwaysObservedDescendantOfDecision;
import org.openmarkov.core.model.network.constraint.NoBackwardLink;
import org.openmarkov.core.model.network.constraint.NoCycle;
import org.openmarkov.core.model.network.constraint.NoDiscretizedChanceNodes;
import org.openmarkov.core.model.network.constraint.NoEventNodes;
import org.openmarkov.core.model.network.constraint.NoMixedParents;
import org.openmarkov.core.model.network.constraint.NoMultipleLinks;
import org.openmarkov.core.model.network.constraint.NoSelfLoop;
import org.openmarkov.core.model.network.constraint.NoUtilityParent;
import org.openmarkov.core.model.network.constraint.OneRelationPerNode;
import org.openmarkov.core.model.network.constraint.OnlyAtemporalVariables;
import org.openmarkov.core.model.network.constraint.OnlyChanceNodes;
import org.openmarkov.core.model.network.constraint.OnlyContinuousVariables;
import org.openmarkov.core.model.network.constraint.OnlyDirectedLinks;
import org.openmarkov.core.model.network.constraint.OnlyDiscreteVariables;
import org.openmarkov.core.model.network.constraint.OnlyOneAgent;
import org.openmarkov.core.model.network.constraint.OnlyOneOrphanInitialEvent;
import org.openmarkov.core.model.network.constraint.OnlySelfLoopsWithEventAndChanceNodes;
import org.openmarkov.core.model.network.constraint.OnlyTemporalVariables;
import org.openmarkov.core.model.network.constraint.OnlyUndirectedLinks;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.constraint.UtilityNodes;
import org.openmarkov.core.model.network.constraint.ValidCriterionName;
import org.openmarkov.core.model.network.constraint.ValidState;
import org.openmarkov.core.stringformat.LocalizationFormatter;

import java.util.Collection;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * A network, or an edit of it, that breaks a constraint of the network. Each nested class is one way of breaking one.
 */
public abstract class ConstraintViolatedException extends OpenMarkovException {
    public final PNConstraint constraint;
    
    public ConstraintViolatedException(PNConstraint constraint) {
        super();
        this.constraint = constraint;
    }
    
    /**
     * Returns the message that names the constraint, followed on another line by the message of the concrete
     * exception.
     */
    @Override public @NotNull String localize(LocalizationFormatter formatter) {
        String constraintExceptionMessage = Localizable.localize(this, formatter, ConstraintViolatedException.class.getName());
        String concreteExceptionMessage = Localizable.localize(this, formatter, this.getClass().getName());
        return constraintExceptionMessage + System.lineSeparator() + concreteExceptionMessage;
    }
    
    @Override public String toString() {
        return this.localize();
    }

    /**
     * @return the constraints that the network breaks: that of this exception, or, when there are several, each of
     * them once. {@link #constraint} is null when there are several (error 451 of the pending list).
     */
    public List<PNConstraint> constraints() {
        return constraint == null ? List.of() : List.of(constraint);
    }

    /** Several violations found together; the message groups them by constraint. */
    public static class MultipleConstraintsViolated extends ConstraintViolatedException {
        
        private final TreeMap<PNConstraint, TreeSet<ConstraintViolatedException>> exceptionsMap;
        
        public MultipleConstraintsViolated(Collection<ConstraintViolatedException> exceptions) {
            super(null);
            exceptionsMap = new TreeMap<>(Comparator.comparing(constraint -> constraint.getClass().getSimpleName()));
            for (ConstraintViolatedException exception : exceptions) {
                exceptionsMap
                        .computeIfAbsent(exception.constraint,
                                         k -> new TreeSet<>(Comparator.comparing(Object::toString)))
                        .add(exception);
            }
        }
        
        @Override public List<PNConstraint> constraints() {
            return List.copyOf(exceptionsMap.keySet());
        }

        @Override public @Nullable String getExceptionTitle() {
            if (thereIsOnlyOneKindOfConstraintViolated()) {
                return getFirstExceptionFound().getExceptionTitle();
            }
            return super.getExceptionTitle();
        }
        
        @Override public @NotNull String localize(LocalizationFormatter formatter) {
            var exceptionsMapAsStrings = this.exceptionsMap.values().stream().map(exceptions -> {
                var firstExceptionFound = exceptions.iterator().next();
                String constraintExceptionMessage = Localizable.localize(firstExceptionFound, formatter, ConstraintViolatedException.class.getName());
                var concreteExceptionMessages = exceptions
                        .stream()
                        .map(e -> Localizable.localize(e, formatter, e.getClass().getName()))
                        .map(MultipleConstraintsViolated::tabList)
                        .collect(Collectors.joining(System.lineSeparator()));
                return constraintExceptionMessage + System.lineSeparator() + concreteExceptionMessages;
            });
            if (thereIsOnlyOneKindOfConstraintViolated()) {
                return exceptionsMapAsStrings.findFirst().get();
            }
            String constraintExceptionMessage = Localizable.localize(this, formatter, MultipleConstraintsViolated.class.getName());
            String individualConstraintViolationReasons = exceptionsMapAsStrings
                    .map(MultipleConstraintsViolated::tabList)
                    .collect(Collectors.joining(System.lineSeparator()));
            return constraintExceptionMessage + System.lineSeparator() + individualConstraintViolationReasons;
        }
        
        private static String tabList(String originalText) {
            String finalText = "";
            Iterator<String> lines = originalText.lines().iterator();
            if (lines.hasNext()) {
                finalText += "- " + lines.next();
            }
            while (lines.hasNext()) {
                finalText += System.lineSeparator() + "  " + lines.next();
            }
            return finalText;
        }
        
        private @Nullable ConstraintViolatedException getFirstExceptionFound() {
            TreeSet<ConstraintViolatedException> firstExceptionTree = getFirstExceptionTree();
            if (firstExceptionTree == null) return null;
            return firstExceptionTree.stream().findFirst().orElse(null);
        }
        
        private @Nullable TreeSet<ConstraintViolatedException> getFirstExceptionTree() {
            Collection<TreeSet<ConstraintViolatedException>> exceptionsTrees = exceptionsMap.values();
            if (exceptionsTrees.isEmpty()) {
                return null;
            }
            TreeSet<ConstraintViolatedException> firstExceptionTree = exceptionsTrees.stream().findFirst().orElse(null);
            if (firstExceptionTree == null || firstExceptionTree.isEmpty()) {
                return null;
            }
            return firstExceptionTree;
        }
        
        private boolean thereIsOnlyOneKindOfConstraintViolated() {
            return exceptionsMap.keySet().size() == 1 && !exceptionsMap.values().stream().findFirst().get().isEmpty();
        }
        
        
    }
    
    /** A link to be added or inverted already exists. */
    public static class LinkAlreadyExists extends ConstraintViolatedException {
        public LinkAlreadyExists(DistinctLinks constraint, Node from, Node to) {
            super(constraint);
            this.from = from;
            this.to = to;
        }
        
        public final Node from;
        public final Node to;
    }
    
    /** A variable gets the name of another variable of the network. */
    public static class VariableNameIsAlreadyPresent extends ConstraintViolatedException {
        
        public VariableNameIsAlreadyPresent(DistinctVariableNames constraint, String name) {
            super(constraint);
            this.name = name;
        }
        
        public final String name;
    }
    
    /** A link would give a node more parents than the network allows. */
    public static class NodeCannotHaveMoreParents extends ConstraintViolatedException {
        
        public NodeCannotHaveMoreParents(MaxNumParents constraint, Node node, int parentsSize) {
            super(constraint);
            this.node = node;
            this.parentsSize = parentsSize;
        }
        
        public final Node node;
        public final int parentsSize;
    }
    
    /** A link that learning cannot add, because the model network it follows does not allow it. */
    public static class ModelDoesNotAllowAddingLink extends ConstraintViolatedException {
        
        public ModelDoesNotAllowAddingLink(ModelNetworkConstraint constraint, Variable from, Variable to) {
            super(constraint);
            this.from = from;
            this.to = to;
        }
        
        public final Variable from;
        public final Variable to;
    }
    
    /** A link that learning cannot invert, because the model network it follows does not allow it. */
    public static class ModelDoesNotAllowInvertingLink extends ConstraintViolatedException {
        
        public ModelDoesNotAllowInvertingLink(ModelNetworkConstraint constraint, Variable from, Variable to) {
            super(constraint);
            this.from = from;
            this.to = to;
        }
        
        public final Variable from;
        public final Variable to;
    }
    
    /** A link that learning cannot remove, because the model network it follows does not allow it. */
    public static class ModelDoesNotAllowRemovingLink extends ConstraintViolatedException {
        
        public ModelDoesNotAllowRemovingLink(ModelNetworkConstraint constraint, Variable from, Variable to) {
            super(constraint);
            this.from = from;
            this.to = to;
        }
        
        public final Variable from;
        public final Variable to;
    }
    
    /** A new node in a network that is being learned. */
    public static class CannotAddNodeWhileLearning extends ConstraintViolatedException {
        
        public CannotAddNodeWhileLearning(FixedNodes constraint, Variable variable) {
            super(constraint);
            this.variable = variable;
        }
        
        public final Variable variable;
    }
    
    /** The removal of a node of a network that is being learned. */
    public static class CannotRemoveNodeWhileLearning extends ConstraintViolatedException {
        
        public CannotRemoveNodeWhileLearning(FixedNodes constraint, Node node) {
            super(constraint);
            this.node = node;
        }
        
        public final Node node;
    }
    
    /** A chance variable without a potential of its own. */
    public static class VariableHasNoPotentials extends ConstraintViolatedException {
        
        public VariableHasNoPotentials(AllChanceVariablesHaveChancePotentials constraint, Variable variable) {
            super(constraint);
            this.variable = variable;
        }
        
        public final Variable variable;
    }
    
    /** A node with more than one link to the same node. */
    public static class NodeHasRepeatedLinks extends ConstraintViolatedException {
        
        public NodeHasRepeatedLinks(DistinctLinks distinctLinks, Node node) {
            super(distinctLinks);
            this.node = node;
        }
        
        public final Node node;
    }
    
    /** A node with more than one probability or utility relation. */
    public static class NodeHasMoreThanOneRelation extends ConstraintViolatedException {
        
        public NodeHasMoreThanOneRelation(OneRelationPerNode constraint, Node node, int numRelations) {
            super(constraint);
            this.node = node;
            this.numRelations = numRelations;
        }
        
        public final Node node;
        public final int numRelations;
    }
    
    /** A node with more parents than the network allows. */
    public static class NodeHasMoreParentsThanAllowed extends ConstraintViolatedException {
        
        public NodeHasMoreParentsThanAllowed(MaxNumParents maxNumParents, Node child, int numParents, int maxNumOfParentsAllowed) {
            super(maxNumParents);
            this.child = child;
            this.numParents = numParents;
            this.maxNumOfParentsAllowed = maxNumOfParentsAllowed;
        }
        
        public final Node child;
        public final int numParents;
        public final int maxNumOfParentsAllowed;
    }
    
    /** An always-observed variable that is a descendant of a decision node. */
    public static class AlwaysObservedVariableIsDescendantOfDecisionNode extends ConstraintViolatedException {
        
        public AlwaysObservedVariableIsDescendantOfDecisionNode(NoAlwaysObservedDescendantOfDecision constraint, Node alwaysObservedNode, Node decisionNode) {
            super(constraint);
            this.alwaysObservedNode = alwaysObservedNode;
            this.decisionNode = decisionNode;
        }
        
        public final Node alwaysObservedNode;
        public final Node decisionNode;
    }
    
    
    /** A link from a time slice to an earlier one. */
    public static class CannotAddLinkToAPreviousTimeSlice extends ConstraintViolatedException {
        
        public CannotAddLinkToAPreviousTimeSlice(NoBackwardLink constraint, Variable parentVariable, Variable childVariable) {
            super(constraint);
            this.parentVariable = parentVariable;
            this.childVariable = childVariable;
        }
        
        public final Variable parentVariable;
        public final Variable childVariable;
    }
    
    /** A link that is part of a cycle of more than one node with no event node. */
    public static class CycleWithoutAnEvent extends ConstraintViolatedException {
        
        public CycleWithoutAnEvent(EveryCycleHasAnEvent constraint, Node parent, Node child) {
            super(constraint);
            this.parent = parent;
            this.child = child;
        }
        
        public final Node parent;
        public final Node child;
    }
    
    /** A link that closes a cycle. */
    public static class ThereIsACycle extends ConstraintViolatedException {
        
        public ThereIsACycle(NoCycle noCycle, Node parent, Node child) {
            super(noCycle);
            this.parent = parent;
            this.child = child;
        }
        
        public final Node parent;
        public final Node child;
    }
    
    /** A variable with an empty name. */
    public static class NameOfVariableCannotBeEmpty extends ConstraintViolatedException {
        
        public NameOfVariableCannotBeEmpty(PNConstraint constraint, Variable variable) {
            super(constraint);
            this.variable = variable;
        }
        
        public final Variable variable;
    }
    
    /** A variable name with a character that a network file cannot keep. */
    public static class NameOfVariableHasACharacterAFileCannotKeep extends ConstraintViolatedException {
        
        public NameOfVariableHasACharacterAFileCannotKeep(PNConstraint constraint, String variableName,
                                                          String character) {
            super(constraint);
            this.variableName = variableName;
            this.character = character;
        }
        
        public final String variableName;
        public final String character;
    }
    
    
    /** A link that would mix, among the parents of a utility node, utility nodes with chance or decision nodes. */
    public static class MixedParentDoesntAllowThisNodeType extends ConstraintViolatedException {
        
        public MixedParentDoesntAllowThisNodeType(NoMixedParents constraint, Node child, Node parent) {
            super(constraint);
            this.child = child;
            this.parent = parent;
        }
        
        public final Node child;
        public final Node parent;
    }
    
    /** A utility node whose parents mix utility nodes with chance or decision nodes. */
    public static class MixedParentContainsMoreThanOneSet extends ConstraintViolatedException {
        
        public MixedParentContainsMoreThanOneSet(NoMixedParents constraint, Node child, List<Node> chanceOrDecisionNodes, List<Node> utilityNodes) {
            super(constraint);
            this.child = child;
            this.chanceOrDecisionNodes = chanceOrDecisionNodes;
            this.utilityNodes = utilityNodes;
        }
        
        public final Node child;
        public final List<Node> chanceOrDecisionNodes;
        public final List<Node> utilityNodes;
    }
    
    
    /** Two nodes joined by both a directed and an undirected link. */
    public static class DirectedLinkCannotMatchAnUndirectedLink extends ConstraintViolatedException {
        
        public DirectedLinkCannotMatchAnUndirectedLink(NoMultipleLinks constraint, Node node1, Node node2) {
            super(constraint);
            this.node1 = node1;
            this.node2 = node2;
        }
        
        public final Node node1;
        public final Node node2;
    }
    
    /** A link from a node to itself. */
    public static class CannotSelfLink extends ConstraintViolatedException {
        
        public CannotSelfLink(NoSelfLoop constraint, Node node) {
            super(constraint);
            this.node = node;
        }
        
        public final Node node;
    }
    
    
    /** A node that is not a utility node with a utility node as parent. */
    public static class CannotHaveUtilityParent extends ConstraintViolatedException {
        
        public CannotHaveUtilityParent(NoUtilityParent constraint, Node child, Node utilityNode) {
            super(constraint);
            this.child = child;
            this.utilityNode = utilityNode;
        }
        
        public final Node child;
        public final Node utilityNode;
    }
    
    /** A temporal variable in a network that admits only atemporal ones. */
    public static class OnlyAtemporalVariablesAllowed extends ConstraintViolatedException {
        
        public OnlyAtemporalVariablesAllowed(OnlyAtemporalVariables onlyAtemporalVariables, Variable variable) {
            super(onlyAtemporalVariables);
            this.variable = variable;
        }
        
        public final Variable variable;
    }
    
    /** A node that is not a chance node in a network that admits only chance nodes. */
    public static class OnlyChanceNodesAllowed extends ConstraintViolatedException {
        
        public OnlyChanceNodesAllowed(OnlyChanceNodes onlyChanceNodes, Variable variable) {
            super(onlyChanceNodes);
            this.variable = variable;
        }
        
        public final Variable variable;
    }
    
    /**
     * A network that does not admit events would get one. It names the variable, which exists before the node
     * (error 178).
     */
    public static class CannotHaveEventNodeException extends ConstraintViolatedException {
        
        public final Variable eventVariable;
        
        public CannotHaveEventNodeException(NoEventNodes constraint, Variable eventVariable) {
            super(constraint);
            this.eventVariable = eventVariable;
        }
        
    }
    
    
    /** More than one initial event, in a network that admits only one; it holds those that already are. */
    public static class SeveralInitialEvents extends ConstraintViolatedException {
        
        public final List<Node> initialEvents;
        
        public SeveralInitialEvents(OnlyOneOrphanInitialEvent constraint, List<Node> initialEvents) {
            super(constraint);
            this.initialEvents = initialEvents;
        }
    }
    
    /** An initial event with parents. */
    public static class InitialEventWithParents extends ConstraintViolatedException {
        
        public final Node initialEvent;
        
        public InitialEventWithParents(OnlyOneOrphanInitialEvent constraint, Node initialEvent) {
            super(constraint);
            this.initialEvent = initialEvent;
        }
    }
    
    
    /** A chance node divided into intervals in a network of events (error 106 of the pending list). */
    public static class DiscretizedChanceNode extends ConstraintViolatedException {

        public final Node node;

        public DiscretizedChanceNode(NoDiscretizedChanceNodes constraint, Node node) {
            super(constraint);
            this.node = node;
        }
    }

    /** A link from a node to itself, in a network that admits such links only on event and chance nodes. */
    public static class OnlySelfLoopsWithEventAndChanceNodesException extends ConstraintViolatedException {
        
        public final Node node;
        
        public OnlySelfLoopsWithEventAndChanceNodesException(OnlySelfLoopsWithEventAndChanceNodes constraint, Node node) {
            super(constraint);
            this.node = node;
        }
    }
    
    
    /** A variable that is not continuous in a network that admits only continuous variables. */
    public static class OnlyContinuousVariablesAllowed extends ConstraintViolatedException {
        
        public OnlyContinuousVariablesAllowed(OnlyContinuousVariables onlyContinuousVariables, Variable variable) {
            super(onlyContinuousVariables);
            this.variable = variable;
        }
        
        public final Variable variable;
    }
    
    /** A node with undirected links in a network that admits only directed links. */
    public static class OnlyDirectedLinksAllowed extends ConstraintViolatedException {
        
        public OnlyDirectedLinksAllowed(OnlyDirectedLinks onlyDirectedLinks, Node node, List<Node> siblings) {
            super(onlyDirectedLinks);
            this.node = node;
            this.siblings = siblings;
        }
        
        
        public final Node node;
        public final List<Node> siblings;
    }
    
    /** A variable that is not discrete in a network that admits only discrete variables. */
    public static class OnlyDiscreteVariablesAllowed extends ConstraintViolatedException {
        
        public OnlyDiscreteVariablesAllowed(OnlyDiscreteVariables onlyDiscreteVariables, Variable variable) {
            super(onlyDiscreteVariables);
            // The name, which is what the message shows; the variable itself would show its type and states too
            this.variable = variable.getName();
        }
        
        public final String variable;
    }
    
    
    
    /** A variable with an agent in a network that admits only one agent, where variables have none. */
    public static class OnlyOneAgentAllowed extends ConstraintViolatedException {
        
        public OnlyOneAgentAllowed(OnlyOneAgent constraint, Variable variable) {
            super(constraint);
            this.variable = variable;
        }
        
        public final Variable variable;
    }
    
    /** An atemporal variable in a network that admits only temporal ones. */
    public static class OnlyTemporalVariablesAllowed extends ConstraintViolatedException {
        
        public OnlyTemporalVariablesAllowed(OnlyTemporalVariables constraint, Variable variable) {
            super(constraint);
            this.variable = variable;
        }
        
        public final Variable variable;
    }
    
    /** A network that admits only one agent and has a list of agents. */
    public static class OnlyOneAgentAllowedInNetwork extends ConstraintViolatedException {
        
        public OnlyOneAgentAllowedInNetwork(OnlyOneAgent onlyOneAgent, ProbNet probNet) {
            super(onlyOneAgent);
            this.probNet = probNet;
        }
        
        public final ProbNet probNet;
    }
    
    /** A node with directed links to children in a network that admits only undirected links. */
    public static class OnlyUndirectedLinksCannotHaveChildren extends ConstraintViolatedException {
        
        public OnlyUndirectedLinksCannotHaveChildren(OnlyUndirectedLinks onlyUndirectedLinks, Node node, List<Node> children) {
            super(onlyUndirectedLinks);
            this.node = node;
            this.children = children;
        }
        
        public final Node node;
        public final List<Node> children;
    }
    
    /** A node with directed links from parents in a network that admits only undirected links. */
    public static class OnlyUndirectedLinksCannotHaveParents extends ConstraintViolatedException {
        
        public OnlyUndirectedLinksCannotHaveParents(OnlyUndirectedLinks onlyUndirectedLinks, Node node, List<Node> parents) {
            super(onlyUndirectedLinks);
            this.node = node;
            this.parents = parents;
        }
        
        public final Node node;
        public final List<Node> parents;
    }
    
    /** A network without utility nodes, which it must have. */
    public static class NetworkHasNoUtilityNodes extends ConstraintViolatedException {
        
        public NetworkHasNoUtilityNodes(PNConstraint properUtilityPotentials, ProbNet probNet) {
            super(properUtilityPotentials);
            this.probNet = probNet;
        }
        
        public final ProbNet probNet;
    }

    
    /** A network whose number of utility potentials differs from its number of utility nodes. */
    public static class NumOfPotentialsMismatchesNumOfUtilities extends ConstraintViolatedException {
        
        public NumOfPotentialsMismatchesNumOfUtilities(UtilityNodes utilityNodes, int numUtilityNodes, int numUtilityPotentials) {
            super(utilityNodes);
            this.numUtilityNodes = numUtilityNodes;
            this.numUtilityPotentials = numUtilityPotentials;
        }
        
        public final int numUtilityNodes;
        public final int numUtilityPotentials;
    }
    
    /** A link with revelation conditions in a network that does not admit them. */
    public static class NetworkCannotHaveRevelationArcs extends ConstraintViolatedException {

        public NetworkCannotHaveRevelationArcs(PNConstraint constraint, Variable parentVariable,
                Variable childVariable) {
            super(constraint);
            this.parentVariable = parentVariable;
            this.childVariable = childVariable;
        }
        
        public final Variable parentVariable;
        public final Variable childVariable;
    }

    /** A link with restrictions in a network that does not admit them. */
    public static class NetworkCannotHaveLinkRestrictions extends ConstraintViolatedException {

        public NetworkCannotHaveLinkRestrictions(PNConstraint constraint, Variable parentVariable,
                Variable childVariable) {
            super(constraint);
            this.parentVariable = parentVariable;
            this.childVariable = childVariable;
        }
        
        public final Variable parentVariable;
        public final Variable childVariable;
    }

    /** A decision criterion with an empty name. */
    public static class CriterionNameIsEmpty extends ConstraintViolatedException {
        
        public CriterionNameIsEmpty(ValidCriterionName constraint, Criterion criterion) {
            super(constraint);
            this.criterion = criterion;
        }
        
        public final Criterion criterion;
    }
    
    /** A decision criterion with the name of another criterion. */
    public static class CriterionNameIsAlreadyPresent extends ConstraintViolatedException {
        
        public CriterionNameIsAlreadyPresent(ValidCriterionName constraint, Criterion criterion, String name) {
            super(constraint);
            this.criterion = criterion;
            this.name = name;
        }
        
        public final Criterion criterion;
        public final String name;
    }
    
    /** A state of a node with an empty name. */
    public static class NameOfStateCannotBeEmpty extends ConstraintViolatedException {
        
        public NameOfStateCannotBeEmpty(ValidState constraint, Node node) {
            super(constraint);
            this.node = node;
        }
        
        public final Node node;
    }
    
    /** A state name with a character that a network file cannot keep. */
    public static class NameOfStateHasACharacterAFileCannotKeep extends ConstraintViolatedException {
        
        public NameOfStateHasACharacterAFileCannotKeep(ValidState constraint, Node node, String stateName,
                                                       String character) {
            super(constraint);
            this.node = node;
            this.stateName = stateName;
            this.character = character;
        }
        
        public final Node node;
        public final String stateName;
        public final String character;
    }
    
    /** A new state with the name of a state that the node already has. */
    public static class StateAlreadyExists extends ConstraintViolatedException {
        
        public StateAlreadyExists(ValidState validState, Node node, String newState) {
            super(validState);
            this.node = node;
            this.newState = newState;
        }
        
        public final Node node;
        public final String newState;
    }
    
    /** A node with two states of the same name. */
    public static class StateDuplicated extends ConstraintViolatedException {
        
        public StateDuplicated(ValidState validState, Node node, String stateName) {
            super(validState);
            this.node = node;
            this.stateName = stateName;
        }
        
        public final Node node;
        public final String stateName;
    }
}
