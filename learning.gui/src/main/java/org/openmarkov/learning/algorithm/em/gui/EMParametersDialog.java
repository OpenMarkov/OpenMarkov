/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.algorithm.em.gui;

import org.openmarkov.learning.core.algorithm.AlphaParameters;
import org.openmarkov.learning.algorithm.em.EMDescription;
import org.openmarkov.learning.algorithm.em.EMAlgorithm;
import org.openmarkov.learning.gui.AlgorithmConfiguration;
import org.openmarkov.learning.gui.AlgorithmParametersDialog;

import javax.swing.*;

/**
 * Dialog where the user sets the alpha parameter of the EM (expectation maximization) algorithm.
 *
 * @author ibermejo
 */
@SuppressWarnings("serial")
@AlgorithmConfiguration(algorithm = EMAlgorithm.class)
public class EMParametersDialog extends AlgorithmParametersDialog<AlphaParameters> {

    public EMParametersDialog(JFrame parent, boolean modal) {
        super(parent, modal, new EMDescription());
        initStandardLayout("Learning.EM.Title");
    }

    @Override public String getDescription() {
        return stringDatabase.getString("Learning.Alpha") + ": " + parameters().alpha();
    }

    @Override protected AlphaParameters readParameters(double alpha) {
        return new AlphaParameters(alpha);
    }
}
