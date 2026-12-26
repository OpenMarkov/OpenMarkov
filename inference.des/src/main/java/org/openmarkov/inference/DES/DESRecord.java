package org.openmarkov.inference.DES;

import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.core.model.network.Configuration;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.DESSimulablePotential;
import org.openmarkov.inference.DES.exception.RelationFailedInTheSimulation;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.stream.Collectors;

/**
 * Simulation data of a node: its relation, its parents and event ancestors, the current value of its variable, its
 * clock and the random numbers it uses.
 *
 * @author cmyago
 * @version 1.7.1
 */
public class DESRecord {
    
    /**
     * Constant to test equality with two doubles.
     * TODO Check value
     */
    public final static double COMPARATOR_THRESHOLD = .00001;
    
    public final static String SEPARATOR = ";";
    /**
     * Manages the random number stream for performing DES
     */
    public final DESRandomProvider desRandomProvider = new DESRandomProvider();
    /**
     * Node whose variable properties through simulation is recorded
     */
    protected final Node recordNode;
    /**
     * The relation simulated: that of recordNode, or a sample of it
     */
    protected DESSimulablePotential recordPotential;
    /**
     * Variable whose properties are recorded here
     */
    protected final Variable recordVariable;
    /**
     * Type of recordVariable
     */
    final VariableType recordVariableType;
    /**
     * Time when recordVariable changes
     */
    protected double clock = 0;
    /**
     * List of Chance Parents
     * TODO in the next version Decision parents will be added
     */
    protected List<Node> chanceParents;
    /**
     * List of the Variable of Chance Parents
     * TODO in the next version Decision parents will be added
     */
    protected List<Variable> chanceParentsVariables;
    /**
     * List of Event Parents
     * TODO in the next version Decision parents will be added
     */
    protected List<Node> eventParents;
    /**
     * List of Event ancestors of the node
     */
    protected List<Node> eventAncestors;

//    /**
//     * Event Children of nodeRecord
//     */
//    protected List<Node> eventChildren;
    /**
     * Current value of RecordVariable in simulation
     * It is the value taken by chance and utility variables and the time of occurrence of events
     * FIXME 26/10/2023 Which value takes the event?
     * FIXME in the future it will contain the intervention
     * FIXME Use of Finding?
     */
    protected double variableValue = 0;
    /**
     * True if the DECISION Node is parent of recordNode
     */
    boolean decisionParent;
    
    
    /**
     * Creates the record of {@code recordNode}, whose first potential must be a {@link DESSimulablePotential}.
     */
    public DESRecord(Node recordNode) {
        this.recordNode = recordNode;
        recordVariable = recordNode.getVariable();
        recordVariableType = recordVariable.getVariableType();
//        if (recordNode.getPurpose().equals(PurposeType.INITIAL_EVENT.getName()) && recordNode.getVariable().getVariableType() == VariableType.EVENT)

//            recordPotential = new DistributionTablePotential(
//                    recordNode.getPotentials().get(0).getVariables()
//            );

//     else
        
        recordPotential = (DESSimulablePotential) recordNode.getPotentials().getFirst();
        
        decisionParent = (!getParentsByType(NodeType.DECISION).isEmpty());
        eventParents = getParentsByType(NodeType.EVENT);
        chanceParents = getParentsByType(NodeType.CHANCE);
        chanceParentsVariables = new ArrayList<>();
        for (Node chanceParent : chanceParents) {
            chanceParentsVariables.add(chanceParent.getVariable());
        }
        setEventAncestors();
        
    }
    
    /** Sets the value of the variable and the clock back to 0. */
    public void clear() {
        variableValue = 0;
        clock = 0;
    }
    
    
    /**
     * Returns the parents of the node whose NodeType is given by nodeType
     *
     * @param nodeType NodeType of the parents
     *
     * @return the parents of the node whose NodeType is given by nodeType
     */
    public List<Node> getParentsByType(NodeType nodeType) {
        //For saving memory
        switch (nodeType) {
            case CHANCE:
                if (chanceParents != null) {
                    return chanceParents;
                }
                break;
            case EVENT:
                if (eventParents != null) {
                    return eventParents;
                }
                break;
        }
        return recordNode.getParents()
                         .stream()
                         .filter(node -> node.getNodeType() == nodeType)
                         .collect(Collectors.toList());
    }
    
