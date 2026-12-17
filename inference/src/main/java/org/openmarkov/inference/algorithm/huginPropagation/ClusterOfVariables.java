/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.algorithm.huginPropagation;

import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.core.model.network.potential.operation.PotentialOperations;
import org.openmarkov.inference.algorithm.huginPropagation.ClusterPropagation.StorageLevel;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * A node of a {@link ClusterForest}: a set of variables with the prior potentials assigned to it, the evidence
 * potentials introduced in it, and the messages it exchanges with its parent and its children during propagation.
 *
 * @author Manuel Arias
 * @author fjdiez
 */
public abstract class ClusterOfVariables {
    // Attributes for performance test
    public static int collectEvidenceInvocations = 0;
    public static int distributeEvidenceInvocations = 0;
    
    /**
     * Used to form the cluster's name.
     */
    protected static final String clusterNamePrefix = "Cluster.";
    /**
     * Variables in common with another {@code ClusterOfVariables}.
     */
    public List<Variable> separatorVariables;
    /**
     * Cluster's name.
     */
    protected String name;
    /**
     * Potentials whose variables are all in the cluster.
     */
    protected final List<TablePotential> priorPotentials;
    /**
     * An {@code evidencePotential} has only one variable with a
     * probability of 1.0 one and only one state and 0.0 in the others.
     */
    protected final List<TablePotential> evidencePotentials;
    /**
     * Resulting potential of multiplying prior and evidence potentials by the
     * messages received from all its neighbors.
     */
    protected TablePotential posteriorPotential = null;
    /**
     * Variables in this cluster
     */
    protected final List<Variable> variables;
    /**
     * Message created in the collect evidence phase, it goes from children to
     * parents with the separator variables.
     */
    protected TablePotential upgoingMessage = null;
    /**
     * Message created in the distribute evidence phase, it goes from parents to
     * children.
     */
    protected TablePotential downgoingMessage = null;
    protected int clusterSize = 0;
    private final ClusterForest clusterForest;
    
    // Constructor
    
    /**
     * Creates a cluster of {@code variables}, the list itself, not a copy, and counts it in {@code clusterForest}
     * without adding it to the forest.
     */
    public ClusterOfVariables(ClusterForest clusterForest, List<Variable> variables) {
        this.clusterForest = clusterForest;
        this.variables = variables;
        // super(null, variables, NodeType.CLUSTER);
        clusterForest.increaseNumNodes();
        name = clusterNamePrefix + (clusterForest.getNumNodes() - 1);
        priorPotentials = new ArrayList<>();
        evidencePotentials = new ArrayList<>();
        separatorVariables = new ArrayList<>();
    }
    
    // Methods
    
    public List<ClusterOfVariables> getChildren() {
        return clusterForest.getChildren(this);
    }
    
    public List<ClusterOfVariables> getParents() {
        return clusterForest.getParents(this);
    }
    
    /** Returns a copy of the variables of the cluster. */
    public List<Variable> getVariables() {
        return new ArrayList<Variable>(variables);
    }
    
    public void addPriorPotential(TablePotential potential) {
        priorPotentials.add(potential);
    }
    
    /** Returns the prior potentials of the cluster: the list itself, not a copy. */
    public List<TablePotential> getAssignedPotentials() {
        return priorPotentials;
    }
    
    /**
     * Returns the message this cluster sends to its parent: the product of its prior potentials, its evidence
     * potentials and the messages collected recursively from its children, marginalized onto its separator
     * variables (not marginalized in a root cluster). A stored message is returned without computing it again.
     *
     * @param storageLevel what is kept afterwards: {@code NO_STORAGE} keeps the product as the posterior potential
     *                     and not the message, {@code MEDIUM} keeps the message and not the posterior potential,
     *                     and {@code FULL} keeps both
     */
    public TablePotential collectEvidence(StorageLevel storageLevel) {
        if (upgoingMessage != null) { // It has been calculated before
            return upgoingMessage;
        }
        collectEvidenceInvocations++;
        // adds the prior potentials and evidence potentials
        List<TablePotential> potentials = new ArrayList<>(priorPotentials);
        potentials.addAll(this.evidencePotentials);
        // recursively invokes collectEvidence on its children
        // and add the collected potentials
        for (ClusterOfVariables child : getChildren()) {
            potentials.add(child.collectEvidence(storageLevel));
        }
        boolean isRootClique = separatorVariables.isEmpty();
        posteriorPotential = DiscretePotentialOperations.multiply(potentials);
        upgoingMessage = (isRootClique) ?
                posteriorPotential :
                DiscretePotentialOperations.marginalize(posteriorPotential, separatorVariables);
        TablePotential collectedEvidence = upgoingMessage;
        switch (storageLevel) {
            case NO_STORAGE: {
                // Delete upgoing message
                upgoingMessage = null;
                break;
            }
            case MEDIUM: {
                // Delete posterior potential
                posteriorPotential = null;
                break;
            }
            case FULL: {
                // Do nothing
                break;
            }
        }
        return collectedEvidence;
    }
    
