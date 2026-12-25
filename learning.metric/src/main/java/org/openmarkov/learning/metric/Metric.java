/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.metric;

import org.jetbrains.annotations.UnknownNullability;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.linkEdits.AddLinkEdit;
import org.openmarkov.core.action.base.linkEdits.BaseLinkEdit;
import org.openmarkov.core.action.base.linkEdits.InvertLinkEdit;
import org.openmarkov.core.action.base.PNEditListener;
import org.openmarkov.core.action.base.linkEdits.RemoveLinkEdit;
import org.openmarkov.core.developmentStaticAnalysis.requirements.ImplementationRequirements;
import org.openmarkov.core.developmentStaticAnalysis.requirements.RequiredConstructor;
import org.openmarkov.core.inference.InferenceProgress;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.learning.metric.cache.Cache;
import org.openmarkov.learning.core.util.Util;

import java.util.HashMap;
import java.util.Map;

/**
 * A metric: a score that measures how well the structure of a network fits a case database. It listens to the edits
 * of the network and keeps up to date the score of each node and the cached score of each link that could be added or
 * removed. Subclasses need a constructor with no arguments or one that takes a {@code double}.
 * <p>
 * A new metric is annotated with {@link org.openmarkov.learning.metric.annotation.MetricType} and added to the list
 * {@link org.openmarkov.learning.metric.annotation.MetricManager#METRIC_CLASSES}: the program does not search for
 * metrics, it knows only those in that list. A test fails if an annotated class is missing from it.
 *
 * @author joliva
 * @author manuel
 * @author fjdiez
 * @author ibermejo
 * @version 1.1
 */
@ImplementationRequirements(requiresOneOfTheseConstructors = {
        @RequiredConstructor({}),
        @RequiredConstructor(double.class)
})
public abstract class Metric implements PNEditListener {
    
    // Members
    
    /**
     * Cache used to speed up the search of the best editions
     */
    protected Cache cache = null;
    
    /**
     * Net we are generating editions for
     */
    protected ProbNet probNet;
    
    /**
     * Case database we are using for learning
     */
    protected CaseDatabase caseDatabase;
    
    /**
     * Score of the network computed when the cache is built; after a link edit, the change in score that edit brought
     */
    protected double cachedScore;
    
    /**
     * HashMap with the score of each node, keyed by node name. (We do not want to
     * recalculate the score of all the nodes of the net every time
     * we make an edition)
     */
    protected Map<String, Double> cachedNodeScores;
    
    /** Whether the learning that uses this metric has been asked to stop. */
    private InferenceProgress progress = new InferenceProgress();
    
    // Constructor
    
    public Metric() {
    }
    
    //Methods
    /**
     * Associates the metric with the network and the database, and registers it as a listener of the edits of the
     * network.
     */
    public void init(ProbNet probNet, CaseDatabase caseDatabase) {
        this.probNet = probNet;
        this.caseDatabase = caseDatabase;
        
        probNet.getPNESupport().addListener(this);
    }
    
    /** Makes the computation of the scores stop when {@code progress} is asked to. */
    public void setProgress(InferenceProgress progress) {
        this.progress = progress;
    }
    
    /** @throws org.openmarkov.core.exception.InferenceStoppedException if the learning has been asked to stop */
    protected void checkNotStopped() {
        progress.checkNotStopped();
    }
    
    /**
     * Stops following the edits of the network, once the scores are no longer needed: from then on the cached
     * scores are not kept up to date.
     */
    public void stopListening() {
        probNet.getPNESupport().removeListener(this);
    }
    
    /**
     * Scores the node based on a table potential with the absolute
     * frequencies of the values of the child node given the parent nodes.
     *
     * @param nodePotential the absolute frequencies, with the node as first variable followed by its parents
     * @return score for the node
     */
    public abstract double score(TablePotential nodePotential);
    
    /**
     * Returns {@link #cachedScore}, building the cache first if needed.
     */
    public double getScore() {
        if (cache == null)
            initCache();
        return cachedScore;
    }
    
    /**
     * Returns the cached score of a link edit, building the cache first if needed. For the metrics that do not
     * override the scoring of edits, it is the change in the score of the network that the edit would bring.
     *
     * @param edit the edit
     * @return the score of the edit
     */
    public double getScore(PNEdit edit) {
        if (cache == null)
            initCache();
        return cache.getScore(edit);
    }
    
    /**
     * Computes the score of a link edit without storing anything. Any edit that is not an {@code AddLinkEdit} or a
     * {@code RemoveLinkEdit} is taken as an {@code InvertLinkEdit}.
     *
     * @param edit the edit
     * @return the score of the edit
     */
    protected double score(PNEdit edit) {
        checkNotStopped();
        double newScore;
        Class<?> pNEditClass = edit.getClass();
        if (pNEditClass == AddLinkEdit.class) {
            newScore = score((AddLinkEdit) edit, false);
        } else if (pNEditClass == RemoveLinkEdit.class) {
            newScore = score((RemoveLinkEdit) edit, false);
        } else {
            newScore = score((InvertLinkEdit) edit, false);
        }
        return newScore;
    }
    
