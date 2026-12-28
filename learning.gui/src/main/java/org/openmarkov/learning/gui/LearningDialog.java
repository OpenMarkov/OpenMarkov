/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.gui;

import org.apache.commons.io.FilenameUtils;
import org.openmarkov.core.exception.CannotNormalizePotentialException;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.EmptyDatabaseException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.ParsingSourceException;
import org.openmarkov.core.exception.ProbNetParserException;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.inference.InferenceProgress;
import org.openmarkov.core.io.database.CaseDatabaseReader;
import org.openmarkov.core.io.database.plugin.CaseDatabaseManager;
import org.openmarkov.core.io.exception.NoReaderForExtension;
import org.openmarkov.core.io.format.annotation.NoReaderForFileException;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.gui.action.AutoArrangeEdit;
import org.openmarkov.gui.dialog.common.DialogBase;
import org.openmarkov.gui.dialog.common.LongTask;
import org.openmarkov.gui.dialog.io.CaseDatabaseLoading;
import org.openmarkov.gui.dialog.io.DBReaderOMFileChooser;
import org.openmarkov.gui.dialog.io.DBWriterOMFileChooser;
import org.openmarkov.gui.dialog.io.NetsIO;
import org.openmarkov.gui.dialog.io.NetworkOMFileChooser;
import org.openmarkov.gui.exception.CorruptNetworkFile;
import org.openmarkov.gui.exception.NotEnoughMemoryException;
import org.openmarkov.gui.layout.bayesian.StressLayout;
import org.openmarkov.gui.loader.element.OpenMarkovLogoIcon;
import org.openmarkov.gui.toolplugin.ToolContext;
import org.openmarkov.gui.window.OMTabbedPane;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;
import org.openmarkov.java.function.PriorityComparator;
import org.openmarkov.java.swing.ComponentUtilities;
import org.openmarkov.learning.algorithm.naivebayes.NaiveBayesAlgorithm;
import org.openmarkov.learning.algorithm.nbderived.fanb.ForestAugmentedNBAlgorithm;
import org.openmarkov.learning.algorithm.nbderived.kdb.KDBAlgorithm;
import org.openmarkov.learning.algorithm.nbderived.snb.SelectiveNBAlgorithm;
import org.openmarkov.learning.algorithm.nbderived.spnb.SuperParentNBAlgorithm;
import org.openmarkov.learning.algorithm.nbderived.treeaugmentednb.TreeAugmentedNBAlgorithm;
import org.openmarkov.learning.core.LearningManager;
import org.openmarkov.learning.core.algorithm.ConfiguredLearningAlgorithm;
import org.openmarkov.learning.core.algorithm.LearningAlgorithm;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmManager;
import org.openmarkov.learning.core.exception.CasesWithZeroProbabilityException;
import org.openmarkov.learning.core.exception.EmptyModelNetException;
import org.openmarkov.learning.core.exception.NodesWithoutProbabilityException;
import org.openmarkov.learning.core.exception.StatesNotInModelNetException;
import org.openmarkov.learning.core.exception.UnobservedVariablesException;
import org.openmarkov.learning.core.exception.ValuesOutsideTheIntervalsException;
import org.openmarkov.learning.core.preprocess.Discretization;
import org.openmarkov.learning.core.preprocess.MissingValues;
import org.openmarkov.learning.core.util.LearningEditProposal;
import org.openmarkov.learning.core.util.ModelNetUse;
import org.openmarkov.learning.exception.FormatNotSupportedException;
import org.openmarkov.learning.exception.LearningException;
import org.openmarkov.learning.gui.interactive.InteractiveLearningDialog;

import javax.swing.ButtonGroup;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.ScrollPaneConstants;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.event.ChangeEvent;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Dialog for learning a network from a database of cases. In the "General" tab the user opens the database,
 * chooses the algorithm (and, for a discriminative one, the class variable), its options, and interactive or
 * automatic learning; in the "Model network" tab, the user can choose a model network and how to use it.
 * The Learn button opens the learned network in OpenMarkov and, for interactive learning, an
 * {@link InteractiveLearningDialog}.
 *
 * @author joliva
 * @author Manuel Arias
 * @author fjdiez
 * @author ibermejo
 * @version 1.1
 */
public class LearningDialog extends DialogBase {

    private String databasePath = null;
    private String databaseName = null;
    private CaseDatabase database;
    private boolean[] isNumeric;
    private ProbNet modelNet;
    private AlgorithmParametersDialog<?> optionsGUI;
    private Class<? extends LearningAlgorithm> selectedAlgorithm;
    private String selectedClassVariable;

    /**
     * Directories last used by the database / model-net file choosers. Static so
     * that they persist across {@code LearningDialog} instances within a single
     * program run (no on-disk persistence).
     */
    private static File lastDatabaseDirectory;
    private static File lastModelNetDirectory;

    private final StringDatabase stringDatabase = StringDatabase.getUniqueInstance();
    private final JRadioButton allVariablesRadioButton;
    private final JFileChooser databaseFileChooser;
    private final JComboBox<String> discretizeComboBox;
    private final JPanel discretizePanel;
    private final JButton learnButton;
    private final JComboBox<String> missingValuesComboBox;
    private final JPanel missingValuesPanel;
    private final NetworkOMFileChooser modelNetFileChooser;
    private final JRadioButton modelNetVariablesRadioButton;
    private final JPanel numIntervalsPanel;
    private final JSpinner numIntervalsSpinner;
    private final JCheckBox selectDeselectCheckBox;
    private final JRadioButton selectedVariablesRadioButton;
    private final JPanel varSelectionPanel;
    private final JCheckBox numIntervalsCheckBox;

    private final List<JCheckBox> varSelectionCheckBoxes = new ArrayList<>();
    private final List<JComboBox<String>> missingValuesComboBoxes = new ArrayList<>();
    private final List<JComboBox<String>> discretizeComboBoxes = new ArrayList<>();
    private final List<JSpinner> numIntervalsSpinners = new ArrayList<>();


    private final JFrame parent;
    /** The main window and the network that was in front when the dialog was last asked for. */
    private ToolContext context;
    private final AlgorithmConfigurationManager algorithmConfigurationManager;
    private final CaseDatabaseManager caseDbManager;
    
    private final OMTabbedPane generalTabbedPane;
    private final GeneralTabPanel generalTabPanel;
    private final ModelNetTabPanel modelNetTabPanel;

