package org.openmarkov.learning.algorithm.naivebayes.gui;

import org.openmarkov.learning.core.algorithm.AlphaParameters;
import org.openmarkov.learning.algorithm.naivebayes.NaiveBayesDescription;
import org.openmarkov.learning.algorithm.naivebayes.NaiveBayesAlgorithm;
import org.openmarkov.learning.gui.AlgorithmConfiguration;
import org.openmarkov.learning.gui.AlgorithmParametersDialog;

import javax.swing.*;

/**
 * Dialog where the user sets the alpha parameter of the Naive Bayes algorithm.
 *
 * @author Manuel Arias
 */
@SuppressWarnings("serial")
@AlgorithmConfiguration(algorithm = NaiveBayesAlgorithm.class)
public class NaiveBayesParametersDialog extends AlgorithmParametersDialog<AlphaParameters> {

    public NaiveBayesParametersDialog(JFrame parent, boolean modal) {
        super(parent, modal, new NaiveBayesDescription());
        initStandardLayout("Learning.NaiveBayes.Title");
    }

    @Override
    public String getDescription() {
        return stringDatabase.getString("Learning.Alpha") + ": " + parameters().alpha();
    }

    @Override protected AlphaParameters readParameters(double alpha) {
        return new AlphaParameters(alpha);
    }
}
