/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.core.algorithm;

import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.developmentStaticAnalysis.requirements.ImplementationRequirements;
import org.openmarkov.core.developmentStaticAnalysis.requirements.RequiredConstructor;
import org.openmarkov.core.exception.*;
import org.openmarkov.core.inference.InferenceProgress;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.constraint.ConstraintChecker;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.learning.core.exception.CasesWithZeroProbabilityException;
import org.openmarkov.learning.core.util.LearningEditMotivation;
import org.openmarkov.learning.core.util.LearningEditProposal;
import org.openmarkov.learning.core.util.ModelNetUse;
import org.openmarkov.learning.core.util.Util;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;

/**
 * A learning algorithm: it may change the structure of a network one edit at a time, choosing each edit from the case
 * database, and then learns the probability tables of the network.
 */
@ImplementationRequirements(requiresOneOfTheseConstructors = @RequiredConstructor({ProbNet.class, CaseDatabase.class}))
public abstract class LearningAlgorithm {

    private static final Logger logger = LogManager.getLogger(LearningAlgorithm.class);

    /**
     * Number added to each absolute frequency before normalizing it, in parametric learning.
     */
    protected final double alpha;
    
    /**
     * Net to learn
     */
    protected final ProbNet probNet;
    
    /**
     * Case database
     */
    protected final CaseDatabase caseDatabase;
    
    /**
     * List of blocked edits
     */
    protected final List<LearningEditProposal> blockedEdits = new ArrayList<>();
    
    /** Whether the learning has been asked to stop, and how far it has got, for whoever shows it. */
    private InferenceProgress progress = new InferenceProgress();
    
    /** Name of the class variable, used only by the discriminative algorithms. */
    protected String classVariableName;
    
    public String getClassVariableName() {
        return classVariableName;
    }
    
    public void setClassVariableName(String classVariableName) {
        this.classVariableName = classVariableName;
    }
    
    /** Makes the learning stop when {@code progress} is asked to. */
    public void setProgress(InferenceProgress progress) {
        this.progress = progress;
    }
    
    /**
     * Returns the action that puts the algorithm back as it is now, once the edits made since have been undone. An
     * algorithm whose state does not go back when its edits are undone must override it.
     */
    public Runnable rememberState() {
        return () -> { };
    }
    
    /** @throws org.openmarkov.core.exception.InferenceStoppedException if the learning has been asked to stop */
    protected void checkNotStopped() {
        progress.checkNotStopped();
    }
    
    // Constructor
    /**
     * Constructs a learning algorithm with the given network, database, and Laplace smoothing parameter.
     *
     * @param probNet      the probabilistic network to learn
     * @param caseDatabase the case database to learn from
     * @param alpha        the Laplace smoothing parameter for parametric learning
     */
    public LearningAlgorithm(ProbNet probNet, CaseDatabase caseDatabase, double alpha) {
        this.probNet = probNet;
        this.caseDatabase = caseDatabase;
        this.alpha = alpha;
    }
    