    /**
     * Creates the learning dialog, modal over the main window. Using the network open in OpenMarkov as model
     * network is possible only if the context has a network.
     */
    public LearningDialog(ToolContext context) {
        super(context.window());
        setModal(true);
        this.context = context;
        this.parent = context.window();
        this.algorithmConfigurationManager = new AlgorithmConfigurationManager(parent);
        this.caseDbManager = new CaseDatabaseManager();
        
        this.databaseFileChooser = new DBReaderOMFileChooser(true); // COMMON_DB_READER_CHOOSER;
        this.modelNetFileChooser = new NetworkOMFileChooser(); // COMMON_NETWORK_FILE_CHOOSER;
        if (lastDatabaseDirectory != null) {
            this.databaseFileChooser.setCurrentDirectory(lastDatabaseDirectory);
        }
        if (lastModelNetDirectory != null) {
            this.modelNetFileChooser.setCurrentDirectory(lastModelNetDirectory);
        }
        this.generalTabbedPane = new OMTabbedPane();

        // --- Build GeneralTabPanel ---
        this.generalTabPanel = new GeneralTabPanel(this.stringDatabase);

        // Wire listeners for generalTabPanel
        this.generalTabPanel.loadCaseFileButton.addActionListener(this::loadCaseFileButtonActionPerformed);
        
        this.generalTabPanel.generativeAlgorithmType.addActionListener(evt -> setAlgorithmDefaults());
        this.generalTabPanel.discriminativeAlgorithmType.addActionListener(evt -> setAlgorithmDefaults());

        setAlgorithmDefaults();
        this.generalTabPanel.algorithmComboBox.addActionListener(this::algorithmComboBoxActionPerformed);
        
        this.selectedAlgorithm = (Class<? extends LearningAlgorithm>) this.generalTabPanel.algorithmComboBox.getSelectedItem();
        this.optionsGUI = this.algorithmConfigurationManager.instanciateForAlgorithm(this.selectedAlgorithm);
        this.generalTabPanel.optionsButton.setEnabled(this.optionsGUI != null);
        this.generalTabPanel.optionsTextArea.setText((this.optionsGUI != null) ? this.optionsGUI.getDescription() : "");
        
        this.generalTabPanel.optionsButton.addActionListener(this::optionsButtonActionPerformed);
        
        this.generalTabbedPane.addTab(this.stringDatabase.getString("Learning.General"), this.generalTabPanel);

        // --- Build ModelNetTabPanel ---
        this.modelNetTabPanel = new ModelNetTabPanel(this.stringDatabase);

        // Wire listeners for modelNetTabPanel
        this.modelNetTabPanel.noModelNetRadioButton.addActionListener(this::noModelNetRadioButtonActionPerformed);
        this.modelNetTabPanel.fromFileRadioButton.addActionListener(this::fromFileRadioButtonActionPerformed);
        this.modelNetTabPanel.fromOpenMarkovRadioButton.addActionListener(this::fromOpenMarkovRadioButtonActionPerformed);
        this.modelNetTabPanel.loadModelNetButton.addActionListener(evt -> {
            try {
                loadModelNetButtonActionPerformed(evt);
            } catch (ProbNetParserException | IOException | NoReaderForFileException |
                     CorruptNetworkFile e) {
                throw new UnrecoverableException(e);
            }
        });
        this.modelNetTabPanel.startFromModelNetCheckBox.addActionListener(this::startFromModelNetCheckBoxActionPerformed);

        // Button groups for model net radio buttons
        ButtonGroup modelNetButtonGroup = new ButtonGroup();
        modelNetButtonGroup.add(this.modelNetTabPanel.fromFileRadioButton);
        modelNetButtonGroup.add(this.modelNetTabPanel.fromOpenMarkovRadioButton);
        modelNetButtonGroup.add(this.modelNetTabPanel.noModelNetRadioButton);
        
        this.generalTabbedPane.addTab(this.stringDatabase.getString("Learning.ModelNet"), this.modelNetTabPanel);

        // --- Variables panel ---
        JPanel variablesPanel = new JPanel();
        JScrollPane jScrollPane4 = new JScrollPane();
        JPanel showVariablesPanel = new JPanel();
        this.missingValuesPanel = new JPanel();
        this.discretizePanel = new JPanel();
        this.numIntervalsPanel = new JPanel();
        this.varSelectionPanel = new JPanel();
        this.missingValuesComboBox = new JComboBox<>();
        JLabel jLabel6 = new JLabel();
        JLabel jLabel8 = new JLabel();
        this.discretizeComboBox = new JComboBox<>();
        JLabel jLabel3 = new JLabel();
        JLabel jLabel4 = new JLabel();
        JLabel jLabel5 = new JLabel();
        JLabel jLabel9 = new JLabel();
        this.numIntervalsSpinner = new JSpinner(new SpinnerNumberModel(2, 2, 20, 1));
        JLabel jLabel10 = new JLabel();
        this.numIntervalsCheckBox = new JCheckBox();
        this.allVariablesRadioButton = new JRadioButton();
        this.selectedVariablesRadioButton = new JRadioButton();
        this.modelNetVariablesRadioButton = new JRadioButton();
        this.selectDeselectCheckBox = new JCheckBox();

        setTitle(this.stringDatabase.getString("Learning.Title"));

        jScrollPane4.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);

        showVariablesPanel.setLayout(new GridBagLayout());

        org.jdesktop.layout.GroupLayout missingValuesPanelLayout = new org.jdesktop.layout.GroupLayout(
                this.missingValuesPanel);
        this.missingValuesPanel.setLayout(missingValuesPanelLayout);
        missingValuesPanelLayout.setHorizontalGroup(
                missingValuesPanelLayout.createParallelGroup(org.jdesktop.layout.GroupLayout.LEADING)
                                        .add(0, 200, Short.MAX_VALUE));
        missingValuesPanelLayout.setVerticalGroup(
                missingValuesPanelLayout.createParallelGroup(org.jdesktop.layout.GroupLayout.LEADING)
                                        .add(0, 232, Short.MAX_VALUE));

        GridBagConstraints gridBagConstraints = new GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = GridBagConstraints.BOTH;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new Insets(4, 0, 4, 8);
        showVariablesPanel.add(this.missingValuesPanel, gridBagConstraints);
        
        org.jdesktop.layout.GroupLayout discretizePanelLayout = new org.jdesktop.layout.GroupLayout(this.discretizePanel);
        this.discretizePanel.setLayout(discretizePanelLayout);
        discretizePanelLayout.setHorizontalGroup(
                discretizePanelLayout.createParallelGroup(org.jdesktop.layout.GroupLayout.LEADING)
                                     .add(0, 150, Short.MAX_VALUE));
        discretizePanelLayout.setVerticalGroup(
                discretizePanelLayout.createParallelGroup(org.jdesktop.layout.GroupLayout.LEADING)
                                     .add(0, 232, Short.MAX_VALUE));

        gridBagConstraints = new GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = GridBagConstraints.BOTH;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new Insets(4, 0, 4, 8);
        showVariablesPanel.add(this.discretizePanel, gridBagConstraints);

        org.jdesktop.layout.GroupLayout numIntervalsPanelLayout = new org.jdesktop.layout.GroupLayout(
                this.numIntervalsPanel);
        this.numIntervalsPanel.setLayout(numIntervalsPanelLayout);
        numIntervalsPanelLayout.setHorizontalGroup(
                numIntervalsPanelLayout.createParallelGroup(org.jdesktop.layout.GroupLayout.LEADING)
                                       .add(0, 50, Short.MAX_VALUE));
        numIntervalsPanelLayout.setVerticalGroup(
                numIntervalsPanelLayout.createParallelGroup(org.jdesktop.layout.GroupLayout.LEADING)
                                       .add(0, 232, Short.MAX_VALUE));

        gridBagConstraints = new GridBagConstraints();
        gridBagConstraints.gridx = 3;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = GridBagConstraints.BOTH;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new Insets(4, 0, 4, 0);
        showVariablesPanel.add(this.numIntervalsPanel, gridBagConstraints);

        org.jdesktop.layout.GroupLayout varSelectionPanelLayout = new org.jdesktop.layout.GroupLayout(
                this.varSelectionPanel);
        this.varSelectionPanel.setLayout(varSelectionPanelLayout);
        varSelectionPanelLayout.setHorizontalGroup(
                varSelectionPanelLayout.createParallelGroup(org.jdesktop.layout.GroupLayout.LEADING)
                                       .add(0, 150, Short.MAX_VALUE));
        varSelectionPanelLayout.setVerticalGroup(
                varSelectionPanelLayout.createParallelGroup(org.jdesktop.layout.GroupLayout.LEADING)
                                       .add(0, 232, Short.MAX_VALUE));

        gridBagConstraints = new GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = GridBagConstraints.BOTH;
        gridBagConstraints.insets = new Insets(4, 0, 4, 8);
        showVariablesPanel.add(this.varSelectionPanel, gridBagConstraints);

        jScrollPane4.setViewportView(showVariablesPanel);

        //ausentValuesComboBox.setModel(new javax.swing.DefaultComboBoxModel(AbsentValues.getOptions()));
        this.missingValuesComboBox.addItem(this.stringDatabase.getString("Learning.DefaultOption"));
        this.missingValuesComboBox.addItem(this.stringDatabase.getString("Learning.MissingValues.KeepMissing"));
        this.missingValuesComboBox.addItem(this.stringDatabase.getString("Learning.MissingValues.Eliminate"));
        //ausentValuesComboBox.insertItemAt(AbsentValues.defaultOption, 0);
        this.missingValuesComboBox.setSelectedItem(0);
        this.missingValuesComboBox.setPreferredSize(new Dimension(27, 20));
        this.missingValuesComboBox.addActionListener(this::missingValuesComboBoxActionPerformed);
        
        jLabel6.setText(this.stringDatabase.getString("Learning.TreatAbsentValues"));
        
        jLabel8.setText(this.stringDatabase.getString("Learning.Discretize"));

        //discretizeComboBox.setModel(new javax.swing.DefaultComboBoxModel(Discretization.getOptions()));
        this.discretizeComboBox.addItem(this.stringDatabase.getString("Learning.DefaultOption"));
        this.discretizeComboBox.addItem(this.stringDatabase.getString("Learning.Discretize.NoDiscretize"));
        this.discretizeComboBox.addItem(this.stringDatabase.getString("Learning.Discretize.SameFreq"));
        this.discretizeComboBox.addItem(this.stringDatabase.getString("Learning.Discretize.SameWidth"));
        this.discretizeComboBox.setPreferredSize(new Dimension(27, 20));
        this.discretizeComboBox.setSelectedItem(0);
        this.discretizeComboBox.addActionListener(this::discretizeComboBoxActionPerformed);
        
        jLabel3.setText(this.stringDatabase.getString("Learning.Preprocessing"));
        
        jLabel4.setText(this.stringDatabase.getString("Learning.AbsentValues"));
        jLabel4.setHorizontalAlignment(SwingConstants.CENTER);
        
        jLabel5.setText(this.stringDatabase.getString("Learning.Discretization"));
        jLabel5.setHorizontalAlignment(SwingConstants.CENTER);
        
        jLabel9.setText(this.stringDatabase.getString("Learning.IntervalCount"));
        jLabel9.setHorizontalAlignment(SwingConstants.CENTER);
        
        this.numIntervalsSpinner.setEnabled(false);
        this.numIntervalsSpinner.addChangeListener(this::numIntervalsSpinnerStateChanged);
        
        jLabel10.setText(this.stringDatabase.getString("Learning.Intervals"));
        