    /**
     * Sends a message to each child: the product of the prior potentials, the evidence potentials, the message
     * received from the parent and the upgoing messages of the other children, marginalized onto the separator
     * variables of the child. Then sets the posterior potential of each child to the one
     * {@link #getPosteriorPotential(StorageLevel)} gives, without going further down.
     *
     * @param storageLevel the amount of intermediate operation that are stored.
     */
    public void distributeEvidence(StorageLevel storageLevel) {
        // stores the product of priorPotentials, evidencePotentials, and
        // the downgoingMessage
        TablePotential intermediateProduct = getIntermediateProduct();
        // sends a downgoingMessage to each child;
        // this message is the product of the intermediateProduct multiplied
        // by the upgoing messages from its other children
        List<ClusterOfVariables> children = getChildren();
        List<ClusterOfVariables> otherChildren;
        for (ClusterOfVariables child : children) {
            List<TablePotential> potentials = new ArrayList<>();
            potentials.add(intermediateProduct);
            otherChildren = new ArrayList<>(children);
            otherChildren.remove(child);
            for (ClusterOfVariables otherChild : otherChildren) {
                potentials.add(otherChild.getUpgoingMessage(storageLevel));
            }
            child.setDowngoingPotential(
                    DiscretePotentialOperations.multiplyAndMarginalize(potentials, child.getSeparatorVariables()));
            child.setPosteriorPotential(child.getPosteriorPotential(storageLevel));
        }
    }
    
    /**
     * @return The product of prior potentials, evidence potentials and the
     * downgoing message if it exists (does not exist in root clusters).
     */
    private TablePotential getIntermediateProduct() {
        // adds the prior potentials and evidence potentials
        List<TablePotential> potentials = new ArrayList<>();
        potentials.addAll(priorPotentials);
        potentials.addAll(evidencePotentials);
        // downgoingMessage is null for root clusters
        if (downgoingMessage != null) {
            potentials.add(downgoingMessage);
        }
        // stores the product of priorPotentials, evidencePotentials, and
        // the downgoingMessage
        if (potentials.isEmpty()) {
            return null;
        }
        return DiscretePotentialOperations.multiply(potentials);
    }
    
    /**
     * Returns the message for {@code child}: the product of the prior potentials, the evidence potentials, the
     * message received from the parent and the upgoing messages of the other children, marginalized onto the
     * separator variables of {@code child}.
     */
    protected Potential getDowngoingPotential(ClusterOfVariables child, StorageLevel storageLevel) {
        TablePotential intermediateProduct = getIntermediateProduct();
        // sends a downgoingMessage to each child;
        // this message is the product of the intermediateProduct multiplied
        // by the upgoing messages from its other children
        List<ClusterOfVariables> children = getChildren();
        List<TablePotential> potentials = new ArrayList<>();
        if (intermediateProduct != null) {
            potentials.add(intermediateProduct);
        }
        List<ClusterOfVariables> otherChildren = new ArrayList<>(children);
        otherChildren.remove(child);
        for (ClusterOfVariables otherChild : otherChildren) {
            potentials.add(otherChild.getUpgoingMessage(storageLevel));
        }
        return PotentialOperations.multiplyAndMarginalize(potentials, child.getSeparatorVariables());
    }
    
    /**
     * Returns the stored posterior potential or, if there is none, the product of the prior potentials, the
     * evidence potentials and the messages collected from the children, which is not stored.
     *
     * @param storageLevel passed to the {@link #collectEvidence(StorageLevel)} of the children
     */
    public TablePotential getPosteriorPotential(StorageLevel storageLevel) {
        if (posteriorPotential != null) {
            return posteriorPotential;
        }
        // adds the prior potentials and evidence potentials
        List<TablePotential> potentials = new ArrayList<>(priorPotentials);
        potentials.addAll(evidencePotentials);
        // recursively invokes collectEvidence on its children
        // and add the collected potentials
        List<ClusterOfVariables> children = getChildren();
        for (ClusterOfVariables child : children) {
            potentials.add(child.collectEvidence(storageLevel));
        }
        return DiscretePotentialOperations.multiply(potentials);
    }
    