    /**
     * Scores the associated network with the link given in the received
     * edition added. We only have to recalculate the score
     * of the destination node. If parameter change is true, the new score of the
     * destination node is stored.
     *
     * @param change  {@code boolean} indicates whether the edition has been executed, so that the new node score
     *                must be stored
     * @return {@code double} change in the score of the net brought by the given edition
     */
    protected double score(AddLinkEdit edition, boolean change) {
        Node destinationNode = probNet.getNode(edition.getVariableTo());
        Node originNode = probNet.getNode(edition.getVariableFrom());
        double lastNodeScore = cachedNodeScores.get(destinationNode.getName());
        TablePotential absFrequencies = Util
                .getAbsoluteFreqExtraParent(probNet, caseDatabase, destinationNode, originNode);
        double newNodeScore = scoreNode(destinationNode, absFrequencies, false);
        
        /*If change is true, store the new score of the node to avoid repeating the
         * calculations */
        if (change) {
            cachedNodeScores.put(destinationNode.getName(), newNodeScore);
        }
        
        return newNodeScore - lastNodeScore;
    }
    
    /**
     * Scores the associated network with the link given in the received
     * edition removed. We only have to recalculate the score
     * of the destination node. If parameter change is true, the new score of the
     * destination node is stored.
     *
     * @param change  {@code boolean} indicates whether the edition has been executed, so that the new node score
     *                must be stored
     * @return {@code double} change in the score of the net brought by the given edition
     */
    protected double score(RemoveLinkEdit edition, boolean change) {
        Node destinationNode = probNet.getNode(edition.getVariableTo());
        Node originNode = probNet.getNode(edition.getVariableFrom());
        
        double lastNodeScore = cachedNodeScores.get(destinationNode.getName());
        TablePotential absFrequencies = Util
                .getAbsoluteFreqRemovingParent(probNet, caseDatabase, destinationNode, originNode);
        double newNodeScore = scoreNode(destinationNode, absFrequencies, false);
        
        /*If change is true, store the new score of the node to avoid repeating the
         * calculations */
        if (change) {
            cachedNodeScores.put(destinationNode.getName(), newNodeScore);
        }
        
        return newNodeScore - lastNodeScore;
    }
    
    /**
     * Scores the associated network with the link given in the received
     * edition inverted. We have to recalculate the scores
     * of the destination nodes before and after the inversion. If parameter change is
     * true, the new scores of both nodes are stored.
     *
     * @param change  {@code boolean} indicates whether the edition has been executed, so that the new node scores
     *                must be stored
     * @return {@code double} change in the score of the net brought by the given edition
     */
    protected double score(InvertLinkEdit edition, boolean change) {
        Node initialDestinationNode = probNet.getNode(edition.getVariableTo());
        Node initialOriginNode = probNet.getNode(edition.getVariableFrom());
        double lastNodeScore = cachedNodeScores.get(initialDestinationNode.getName());
        TablePotential absFrequencies = Util
                .getAbsoluteFreqRemovingParent(probNet, caseDatabase, initialDestinationNode, initialOriginNode);
        double newNodeScore = scoreNode(initialDestinationNode, absFrequencies, false);
        /*
         * If change is true, store the new score of the node to avoid repeating the
         * calculations
         */
        if (change) {
            cachedNodeScores.put(initialDestinationNode.getName(), newNodeScore);
        }
        double result = newNodeScore - lastNodeScore;
        lastNodeScore = cachedNodeScores.get(initialOriginNode.getName());
        absFrequencies = Util
                .getAbsoluteFreqExtraParent(probNet, caseDatabase, initialOriginNode, initialDestinationNode);
        newNodeScore = scoreNode(initialOriginNode, absFrequencies, false);
        /*
         * If change is true, store the new score of the node to avoid repeating the
         * calculations
         */
        if (change) {
            cachedNodeScores.put(initialOriginNode.getName(), newNodeScore);
        }
        result += (newNodeScore - lastNodeScore);
        return result;
    }
    
    /**
     * Scores the given node from a table of absolute frequencies of the node and its parents.
     *
     * @param absFrequencies the absolute frequencies, with the node as first variable
     * @param change         {@code boolean} indicates whether to store the result as the score of the node
     * @return {@code double} score of the node
     */
    protected double scoreNode(Node node, TablePotential absFrequencies, boolean change) {
        double nodeScore = score(absFrequencies);
        
        /* Store the score of the node to avoid repeating the calculations */
        if (change) {
            cachedNodeScores.put(node.getName(), nodeScore);
        }
        return nodeScore;
    }
    