        this.numIntervalsCheckBox.setText(this.stringDatabase.getString("Learning.SameIntervalNumber"));
        this.numIntervalsCheckBox.setContentAreaFilled(false);
        this.numIntervalsCheckBox.setMargin(new Insets(2, 2, 2, 0));
        this.numIntervalsCheckBox.addActionListener(this::numIntervalsCheckBoxActionPerformed);
        
        this.allVariablesRadioButton.setSelected(true);
        this.allVariablesRadioButton.setText(this.stringDatabase.getString("Learning.UseAllVariables"));
        this.allVariablesRadioButton.setEnabled(false);
        this.allVariablesRadioButton.setPreferredSize(new Dimension(93, 20));
        this.allVariablesRadioButton.addActionListener(this::allVariablesRadioButtonActionPerformed);
        
        this.selectedVariablesRadioButton.setText(this.stringDatabase.getString("Learning.UseSelectedVariables"));
        this.selectedVariablesRadioButton.setEnabled(false);
        this.selectedVariablesRadioButton.setPreferredSize(new Dimension(93, 20));
        this.selectedVariablesRadioButton.addActionListener(this::selectedVariablesRadioButtonActionPerformed);
        
        this.modelNetVariablesRadioButton.setText(this.stringDatabase.getString("Learning.UseModelNetVariables"));
        this.modelNetVariablesRadioButton.setEnabled(false);
        this.modelNetVariablesRadioButton.addActionListener(this::modelNetVariablesRadioButtonActionPerformed);
        
        this.selectDeselectCheckBox.setText(this.stringDatabase.getString("Learning.SelectAllVariables"));
        this.selectDeselectCheckBox.setEnabled(false);
        this.selectDeselectCheckBox.addActionListener(this::selectDeselectCheckBoxActionPerformed);

