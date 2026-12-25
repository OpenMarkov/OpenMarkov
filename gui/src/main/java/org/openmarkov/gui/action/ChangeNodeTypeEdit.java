package org.openmarkov.gui.action;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.action.base.MultiStepEdit;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.core.NodeReplaceStatesEdit;
import org.openmarkov.core.action.core.SetPotentialEdit;
import org.openmarkov.core.action.core.VariableTypeEdit;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.ThereIsNoPotentialInNodeException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.StandardDomain;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.TemporalNetOperations;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.constraint.NoDiscretizedChanceNodes;
import org.openmarkov.core.model.network.constraint.ConstraintChecker;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.plugin.PotentialUtils;

import java.util.Arrays;
import java.util.List;

/**
 * Edit that changes the type of a node (chance, decision, utility...) and, as further steps, gives its variable the
 * first variable type the new node type admits when the current one is not admitted, gives a node that becomes a
 * utility without criterion the first criterion of the network, and gives the node a default potential when it has
 * none, when its potential does not suit the new type, or when it becomes a decision. The states of a decision become
 * «no» and «yes». Changing the type fails if it breaks a constraint that the network met before.
 */
public class ChangeNodeTypeEdit extends MultiStepEdit {
    
    private final @NotNull Node node;
    private final @NotNull NodeType newNodeType;
    
    public ChangeNodeTypeEdit(@NotNull Node node, @NotNull NodeType newNodeType) {
        super(node.getProbNet());
        this.node = node;
        this.newNodeType = newNodeType;
    }

    @Override protected void doMultiStepEdit(StepExecuter stepExecuter) throws DoEditException, ThereIsNoPotentialInNodeException {
        boolean becomesADecision = this.newNodeType == NodeType.DECISION && this.node.getNodeType() != NodeType.DECISION;
        // A network of events does not admit chance nodes divided into intervals (error 106), and it checks so as soon
        // as the node changes its type: the intervals go first
        if (!NoDiscretizedChanceNodes.admits(this.newNodeType, this.node.getVariable().getVariableType())
                && this.probNet.hasConstraintOfClass(NoDiscretizedChanceNodes.class)) {
            stepExecuter.execute(new VariableTypeEdit(this.node, VariableType.FINITE_STATES, false));
        }
        stepExecuter.execute(new SetNodeTypeEdit(this.node, this.newNodeType));
        VariableType[] availableVariableTypes = VariableType.of(this.newNodeType);
        VariableType oldVariableType = this.node.getVariable().getVariableType();
        boolean variableTypeIsValid = Arrays.stream(availableVariableTypes).toList().contains(oldVariableType);
        if (!variableTypeIsValid && availableVariableTypes.length>0){
            stepExecuter.execute(new VariableTypeEdit(this.node, availableVariableTypes[0], false));
        }
        List<Criterion> criteria = this.probNet.getDecisionCriteria();
        if (this.newNodeType == NodeType.UTILITY && this.node.getVariable().getDecisionCriterion() == null
                && criteria != null && !criteria.isEmpty()) {
            stepExecuter.execute(new NodeDecisionCriteriaEdit(this.node, criteria.getFirst()));
        }
        Potential oldPotential = this.node.getPotential();
        List<Class<? extends Potential>> availablePotentials = PotentialUtils.getFilteredPotentialClasses(this.node);
        boolean potentialIsInvalid = oldPotential == null || becomesADecision
                || !availablePotentials.contains(oldPotential.getClass());
        if(potentialIsInvalid) {
            Potential newPotential = PotentialUtils.generateDefaultPotential(this.probNet, this.node.getVariable(), this.newNodeType);
            stepExecuter.execute(new SetPotentialEdit(this.node, this.node.getPotential(), newPotential));
        }
        if (newNodeType == NodeType.DECISION) {
            if (node.getVariable().getVariableType() != VariableType.FINITE_STATES && node.getVariable()
                                                                                          .getVariableType() != VariableType.DISCRETIZED) {
                changeVariableTypeWithEditTo(node, VariableType.FINITE_STATES);
            }
            State[] newStates = statesOfTheDecision(node.getVariable().getStates());
            if (!namesOf(newStates).equals(namesOf(node.getVariable().getStates()))) {
                changeStatesWithEditTo(node, newStates);
            }
        }
    }
    
