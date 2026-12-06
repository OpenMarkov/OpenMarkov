/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.algorithm.hillclimbing.gui;

import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.learning.algorithm.hillclimbing.HillClimbingAlgorithm;
import org.openmarkov.learning.algorithm.hillclimbing.HillClimbingDescription;
import org.openmarkov.learning.algorithm.hillclimbing.HillClimbingParameters;
import org.openmarkov.learning.metric.annotation.MetricManager;
import org.openmarkov.learning.gui.AlgorithmConfiguration;
import org.openmarkov.learning.gui.AlgorithmParametersDialog;

import javax.swing.*;
import java.util.Set;

/**
 * Dialog where the user sets the options of the Hill Climbing algorithm: the metric (K2 by default, when
 * available), the maximum number of parents of each node (0 for no limit) and the alpha parameter.
 *
 * @author joliva
 * @author Manuel Arias
 */
@AlgorithmConfiguration(algorithm = HillClimbingAlgorithm.class)
public class HillClimbingParametersDialog extends AlgorithmParametersDialog<HillClimbingParameters> {

    private final JComboBox<String> metricComboBox;
    private final JTextField maxNumParentsField;

    public HillClimbingParametersDialog(JFrame parent, boolean modal) {
        super(parent, modal, new HillClimbingDescription());
        JLabel metricLabel = new JLabel(stringDatabase.getString("Learning.HillClimbing.Metric"));
        metricComboBox = new JComboBox<>();
        Set<String> metricNames = new MetricManager().getAllMetricNames();
        metricComboBox.setModel(new DefaultComboBoxModel<>(metricNames.toArray(new String[0])));
        if (metricNames.contains(parameters().metric())) metricComboBox.setSelectedItem(parameters().metric());
        JLabel maxNumParentsLabel = new JLabel(
                stringDatabase.getString("Learning.HillClimbing.MaxNumParents") + ":");
        maxNumParentsLabel.setToolTipText(
                stringDatabase.getString("Learning.HillClimbing.MaxNumParents.Tooltip"));
        maxNumParentsField = new JTextField(String.valueOf(parameters().maxNumParents()), 5);
        initStandardLayout("Learning.HillClimbing.Title",
                new FieldRow(metricLabel, metricComboBox),
                new FieldRow(maxNumParentsLabel, maxNumParentsField));
    }

    @Override protected HillClimbingParameters readParameters(double alpha) {
        int maxNumParents;
        try {
            maxNumParents = Integer.parseInt(maxNumParentsField.getText().trim());
        } catch (NumberFormatException e) {
            throw new InvalidArgumentException(null, "maxNumParents",
                    "must be an integer greater or equal to 0 (0 = unlimited)");
        }
        return new HillClimbingParameters(alpha, (String) metricComboBox.getSelectedItem(), maxNumParents);
    }

    @Override public String getDescription() {
        HillClimbingParameters parameters = parameters();
        return stringDatabase.getString("Learning.HillClimbing.Metric") + ": " + parameters.metric() + "\r\n"
                + stringDatabase.getString("Learning.Alpha") + ": " + parameters.alpha() + "\r\n"
                + stringDatabase.getString("Learning.HillClimbing.MaxNumParents") + ": "
                + (parameters.maxNumParents() == 0 ? "∞" : parameters.maxNumParents());
    }
}