    public void setPosteriorPotential(TablePotential posteriorPotential) {
        this.posteriorPotential = posteriorPotential;
    }
    
    public void addEvidencePotential(TablePotential potential) {
        evidencePotentials.add(potential);
    }
    
    /** Removes the evidence potentials, and the messages and the posterior potential computed with them. */
    void removeEvidence() {
        evidencePotentials.clear();
        upgoingMessage = null;
        downgoingMessage = null;
        posteriorPotential = null;
    }
    
    public List<Variable> getSeparatorVariables() {
        return separatorVariables;
    }
    
    /**
     * @param separatorVariables variables of this cluster that are also in its parent; empty in a root cluster.
     */
    public void setSeparatorVariables(List<Variable> separatorVariables) {
        this.separatorVariables = separatorVariables;
    }
    
    /**
     * Returns the stored message to the parent or, if there is none, computes it with
     * {@link #collectEvidence(StorageLevel)}.
     */
    public TablePotential getUpgoingMessage(StorageLevel storageLevel) {
        if (upgoingMessage != null) {
            return upgoingMessage;
        }
        return collectEvidence(storageLevel);
    }
    
    public String getName() {
        return name;
    }
    
    /**
     * Multiplies the priorPotentials and replaces them with the product.
     * It does the same recursively in its children
     *
     */
    public void compilePriorPotentials() {
        if (separatorVariables.isEmpty()) { // root clique, without separator
            if (priorPotentials.size() > 1) {
                TablePotential priorPotential = DiscretePotentialOperations.multiply(priorPotentials);
                priorPotentials.clear();
                priorPotentials.add(priorPotential);
            }
        } else { // no root clique, with separator
            TablePotential priorPotential = DiscretePotentialOperations
                    .multiplyAndMarginalize(priorPotentials, getVariables());
            priorPotentials.clear();
            priorPotentials.add(priorPotential);
        }
        // recursive call
        List<ClusterOfVariables> children = getChildren();
        for (ClusterOfVariables child : children) {
            child.compilePriorPotentials();
        }
    }
    
    public String toString() {
        String out = name + ": {" + variables.stream()
                                             .map(Variable::getName)
                                             .collect(Collectors.joining(", ")) + "} - ";
        if ((separatorVariables != null) && (!separatorVariables.isEmpty())) {
            out += ((separatorVariables.size() == 1) ? "Separator" : "Separators") + ": {"
                    + separatorVariables.stream()
                                        .map(Variable::getName)
                                        .collect(Collectors.joining(", "))
                    + "}";
        } else {
            out += "No separator";
        }
        out += " - ";
        if (posteriorPotential != null) {
            out += "Posterior potential: " + posteriorPotential.toShortString() + " - ";
        }
        if (priorPotentials != null && !priorPotentials.isEmpty()) {
            out += "Prior potentials (" + priorPotentials.size() + "): " +
                    priorPotentials.stream().map(TablePotential::toShortString).collect(Collectors.joining(", "))
                    + " - ";
        }
        if (evidencePotentials != null && !evidencePotentials.isEmpty()) {
            out += "Evidence potentials (" + evidencePotentials.size() + "): " +
                    evidencePotentials.stream().map(TablePotential::toShortString).collect(Collectors.joining(", "))
                    + " - ";
        }
        if (upgoingMessage != null) {
            out += "Upgoing message: " + upgoingMessage.toShortString() + " - ";
        }
        if (downgoingMessage != null) {
            out += "Downgoing message: " + downgoingMessage.toShortString() + " - ";
        }
        return out.toString();
    }
    
    protected void setDowngoingPotential(TablePotential potential) {
        downgoingMessage = potential;
    }
    
    /**
     * Returns the product of the numbers of states of the finite-states variables of the cluster, computed on the
     * first call and kept.
     */
    public int size() {
        if (clusterSize == 0) {
            clusterSize = 1;
            for (Variable variable : variables) {
                if (variable.getVariableType() == VariableType.FINITE_STATES) {
                    clusterSize *= variable.getNumStates();
                }
            }
        }
        return clusterSize;
    }
}
