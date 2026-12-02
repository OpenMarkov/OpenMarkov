/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.algorithm.pc.gui;

import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.learning.algorithm.pc.PCAlgorithm;
import org.openmarkov.learning.algorithm.pc.independencetester.ANMCausalDirectionTester;
import org.openmarkov.learning.algorithm.pc.independencetester.AdaptativeTester;
import org.openmarkov.learning.algorithm.pc.independencetester.CausalDirectionTester;
import org.openmarkov.learning.algorithm.pc.independencetester.CrossEntropyIndependenceTester;
import org.openmarkov.learning.algorithm.pc.independencetester.G2IndependenceTester;
import org.openmarkov.learning.algorithm.pc.independencetester.IndependenceTester;
import org.openmarkov.learning.core.algorithm.LearningAlgorithm;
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
public class PCParametersDialog extends AlgorithmParametersDialog {

    /** Localization key suffixes for each tester, in display order (first = default). */
    public static final String[] independenceTesters = {"CrossEntropy", "G2", "Adaptive"};
    private String independenceTester = independenceTesters[0];
    private String significanceLevel = "0.05";
    private boolean useANM = true;
    private final JTextField significanceLevelText;
    private final JComboBox<String> independenceTesterComboBox;
    private final JCheckBox useANMCheckBox;

    public PCParametersDialog(JFrame parent, boolean modal) {
        super(parent, modal);

        JLabel testerLabel = new JLabel(stringDatabase.getString("Learning.PC.IndependenceTest"));
        independenceTesterComboBox = new JComboBox<>();
        for (String testerKey : independenceTesters) {
            independenceTesterComboBox.addItem(stringDatabase.getString("Learning.PC." + testerKey));
        }

        JLabel sigLabel = new JLabel(stringDatabase.getString("Learning.PC.SignificanceLevel") + ":");
        sigLabel.setToolTipText(stringDatabase.getString("Learning.PC.SignificanceLevel.Tooltip"));
        significanceLevelText = new JTextField(significanceLevel, 5);
        
        useANMCheckBox = new JCheckBox("");
        useANMCheckBox.setSelected(true);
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

    @Override
    protected void acceptCustomFields() {
        Double degreeAcc;
        try {
            degreeAcc = Double.parseDouble(significanceLevelText.getText());
        } catch (NumberFormatException e) {
            degreeAcc = null;
        }
        if (degreeAcc == null || degreeAcc < 0 || degreeAcc > 1) {
            throw new InvalidArgumentException(degreeAcc, "degreeAcc", "must between 0 and 1");
        }
        independenceTester = independenceTesterComboBox.getSelectedItem().toString();
        significanceLevel = significanceLevelText.getText();
        useANM = useANMCheckBox.isSelected();
    }

    @Override public String getDescription() {
        return stringDatabase.getString("Learning.PC.IndependenceTest.Short") + ": " + independenceTesterComboBox
                .getSelectedItem() + "\r\n" + stringDatabase.getString("Learning.PC.SignificanceLevel") + ": "
                + significanceLevel + "\r\n" + stringDatabase.getString("Learning.Alpha") + ": " + alphaParameter
                + "\r\nANM causal direction: " + useANM;
    }

    public String getIndependenceTester() {
        return independenceTester;
    }

    /** Returns the significance level of the independence tests accepted by the user, as typed. */
    public String getDegreeOfAccuracy() {
        return significanceLevel;
    }

    @Override public LearningAlgorithm getInstance(ProbNet probNet, CaseDatabase database) {
        CausalDirectionTester directionTester = useANM ? new ANMCausalDirectionTester() : null;
        return new PCAlgorithm(probNet, database, Double.parseDouble(alphaParameter),
                               buildSelectedTester(), Double.parseDouble(significanceLevel), directionTester);
    }

    private IndependenceTester buildSelectedTester() {
        return switch (independenceTesterComboBox.getSelectedIndex()) {
            case 1 -> new G2IndependenceTester();
            case 2 -> new AdaptativeTester();
            default -> new CrossEntropyIndependenceTester();
        };
    }
}
