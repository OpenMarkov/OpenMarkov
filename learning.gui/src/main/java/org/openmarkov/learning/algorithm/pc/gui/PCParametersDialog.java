/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.algorithm.pc.gui;

import org.openmarkov.learning.algorithm.pc.PCDescription;
import org.openmarkov.learning.algorithm.pc.PCParameters;
import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.learning.algorithm.pc.PCAlgorithm;
import org.openmarkov.learning.gui.AlgorithmConfiguration;
import org.openmarkov.learning.gui.AlgorithmParametersDialog;

import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JTextField;

/**
 * Dialog where the user sets the options of the PC algorithm: the independence test, its significance level,
 * the alpha parameter, and whether to orient the links that remain undirected with the additive noise model
 * (ANM) test.
 *
 * @author joliva
 * @author Manuel Arias
 */
@AlgorithmConfiguration(algorithm = PCAlgorithm.class)
public class PCParametersDialog extends AlgorithmParametersDialog<PCParameters> {

    /** Localization key suffixes of the independence tests, in the order of {@link PCParameters.IndependenceTest}. */
    public static final String[] independenceTesters = {"CrossEntropy", "G2", "Adaptive"};
    private final JTextField significanceLevelText;
    private final JComboBox<String> independenceTesterComboBox;
    private final JCheckBox useANMCheckBox;

    public PCParametersDialog(JFrame parent, boolean modal) {
        super(parent, modal, new PCDescription());

        JLabel testerLabel = new JLabel(stringDatabase.getString("Learning.PC.IndependenceTest"));
        independenceTesterComboBox = new JComboBox<>();
        for (String testerKey : independenceTesters) {
            independenceTesterComboBox.addItem(stringDatabase.getString("Learning.PC." + testerKey));
        }

        independenceTesterComboBox.setSelectedIndex(parameters().independenceTest().ordinal());

        JLabel sigLabel = new JLabel(stringDatabase.getString("Learning.PC.SignificanceLevel") + ":");
        sigLabel.setToolTipText(stringDatabase.getString("Learning.PC.SignificanceLevel.Tooltip"));
        significanceLevelText = new JTextField(Double.toString(parameters().significanceLevel()), 5);
        
        useANMCheckBox = new JCheckBox("");
        useANMCheckBox.setSelected(parameters().orientWithANM());
        useANMCheckBox.setToolTipText("");
        
        JLabel anmLabel = new JLabel("Use ANM causal direction test (phase 3)");
        anmLabel.setToolTipText("Orient remaining undirected links using the Additive Noise Model instead of an arbitrary acyclic order");
        initStandardLayout("Learning.PC.Title",
                           new FieldRow(testerLabel, independenceTesterComboBox),
                           new FieldRow(sigLabel, significanceLevelText),
                           new FieldRow(alphaLabel, alphaText),
                           new FieldRow(anmLabel, useANMCheckBox)
        );
        pack();
    }

    @Override protected PCParameters readParameters(double alpha) {
        Double degreeAcc;
        try {
            degreeAcc = Double.parseDouble(significanceLevelText.getText());
        } catch (NumberFormatException e) {
            degreeAcc = null;
        }
        if (degreeAcc == null || degreeAcc < 0 || degreeAcc > 1) {
            throw new InvalidArgumentException(degreeAcc, "degreeAcc", "must between 0 and 1");
        }
        return new PCParameters(alpha,
                                PCParameters.IndependenceTest.values()[independenceTesterComboBox.getSelectedIndex()],
                                degreeAcc, useANMCheckBox.isSelected());
    }

    @Override public String getDescription() {
        PCParameters parameters = parameters();
        return stringDatabase.getString("Learning.PC.IndependenceTest.Short") + ": "
                + stringDatabase.getString("Learning.PC." + independenceTesters[parameters.independenceTest().ordinal()])
                + "\r\n" + stringDatabase.getString("Learning.PC.SignificanceLevel") + ": "
                + parameters.significanceLevel() + "\r\n" + stringDatabase.getString("Learning.Alpha") + ": "
                + parameters.alpha() + "\r\nANM causal direction: " + parameters.orientWithANM();
    }
}
