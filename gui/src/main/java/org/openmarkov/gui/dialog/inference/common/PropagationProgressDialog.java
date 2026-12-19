/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.inference.common;

import org.openmarkov.core.exception.CannotNormalizePotentialException;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.ThereIsNoPotentialInNodeException;
import org.openmarkov.core.inference.InferenceProgress;
import org.openmarkov.core.inference.tasks.Propagation;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.gui.dialog.common.LongTask;

import java.awt.Window;
import java.util.HashMap;

/**
 * Runs a propagation as a {@link LongTask}, so that the application answers while it is computed.
 *
 * @author Manuel Arias
 */
public final class PropagationProgressDialog {

    private PropagationProgressDialog() {
    }

    /**
     * Returns the posterior values of the propagation.
     *
     * @param owner the window the dialog belongs to
     * @throws org.openmarkov.core.exception.InferenceStoppedException if the user stops the propagation
     */
    public static HashMap<Variable, TablePotential> posteriorValues(Window owner, Propagation propagation,
                                                                    InferenceProgress progress)
            throws IncompatibleEvidenceException, ConstraintViolatedException, CannotNormalizePotentialException,
            NonProjectablePotentialException, NotEvaluableNetworkException.NotApplicableNetwork,
            ThereIsNoPotentialInNodeException {
        try {
            return LongTask.run(owner, StringDatabase.getUniqueInstance().getString("InferenceMode.Progress.Title"),
                                progress, propagation::getPosteriorValues);
        } catch (IncompatibleEvidenceException | ConstraintViolatedException | CannotNormalizePotentialException
                 | NonProjectablePotentialException | NotEvaluableNetworkException.NotApplicableNetwork
                 | ThereIsNoPotentialInNodeException | RuntimeException failure) {
            throw failure;
        } catch (Exception failure) {
            throw new IllegalStateException(failure);
        }
    }
}
