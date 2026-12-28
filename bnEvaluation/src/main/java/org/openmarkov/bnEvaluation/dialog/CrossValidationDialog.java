/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.bnEvaluation.dialog;

import org.openmarkov.bnEvaluation.Coherence;
import org.openmarkov.bnEvaluation.CrossValidationController;
import org.openmarkov.bnEvaluation.LearningEvaluator;
import org.openmarkov.bnEvaluation.component.DBOpenerPanel;
import org.openmarkov.bnEvaluation.component.MeasuresPanel;
import org.openmarkov.bnEvaluation.measures.MeasuresSet;
import org.openmarkov.bnEvaluation.view.BackgroundEvaluation;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.gui.commonComponents.JComboBoxFunctionRender;
import org.openmarkov.gui.component.NumericSpinner;
import org.openmarkov.gui.dialog.common.OkCancelDialog;
import org.openmarkov.java.function.PriorityComparator;
import org.openmarkov.learning.algorithm.naivebayes.NaiveBayesAlgorithm;
import org.openmarkov.learning.algorithm.nbderived.fanb.ForestAugmentedNBAlgorithm;
import org.openmarkov.learning.algorithm.nbderived.kdb.KDBAlgorithm;
import org.openmarkov.learning.algorithm.nbderived.snb.SelectiveNBAlgorithm;
import org.openmarkov.learning.algorithm.nbderived.spnb.SuperParentNBAlgorithm;
import org.openmarkov.learning.algorithm.nbderived.treeaugmentednb.TreeAugmentedNBAlgorithm;
import org.openmarkov.learning.core.algorithm.ConfiguredLearningAlgorithm;
import org.openmarkov.learning.core.algorithm.LearningAlgorithm;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmManager;
import org.openmarkov.learning.gui.AlgorithmConfigurationManager;
import org.openmarkov.learning.gui.AlgorithmParametersDialog;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Dialog that evaluates a learning algorithm on a dataset. The user opens the dataset, chooses a
 * generative or a discriminative algorithm (with its options and, for a discriminative one, the
 * class variable), cross-validation or multiple samples, an optional fixed seed and the measures.
 * On OK the evaluation runs in the background and its results are shown in a {@link ResultsDialog}.
 *
 * @author evillar
 */
public final class CrossValidationDialog extends OkCancelDialog {
    
    private final AlgorithmConfigurationManager algorithmConfigurationManager;
    
    // caseDatabasePanel components
    private final DBOpenerPanel dbOpenerPanel;
    
    //  algorithmPanel components
    private AlgorithmParametersDialog<?> optionsGUI;
    private JButton optionsButton;
    private JTextArea optionsTextArea;
    private JComboBox<Class<? extends LearningAlgorithm>> algorithmComboBox;
    private JRadioButton generativeAlgorithmButton;
    private JRadioButton discriminativeAlgorithmButton;
    private JComboBox<Variable> variableCombobox;
    // optionsPanel components
    private JRadioButton crossValidationRadioButton;
    private JRadioButton multipleSamplesRadioButton;
    private NumericSpinner<Integer> kFolderTextField;
    private NumericSpinner<Integer> numberSamplesTextField;
    private NumericSpinner<Integer> sampleSizeTextField;
    private JCheckBox reproducibleCheckBox;
    private NumericSpinner<Long> seedTextField;
    
    private MeasuresPanel measuresPanel;
    
    private final Frame owner;
    
