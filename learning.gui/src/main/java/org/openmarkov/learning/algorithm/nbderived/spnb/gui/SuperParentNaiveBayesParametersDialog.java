package org.openmarkov.learning.algorithm.nbderived.spnb.gui;

import org.openmarkov.learning.algorithm.nbderived.spnb.SuperParentNBParameters;
import org.openmarkov.learning.algorithm.nbderived.spnb.SuperParentNBDescription;
import org.openmarkov.learning.algorithm.nbderived.spnb.SuperParentNBAlgorithm;
import org.openmarkov.learning.gui.AlgorithmConfiguration;
import org.openmarkov.learning.gui.AlgorithmParametersDialog;

import javax.swing.*;

import static org.openmarkov.learning.algorithm.nbderived.common.util.CommonUtils.getStringFromCamelCaseExpression;

/**
 * Dialog where the user sets the options of the Super Parent Naive Bayes (SPNB) algorithm: whether to use a
 * unique superparent (checked by default) and the alpha parameter. The metric is the one the algorithm declares.
 *
 * @author Manuel Arias
 */
@AlgorithmConfiguration(algorithm = SuperParentNBAlgorithm.class)
public class SuperParentNaiveBayesParametersDialog extends AlgorithmParametersDialog<SuperParentNBParameters> {

    private final JCheckBox sameSPCheckbox;

    public SuperParentNaiveBayesParametersDialog(JFrame parent, boolean modal) {
        super(parent, modal, new SuperParentNBDescription());

        JLabel sameSPLabel = new JLabel(stringDatabase.getString("Learning.SuperParentNaiveBayes.SameSP") + ":");
        sameSPLabel.setToolTipText(stringDatabase.getString("Learning.SuperParentNaiveBayes.SameSP.Tooltip"));
        sameSPCheckbox = new JCheckBox();
        sameSPCheckbox.setSelected(parameters().sameSuperParent());

        initStandardLayout("Learning.SuperParentNaiveBayes.Title",
                new FieldRow(sameSPLabel, sameSPCheckbox));
    }

    @Override
    public String getDescription() {
        return stringDatabase.getString("Learning.SuperParentNaiveBayes.Metric") + ": "
                + getStringFromCamelCaseExpression(algorithmMetrics()[0]) + System.lineSeparator()
                + stringDatabase.getString("Learning.Alpha") + ": " + parameters().alpha();
    }

    @Override protected SuperParentNBParameters readParameters(double alpha) {
        return new SuperParentNBParameters(alpha, sameSPCheckbox.isSelected());
    }
}