    /**
     * The states «no» and «yes», in the order in which each one takes the place of its equivalent in {@code oldStates}:
     * «yes» goes first if those are a standard domain written backwards, such as «present, absent».
     */
    private static State[] statesOfTheDecision(State[] oldStates) {
        List<String> noYes = StandardDomain.NO_YES.getStateNames();
        boolean backwards = oldStates.length == noYes.size()
                && StandardDomain.withStateNames(namesOf(oldStates).reversed()).isPresent();
        return (backwards ? noYes.reversed() : noYes).stream().map(State::new).toArray(State[]::new);
    }
    
    private static List<String> namesOf(State[] states) {
        return Arrays.stream(states).map(State::getName).toList();
    }
    
    private static final class SetNodeTypeEdit extends PNEdit {
        
        private final @NotNull Node node;
        private final @NotNull NodeType newNodeType;
        private final @NotNull NodeType oldNodeType;
        
        public SetNodeTypeEdit(Node node, NodeType newNodeType) {
            super(node.getProbNet());
            this.node = node;
            this.newNodeType = newNodeType;
            this.oldNodeType = node.getNodeType();
        }
        
        @Override protected void doEdit() throws DoEditException {
            // What the network already broke does not count against the change
            List<ConstraintViolatedException> brokenBefore = this.probNet.getConstraintViolations();
            this.node.setNodeType(this.newNodeType);
            try {
                ConstraintChecker checker = new ConstraintChecker(this.probNet);
                this.probNet.getConstraintViolationsNotIn(brokenBefore).forEach(checker::addException);
                checker.buildAndThrow();
            } catch (ConstraintViolatedException e) {
                // A step that fails is not written down, so nothing else undoes this one.
                this.node.setNodeType(this.oldNodeType);
                throw new DoEditException.CannotDoEditException(e, this);
            }
        }
        
    }
    
    public static void changeVariableTypeWithEditTo(Node node, VariableType variableType) {
        List<Node> nodeRelatedNodes = TemporalNetOperations.getRelatedNodesOtherTimeSlices(node);
        VariableTypeEdit variableTypeEdit = new VariableTypeEdit(node, variableType, true);
        try {
            variableTypeEdit.executeEdit();
        } catch (DoEditException e) {
            throw new UnrecoverableException(e);
        }
        // Issue 145.
        // https://bitbucket.org/cisiad/org.openmarkov.issues/issue/145/domains-in-mpads-related-variables
        // Propagation of the domain in related variables in temporal models
        if (nodeRelatedNodes != null && !nodeRelatedNodes.isEmpty()) {
            for (Node relatedNode : nodeRelatedNodes) {
                variableTypeEdit = new VariableTypeEdit(relatedNode, variableType, true);
                try {
                    variableTypeEdit.executeEdit();
                } catch (DoEditException e) {
                    throw new UnrecoverableException(e);
                }
            }
        }
    }
    
    public static void changeStatesWithEditTo(Node node, State[] newStates) throws DoEditException {
        List<Node> nodeRelatedNodes = TemporalNetOperations.getRelatedNodesOtherTimeSlices(node);
        NodeReplaceStatesEdit nodeReplaceStatesEdit = new NodeReplaceStatesEdit(node, newStates);
        
        nodeReplaceStatesEdit.executeEdit();
        // Issue 145.
        // https://bitbucket.org/cisiad/org.openmarkov.issues/issue/145/domains-in-mpads-related-variables
        // Propagation of the domain in related variables in temporal models
        if (nodeRelatedNodes != null) {
            if (!nodeRelatedNodes.isEmpty()) {
                for (Node relatedNode : nodeRelatedNodes) {
                    nodeReplaceStatesEdit = new NodeReplaceStatesEdit(relatedNode, newStates);
                    ProbNet probNet = relatedNode.getProbNet();
                    nodeReplaceStatesEdit.executeEdit();
                }
            }
        }
    }
}