    /**
     * Creates and populates eventAncestors
     */
    protected void setEventAncestors() {
        eventAncestors = new ArrayList<>();
        addEventAncestors(recordNode);
        eventAncestors = eventAncestors.stream().distinct().collect(Collectors.toList());
    }
    
    /** Simulates from now on with a sample of the uncertain values of the relation of the node, which does not change. */
    public void sampleUncertainValues(Random random) {
        recordPotential = (DESSimulablePotential) recordNode.getPotentials().getFirst().sample(random);
    }
    
    /**
     * Adds to {@link #eventAncestors} the event nodes from which there is a directed path to {@code node} that goes
     * through no other event node.
     */
    protected void addEventAncestors(Node node) {
        List<Node> parents = node.getParents();
        if (parents.isEmpty()) {
            return;
        }
        for (Node parent : parents) {
            if (parent.getNodeType() == NodeType.EVENT) {
                eventAncestors.add(parent);
            } else if (!parent.equals(node)) {
                addEventAncestors(parent);
            }
        }
        
    }
    
    
    /**
     * Returns true if event is an ancestor of recordNode
     *
     * @param event event to check whether is an ancestor or not
     *
     * @return true if event is an ancestor of recordNode
     */
    public boolean isEventAncestor(Node event) {
        return eventAncestors.stream().anyMatch(node -> node.equals(event));
    }
    
    /**
     * @return true if the node has no event ancestors
     */
    public boolean isOrphanNode() {
        return eventAncestors.isEmpty();
    }
    
    
    /**
     * @return true if the node of {@code possibleParent} is a parent of the node of this record
     */
    public boolean isParent(DESRecord possibleParent) {
        return recordNode.isParent(possibleParent.recordNode);
    }
    
    
    /**
     * Returns the value of the variable stored in this record.
     * If VariableType is VariableType.NUMERIC the real value is returned.
     * If VariableType is VariableType.FINITE_STATES the number of state is returned.
     *
     * @return the value of the variable stored in this record.
     */
    public double getVariableValue() {
        return variableValue;
    }
    
    
    /**
     * Samples the value of the variable from {@link #recordPotential} given the values of the parents in
     * {@code configuration}, with as many random numbers of {@link #desRandomProvider} as the potential needs.
     *
     * @throws RelationFailedInTheSimulation if the potential cannot give a value; it names the node
     */
    public void setVariableValue(Configuration configuration) throws OpenMarkovException {
        variableValue = sampleTheRelation(configuration);
    }
    
    /** Returns a value sampled as {@link #setVariableValue(Configuration)} says. */
    protected double sampleTheRelation(Configuration configuration) throws RelationFailedInTheSimulation {
        try {
            return recordPotential.sampleConditionedVariable(
                    desRandomProvider.getRandomNumbers(recordPotential.numRandomNumbersNeeded()), configuration);
        } catch (OpenMarkovException reason) {
            throw new RelationFailedInTheSimulation(recordNode, reason);
        }
    }
    
    public void setVariableValue(double variableValue) {
        this.variableValue = variableValue;
    }
    
    
    @Override
    public String toString() {
        String result = "";
        result += "Node: " + recordNode.getName() + "\n";
        result += "Node type: " + recordNode.getNodeType().toString() + "\n";
        result += "Variable type: " + recordVariable.getVariableType().toString() + "\n";
        result += "Variable value: " + variableValue + "\n";
        return result;
    }
    
    
    /**
     * Node whose variable properties through simulation is recorded
     */
    public Node getRecordNode() {
        return recordNode;
    }
    
    /**
     * Gets recordVariable whose properties are recorded here
     */
    public Variable getRecordVariable() {
        return recordVariable;
    }
    
    
    /**
     * Time when recordVariable changes
     */
    public double getClock() {
        return clock;
    }
    
    public void setClock(double clock) {
        this.clock = clock;
    }
    
    
    /**
     * recordNode potential
     */
    public DESSimulablePotential getRecordPotential() {
        return recordPotential;
    }
    
    
    /**
     * True if the DECISION Node is parent of recordNode
     */
    public boolean hasDecisionParent() {
        return decisionParent;
    }
    
    /** Two records are equal when they are of the same class and their variables have the same name. */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        DESRecord desRecord = (DESRecord) o;
        return recordVariable.getName().equals(desRecord.recordVariable.getName());
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(recordVariable.getName());
    }
}
