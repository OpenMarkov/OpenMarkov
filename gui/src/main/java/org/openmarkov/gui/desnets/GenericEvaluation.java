package org.openmarkov.gui.desnets;

import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TransitionTablePotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeWithEventsPotential;
import org.openmarkov.inference.DES.DESRecord;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Abstract class for performing the part of DES simulation for DESnets corresponding to each NodeType
 *
 * @param <T> DESRecord descendants for creating the hashmap with the nodes for DES simulation
 * @author cmyago
 * @version 1.2
 */
public abstract class GenericEvaluation<T extends DESRecord> {


    /**
     * Record of each node of the type of this evaluation.
     */
    protected final HashMap<Node, T> desRecordHashMap;
    /**
     * Coordinates simulation
     */
    DESInference desInference;
    /**
     * List of the nodes with the type associated with T
     */
    List<Node> nodeList;

    /**
     * Decision taken in this simulation
     */
    Finding decisionFinding;

    /**
     * Records of the nodes of the type of this evaluation that have no event ancestor.
     */
    List<T> orphanRecords;




    /**
     * Constructor
     *
     * @param probNet      DESnet to be evaluated
     * @param nodeType     type of node to be simulated
     * @param recordClass  class of the DESrecord corresponding to nodeType
     * @param desInference the inference that coordinates the simulation
     * @throws OpenMarkovException if the record of a node refuses it because the simulation cannot use it
     */
    GenericEvaluation(ProbNet probNet, NodeType nodeType, Class<T> recordClass, DESInference desInference) throws OpenMarkovException {
        this.desInference = desInference;
        desRecordHashMap = new HashMap<>();
        nodeList = probNet.getNodes(nodeType);
        Node lastNode = null;
        try {
            Constructor<T> recordConstructor = recordClass.getDeclaredConstructor(Node.class);
            for (Node node : nodeList) {
                lastNode = node;
                desRecordHashMap.put(node, recordConstructor.newInstance(node));
            }

        } catch (InvocationTargetException e) {
            // The records refuse a node they cannot simulate with a message that names it, which is not unexpected
            if (e.getCause() instanceof OpenMarkovException refusal) {
                throw refusal;
            }
            throw new UnreachableException(e);
        } catch (NoSuchMethodException | InstantiationException | IllegalAccessException e) {
            throw new UnreachableException(e);
        }
        setOrphanNodes();
    }


    /**
     * Collects in {@code orphanRecords} the records of the nodes that have no event ancestor.
     */
    protected void setOrphanNodes() {
        orphanRecords = new ArrayList<>();
        orphanRecords.addAll(getDesRecordHashMap().values().stream().filter(DESRecord::isOrphanNode).collect(Collectors.toList()));
    }

    /**
     * Prepares the T DESRecord for a new simulation by clearing it and setting the decisionFinding
     *
     * @param decisionFinding the option of the decision simulated
     */
    void startSimulation(Finding decisionFinding) throws OpenMarkovException {
        desRecordHashMap.values().forEach(T::clear);
        this.decisionFinding = decisionFinding;
    }


    /**
     * Does nothing: the logging of the changed values is not written yet.
     * FIXME finish log
     */
    void finishUpdate(Consumer<T> log) {
        desRecordHashMap.values().forEach(value -> {
//            if (value.isValueChanged()){
//                log.accept(value);
//                value.setValueChanged(false);
//            }
        });
    }

    /**
     * Updates the value of the variables when an event happens.
     *
     * @param eventHappened - Event happened data
     */
    abstract void update(EventRecord eventHappened) throws OpenMarkovException;

    /**
     * Whether the node of {@code record} keeps its value after {@code eventHappened}, which reaches it through a chance
     * parent: a transition table and a tree with events only say what happens when one of their events occurs.
     */
    static boolean keepsItsValue(DESRecord record, EventRecord eventHappened) {
        Node node = record.getRecordNode();
        Potential relation = node.getPotentials().getFirst();
        return (relation instanceof TransitionTablePotential || relation instanceof TreeWithEventsPotential)
               && !node.isParent(eventHappened.getRecordNode());
    }

    public HashMap<Node, T> getDesRecordHashMap() {
        return desRecordHashMap;
    }

    /**
     * Returns the record of {@code node}, or null if it is not a node of the type of this evaluation.
     */
    DESRecord getDESRecord(Node node) {

        return getDesRecordHashMap().get(node);
    }

}
