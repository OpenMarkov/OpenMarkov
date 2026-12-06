package org.openmarkov.learning.algorithm.nbderived.kdb.gui;

import org.openmarkov.learning.algorithm.nbderived.kdb.KDBParameters;
import org.openmarkov.learning.algorithm.nbderived.kdb.KDBDescription;
import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.learning.algorithm.nbderived.kdb.KDBAlgorithm;
import org.openmarkov.learning.algorithm.nbderived.common.util.CommonUtils;
import org.openmarkov.learning.gui.AlgorithmConfiguration;
import org.openmarkov.learning.gui.AlgorithmParametersDialog;

import javax.swing.*;

/**
 * Dialog where the user sets the options of the K-Dependence Bayesian (KDB) algorithm: k, the maximum number
 * of parents of each node apart from the class variable, and the alpha parameter. The two metrics are those
 * the algorithm declares.
 *
 * @author Manuel Arias
 */
@AlgorithmConfiguration(algorithm = KDBAlgorithm.class)
public class KDBParametersDialog extends AlgorithmParametersDialog<KDBParameters> {

    private final JTextField kValueField;

    public KDBParametersDialog(JFrame parent, boolean modal) {
        super(parent, modal, new KDBDescription());

        JLabel kValueLabel = new JLabel(stringDatabase.getString("Learning.KDB.kValue") + ":");
        kValueLabel.setToolTipText(stringDatabase.getString("Learning.KDB.kValue.Tooltip"));
        kValueField = new JTextField(String.valueOf(parameters().kDependence()), 5);

        initStandardLayout("Learning.KDB.Title",
                new FieldRow(kValueLabel, kValueField));
    }

    @Override protected KDBParameters readParameters(double alpha) {
        Double k;
        try {
            k = Double.parseDouble(kValueField.getText());
        } catch (NumberFormatException e) {
            k = null;
        }
        if (k == null || k < 0) {
            throw new InvalidArgumentException(k, "k", "must be higher or equal to 0");
        }
        return new KDBParameters(alpha, Integer.parseInt(kValueField.getText()));
    }

    @Override
    public String getDescription() {
        String[] metrics = algorithmMetrics();
        return stringDatabase.getString("Learning.KDB.Metrics") + ": "
                + CommonUtils.getStringFromCamelCaseExpression(metrics[1]) + ", "
                + CommonUtils.getStringFromCamelCaseExpression(metrics[0]) + System.lineSeparator()
                + stringDatabase.getString("Learning.Alpha") + ": " + parameters().alpha() + System.lineSeparator()
                + stringDatabase.getString("Learning.KDB.kValue") + ": " + parameters().kDependence();
    }
}
