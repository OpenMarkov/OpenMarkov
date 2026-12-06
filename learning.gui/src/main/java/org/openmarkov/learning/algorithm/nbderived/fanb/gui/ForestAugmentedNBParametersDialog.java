package org.openmarkov.learning.algorithm.nbderived.fanb.gui;

import org.openmarkov.learning.core.algorithm.AlphaParameters;
import org.openmarkov.learning.algorithm.nbderived.fanb.ForestAugmentedNBDescription;
import org.openmarkov.learning.algorithm.nbderived.fanb.ForestAugmentedNBAlgorithm;
import org.openmarkov.learning.gui.AlgorithmConfiguration;
import org.openmarkov.learning.gui.AlgorithmParametersDialog;

import javax.swing.*;

import static org.openmarkov.learning.algorithm.nbderived.common.util.CommonUtils.getStringFromCamelCaseExpression;

/**
 * Dialog where the user sets the alpha parameter of the Forest Augmented Naive Bayes (FAN) algorithm.
 * The two metrics are those the algorithm declares.
 *
 * @author Manuel Arias
 */
@AlgorithmConfiguration(algorithm = ForestAugmentedNBAlgorithm.class)
public class ForestAugmentedNBParametersDialog extends AlgorithmParametersDialog<AlphaParameters> {

    public ForestAugmentedNBParametersDialog(JFrame parent, boolean modal) {
        super(parent, modal, new ForestAugmentedNBDescription());
        initStandardLayout("Learning.FANB.Title");
    }

    @Override
    public String getDescription() {
        String[] metrics = algorithmMetrics();
        return stringDatabase.getString("Learning.FANB.Metrics") + ": "
                + getStringFromCamelCaseExpression(metrics[1]) + ", "
                + getStringFromCamelCaseExpression(metrics[0]) + System.lineSeparator()
                + stringDatabase.getString("Learning.Alpha") + ": " + parameters().alpha();
    }

    @Override protected AlphaParameters readParameters(double alpha) {
        return new AlphaParameters(alpha);
    }
}