    /**
     * Initializes the algorithm, repeatedly executes the best edit until there is none, and then learns the
     * parameters.
     */
    public void run(ModelNetUse modelNetUse) throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException, CannotNormalizePotentialException, NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
        init(modelNetUse);
        runFromTheCurrentState();
    }
    
    /**
     * Goes on learning from the network as it is, without initializing the algorithm again, and then learns the
     * parameters.
     */
    public void runFromTheCurrentState() throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException, CannotNormalizePotentialException, NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
        /* Main loop */
        LearningEditProposal bestEdition = getBestEdit(true, true);
        while (bestEdition != null) {
            checkNotStopped();
            PNEdit bestEdit = bestEdition.getEdit();
            try {
                bestEdit.executeEdit();
            } catch (DoEditException exception) {
                logger.debug("Edit not allowed by constraint, skipping: {}", bestEdit, exception);
            }
            bestEdition = getBestEdit(true, true);
        }
        /* Parametric Learning */
        parametricLearning();
    }
    
    /**
     * Repeatedly executes the best edit until there is none or the algorithm enters another phase. It does not learn
     * the parameters.
     */
    public void runTillNextPhase() {
        int currentPhase = getPhase();
        LearningEditProposal bestEditProposal = getBestEdit(true, true);
        while ((bestEditProposal != null) && (currentPhase == getPhase())) {
            logger.debug("{}", bestEditProposal);
            PNEdit bestEdit = bestEditProposal.getEdit();
            try {
                bestEdit.executeEdit();
            } catch (DoEditException exception) {
                logger.debug("Edit not allowed by constraint, skipping: {}", bestEdit, exception);
            }
            bestEditProposal = getBestEdit(true, true);
        }
    }
    
    /**
     * Stops following the edits of the network, once the learning is over and the network is left to the user.
     * Does nothing here; the algorithms that follow the edits override it.
     */
    public void stopListening() {
        // Nothing follows the edits here
    }
    
    /**
     * Prepares the algorithm before learning starts. Does nothing here; subclasses override it.
     */
    public void init(ModelNetUse modelNetUse) {
        // Do nothing
    }
    
    /**
     * Refuses the network that learning starts from if the algorithm cannot learn this database from it. Does nothing
     * here; subclasses override it.
     *
     * @throws CasesWithZeroProbabilityException if the network gives probability zero to some case that needs a
     *                                           positive one
     */
    public void checkInitialNetwork() throws CasesWithZeroProbabilityException, NotEvaluableNetworkException.NotApplicableNetwork,
            ConstraintViolatedException, IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther,
            NonProjectablePotentialException {
        // Do nothing
    }
    
    /**
     * This method returns the best edition (and its associated score)
     * that can be done to the network that is being learnt, and starts again the sequence that
     * {@link #getNextEdit(boolean, boolean)} goes through.
     *
     * @param onlyAllowedEdits  If this parameter is true, only those editions
     *                          that do not provoke a ConstraintViolatedException are returned
     * @param onlyPositiveEdits If this parameter is true, only those
     *                          editions with a positive associated score are returned.
     *
     * @return {@code LearningEditProposal} with the best edition and its score, or {@code null} if there is none.
     */
    public abstract LearningEditProposal getBestEdit(boolean onlyAllowedEdits, boolean onlyPositiveEdits);
    
    /**
     * This method returns the next best edition (and its associated score)
     * that can be done to the network that is being learnt: the best one not yet returned since the last call to
     * {@link #getBestEdit(boolean, boolean)}.
     *
     * @param onlyAllowedEdits  If this parameter is true, only those editions
     *                          that do not provoke a ConstraintViolatedException are returned
     * @param onlyPositiveEdits If this parameter is true, only those
     *                          editions with a positive associated score are returned.
     *
     * @return {@code LearningEditProposal} with the edition and its score, or {@code null} if there is none.
     */
    public abstract LearningEditProposal getNextEdit(boolean onlyAllowedEdits, boolean onlyPositiveEdits);
    
    /**
     * Calculates the score associated to the given edit.
     *
     * @return {@code LearningEditMotivation} motivation for the given edit
     */
    public abstract LearningEditMotivation getMotivation(PNEdit edit);
    
    /**
     * Replaces the potentials of every node with a conditional probability table learned from the database: the
     * absolute frequency of each configuration of the node and its parents, plus {@link #alpha}, normalized.
     * Returns the network.
     */
    public ProbNet parametricLearning() throws NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException, CannotNormalizePotentialException, IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException {
        for (Node node : probNet.getNodes()) {
            checkNotStopped();
            if (node.getNumPotentials() > 0) {    // Remove all the potentials of the node if any exists.
                probNet.removePotentials(node);
            }
            TablePotential absoluteFrequencies = Util.getAbsoluteFreq(probNet, caseDatabase, node);
            for (int j = 0; j < absoluteFrequencies.getTableSize(); j++)
                absoluteFrequencies.getValues()[j] += alpha;
            probNet.addPotential(DiscretePotentialOperations.normalize(absoluteFrequencies));
        }
        return probNet;
    }
    
    /**
     * Blocks an edit, so that the algorithms do not propose it.
     *
     * @param edit the edit to block
     */
    public void blockEdit(LearningEditProposal edit) {
        blockedEdits.add(edit);
    }
    
    /**
     * Unblocks a previously blocked edit.
     *
     * @param edit the edit to unblock
     */
    public void unblockEdit(LearningEditProposal edit) {
        blockedEdits.remove(edit);
    }
    
    public List<LearningEditProposal> getBlockedEdits() {
        return blockedEdits;
    }
    
    /**
     * Checks whether the given edit proposal is blocked.
     *
     * @param edit the edit proposal to check
     * @return true if the edit is in the blocked list
     */
    public boolean isBlocked(LearningEditProposal edit) {
        return blockedEdits.contains(edit);
    }
    
    /**
     * Checks whether the given edit is blocked, comparing it with {@code equals} to the edit of each blocked proposal.
     *
     * @param edit the edit to check
     * @return true if the edit is blocked
     */
    public boolean isBlocked(PNEdit edit) {
        for (LearningEditProposal editProposal : blockedEdits) {
            if (editProposal.getEdit().equals(edit)) {
                return true;
            }
        }
        return false;
    }
    
    /**
     * Checks whether the given edit is allowed by the network's constraints.
     *
     * @param edit the edit to check
     * @return true if the edit does not violate any constraint
     */
    protected static boolean isAllowed(PNEdit edit) {
        //Announce edit to check whether it is allowed or not
        try {
            ConstraintChecker constraintChecker = new ConstraintChecker(edit.getProbNet());
            edit.checkConstraints(constraintChecker);
            constraintChecker.buildAndThrow();
            return true;
        } catch (ConstraintViolatedException e) {
            return false;
        }
    }
    
    /** Returns the current phase of the algorithm: always 0 here; algorithms with several phases override it. */
    public int getPhase() {
        return 0;
    }
    
    /**
     * Retrieves whether the LearningAlgorithm is in the last phase.
     * Always true here; algorithms with several phases override it.
     */
    public boolean isLastPhase() {
        return true;
    }
    
}