        org.jdesktop.layout.GroupLayout variablesPanelLayout = new org.jdesktop.layout.GroupLayout(variablesPanel);
        variablesPanel.setLayout(variablesPanelLayout);
        variablesPanelLayout.setHorizontalGroup(
                variablesPanelLayout.createParallelGroup(org.jdesktop.layout.GroupLayout.LEADING)
                                    .add(variablesPanelLayout.createSequentialGroup()
                                                             .add(variablesPanelLayout.createParallelGroup(org.jdesktop.layout.GroupLayout.LEADING)
                                                                                      .add(variablesPanelLayout.createSequentialGroup()
                                                                                                               .addContainerGap()
                                                                                                               .add(variablesPanelLayout
                                                                                                                            .createParallelGroup(org.jdesktop.layout.GroupLayout.LEADING)
                                                                                                                            .add(this.allVariablesRadioButton,
                                                                                                                                 org.jdesktop.layout.GroupLayout.PREFERRED_SIZE, 140,
                                                                                                                                 org.jdesktop.layout.GroupLayout.PREFERRED_SIZE)
                                                                                                                            .add(variablesPanelLayout.createSequentialGroup()
                                                                                                                                                     .add(this.selectedVariablesRadioButton,
                                                                                                                                                          org.jdesktop.layout.GroupLayout.PREFERRED_SIZE,
                                                                                                                                                          192,
                                                                                                                                                          org.jdesktop.layout.GroupLayout.PREFERRED_SIZE)
                                                                                                                                                     .add(28, 28, 28)
                                                                                                                                                     .add(this.selectDeselectCheckBox,
                                                                                                                                                          org.jdesktop.layout.GroupLayout.PREFERRED_SIZE,
                                                                                                                                                          251,
                                                                                                                                                          org.jdesktop.layout.GroupLayout.PREFERRED_SIZE))
                                                                                                                            .add(variablesPanelLayout.createParallelGroup(
                                                                                                                                                             org.jdesktop.layout.GroupLayout.LEADING)
                                                                                                                                                     .add(variablesPanelLayout.createSequentialGroup()
                                                                                                                                                                              .add(variablesPanelLayout.createParallelGroup(
                                                                                                                                                                                                               org.jdesktop.layout.GroupLayout.LEADING)
                                                                                                                                                                                                       .add(jLabel8)
                                                                                                                                                                                                       .add(jLabel6))
                                                                                                                                                                              .add(20, 20, 20)
                                                                                                                                                                              .add(variablesPanelLayout
                                                                                                                                                                                           .createParallelGroup(
                                                                                                                                                                                                   org.jdesktop.layout.GroupLayout.LEADING)
                                                                                                                                                                                           .add(this.discretizeComboBox,
                                                                                                                                                                                                org.jdesktop.layout.GroupLayout.PREFERRED_SIZE,
                                                                                                                                                                                                278,
                                                                                                                                                                                                org.jdesktop.layout.GroupLayout.PREFERRED_SIZE)
                                                                                                                                                                                           .add(this.missingValuesComboBox,
                                                                                                                                                                                                org.jdesktop.layout.GroupLayout.PREFERRED_SIZE,
                                                                                                                                                                                                278,
                                                                                                                                                                                                org.jdesktop.layout.GroupLayout.PREFERRED_SIZE))
                                                                                                                                                                              .add(50, 50, 50)
                                                                                                                                                                              .add(variablesPanelLayout
                                                                                                                                                                                           .createParallelGroup(
                                                                                                                                                                                                   org.jdesktop.layout.GroupLayout.LEADING,
                                                                                                                                                                                                   false)
                                                                                                                                                                                           .add(this.numIntervalsCheckBox)
                                                                                                                                                                                           .add(variablesPanelLayout
                                                                                                                                                                                                        .createSequentialGroup()
                                                                                                                                                                                                        .add(5, 5, 5)
                                                                                                                                                                                                        .add(jLabel10)
                                                                                                                                                                                                        .add(10, 10, 10)
                                                                                                                                                                                                        .add(this.numIntervalsSpinner,
                                                                                                                                                                                                             org.jdesktop.layout.GroupLayout.PREFERRED_SIZE,
                                                                                                                                                                                                             48,
                                                                                                                                                                                                             org.jdesktop.layout.GroupLayout.PREFERRED_SIZE)))))
                                                                                                                            .add(variablesPanelLayout.createSequentialGroup()
                                                                                                                                                     .add(21, 21, 21)
                                                                                                                                                     .add(jLabel3,
                                                                                                                                                          org.jdesktop.layout.GroupLayout.PREFERRED_SIZE,
                                                                                                                                                          102,
                                                                                                                                                          org.jdesktop.layout.GroupLayout.PREFERRED_SIZE)
                                                                                                                                                     .add(120, 120, 120)
                                                                                                                                                     .add(jLabel4,
                                                                                                                                                          org.jdesktop.layout.GroupLayout.PREFERRED_SIZE,
                                                                                                                                                          90,
                                                                                                                                                          org.jdesktop.layout.GroupLayout.PREFERRED_SIZE)
                                                                                                                                                     .add(120, 120, 120)
                                                                                                                                                     .add(jLabel5,
                                                                                                                                                          org.jdesktop.layout.GroupLayout.PREFERRED_SIZE,
                                                                                                                                                          99,
                                                                                                                                                          org.jdesktop.layout.GroupLayout.PREFERRED_SIZE)
                                                                                                                                                     .add(30, 30, 30)
                                                                                                                                                     .add(jLabel9,
                                                                                                                                                          org.jdesktop.layout.GroupLayout.PREFERRED_SIZE,
                                                                                                                                                          121,
                                                                                                                                                          org.jdesktop.layout.GroupLayout.PREFERRED_SIZE)
                                                                                                                                                     .add(21, 21, 21))
                                                                                                                            .add(22, 22, 22)))
                                                                                      .add(org.jdesktop.layout.GroupLayout.TRAILING,
                                                                                           variablesPanelLayout.createSequentialGroup()
                                                                                                               .add(10, 10, 10)
                                                                                                               .add(this.modelNetVariablesRadioButton,
                                                                                                                    org.jdesktop.layout.GroupLayout.DEFAULT_SIZE,
                                                                                                                    org.jdesktop.layout.GroupLayout.DEFAULT_SIZE,
                                                                                                                    Short.MAX_VALUE))
                                                                                      .add(variablesPanelLayout.createSequentialGroup()
                                                                                                               .add(jScrollPane4, org.jdesktop.layout.GroupLayout.PREFERRED_SIZE, 700,
                                                                                                                    org.jdesktop.layout.GroupLayout.PREFERRED_SIZE)
                                                                                                               .add(0, 0, Short.MAX_VALUE)))
                                                             .addContainerGap()));
        variablesPanelLayout.setVerticalGroup(
                variablesPanelLayout.createParallelGroup(org.jdesktop.layout.GroupLayout.LEADING)
                                    .add(org.jdesktop.layout.GroupLayout.TRAILING, variablesPanelLayout.createSequentialGroup()
                                                                                                       .addContainerGap(org.jdesktop.layout.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                                                                                       .add(variablesPanelLayout.createParallelGroup(org.jdesktop.layout.GroupLayout.LEADING)
                                                                                                                                .add(org.jdesktop.layout.GroupLayout.TRAILING,
                                                                                                                                     variablesPanelLayout.createSequentialGroup()
                                                                                                                                                         .add(variablesPanelLayout
                                                                                                                                                                      .createParallelGroup(org.jdesktop.layout.GroupLayout.BASELINE)
                                                                                                                                                                      .add(this.discretizeComboBox,
                                                                                                                                                                           org.jdesktop.layout.GroupLayout.PREFERRED_SIZE,
                                                                                                                                                                           org.jdesktop.layout.GroupLayout.DEFAULT_SIZE,
                                                                                                                                                                           org.jdesktop.layout.GroupLayout.PREFERRED_SIZE)
                                                                                                                                                                      .add(jLabel8))
                                                                                                                                                         .add(4, 4, 4)
                                                                                                                                                         .add(variablesPanelLayout
                                                                                                                                                                      .createParallelGroup(org.jdesktop.layout.GroupLayout.BASELINE)
                                                                                                                                                                      .add(jLabel6)
                                                                                                                                                                      .add(this.missingValuesComboBox,
                                                                                                                                                                           org.jdesktop.layout.GroupLayout.PREFERRED_SIZE,
                                                                                                                                                                           org.jdesktop.layout.GroupLayout.DEFAULT_SIZE,
                                                                                                                                                                           org.jdesktop.layout.GroupLayout.PREFERRED_SIZE)
                                                                                                                                                                      .add(this.numIntervalsSpinner,
                                                                                                                                                                           org.jdesktop.layout.GroupLayout.PREFERRED_SIZE,
                                                                                                                                                                           org.jdesktop.layout.GroupLayout.DEFAULT_SIZE,
                                                                                                                                                                           org.jdesktop.layout.GroupLayout.PREFERRED_SIZE)))
                                                                                                                                .add(org.jdesktop.layout.GroupLayout.TRAILING,
                                                                                                                                     variablesPanelLayout.createSequentialGroup()
                                                                                                                                                         .add(this.numIntervalsCheckBox)
                                                                                                                                                         .addPreferredGap(org.jdesktop.layout.LayoutStyle.RELATED)
                                                                                                                                                         .add(jLabel10)))
                                                                                                       .addPreferredGap(org.jdesktop.layout.LayoutStyle.RELATED)
                                                                                                       .add(this.allVariablesRadioButton, org.jdesktop.layout.GroupLayout.PREFERRED_SIZE,
                                                                                                            org.jdesktop.layout.GroupLayout.DEFAULT_SIZE,
                                                                                                            org.jdesktop.layout.GroupLayout.PREFERRED_SIZE)
                                                                                                       .addPreferredGap(org.jdesktop.layout.LayoutStyle.UNRELATED)
                                                                                                       .add(this.modelNetVariablesRadioButton)
                                                                                                       .addPreferredGap(org.jdesktop.layout.LayoutStyle.RELATED)
                                                                                                       .add(variablesPanelLayout.createParallelGroup(org.jdesktop.layout.GroupLayout.BASELINE)
                                                                                                                                .add(this.selectedVariablesRadioButton,
                                                                                                                                     org.jdesktop.layout.GroupLayout.PREFERRED_SIZE,
                                                                                                                                     org.jdesktop.layout.GroupLayout.DEFAULT_SIZE,
                                                                                                                                     org.jdesktop.layout.GroupLayout.PREFERRED_SIZE)
                                                                                                                                .add(this.selectDeselectCheckBox))
                                                                                                       .addPreferredGap(org.jdesktop.layout.LayoutStyle.RELATED)
                                                                                                       .add(variablesPanelLayout.createParallelGroup(org.jdesktop.layout.GroupLayout.BASELINE)
                                                                                                                                .add(jLabel4)
                                                                                                                                .add(jLabel3)
                                                                                                                                .add(jLabel9)
                                                                                                                                .add(jLabel5))
                                                                                                       .add(5, 5, 5)
                                                                                                       .add(jScrollPane4, org.jdesktop.layout.GroupLayout.PREFERRED_SIZE, 180,
                                                                                                            org.jdesktop.layout.GroupLayout.PREFERRED_SIZE)
                                                                                                       .add(52, 52, 52)));

        //generalTabbedPane.addTab("   " + stringDatabase.getString("Learning.Preprocessing") + "   ", variablesPanel);

        // --- Button panel ---
        this.learnButton = new JButton();
        JButton cancelButton = new JButton();
        JButton resetButton = new JButton();
        JPanel jPanel5 = new JPanel();
        
        this.learnButton.setText(this.stringDatabase.getString("Learning.LearnNet"));
        this.learnButton.setMnemonic(KeyEvent.VK_L);
        this.learnButton.setEnabled(false);
        this.learnButton.addActionListener(evt -> {
            try {
                learnButtonActionPerformed(evt);
            } catch (LearningException.NoDatabasePresent | LearningException.NoChosenVariables |
                     IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther | NonProjectablePotentialException |
                     NotEvaluableNetworkException.NotApplicableNetwork | ConstraintViolatedException e) {
                throw new UnrecoverableException(e);
            }
        });
        
        cancelButton.setText(this.stringDatabase.getString("Learning.Cancel"));
        cancelButton.setMnemonic(KeyEvent.VK_C);
        cancelButton.addActionListener(this::cancelButtonActionPerformed);
        setDefaultButton(this.learnButton);
        setCancelButton(cancelButton);
        
        resetButton.setText(this.stringDatabase.getString("Learning.InitialValues"));
        resetButton.setMnemonic(KeyEvent.VK_R);
        resetButton.addActionListener(this::resetButtonActionPerformed);

        org.jdesktop.layout.GroupLayout jPanel5Layout = new org.jdesktop.layout.GroupLayout(jPanel5);
        jPanel5.setLayout(jPanel5Layout);
        jPanel5Layout.setHorizontalGroup(jPanel5Layout.createParallelGroup(org.jdesktop.layout.GroupLayout.LEADING)
                                                      .add(jPanel5Layout.createSequentialGroup()
                                                                        .addContainerGap()
                                                                        .add(this.learnButton)
                                                                        .add(14, 14, 14)
                                                                        .add(resetButton)
                                                                        .addPreferredGap(org.jdesktop.layout.LayoutStyle.RELATED, 12, Short.MAX_VALUE)
                                                                        .add(cancelButton)
                                                                        .addContainerGap()));
        jPanel5Layout.setVerticalGroup(jPanel5Layout.createParallelGroup(org.jdesktop.layout.GroupLayout.LEADING)
                                                    .add(org.jdesktop.layout.GroupLayout.TRAILING, jPanel5Layout.createSequentialGroup()
                                                                                                                .addContainerGap(org.jdesktop.layout.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                                                                                                .add(jPanel5Layout.createParallelGroup(org.jdesktop.layout.GroupLayout.BASELINE)
                                                                                                                                  .add(this.learnButton)
                                                                                                                                  .add(cancelButton, org.jdesktop.layout.GroupLayout.PREFERRED_SIZE,
                                                                                                                                       org.jdesktop.layout.GroupLayout.DEFAULT_SIZE,
                                                                                                                                       org.jdesktop.layout.GroupLayout.PREFERRED_SIZE)
                                                                                                                                  .add(resetButton)
                                                                                                                )
                                                                                                                .addContainerGap()));

        // --- Main layout ---
        org.jdesktop.layout.GroupLayout layout = new org.jdesktop.layout.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(layout.createParallelGroup(org.jdesktop.layout.GroupLayout.LEADING)
                                        .add(layout.createSequentialGroup().addContainerGap()
                                                   .add(this.generalTabbedPane, org.jdesktop.layout.GroupLayout.DEFAULT_SIZE, 600, Short.MAX_VALUE))
                                        .add(layout.createSequentialGroup()
                                                   .add(170, 170, 170)
                                                   .add(jPanel5, org.jdesktop.layout.GroupLayout.PREFERRED_SIZE,
                                                        org.jdesktop.layout.GroupLayout.DEFAULT_SIZE,
                                                        org.jdesktop.layout.GroupLayout.PREFERRED_SIZE)
                                                   .add(0, 0, Short.MAX_VALUE)));
        layout.setVerticalGroup(layout.createParallelGroup(org.jdesktop.layout.GroupLayout.LEADING)
                                      .add(layout.createSequentialGroup()
                                                 .add(this.generalTabbedPane, org.jdesktop.layout.GroupLayout.DEFAULT_SIZE,
                                                      org.jdesktop.layout.GroupLayout.DEFAULT_SIZE,
                                                      org.jdesktop.layout.GroupLayout.PREFERRED_SIZE)
                                                 .addPreferredGap(org.jdesktop.layout.LayoutStyle.RELATED)
                                                 .add(jPanel5, org.jdesktop.layout.GroupLayout.PREFERRED_SIZE,
                                                      org.jdesktop.layout.GroupLayout.DEFAULT_SIZE,
                                                      org.jdesktop.layout.GroupLayout.PREFERRED_SIZE)
                                                 .addContainerGap()));



        setIconImage(OpenMarkovLogoIcon.getUniqueInstance().getOpenMarkovLogoIconImage16());
        this.varSelectionPanel.setLayout(new GridLayout(0, 1, 0, 20));
        this.missingValuesPanel.setLayout(new GridLayout(0, 1, 0, 20));
        this.discretizePanel.setLayout(new GridLayout(0, 1, 0, 20));
        this.numIntervalsPanel.setLayout(new GridLayout(0, 1, 0, 20));

        ButtonGroup variablesButtonGroup = new ButtonGroup();
        variablesButtonGroup.add(this.allVariablesRadioButton);
        variablesButtonGroup.add(this.selectedVariablesRadioButton);
        variablesButtonGroup.add(this.modelNetVariablesRadioButton);
        
        this.modelNetVariablesRadioButton.setEnabled(this.modelNet != null);
        resetCaseDatabaseFile();
        pack();
        setMinimumSize(new Dimension(620, 522));
        ComponentUtilities.centerDialogToParent(this);
        // Initial focus on the "Open" button so the user can pick a database
        // immediately by pressing Enter or Space.
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                LearningDialog.this.generalTabPanel.loadCaseFileButton.requestFocusInWindow();
            }
        });
        /*
        if (databasePath != null) {
            try {
                caseFileTextPane.setText(databaseName);
                loadCaseFile(databasePath);
            } catch (IOException | EmptyDatabaseException | ParsingSourceException | NoReaderForExtension |
                     RuntimeException e) {
                //Ignored on purpose.
                //If you were to throw this exception, then the Learning tool wouldn't be able to load at all if
                //a previous corrupted database was open.
            }
        }
        */
    }


    private static final List<String> ALLOWED_NET_FORMATS = List.of("pgmx", "xml", "elv");
    
    /** Tells the dialog, which is kept between uses, the network that is in front now. */
    public void setContext(ToolContext context) {
        this.context = context;
    }

    @Override public void setVisible(boolean b) {
        if (b) {
            boolean thereIsANetworkOpened = this.context.network() != null;
            this.modelNetTabPanel.fromOpenMarkovRadioButton.setEnabled(thereIsANetworkOpened);
            if (this.modelNetTabPanel.fromOpenMarkovRadioButton.isSelected()) {
                var radioButton = thereIsANetworkOpened ? this.modelNetTabPanel.fromOpenMarkovRadioButton : this.modelNetTabPanel.noModelNetRadioButton;
                radioButton.doClick();
            }
        }
        super.setVisible(b);
    }
    
    /**
     * @return whether a file format is supported or not
     */
    private static boolean isSupportedNetFormat(String path) {
        var fileExtension = FilenameUtils.getExtension(path);
        return LearningDialog.ALLOWED_NET_FORMATS.contains(fileExtension);
    }

    //TODO: These FileChoosers can replace those in the constructor to improve perfomance,
    // but first, it is needed to study if they won't alter the current behaviour.
    final DBReaderOMFileChooser COMMON_DB_READER_CHOOSER = new DBReaderOMFileChooser(true);
    final DBWriterOMFileChooser COMMON_DB_WRITER_CHOOSER = new DBWriterOMFileChooser(false);
    final NetworkOMFileChooser COMMON_NETWORK_FILE_CHOOSER = new NetworkOMFileChooser();

    // <editor-fold defaultstate="collapsed" desc="Generated Code">
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    // </editor-fold>//GEN-END:initComponents

    private void loadCaseFileButtonActionPerformed(ActionEvent evt) {
        this.databaseFileChooser.setDialogTitle(this.stringDatabase.getString("Learning.OpenDatabase"));
        if (this.databaseFileChooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        this.databasePath = this.databaseFileChooser.getSelectedFile().getAbsolutePath();
        this.databaseName = this.databaseFileChooser.getSelectedFile().getName();
        lastDatabaseDirectory = this.databaseFileChooser.getCurrentDirectory();
        this.generalTabPanel.caseFileTextPane.setText(this.databaseName);
        try {
            loadCaseFile(this.databaseFileChooser.getSelectedFile());
        } catch (ParsingSourceException | NoReaderForExtension | IOException | EmptyDatabaseException e) {
            throw new UnrecoverableException(e);
        } finally {
            updateVariableListCombobox();
        }
    }

    /**
     * Depending on the algorithm this method enables/disables the variable combobox
     * that is consumed by the bayesian derived models
     */
    private void updateVariableListCombobox() {
        boolean discriminativeAlgorithm = LearningAlgorithmManager.INSTANCE.getDiscriminativeAlgorithms()
                                                         .collect(Collectors.toSet())
                                                                           .contains((Class<? extends LearningAlgorithm>) this.generalTabPanel.algorithmComboBox.getSelectedItem());
        //jScrollPane1.setVisible(!discriminativeAlgorithm);
        //optionsButton.setVisible(!discriminativeAlgorithm);
        this.generalTabPanel.variableListCombobox.setEnabled(discriminativeAlgorithm);
        this.generalTabPanel.variableListCombobox.setVisible(discriminativeAlgorithm);
        this.generalTabPanel.variableListCombobox.setModel(new DefaultComboBoxModel(getSelectedVariables().toArray()));
        //variableListCombobox.addActionListener(this::algorithmComboBoxActionPerformed);
        this.generalTabPanel.jPanel3.revalidate();
        this.generalTabPanel.variableListCombobox.revalidate();
    }


    private void missingValuesComboBoxActionPerformed(ActionEvent evt) {
        //GEN-FIRST:event_ausentValuesComboBoxActionPerformed
        String selected = (String) this.missingValuesComboBox.getSelectedItem();
        
        for (JComboBox<String> component : this.missingValuesComboBoxes) {
            if (this.missingValuesComboBox.getSelectedIndex() == 0)
                component.setEnabled(true);
            else {
                component.setSelectedItem(selected);
                component.setEnabled(false);
            }
        }
    }//GEN-LAST:event_ausentValuesComboBoxActionPerformed

    //GEN-LAST:event_loadCaseFileButtonActionPerformed

    private void loadCaseFile(File file) throws ParsingSourceException, IOException, NoReaderForExtension, EmptyDatabaseException {
        if (file == null) {
            this.learnButton.setEnabled(false);
            return;
        }
        if (this.databasePath == null) {
            return;
        }
        try {
            // Load the database
            CaseDatabaseReader reader = this.caseDbManager.getReader(FilenameUtils.getExtension(file.getName()));
            CaseDatabase loaded = CaseDatabaseLoading.load(this, reader, file);
            if (loaded == null) {
                // The user chose not to open the file: it has cells with an error, or a byte order mark
                // that the user did not want removed
                resetCaseDatabaseFile();
                return;
            }
            this.database = loaded;
            updateVariableSelectionPanel();
            this.learnButton.setEnabled(true);
            this.numIntervalsCheckBox.setSelected(false);
            this.numIntervalsSpinner.setEnabled(false);
            this.modelNetVariablesRadioButton.setEnabled(this.modelNet != null);
            if (this.modelNet == null) {
                this.allVariablesRadioButton.setSelected(true);
            }
        } catch (NoReaderForExtension | IOException | ParsingSourceException | EmptyDatabaseException |
                 RuntimeException e) {
            resetCaseDatabaseFile();
            throw e;
        }
    }

    private void resetCaseDatabaseFile() {
        this.databaseFileChooser.setSelectedFile(null);
        this.generalTabPanel.caseFileTextPane.setText(null);
        this.learnButton.setEnabled(false);
        this.allVariablesRadioButton.setEnabled(false);
        this.selectedVariablesRadioButton.setEnabled(false);
        this.modelNetVariablesRadioButton.setEnabled(false);
        this.selectDeselectCheckBox.setEnabled(false);
    }
    
    private void loadModelNetButtonActionPerformed(ActionEvent evt) throws ProbNetParserException, IOException, NoReaderForFileException, CorruptNetworkFile {
        //GEN-FIRST:event_loadModelNetButtonActionPerformed
        if (!this.modelNetTabPanel.fromFileRadioButton.isSelected()) {
            return;
        }
        File modelNetFilePath = requestNetworkFileToOpen();
        if (modelNetFilePath == null) {
            return;
        }
        var filePath = this.modelNetFileChooser.getSelectedFile().getAbsolutePath();
        var fileName = this.modelNetFileChooser.getSelectedFile().getName();
        if (!LearningDialog.isSupportedNetFormat(fileName)) {
            throw new UnrecoverableException(new FormatNotSupportedException(FilenameUtils.getExtension(filePath), LearningDialog.ALLOWED_NET_FORMATS));
        }
        this.modelNetTabPanel.modelNetTextPane.setText(fileName);
        this.modelNet = NetsIO.openNetworkFile(filePath).probNet();
        modelNetSelected();
    }//GEN-LAST:event_loadModelNetButtonActionPerformed

    /**
     * It asks the user to choose a file by means of a open-file dialog box.
     *
     * @return complete path of the file, or null if the user selects cancel.
     */
    private File requestNetworkFileToOpen() {
        this.modelNetFileChooser.setDialogTitle(this.stringDatabase.getString("OpenNetwork.Title"));
        if (this.modelNetFileChooser.showOpenDialog(this.parent) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        lastModelNetDirectory = this.modelNetFileChooser.getCurrentDirectory();
        return this.modelNetFileChooser.getSelectedFile();
    }

    private void discretizeComboBoxActionPerformed(ActionEvent evt) {
        //GEN-FIRST:event_discretizeComboBoxActionPerformed
        String selected = (String) this.discretizeComboBox.getSelectedItem();
        
        for (int i = 0; i < this.discretizeComboBoxes.size(); i++) {
            JComboBox<String> variableDiscretizeComboBox = this.discretizeComboBoxes.get(i);
            variableDiscretizeComboBox.setEnabled(this.discretizeComboBox.getSelectedIndex() == 0);
            if (this.discretizeComboBox.getSelectedIndex() >= 0) {
                variableDiscretizeComboBox.setSelectedItem((this.isNumeric[i]) ? selected : 0);
                variableDiscretizeComboBox.setEnabled(this.isNumeric[i] && this.discretizeComboBox.getSelectedIndex() == 0);
            }
        }
    }//GEN-LAST:event_discretizeComboBoxActionPerformed

    // GEN-LAST:event_savePreprocessButtonActionPerformed

    private Map<String, Integer> getSelectedNumIntervals() {
        Map<String, Integer> selectedNumIntervals = new HashMap<>();
        
        for (int i = 0; i < this.varSelectionCheckBoxes.size(); ++i) {
            JCheckBox checkBox = this.varSelectionCheckBoxes.get(i);
            if (checkBox.isSelected()) {
                selectedNumIntervals.put(checkBox.getText(), (Integer) this.numIntervalsSpinners.get(i).getValue());
            }
        }
        return selectedNumIntervals;
    }

    private Map<String, Discretization.Option> getSelectedDiscretizeOptions() {
        Map<String, Discretization.Option> selectedDiscretizeOptions = new HashMap<>();
        
        for (int i = 0; i < this.varSelectionCheckBoxes.size(); ++i) {
            JCheckBox checkBox = this.varSelectionCheckBoxes.get(i);
            if (checkBox.isSelected()) {
                int selectedIndex = this.discretizeComboBoxes.get(i).getSelectedIndex();
                selectedDiscretizeOptions.put(checkBox.getText(), Discretization.Option.values()[selectedIndex]);
            }
        }
        return selectedDiscretizeOptions;
    }

    private Map<String, MissingValues.Option> getSelectedMissingValuesOptions() {
        Map<String, MissingValues.Option> selectedPreprocessOptions = new HashMap<>();
        
        for (int i = 0; i < this.varSelectionCheckBoxes.size(); ++i) {
            JCheckBox checkBox = this.varSelectionCheckBoxes.get(i);
            if (checkBox.isSelected()) {
                int selectedIndex = this.missingValuesComboBoxes.get(i).getSelectedIndex();
                selectedPreprocessOptions.put(checkBox.getText(), MissingValues.Option.values()[selectedIndex]);
            }
        }
        return selectedPreprocessOptions;
    }

    private void cancelButtonActionPerformed(
            ActionEvent evt) {//GEN-FIRST:event_cancelButtonActionPerformed
        this.setVisible(false);
    }//GEN-LAST:event_cancelButtonActionPerformed

    private void learnButtonActionPerformed(
            ActionEvent evt) throws LearningException.NoDatabasePresent, LearningException.NoChosenVariables, IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException, NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {// GEN-FIRST:event_learnButtonActionPerformed
        if ((this.databasePath == null) || (this.databasePath.isEmpty())) {
            throw new LearningException.NoDatabasePresent();
        }
        List<Variable> selectedVariables = getSelectedVariables();
        if (selectedVariables.isEmpty()) {
            throw new LearningException.NoChosenVariables();
        }
        ModelNetUse modelNetUse = null;
        if (this.modelNet != null) {
            modelNetUse = new ModelNetUse(true, this.modelNetTabPanel.useNodePositionsCheckBox.isSelected(),
                                          this.modelNetTabPanel.startFromModelNetCheckBox.isSelected(), this.modelNetTabPanel.addLinkModelNet.isSelected(),
                                          this.modelNetTabPanel.deleteLinksModelNet.isSelected(), this.modelNetTabPanel.invertLinksModelNet.isSelected());
        }
        Variable selectedItem = (Variable) this.generalTabPanel.variableListCombobox.getSelectedItem();
        String classVariable = (selectedItem != null && !selectedItem.getName().isEmpty())
                ? selectedItem.getName() : "";
        @SuppressWarnings("unchecked")
        Class<? extends LearningAlgorithm> algorithm =
                (Class<? extends LearningAlgorithm>) this.generalTabPanel.algorithmComboBox.getSelectedItem();

        // An algorithm that does not learn the links proposes no edits to choose from
        boolean automatic = this.generalTabPanel.automaticLearningRadioButton.isSelected()
                || !LearningAlgorithmManager.info(algorithm).learnsStructure();

        try {
            long start = System.currentTimeMillis();
            Learning learning = learn(selectedVariables, algorithm, modelNetUse, classVariable, automatic);
            this.selectedClassVariable = classVariable;
            
            LearningManager learningManager = learning.manager();
            NetworkEditorPanel networkPanel = this.context.open(learningManager.getLearnedNet());
            if (automatic) {
                long elapsedTimeMillis = System.currentTimeMillis() - start;
                System.out.print(this.stringDatabase.getString("Learning.LearningFinished") +
                        LearningController.formatElapsedTime(elapsedTimeMillis) + "\n");
                if (modelNetUse == null || !modelNetUse.isUseModelNet()) {
                    ProbNet learnedNet = learningManager.getLearnedNet();
                    var positions = new StressLayout().compute(learnedNet);
                    if (!positions.isEmpty()) {
                        new AutoArrangeEdit(learnedNet, positions).executeEdit();
                        networkPanel.repaint();
                    }
                }
            } else {
                // INTERACTIVE LEARNING
                InteractiveLearningDialog interactiveLearningGUI = new InteractiveLearningDialog(
                        this.parent, false, learningManager, networkPanel, learning.proposals());
                if ((modelNetUse == null) || (!modelNetUse.isUseNodePositions())) {
                    LearningController.placeNodesInCircle(networkPanel, this.selectedClassVariable);
                }
                interactiveLearningGUI.setLocation(this.parent.getLocationOnScreen().x + this.parent.getSize().width - interactiveLearningGUI.getSize().width - 150,
                                                   140 + this.parent.getLocationOnScreen().y);
                interactiveLearningGUI.setMinimumSize(new Dimension(Math.max(800, interactiveLearningGUI.getMinimumSize().width), interactiveLearningGUI.getMinimumSize().height));
                interactiveLearningGUI.setVisible(true);
                SwingUtilities.invokeLater(() -> {
                    interactiveLearningGUI.toFront();
                    interactiveLearningGUI.requestFocusInWindow();
                    interactiveLearningGUI.requestFocus();
                });
            }
            this.setVisible(false);
        } catch (OutOfMemoryError e1) {
            throw new UnrecoverableException(new NotEnoughMemoryException(e1));
        } catch (CannotNormalizePotentialException e) {
            JOptionPane.showMessageDialog(this,
                                          e.getExceptionMessage() + "\n" + this.stringDatabase.getString("Learning.Alpha.SmoothingAdvice"),
                    e.getExceptionTitle(), JOptionPane.ERROR_MESSAGE);
        } catch (UnobservedVariablesException | NodesWithoutProbabilityException | StatesNotInModelNetException
                 | ValuesOutsideTheIntervalsException | CasesWithZeroProbabilityException e) {
            throw new UnrecoverableException(e);
        } catch (EmptyModelNetException | DoEditException e) {
            throw new UnreachableException(e);
        }
    }// GEN-LAST:event_learnButtonActionPerformed

    /** The learning of a network and, if it is interactive, the first edits that it proposes. */
    private record Learning(LearningManager manager, List<LearningEditProposal> proposals) {
    }

    /**
     * Prepares the database and the algorithm and learns the network or, if not {@code automatic}, finds the first
     * edits to propose. It does so in another thread, while a window lets the user stop it. The network must not be
     * shown until this method ends.
     *
     * @throws org.openmarkov.core.exception.InferenceStoppedException if the user stops it
     */
    private Learning learn(List<Variable> selectedVariables, Class<? extends LearningAlgorithm> algorithm,
                                  ModelNetUse modelNetUse, String classVariable, boolean automatic)
            throws EmptyModelNetException, UnobservedVariablesException, NodesWithoutProbabilityException,
            StatesNotInModelNetException, ValuesOutsideTheIntervalsException, CasesWithZeroProbabilityException,
            CannotNormalizePotentialException, IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther,
            NonProjectablePotentialException,
            NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
        Map<String, MissingValues.Option> missingValues = getSelectedMissingValuesOptions();
        Map<String, Discretization.Option> discretizations = getSelectedDiscretizeOptions();
        Map<String, Integer> numIntervals = getSelectedNumIntervals();
        ConfiguredLearningAlgorithm<?> configured = (this.optionsGUI != null) ? this.optionsGUI.configured()
                : ConfiguredLearningAlgorithm.withDefaults(LearningAlgorithmManager.info(algorithm));
        int dotIndex = this.databaseName.lastIndexOf('.');
        String baseName = dotIndex >= 0 ? this.databaseName.substring(0, dotIndex) : this.databaseName;
        String netName = baseName + this.stringDatabase.getString("Learning.NetSuffix");
        InferenceProgress progress = new InferenceProgress();
        progress.start(InferenceProgress.Stage.LEARNING);
        try {
            return LongTask.run(this, getTitle(), progress, () -> {
                CaseDatabase preprocessedDb = LearningController.preprocessDatabase(
                        this.database, selectedVariables, missingValues, discretizations, numIntervals, this.modelNet);
                LearningManager learningManager = LearningController.initLearning(
                        preprocessedDb, configured, this.modelNet, modelNetUse, classVariable, progress);
                ProbNet learnedNet = learningManager.getLearnedNet();
                // Undoing the first edit puts back the name that the network has now
                learnedNet.setName(netName);
                if (automatic) {
                    learnedNet.getPNESupport().setWithUndo(true);
                    learningManager.learn();
                    return new Learning(learningManager, List.of());
                }
                List<LearningEditProposal> proposals = InteractiveLearningDialog.findProposals(learningManager, true, true);
                if (learnedNet.getNodes().stream().anyMatch(node -> node.getNumPotentials() == 0)) {
                    learningManager.runParametricLearning();
                }
                // What the user stops from now on is not this
                learningManager.getLearningAlgorithm().setProgress(new InferenceProgress());
                return new Learning(learningManager, proposals);
            });
        } catch (EmptyModelNetException | UnobservedVariablesException | NodesWithoutProbabilityException
                 | StatesNotInModelNetException | ValuesOutsideTheIntervalsException | CasesWithZeroProbabilityException
                 | CannotNormalizePotentialException
                 | IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther | NonProjectablePotentialException
                 | NotEvaluableNetworkException.NotApplicableNetwork | ConstraintViolatedException
                 | RuntimeException failure) {
            throw failure;
        } catch (Exception failure) {
            throw new UnreachableException(failure);
        }
    }


    private void numIntervalsCheckBoxActionPerformed(
            ActionEvent evt) {//GEN-FIRST:event_numIntervalsCheckBoxActionPerformed
        if (this.numIntervalsCheckBox.isSelected()) {
            this.numIntervalsSpinner.setEnabled(true);
            Integer selected = (Integer) this.numIntervalsSpinner.getValue();
            
            for (JSpinner spinner : this.numIntervalsSpinners) {
                spinner.setValue(selected);
                spinner.setEnabled(false);
            }
        } else {
            this.numIntervalsSpinner.setEnabled(false);
            for (int i = 0; i < this.numIntervalsSpinners.size(); i++) {
                this.numIntervalsSpinners.get(i).setEnabled(this.isNumeric[i]);
            }
        }
    }//GEN-LAST:event_numIntervalsCheckBoxActionPerformed

    private void startFromModelNetCheckBoxActionPerformed(ActionEvent evt) {
        if (this.modelNetTabPanel.startFromModelNetCheckBox.isSelected()) {
            this.modelNetTabPanel.addLinkModelNet.setEnabled(true);
            this.modelNetTabPanel.addLinkModelNet.setSelected(true);
            this.modelNetTabPanel.deleteLinksModelNet.setEnabled(true);
            this.modelNetTabPanel.invertLinksModelNet.setEnabled(true);
        } else {
            this.modelNetTabPanel.addLinkModelNet.setEnabled(false);
            this.modelNetTabPanel.addLinkModelNet.setSelected(false);
            this.modelNetTabPanel.deleteLinksModelNet.setEnabled(false);
            this.modelNetTabPanel.invertLinksModelNet.setEnabled(false);
        }
    }

    private void numIntervalsSpinnerStateChanged(
            ChangeEvent evt) {//GEN-FIRST:event_numIntervalsSpinnerStateChanged
        Integer selected = (Integer) this.numIntervalsSpinner.getValue();
        
        for (JSpinner spinner : this.numIntervalsSpinners) {
            spinner.setValue(selected);
        }
    }//GEN-LAST:event_numIntervalsSpinnerStateChanged

    private void resetButtonActionPerformed(
            ActionEvent evt) {//GEN-FIRST:event_resetButtonActionPerformed
        this.databasePath = null;
        this.databaseName = null;
        this.database = null;
        resetCaseDatabaseFile();
        this.modelNetTabPanel.noModelNetRadioButton.setEnabled(true);
        this.modelNetTabPanel.noModelNetRadioButton.setSelected(true);
        noModelNetRadioButtonActionPerformed(evt);
        resetVariablePanel();
    }//GEN-LAST:event_resetButtonActionPerformed

    private void noModelNetRadioButtonActionPerformed(
            ActionEvent evt) {//GEN-FIRST:event_noModelNetRadioButtonActionPerformed
        this.modelNet = null;
        this.modelNetTabPanel.modelNetTextPane.setText(null);
        this.modelNetTabPanel.loadModelNetButton.setEnabled(false);
        this.modelNetTabPanel.useNodePositionsCheckBox.setSelected(false);
        this.modelNetTabPanel.useNodePositionsCheckBox.setEnabled(false);
        this.modelNetTabPanel.startFromModelNetCheckBox.setEnabled(false);
        this.modelNetTabPanel.startFromModelNetCheckBox.setSelected(false);
        this.modelNetTabPanel.addLinkModelNet.setSelected(false);
        this.modelNetTabPanel.deleteLinksModelNet.setSelected(false);
        this.modelNetTabPanel.invertLinksModelNet.setSelected(false);
        this.modelNetTabPanel.addLinkModelNet.setEnabled(false);
        this.modelNetTabPanel.deleteLinksModelNet.setEnabled(false);
        this.modelNetTabPanel.invertLinksModelNet.setEnabled(false);
        this.allVariablesRadioButton.setSelected(true);
        updateVariableSelectionPanel();
    }//GEN-LAST:event_noModelNetRadioButtonActionPerformed

    private void fromOpenMarkovRadioButtonActionPerformed(
            ActionEvent evt) {//GEN-FIRST:event_fromOpenMarkovRadioButtonActionPerformed
        this.modelNet = this.context.probNet();
        this.modelNetTabPanel.modelNetTextPane.setText(null);
        this.modelNetTabPanel.loadModelNetButton.setEnabled(false);
        modelNetSelected();


    }//GEN-LAST:event_fromOpenMarkovRadioButtonActionPerformed

    private void modelNetSelected() {
        this.modelNetVariablesRadioButton.setSelected(true);
        this.modelNetTabPanel.useNodePositionsCheckBox.setEnabled(true);
        this.modelNetTabPanel.useNodePositionsCheckBox.setSelected(true);
        this.modelNetTabPanel.startFromModelNetCheckBox.setEnabled(true);

        updateVariableSelectionPanel();
        
        this.discretizeComboBox.addItem(this.stringDatabase.getString("Learning.Discretize.ModelNet"));
        this.discretizeComboBox.setSelectedItem(this.stringDatabase.getString("Learning.Discretize.ModelNet"));
    }

    private void fromFileRadioButtonActionPerformed(
            ActionEvent evt) {//GEN-FIRST:event_fromFileRadioButtonActionPerformed
        this.modelNetTabPanel.loadModelNetButton.setEnabled(true);
    }//GEN-LAST:event_fromFileRadioButtonActionPerformed

    private void allVariablesRadioButtonActionPerformed(
            ActionEvent evt) {//GEN-FIRST:event_allVariablesRadioButtonActionPerformed
        this.selectDeselectCheckBox.setSelected(false);
        this.selectDeselectCheckBox.setEnabled(false);
        for (JCheckBox checkBox : this.varSelectionCheckBoxes) {
            checkBox.setSelected(true);
            checkBox.setEnabled(false);
        }
    }//GEN-LAST:event_allVariablesRadioButtonActionPerformed

    private void selectedVariablesRadioButtonActionPerformed(
            ActionEvent evt) {//GEN-FIRST:event_selectedVariablesRadioButtonActionPerformed
        this.selectDeselectCheckBox.setEnabled(true);
        for (JCheckBox checkBox : this.varSelectionCheckBoxes) {
            checkBox.setEnabled(true);
        }
    }//GEN-LAST:event_selectedVariablesRadioButtonActionPerformed

    private void modelNetVariablesRadioButtonActionPerformed(
            ActionEvent evt) {//GEN-FIRST:event_modelNetVariablesRadioButtonActionPerformed
        this.selectDeselectCheckBox.setSelected(false);
        this.selectDeselectCheckBox.setEnabled(false);
        updateVariableSelectionPanel();
    }//GEN-LAST:event_modelNetVariablesRadioButtonActionPerformed

    private void selectDeselectCheckBoxActionPerformed(
            ActionEvent evt) {//GEN-FIRST:event_selectDeselectCheckBoxActionPerformed
        boolean value = this.selectDeselectCheckBox.isSelected();
        for (JCheckBox checkBox : this.varSelectionCheckBoxes) {
            checkBox.setSelected(value);
        }
    }//GEN-LAST:event_selectDeselectCheckBoxActionPerformed

    private void optionsButtonActionPerformed(
            ActionEvent evt) {//GEN-FIRST:event_optionsButtonActionPerformed
        this.optionsGUI.setVisible(true);
        this.generalTabPanel.optionsTextArea.setText(this.optionsGUI.getDescription());
    }//GEN-LAST:event_optionsButtonActionPerformed

    private void algorithmComboBoxActionPerformed(ActionEvent evt) {
        if (this.generalTabPanel.algorithmComboBox.getSelectedIndex() == -1) {
            return;
        }
        Class<? extends LearningAlgorithm> selectedAlgorithm = (Class<? extends LearningAlgorithm>) this.generalTabPanel.algorithmComboBox.getSelectedItem();
        this.optionsGUI = this.algorithmConfigurationManager.instanciateForAlgorithm(selectedAlgorithm);
        this.generalTabPanel.optionsButton.setEnabled(this.optionsGUI != null);
        this.generalTabPanel.optionsTextArea.setText((this.optionsGUI != null) ? this.optionsGUI.getDescription() : "");
        updateVariableListCombobox();
    }

    private void setAlgorithmDefaults() {
        setDefaultAlgorithmConfiguration(this.generalTabPanel.discriminativeAlgorithmType.isSelected());
        this.generalTabPanel.jPanel3.revalidate();
    }

    private void setDefaultAlgorithmConfiguration(boolean discriminative) {
        
        this.generalTabPanel.variableListCombobox.setEnabled(discriminative);
        this.generalTabPanel.variableListCombobox.setVisible(discriminative);
        this.generalTabPanel.classVariableLabel.setVisible(discriminative);
        this.generalTabPanel.algorithmComboBox.removeAllItems();
        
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
            algorithms = LearningAlgorithmManager.INSTANCE.getGenerativeAlgorithms();
        }
        algorithms.forEach(this.generalTabPanel.algorithmComboBox::addItem);
        
        this.generalTabPanel.variableListCombobox.setModel(new DefaultComboBoxModel(getSelectedVariables().toArray()));
        if (!discriminative) {
            this.generalTabPanel.variableListCombobox.setSelectedItem(null);
        }
        this.selectedAlgorithm = (Class<? extends LearningAlgorithm>) this.generalTabPanel.algorithmComboBox.getSelectedItem();
        this.optionsGUI = this.algorithmConfigurationManager.instanciateForAlgorithm(this.selectedAlgorithm);
        this.generalTabPanel.optionsButton.setEnabled(this.optionsGUI != null);
        this.generalTabPanel.optionsTextArea.setText((this.optionsGUI != null) ? this.optionsGUI.getDescription() : "");
    }


    private void resetVariablePanel() {
        this.discretizeComboBox.setSelectedIndex(0);
        this.missingValuesComboBox.setSelectedIndex(0);
        this.numIntervalsCheckBox.setSelected(false);
        this.allVariablesRadioButton.setSelected(true);
        this.numIntervalsSpinner.setValue(2);
        this.numIntervalsSpinner.setEnabled(false);
        this.varSelectionPanel.removeAll();
        this.missingValuesPanel.removeAll();
        this.discretizePanel.removeAll();
        this.numIntervalsPanel.removeAll();
        this.varSelectionCheckBoxes.clear();
        this.missingValuesComboBoxes.clear();
        this.discretizeComboBoxes.clear();
        this.numIntervalsSpinners.clear();
    }

    private void updateVariableSelectionPanel() {
        if (this.database == null) {
            return;
        }
        this.varSelectionPanel.removeAll();
        this.missingValuesPanel.removeAll();
        this.discretizePanel.removeAll();
        this.numIntervalsPanel.removeAll();
        this.varSelectionCheckBoxes.clear();
        this.missingValuesComboBoxes.clear();
        this.discretizeComboBoxes.clear();
        this.numIntervalsSpinners.clear();
        
        this.allVariablesRadioButton.setEnabled(true);
        this.selectedVariablesRadioButton.setEnabled(true);
        
        this.isNumeric = new boolean[this.database.getVariables().size()];

        int rowHeight = new JComboBox<String>().getPreferredSize().height;
        int variableIndex = 0;
        for (Variable variable : this.database.getVariables()) {
            /*JComboBox preprocessOptions = new JComboBox(new javax.swing.
                    DefaultComboBoxModel(AbsentValues.getOptions()));*/
            JComboBox<String> preprocessOptions = new JComboBox<>();
            preprocessOptions.addItem(this.stringDatabase.getString("Learning.MissingValues.KeepMissing"));
            preprocessOptions.addItem(this.stringDatabase.getString("Learning.MissingValues.Eliminate"));
            preprocessOptions.setSelectedItem(0);
            preprocessOptions.setPreferredSize(new Dimension(225, rowHeight));
            JCheckBox varSelect = new JCheckBox(variable.getName());
            varSelect.setPreferredSize(new Dimension(175, rowHeight));
            varSelect.setEnabled(false);
            boolean select = true;
            if (this.modelNetVariablesRadioButton.isSelected()) {
                select = this.modelNet.containsVariable(variable.getName());
            }
            varSelect.setSelected(select);
            /*JComboBox discretizeOptions = new JComboBox(new javax.swing.
                    DefaultComboBoxModel(Discretization.getOptions()));*/
            JComboBox<String> discretizeOptions = new JComboBox<>(
                    new DefaultComboBoxModel<>());
            discretizeOptions.addItem(this.stringDatabase.getString("Learning.Discretize.NoDiscretize"));
            discretizeOptions.addItem(this.stringDatabase.getString("Learning.Discretize.SameFreq"));
            discretizeOptions.addItem(this.stringDatabase.getString("Learning.Discretize.SameWidth"));
            if (this.modelNet != null) {
                discretizeOptions.addItem(this.stringDatabase.getString("Learning.Discretize.ModelNet"));
            }
            discretizeOptions.setSelectedItem(0);
            discretizeOptions.setPreferredSize(new Dimension(175, rowHeight));
            discretizeOptions.addItemListener(e -> {
                for (int i = 0; i < this.discretizeComboBoxes.size(); i++) {
                    if (this.discretizeComboBoxes.get(i).equals(e.getSource())) {
                        this.numIntervalsSpinners.get(i).setEnabled(
                                this.isNumeric[i] && this.discretizeComboBoxes.get(i).getSelectedIndex() > 0
                                        && !this.numIntervalsCheckBox.isSelected());
                        break;
                    }
                }
            });
            JSpinner numIntervals = new JSpinner(new SpinnerNumberModel(2, 2, 20, 1));
            numIntervals.setPreferredSize(new Dimension(50, rowHeight));
            this.isNumeric[variableIndex] = Discretization.isNumeric(variable);
            discretizeOptions.setEnabled(this.isNumeric[variableIndex] && this.discretizeComboBox.getSelectedIndex() == 0);
            /* If there is a model net and the variable is in the model net
             * and is discretized, then the default option should be 'As in model'*/
            if (this.modelNet != null && LearningController.isDiscretizedInModelNet(this.modelNet, variable)) {
                discretizeOptions.setSelectedItem(this.stringDatabase.getString("Learning.Discretize.ModelNet"));
            }
            numIntervals.setEnabled(this.isNumeric[variableIndex] && discretizeOptions.getSelectedIndex() > 1);
            
            this.varSelectionPanel.add(varSelect);
            this.missingValuesPanel.add(preprocessOptions);
            this.discretizePanel.add(discretizeOptions);
            this.numIntervalsPanel.add(numIntervals);
            this.varSelectionCheckBoxes.add(varSelect);
            this.missingValuesComboBoxes.add(preprocessOptions);
            this.discretizeComboBoxes.add(discretizeOptions);
            this.numIntervalsSpinners.add(numIntervals);
            variableIndex++;
        }
        
        this.varSelectionPanel.revalidate();
        this.missingValuesPanel.revalidate();
        this.discretizePanel.revalidate();
        this.numIntervalsPanel.revalidate();
    }

    private List<Variable> getSelectedVariables() {
        return this.varSelectionCheckBoxes.stream()
                                          .filter(JCheckBox::isSelected)
                                          .map(cb -> this.database.getVariable(cb.getText()))
                                          .collect(Collectors.toList());
    }

    // End of variables declaration//GEN-END:variables

}