    public CrossValidationDialog(Frame owner) {
        super(owner);
        this.owner = owner;
        this.setTitle("Cross validation");
        this.setLocationRelativeTo(owner);
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        algorithmConfigurationManager = new AlgorithmConfigurationManager((JFrame) this.owner);
        JPanel mainPanel = new JPanel();
        mainPanel.setBorder(new EmptyBorder(10, 10, 10, 10));
        // add components with a BoxLayout
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.PAGE_AXIS));
        this.dbOpenerPanel = new DBOpenerPanel(this);
        this.dbOpenerPanel.onOpen((databaseFile, database) -> {
            setEnableComponents();
            kFolderTextField.setMaximum(database.getNumCases());
            sampleSizeTextField.setMaximum(database.getNumCases());
            int sampleSize = (int) (0.25 * database.getNumCases());
            sampleSizeTextField.setValue(sampleSize);
            this.enableSpinnersForValidation();
        });
        mainPanel.add(getCaseDatabasePanel());
        mainPanel.add(getAlgorithmPanel());
        mainPanel.add(getOptionsPanel());
        mainPanel.add(getMeasuresPanel());
        this.add(mainPanel);
        setEnableComponents();
        this.pack();
    }
    
    /** Returns the panel that opens the case database. */
    private JPanel getCaseDatabasePanel() {
        return this.dbOpenerPanel;
    }
    
    /**
     * Builds the "Learning algorithm" panel: generative or discriminative type, the algorithm, its
     * options and, for a discriminative algorithm, the class variable.
     */
    private JPanel getAlgorithmPanel() {
        JPanel algorithmPanel = new JPanel();
        algorithmPanel.setBorder(BorderFactory.createTitledBorder("Learning algorithm"));
        
        // create components
        JLabel algorithmLabel = new JLabel("Learning algorithm");
        generativeAlgorithmButton = new JRadioButton();
        discriminativeAlgorithmButton = new JRadioButton();
        ButtonGroup algorithmTypeGroup = new ButtonGroup();
        generativeAlgorithmButton.setText("Generative");
        generativeAlgorithmButton.addActionListener(e -> algorithmButtonActionPerformed(e));
        discriminativeAlgorithmButton.setText("Discriminative");
        discriminativeAlgorithmButton.addActionListener(e -> algorithmButtonActionPerformed(e));
        // default options
        generativeAlgorithmButton.setSelected(true);
        generativeAlgorithmButton.setEnabled(false);
        discriminativeAlgorithmButton.setEnabled(false);
        
        algorithmTypeGroup.add(generativeAlgorithmButton);
        algorithmTypeGroup.add(discriminativeAlgorithmButton);
        
        // algorithm ComboBox
        algorithmComboBox = new JComboBox<>();
        algorithmComboBox.setRenderer(new JComboBoxFunctionRender<Class<? extends LearningAlgorithm>>
                                              (item-> LearningAlgorithmManager.info(item).name()));
        optionsButton = new JButton();
        optionsTextArea = new JTextArea();
        JScrollPane optionsTextScrollPane = new JScrollPane();
        algorithmComboBox.addActionListener(e -> algorithmComboBoxActionPerformed());
        algorithmComboBox.removeAllItems();
        LearningAlgorithmManager.INSTANCE.getGenerativeAlgorithmsThatLearnTheStructure().forEach(algorithmComboBox::addItem);
        
        
        variableCombobox = new JComboBox<Variable>();
        variableCombobox.setRenderer(new JComboBoxFunctionRender<>(Variable::getName));
        variableCombobox.setEnabled(false);
        
        JLabel classVariableLabel = new JLabel("Class variable:");
        classVariableLabel.setHorizontalTextPosition(SwingConstants.RIGHT);
        
        Class<? extends LearningAlgorithm> selectedAlgorithm = (Class<? extends LearningAlgorithm>) algorithmComboBox.getSelectedItem();
        optionsGUI = algorithmConfigurationManager.instanciateForAlgorithm(selectedAlgorithm);
        optionsButton.setText("Learning options");
        optionsButton.addActionListener(e -> optionsButtonActionPerformed());
        optionsTextArea.setText((optionsGUI != null) ? optionsGUI.getDescription() : "");
        
        optionsTextArea.setColumns(20);
        optionsTextArea.setRows(3);
        optionsTextArea.setEnabled(false);
        optionsTextScrollPane.setViewportView(optionsTextArea);
        
        GroupLayout layout = new GroupLayout(algorithmPanel);
        algorithmPanel.setLayout(layout);
        layout.setHorizontalGroup(layout.createParallelGroup()
                                        .addGroup(layout.createSequentialGroup()
                                                        .addContainerGap()
                                                        .addGroup(layout.createParallelGroup()
                                                                        .addComponent(discriminativeAlgorithmButton)
                                                                        .addComponent(generativeAlgorithmButton)
                                                                        .addComponent(algorithmLabel))
                                                        .addGap(20)
                                                        .addGroup(layout.createParallelGroup()
                                                                        .addGroup(layout.createSequentialGroup()
                                                                                        .addComponent(classVariableLabel)
                                                                                        .addGap(20)
                                                                                        .addComponent(variableCombobox))
                                                                        .addComponent(algorithmComboBox))
                                                        .addContainerGap())
                                        .addGroup(layout.createSequentialGroup()
                                                        .addContainerGap()
                                                        .addComponent(optionsTextScrollPane)
                                                        .addGap(20)
                                                        .addComponent(optionsButton)
                                                        .addContainerGap()));
        layout.setVerticalGroup(layout.createSequentialGroup()
                                      .addGroup(layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                                      .addComponent(discriminativeAlgorithmButton)
                                                      .addComponent(classVariableLabel)
                                                      .addComponent(variableCombobox))
                                      .addGap(5)
                                      .addComponent(generativeAlgorithmButton)
                                      .addGap(5)
                                      .addGroup(layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                                      .addComponent(algorithmLabel)
                                                      .addComponent(algorithmComboBox))
                                      .addGap(5)
                                      .addGroup(layout.createParallelGroup()
                                                      .addComponent(optionsTextScrollPane, GroupLayout.PREFERRED_SIZE,
                                                                    GroupLayout.DEFAULT_SIZE,
                                                                    GroupLayout.PREFERRED_SIZE)
                                                      .addComponent(optionsButton))
                                      .addContainerGap());
        return algorithmPanel;
    }
    
    /**
     * Builds the "Evaluation options" panel: the number of folds for cross-validation, the number and
     * size of the samples for multiple samples, and the seed of a reproducible split.
     */
    private JPanel getOptionsPanel() {
        JPanel optionsPanel = new JPanel();
        optionsPanel.setBorder(BorderFactory.createTitledBorder("Evaluation options"));
        // create components
        crossValidationRadioButton = new JRadioButton("Cross validation");
        crossValidationRadioButton.addActionListener(e -> this.enableSpinnersForValidation());
        multipleSamplesRadioButton = new JRadioButton("Multiple samples");
        multipleSamplesRadioButton.addActionListener(e -> this.enableSpinnersForValidation());
        ButtonGroup optionsButtons = new ButtonGroup();
        optionsButtons.add(crossValidationRadioButton);
        optionsButtons.add(multipleSamplesRadioButton);
        JLabel kFolderLabel = new JLabel("Folds");
        JLabel numberSamplesLabel = new JLabel("Number of samples");
        JLabel sampleSizeLabel = new JLabel("Sample size");
        JLabel seedLabel = new JLabel("Seed");
        kFolderTextField = new NumericSpinner<>(Integer.class);
        kFolderTextField.setMinimum(2);

        numberSamplesTextField = new NumericSpinner<>(Integer.class);
        numberSamplesTextField.setMinimum(1);
        numberSamplesTextField.setMaximum(100);
        numberSamplesTextField.setValue(10);

        sampleSizeTextField = new NumericSpinner<>(Integer.class);
        sampleSizeTextField.setMinimum(1);

        // A fixed seed makes the data split (and thus the whole evaluation) reproducible.
        reproducibleCheckBox = new JCheckBox("Reproducible");
        reproducibleCheckBox.setToolTipText(
                "Use a fixed random seed so the data split can be reproduced exactly");
        reproducibleCheckBox.addActionListener(e -> this.updateSeedFieldEnabled());
        seedTextField = new NumericSpinner<>(Long.class);

        // default properties
        crossValidationRadioButton.setSelected(true);
        kFolderTextField.setValue(10);
        reproducibleCheckBox.setSelected(true);
        seedTextField.setValue(0L);
        
        //layout panel
        GroupLayout layout = new GroupLayout(optionsPanel);
        optionsPanel.setLayout(layout);
        //automatic gaps
        layout.setHorizontalGroup(layout.createSequentialGroup()
                                        .addContainerGap()
                                        .addGroup(layout.createParallelGroup()
                                                        .addComponent(crossValidationRadioButton)
                                                        .addComponent(multipleSamplesRadioButton)
                                                        .addComponent(reproducibleCheckBox))
                                        .addGroup(layout.createParallelGroup()
                                                        .addComponent(kFolderLabel)
                                                        .addComponent(numberSamplesLabel)
                                                        .addComponent(sampleSizeLabel)
                                                        .addComponent(seedLabel))
                                        .addGap(20)
                                        .addGroup(layout.createParallelGroup()
                                                        .addComponent(kFolderTextField)
                                                        .addComponent(numberSamplesTextField)
                                                        .addComponent(sampleSizeTextField)
                                                        .addComponent(seedTextField))
                                        .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED,
                                                         GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                        .addContainerGap());
        layout.setVerticalGroup(layout.createSequentialGroup()
                                      .addComponent(crossValidationRadioButton)
                                      .addGap(5)
                                      .addGroup(layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                                      .addComponent(kFolderLabel)
                                                      .addComponent(kFolderTextField))
                                      .addGap(5)
                                      .addComponent(multipleSamplesRadioButton)
                                      .addGap(5)
                                      .addGroup(layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                                      .addComponent(numberSamplesLabel)
                                                      .addComponent(numberSamplesTextField))
                                      .addGap(5)
                                      .addGroup(layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                                      .addComponent(sampleSizeLabel)
                                                      .addComponent(sampleSizeTextField))
                                      .addGap(5)
                                      .addGroup(layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                                      .addComponent(reproducibleCheckBox)
                                                      .addComponent(seedLabel)
                                                      .addComponent(seedTextField))
                                      .addContainerGap());
        return optionsPanel;
    }
    
    /** Returns the measures panel, creating it the first time. */
    private MeasuresPanel getMeasuresPanel() {
        if (this.measuresPanel == null) {
            this.measuresPanel = new MeasuresPanel(false);
            this.measuresPanel.setEnabled(false);
            measuresPanel.allMeasureRelatedCheckboxes()
                          .forEach(metricCheckbox -> metricCheckbox.addChangeListener(e -> checkOkButton()));
        }
        return this.measuresPanel;
    }
    
    /**
     * Enables the controls only when a dataset is loaded, and then fills the measures panel, and the
     * class-variable list if the algorithm is discriminative, with its variables.
     */
    private void setEnableComponents() {
        // Gui components are disable. To be enable its necesary select the database.
        CaseDatabase database = this.dbOpenerPanel.getDatabase();
        boolean enabled = database != null;
        getOKButton().setEnabled(enabled);
        discriminativeAlgorithmButton.setEnabled(enabled);
        generativeAlgorithmButton.setEnabled(enabled);
        algorithmComboBox.setEnabled(enabled);
        optionsButton.setEnabled(enabled);
        crossValidationRadioButton.setEnabled(enabled);
        multipleSamplesRadioButton.setEnabled(enabled);
        kFolderTextField.setEnabled(enabled);
        numberSamplesTextField.setEnabled(enabled);
        sampleSizeTextField.setEnabled(enabled);
        reproducibleCheckBox.setEnabled(enabled);
        this.updateSeedFieldEnabled();
        this.measuresPanel.setEnabled(enabled);
        if (enabled) {
            List<Variable> variables = database.getVariables();
            if (!discriminativeAlgorithmButton.isSelected()) {
                variableCombobox.setSelectedItem(null);
                variableCombobox.setEnabled(false);
            } else {
                variableCombobox.removeAllItems();
                for (Variable variable : variables) {
                    variableCombobox.addItem(variable);
                }
                variableCombobox.setEnabled(true);
            }
            this.measuresPanel.changeVariables(variables.stream().map(Variable::getName).toList());
        }
        
    }
    
    /**
     * Fills the algorithm list with the discriminative or the generative algorithms, depending on the
     * radio button pressed, and enables the class-variable list only for discriminative ones.
     */
    private void algorithmButtonActionPerformed(ActionEvent e) {
        Object source = e.getSource();
        boolean discriminative = false;
        if (source == discriminativeAlgorithmButton) {
            discriminative = true;
        }
        variableCombobox.setEnabled(discriminative);
        algorithmComboBox.removeAllItems();
        
        Stream<Class<? extends LearningAlgorithm>> algorithms;
        if (discriminative) {
            algorithms = LearningAlgorithmManager.INSTANCE.getDiscriminativeAlgorithms()
                                        .sorted(new PriorityComparator<>(
                                                NaiveBayesAlgorithm.class,
                                                SelectiveNBAlgorithm.class,
                                                KDBAlgorithm.class,
                                                TreeAugmentedNBAlgorithm.class,
                                                ForestAugmentedNBAlgorithm.class,
                                                SuperParentNBAlgorithm.class
                                        ));
        } else {
            algorithms = LearningAlgorithmManager.INSTANCE.getGenerativeAlgorithmsThatLearnTheStructure();
        }
        algorithms.forEach(algorithmComboBox::addItem);
        
        if (!discriminative) {
            variableCombobox.setSelectedItem(null);
        } else {
            if (this.dbOpenerPanel.getDatabase() != null) {
                variableCombobox.removeAllItems();
                List<Variable> variables = this.dbOpenerPanel.getDatabase().getVariables();
                for (Variable variable : variables) {
                    variableCombobox.addItem(variable);
                }
            }
        }
        Class<? extends LearningAlgorithm> selectedAlgorithm = (Class<? extends LearningAlgorithm>) algorithmComboBox.getSelectedItem();
        optionsGUI = algorithmConfigurationManager.instanciateForAlgorithm(selectedAlgorithm);
        optionsButton.setEnabled(optionsGUI != null);
        optionsTextArea.setText((optionsGUI != null) ? optionsGUI.getDescription() : "");
    }
    
    private void enableSpinnersForValidation() {
        kFolderTextField.setEnabled(crossValidationRadioButton.isSelected());
        numberSamplesTextField.setEnabled(!crossValidationRadioButton.isSelected());
        sampleSizeTextField.setEnabled(!crossValidationRadioButton.isSelected());
    }

    /**
     * Enables the seed field only when the "Reproducible" checkbox is enabled (a database has been
     * loaded) and ticked.
     */
    private void updateSeedFieldEnabled() {
        seedTextField.setEnabled(reproducibleCheckBox.isEnabled() && reproducibleCheckBox.isSelected());
    }
    
    /** Creates the options dialog of the selected algorithm and shows its description. */
    private void algorithmComboBoxActionPerformed() {
        Class<? extends LearningAlgorithm> selectedAlgorithm = (Class<? extends LearningAlgorithm>) algorithmComboBox.getSelectedItem();
        if(selectedAlgorithm==null){
            return;
        }
        optionsGUI = algorithmConfigurationManager.instanciateForAlgorithm(selectedAlgorithm);
        //optionsButton.setEnabled(optionsGUI != null);
        optionsTextArea.setText((optionsGUI != null) ? optionsGUI.getDescription() : "");
    }
    
    /** Shows the options dialog of the selected algorithm and then the description of its options. */
    private void optionsButtonActionPerformed() {
        optionsGUI.setVisible(true);
        optionsTextArea.setText(optionsGUI.getDescription());
    }
    
    /** Returns whether at least one measure checkbox is ticked. */
    private boolean checkAnyMeasures() {
        return this.measuresPanel.allMeasureRelatedCheckboxes().anyMatch(JCheckBox::isSelected);
    }
    
    private void checkOkButton() {
        getOKButton().setEnabled(checkAnyMeasures() && this.dbOpenerPanel.getDatabase() != null);
    }
    
    /**
     * Checks the selections, then runs the evaluation in the background; when it finishes, hides this
     * dialog and shows the results. Always returns {@code false}, so the dialog stays open meanwhile.
     */
    @Override
    protected boolean doOkClickBeforeHide() {
        Class<? extends LearningAlgorithm> algorithmType = (Class<? extends LearningAlgorithm>) algorithmComboBox.getSelectedItem();
        String algorithmName = (String) LearningAlgorithmManager.info( algorithmType).name();
        ConfiguredLearningAlgorithm<?> algorithm = (optionsGUI != null)
                ? optionsGUI.configured()
                : ConfiguredLearningAlgorithm.withDefaults(LearningAlgorithmManager.info(algorithmType));
        String title = "Evaluation of the " + algorithmName + " algorithm. Options: " +
                optionsGUI.getDescription() + ".\n";
        double fraccion;
        CaseDatabase database = this.dbOpenerPanel.getDatabase();
        // Guard the combo-box selections before doing any work; returning false keeps the dialog open.
        if (discriminativeAlgorithmButton.isSelected() && variableCombobox.getSelectedItem() == null) {
            JOptionPane.showMessageDialog(this,
                    "Select a class variable for the discriminative algorithm.",
                    "Invalid selection", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        String measuresError = this.getMeasuresPanel().validateSelection(database);
        if (measuresError != null) {
            JOptionPane.showMessageDialog(this, measuresError,
                    "Invalid selection", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        if (crossValidationRadioButton.isSelected()) {
            title = title + "Cross validation with k=" + kFolderTextField.getValue() + " folders.\n";
            fraccion = (Double.valueOf(kFolderTextField.getCurrentValue()) - 1.0) / Double.valueOf(kFolderTextField.getCurrentValue());
        } else {
            title = title + "Multiples samples: " + numberSamplesTextField.getCurrentValue() +
                    " samples of " + sampleSizeTextField.getCurrentValue() + " cases each.\n";
            fraccion = ((double) database.getNumCases() - Double.valueOf(sampleSizeTextField.getCurrentValue())) /
                    database.getNumCases();
        }
        int numCasesRed = (int) (database.getNumCases() * fraccion);
        title = title + "In each iteration, the network is learned with " + numCasesRed +
                " cases.";
        boolean reproducible = reproducibleCheckBox.isSelected();
        long seed = seedTextField.getCurrentValue();
        if (reproducible) {
            title = title + "\nRandom seed: " + seed + ".";
        }
        MeasuresSet measuresSet = this.getMeasuresPanel().measuresSet(title, Coherence.WEAK, database);
        CrossValidationController.SplitMode splitMode = crossValidationRadioButton.isSelected()
                ? CrossValidationController.SplitMode.CROSS_VALIDATION
                : CrossValidationController.SplitMode.MULTIPLE_SAMPLES;
        String classVariableName = discriminativeAlgorithmButton.isSelected()
                ? ((Variable) variableCombobox.getSelectedItem()).getName() : null;
        CrossValidationController.Request request = new CrossValidationController.Request(
                database, algorithm, splitMode,
                kFolderTextField.getCurrentValue(), numberSamplesTextField.getCurrentValue(),
                sampleSizeTextField.getCurrentValue(), reproducible, seed, measuresSet, classVariableName);
        // Run off the event-dispatch thread so the interface stays responsive (progress bar + cancel).
        BackgroundEvaluation.run(owner, "Cross validation",
                progress -> CrossValidationController.run(request, progress::report),
                measures -> {
                    this.setVisible(false);
                    new ResultsDialog(owner, measures).setVisible(true);
                });
        return false;
    }
    
}
