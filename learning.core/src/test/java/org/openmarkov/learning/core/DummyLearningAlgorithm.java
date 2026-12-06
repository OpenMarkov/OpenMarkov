/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 */

package org.openmarkov.learning.core;

import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.learning.core.algorithm.LearningAlgorithm;
import org.openmarkov.learning.core.algorithm.AlphaParameters;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmDescription;
import org.openmarkov.learning.core.util.LearningEditMotivation;
import org.openmarkov.learning.core.util.LearningEditProposal;
import org.openmarkov.learning.core.util.ModelNetUse;

/**
 * Dummy algorithm for testing LearningManager.
 */
public class DummyLearningAlgorithm extends LearningAlgorithm {

    /** Describes this algorithm, which is not registered: it does not support unobserved variables. */
    public static final LearningAlgorithmDescription<AlphaParameters> DESCRIPTION = new LearningAlgorithmDescription<>() {
        @Override public Class<? extends LearningAlgorithm> algorithm() {
            return DummyLearningAlgorithm.class;
        }

        @Override public String name() {
            return "Dummy";
        }

        @Override public boolean discriminative() {
            return false;
        }

        @Override public boolean supportsUnobservedVariables() {
            return false;
        }

        @Override public AlphaParameters defaultParameters() {
            return AlphaParameters.DEFAULT;
        }

        @Override public LearningAlgorithm create(ProbNet probNet, CaseDatabase caseDatabase, AlphaParameters parameters) {
            return new DummyLearningAlgorithm(probNet, caseDatabase);
        }
    };

    public boolean initCalled = false;
    public boolean runCalled = false;
    public boolean parametricLearningCalled = false;

    public DummyLearningAlgorithm(ProbNet probNet, CaseDatabase caseDatabase) {
        super(probNet, caseDatabase, 0.0);
    }

    // Add the 2-arg constructor that LearningManager expects (via params size
    // check)
    // Actually LearningManager passes 2 args, so this is enough.
    // Wait, LearningAlgorithm base has 3 args.
    // If I only provide this one, param count is 2. Perfect.

    @Override
    public void init(ModelNetUse modelNetUse) {
        this.initCalled = true;
    }

    @Override
    public void run(ModelNetUse modelNetUse) {
        this.runCalled = true;
    }

    @Override
    public ProbNet parametricLearning() {
        this.parametricLearningCalled = true;
        return this.probNet;
    }

    @Override
    public LearningEditProposal getBestEdit(boolean onlyAllowedEdits, boolean onlyPositiveEdits) {
        return null;
    }

    @Override
    public LearningEditProposal getNextEdit(boolean onlyAllowedEdits, boolean onlyPositiveEdits) {
        return null;
    }

    @Override
    public LearningEditMotivation getMotivation(PNEdit edit) {
        return null; // stub
    }
}