    /**
     * Builds the cache if it does not exist yet, so that it describes the network before the edit.
     */
    @Override public void beforeEditExecutes(PNEdit edit) {
        if (cache == null) {
            initCache();
        }
    }
    
    /**
     * Updates the cached scores after a link edit; other edits are ignored.
     */
    @Override public void afterEditExecutes(@UnknownNullability PNEdit edit) {
        if (BaseLinkEdit.class.isAssignableFrom(edit.getClass())) {
            updateCache((BaseLinkEdit) edit);
        }
    }
    
    /**
     * Updates the cached scores after a link edit is undone; other edits are ignored.
     */
    @Override public void afterUndoingEdit(PNEdit edit) {
        if (BaseLinkEdit.class.isAssignableFrom(edit.getClass())) {
            updateCache(((BaseLinkEdit) edit).getUndoEdit());
        }
    }
    
    /**
     * Updates the cached scores after a link edit is redone, as after it executes; other edits are ignored.
     */
    @Override public void afterRedoingEdit(PNEdit edit) {
        afterEditExecutes(edit);
    }
    
    /**
     * Updates the cache after {@code edit} has been executed on the network: stores the scores of the nodes it changed
     * and recomputes the cached score of adding or removing every link into its destination node (and into its origin
     * node, for an inversion). If there is no cache, builds it instead of storing the node scores.
     *
     * @param edit the edit
     */
    private void updateCache(BaseLinkEdit edit) {
        if (cache == null) {
            initCache();
        } else {
            Class<?> editClass = edit.getClass();
            if (editClass == AddLinkEdit.class) {
                cachedScore = score((AddLinkEdit) edit, true);
            } else if (editClass == RemoveLinkEdit.class) {
                cachedScore = score((RemoveLinkEdit) edit, true);
            } else if (editClass == InvertLinkEdit.class) {
                cachedScore = score((InvertLinkEdit) edit, true);
            }
            
        }
        PNEdit updatedEdit;
        /* Obtain the destination node of the given edition */
        Variable head = edit.getVariableTo();
        /*
         * Score all the links that have as destination the destination node of
         * the bestEdition
         */
        for (Variable tail : probNet.getVariables()) {
            if ((!tail.equals(head)) && (!isFixedLink(probNet, tail, head))) {
                if (!probNet.getNode(head).isParent(probNet.getNode(tail))) {
                    updatedEdit = new AddLinkEdit(probNet, tail, head, true);
                } else {
                    updatedEdit = new RemoveLinkEdit(probNet, tail, head, true);
                }
                cache.cacheScore(updatedEdit, score(updatedEdit));
            }
        }
        
        /*
         * If we have a link inversion, we have to update the entries of the
         * cache of both origin and destination node of the original links
         */
        if (edit.getClass() == InvertLinkEdit.class) {
            Variable head2 = edit.getVariableFrom();
            for (Variable tail : probNet.getVariables()) {
                if ((!tail.equals(head2)) && (!isFixedLink(probNet, tail, head2))) {
                    if (!probNet.getNode(head2).isParent(probNet.getNode(tail))) {
                        updatedEdit = new AddLinkEdit(probNet, tail, head2, true);
                    } else {
                        updatedEdit = new RemoveLinkEdit(probNet, tail, head2, true);
                    }
                    cache.cacheScore(updatedEdit, score(updatedEdit));
                }
            }
        }
    }
    
    /**
     * Method to check whether the link from var1 to var2 is a fixed link, that is, whether the cached score of
     * removing it is minus infinity.
     *
     * @param var1 origin variable
     * @param var2 destination variable
     *
     * @return true if the link is fixed, otherwise false.
     */
    private boolean isFixedLink(ProbNet probNet, Variable var1, Variable var2) {
        return (cache.getRemoveScore(probNet, var1, var2) == Double.NEGATIVE_INFINITY);
    }
    
    /**
     * Builds the cache: computes the score of every node and of the network, and the score of adding or removing each
     * link that is not fixed.
     */
    protected void initCache() {
        this.cache = new Cache();
        cachedNodeScores = new HashMap<String, Double>();
        cache.flush(probNet);
        
        cachedScore = 0;
        for (Node node : probNet.getNodes()) {
            cachedScore += scoreNode(node, Util.getAbsoluteFreqExtraParent(probNet, caseDatabase, node, null), true);
        }
        PNEdit edit;
        for (Variable tail : probNet.getVariables()) {
            for (Variable head : probNet.getVariables()) {
                if ((!tail.equals(head)) && (!isFixedLink(probNet, tail, head))) {
                    if (!probNet.getNode(head).isParent(probNet.getNode(tail)))
                        edit = new AddLinkEdit(probNet, tail, head, true);
                    else
                        edit = new RemoveLinkEdit(probNet, tail, head, true);
                    cache.cacheScore(edit, score(edit));
                }
            }
        }
    }
    
}
