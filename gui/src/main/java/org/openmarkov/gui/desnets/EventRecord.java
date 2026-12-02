package org.openmarkov.gui.desnets;

import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.core.model.network.Configuration;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.PurposeType;
import org.openmarkov.inference.DES.DESRecord;
import org.openmarkov.inference.DES.exception.NodeMustBeEvent;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Simulation data of an event node: whether it is terminal or initial, its time of occurrence, its event and utility
 * children, and the chance and utility nodes it reaches through chance nodes.
 *
 * @author cmyago
 * @version 2.1 -16/08/2022 - time of occurrence is variableValue
 * @version 2.2 -26/10/2023 - TTE is variableValue; time of occurrence variable added
 */
public class EventRecord extends DESRecord {


    /**
     * Is a terminal event. With this event the simulation has ended
     */
    private boolean terminal = false;


    /**
     * True if the purpose of the node is initial event.
     */
    private boolean initial = false;

    private double timeOfOccurrence = 0;

    /**
     * Event descendants of NODETYPE= CHANCE
     */
    private HashSet<ChanceRecord> chanceDescendants;
    //Immediate utility
    private Collection<UtilityRecord> utilityChildren;
    /**
     * Event descendants of NODETYPE= UTILITY
     */
    private Collection<UtilityRecord> utilityDescendants;

    /**
     * Children  of NODETYPE= EVENT
     */
    private HashSet<EventRecord> eventChildren;

    /**
     * True if no parent of the node is an event node.
     */
    private final boolean isEventOrphan;


    /**
     * Creates the record of {@code event}.
     *
     * @param event Node with NodeType.EVENT stored in this EventRecord
     * @throws OpenMarkovException if the node is not an event node
     */
    public EventRecord(Node event) throws OpenMarkovException {
        super(event);
        if (event.getNodeType() != NodeType.EVENT) throw new NodeMustBeEvent(event);
        terminal = event.getPurpose().equals(PurposeType.TERMINAL_EVENT.getName());
        initial = event.getPurpose().equals(PurposeType.INITIAL_EVENT.getName());
        isEventOrphan = !event.getParents().stream().anyMatch(eventParent->eventParent.getNodeType()==NodeType.EVENT);
    }


    @Override
    public void clear() {
        super.clear();
        this.clock = 0;
    }

    /**
     * Collects, as records of {@code desInference}, the event and utility children of the node, the chance nodes
     * reached from it through chance nodes only, and the utility children of the node and of those chance nodes.
     */
    public void findDescendants(DESInference desInference) {
        eventChildren = new HashSet<>();
        utilityChildren = new HashSet<>();

        chanceDescendants = new HashSet<>();
        utilityDescendants = new HashSet<>();

        //Event children
        recordNode.getChildren().stream().filter(node -> node.getNodeType() == NodeType.EVENT)
                .forEach(
                        child -> eventChildren.add((EventRecord) desInference.getEventEvaluation().getDESRecord(child))
                );
        //UtilityChildren
        recordNode.getChildren().stream().filter(node -> node.getNodeType() == NodeType.UTILITY)
                .forEach(
                        child -> utilityChildren.add((UtilityRecord) desInference.getUtilityEvaluation().getDESRecord(child))
                );


        //Chance and Utility Descendants
        utilityDescendants.addAll(utilityChildren);
        List<Node> pending = recordNode.getChildren().stream().filter(node -> node.getNodeType() == NodeType.CHANCE).collect(Collectors.toList());

        while (!pending.isEmpty()) {
            Node chanceNode = pending.remove(0);
            chanceDescendants.add((ChanceRecord) desInference.getChanceEvaluation().getDESRecord(chanceNode));
            for (Node child : chanceNode.getChildren()) {
                //self-loop
                if (child.equals(chanceNode)) continue;
                switch (child.getNodeType()) {
                    case CHANCE:
                        if (!pending.contains(child)) {
                            pending.add(child);
                        }
                        break;
                    case UTILITY:
                        utilityDescendants.add((UtilityRecord) desInference.getUtilityEvaluation().getDESRecord(child));
                        break;
                }
            }
        }

    }
    
    
    /**
     * Samples the time to the event from its relation given {@code configuration}, and sets the time of occurrence,
     * and also the value of the variable, to that time plus {@code clock}.
     */
    public void setVariableValue(Configuration configuration, double clock) throws OpenMarkovException {
//        super.setVariableValue(configuration);
//        timeOfOccurrence =variableValue + clock;
        
//            variableValue = recordPotential.sampleConditionedVariable(desRandomProvider.getRandomNumber(), configuration);
            variableValue = recordPotential.sampleConditionedVariable(desRandomProvider.getRandomNumbers(recordPotential.numRandomNumbersNeeded()), configuration);
            timeOfOccurrence =variableValue + clock;
            variableValue = timeOfOccurrence;


    }

    @Override
    public String toString() {


        String result = super.toString();
        String sEvent = getRecordNode().getName();
        String sIsTerminal = Boolean.valueOf(terminal).toString();
        String sStateWhenHappened = "";
        String sStartTTE = Double.toString(clock);

        result += sEvent + SEPARATOR +
                sIsTerminal + SEPARATOR +
                sStateWhenHappened + SEPARATOR +
                sStartTTE + SEPARATOR;

        return result;
    }


    /**
     * Is a terminal event. With this event the simulation has ended
     */
    public boolean isTerminal() {
        return terminal;
    }

    public void setTerminal(boolean terminal) {
        this.terminal = terminal;
    }


    /**
     * True if the purpose of the node is initial event.
     */
    public boolean isInitial() {
        return initial;
    }

    public void setInitial(boolean initial) {
        this.initial = initial;
    }

    public HashSet<EventRecord> getEventChildren() {
        return eventChildren;
    }


    public Collection<UtilityRecord> getUtilityDescendants() {
        return utilityDescendants;
    }

    public Collection<UtilityRecord> getUtilityChildren() {
        return utilityChildren;
    }

    /**
     * Event descendants of NODETYPE= CHANCE
     */
    public HashSet<ChanceRecord> getChanceDescendants() {
        return chanceDescendants;
    }

    /**
     * True if no parent of the node is an event node.
     */
    public boolean isEventOrphan() {
        return isEventOrphan;
    }

    /**
     * Time of occurrence of the event; TTE + clock
     */
    public double getTimeOfOccurrence() {
        return timeOfOccurrence;
    }

    public void setTimeOfOccurrence(double timeOfOccurrence) {
        this.timeOfOccurrence = timeOfOccurrence;
    }



}
