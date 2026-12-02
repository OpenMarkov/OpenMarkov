/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.bnEvaluation.dialog;

import java.util.Locale;
import org.apache.commons.io.FilenameUtils;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.bnEvaluation.SplitSet;
import org.openmarkov.bnEvaluation.SplitSetManager;
import org.openmarkov.bnEvaluation.component.DBOpenerPanel;
import org.openmarkov.core.io.database.plugin.CaseDatabaseManager;
import org.openmarkov.gui.component.NumericSpinner;
import org.openmarkov.gui.dialog.common.OkCancelDialog;
import org.openmarkov.gui.dialog.io.DBWriterOMFileChooser;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.GroupLayout;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;
import java.awt.Dimension;
import java.awt.Frame;
import java.io.File;

/**
 * Dialog that splits a dataset into a test set and a training set. The user opens the dataset and
 * chooses the test fraction, or the number of test or training cases, and whether the test cases are
 * the first, the last or random ones. On OK it asks where to save both sets, saves them and shows the
 * split in a {@link ResultsDialog}.
 *
 * @author evillar
 */

public final class SplitDatasetDialog extends OkCancelDialog {
    
    private @Nullable SplitSet sets;
    private int numCases;
    
    /**
     * Swing components
     */
    private final Frame owner;
    private final JPanel mainPanel;
    
    /**
     * caseDatabasePanel Swing components
     */
    private final DBOpenerPanel dbOpenerPanel;
    
    /**
     * SplitSet Swing components
     */
    private final NumericSpinner<Float> testFractionSpinner;
    private final NumericSpinner<Integer> testNumberSpinner;
    private final NumericSpinner<Integer> trainNumberSpinner;
    private final JTextField totalNumberText;
    private final JRadioButton firstCasesButton;
    private final JRadioButton randomCasesButton;
    private final JRadioButton lastCasesButton;
    private final ButtonGroup typeSelectionButtonGroup;
    
    private final DBWriterOMFileChooser testWriter;
    private final DBWriterOMFileChooser trainWriter;
    
    public SplitDatasetDialog(Frame owner) {
        super(owner);
        this.owner = owner;
        //this.setTitle(Nls.bnevaluation.BNEvaluation.Dialog.Title.stringify());
        this.setTitle("Split Dataset");
        this.setMinimumSize(new Dimension(400, 300));
        this.setLocationRelativeTo(owner);
        sets = null;
        numCases = 0;
        this.testWriter = new DBWriterOMFileChooser(false);
        this.trainWriter = new DBWriterOMFileChooser(false);
        this.testWriter.setDialogTitle("Save test cases in...");
        this.trainWriter.setDialogTitle("Save training cases in...");
        
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        testFractionSpinner = new NumericSpinner<>(Float.class);
        testFractionSpinner.setMinimum(0.0f);
        testFractionSpinner.setMaximum(99.999f);
        testFractionSpinner.setCurrentValue(10.0f);
        testNumberSpinner = new NumericSpinner<>(Integer.class);
        testNumberSpinner.setMinimum(1);
        testNumberSpinner.setMaximum(0);
        trainNumberSpinner = new NumericSpinner<>(Integer.class);
        trainNumberSpinner.setMinimum(1);
        trainNumberSpinner.setMaximum(0);
        
        mainPanel = new JPanel();
        mainPanel.setBorder(new EmptyBorder(10, 10, 10, 10));
        mainPanel.setPreferredSize(new Dimension(700, 400));
        // add components with a BoxLayout
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.PAGE_AXIS));
        this.dbOpenerPanel = new DBOpenerPanel(this);
        mainPanel.add(this.dbOpenerPanel);
        dbOpenerPanel.onOpen((databaseFile, database) -> {
            numCases = database.getNumCases();
            Float oldFraction = this.testFractionSpinner.getCurrentValue();
            float floatNumCases = (float) numCases;
            this.testFractionSpinner.setMinimum(100.f * (1.0f / floatNumCases));
            this.testFractionSpinner.setMaximum(100.0f * ((floatNumCases - 1.0f) / floatNumCases));
            this.testNumberSpinner.setMaximum(numCases);
            this.trainNumberSpinner.setMaximum(numCases);
            this.testFractionSpinner.setCurrentValue(oldFraction);
            enableOptions();
        });
        
        JPanel splitSetPanel = new JPanel();
        splitSetPanel.setBorder(BorderFactory.createTitledBorder("Options"));
        
        // create components
        JLabel testComboLabel = new JLabel("Test fraction (%)");
        JLabel testTextLabel = new JLabel("Testing cases");
        JLabel trainTextLabel = new JLabel("Training cases");
        JLabel totalTextLabel = new JLabel("Total cases");
        
        totalNumberText = new JTextField();
        JLabel typeSelectionLabel = new JLabel("Selection of testing");
        firstCasesButton = new JRadioButton("First");
        randomCasesButton = new JRadioButton("Random");
        lastCasesButton = new JRadioButton("Last");
        typeSelectionButtonGroup = new ButtonGroup();
        
        // component properties: all no enabled
        testFractionSpinner.setEnabled(false);
        testFractionSpinner.addChangeListener(e -> testFractionComboBoxActionPerformed());
        
        totalNumberText.setEnabled(false);
        testNumberSpinner.setEnabled(false);
        testNumberSpinner.addChangeListener(e -> testNumberTextActionPerformed());
        
        trainNumberSpinner.setEnabled(false);
        trainNumberSpinner.addChangeListener(e -> trainNumberTextActionPerformed());
        
        randomCasesButton.setSelected(true);
        firstCasesButton.setEnabled(false);
        lastCasesButton.setEnabled(false);
        randomCasesButton.setEnabled(false);
        typeSelectionButtonGroup.add(firstCasesButton);
        typeSelectionButtonGroup.add(randomCasesButton);
        typeSelectionButtonGroup.add(lastCasesButton);
        
        GroupLayout layout = new GroupLayout(splitSetPanel);
        splitSetPanel.setLayout(layout);
        layout.setHorizontalGroup(layout.createParallelGroup()
                                        .addGroup(layout.createParallelGroup()
                                                        .addGroup(layout.createSequentialGroup()
                                                                        .addContainerGap()
                                                                        .addComponent(trainTextLabel, 100, 100, 100)
                                                                        .addGap(10)
                                                                        .addComponent(trainNumberSpinner, GroupLayout.PREFERRED_SIZE, 125, GroupLayout.PREFERRED_SIZE)
                                                                        .addGap(25, 25, 25)
                                                                        .addComponent(testTextLabel, 100, 100, 100)
                                                                        .addGap(10)
                                                                        .addComponent(testNumberSpinner, GroupLayout.PREFERRED_SIZE, 125, GroupLayout.PREFERRED_SIZE)
                                                                        .addContainerGap())
                                                        .addGroup(layout.createSequentialGroup()
                                                                        .addContainerGap()
                                                                        .addComponent(totalTextLabel, 100, 100, 100)
                                                                        .addGap(10)
                                                                        .addComponent(totalNumberText, GroupLayout.PREFERRED_SIZE, 125, GroupLayout.PREFERRED_SIZE)
                                                                        .addGap(25, 25, 25)
                                                                        .addComponent(testComboLabel, 100, 100, 100)
                                                                        .addGap(10)
                                                                        .addComponent(testFractionSpinner, GroupLayout.PREFERRED_SIZE, 125, GroupLayout.PREFERRED_SIZE)
                                                                        .addContainerGap())
                                                        .addGroup(layout.createSequentialGroup()
                                                                        .addContainerGap()
                                                                        .addGroup(layout.createParallelGroup()
                                                                                        .addComponent(typeSelectionLabel)
                                                                                        .addComponent(firstCasesButton)
                                                                                        .addComponent(randomCasesButton)
                                                                                        .addComponent(lastCasesButton)))));
        layout.setVerticalGroup(layout.createParallelGroup()
                                      .addGroup(layout.createSequentialGroup()
                                                      .addGap(5)
                                                      .addGroup(layout.createParallelGroup()
                                                                      .addComponent(totalTextLabel)
                                                                      .addComponent(totalNumberText, GroupLayout.PREFERRED_SIZE, 22, GroupLayout.PREFERRED_SIZE)
                                                                      .addComponent(testComboLabel)
                                                                      .addComponent(testFractionSpinner, GroupLayout.PREFERRED_SIZE, 22, GroupLayout.PREFERRED_SIZE))
                                                      //.add(layout.createSequentialGroup().addPreferredGap(org.jdesktop.layout.LayoutStyle.RELATED))
                                                      .addGap(5)
                                                      .addGroup(layout.createParallelGroup()
                                                                      .addComponent(testTextLabel)
                                                                      .addComponent(testNumberSpinner, GroupLayout.PREFERRED_SIZE, 22, GroupLayout.PREFERRED_SIZE)
                                                                      .addComponent(trainTextLabel)
                                                                      .addComponent(trainNumberSpinner, GroupLayout.PREFERRED_SIZE, 22, GroupLayout.PREFERRED_SIZE))
                                                      .addGap(5)
                                                      .addGroup(layout.createSequentialGroup()
                                                                      .addComponent(typeSelectionLabel)
                                                                      .addComponent(firstCasesButton, GroupLayout.PREFERRED_SIZE, 22, GroupLayout.PREFERRED_SIZE)
                                                                      .addComponent(randomCasesButton, GroupLayout.PREFERRED_SIZE, 22, GroupLayout.PREFERRED_SIZE)
                                                                      .addComponent(lastCasesButton, GroupLayout.PREFERRED_SIZE, 22, GroupLayout.PREFERRED_SIZE))));
        mainPanel.add(splitSetPanel);
        
        this.add(mainPanel);
        // ok_button disactived. To be enable its necesary select the database
        getOKButton().setEnabled(false);
        setSize(new Dimension(560, 330));
    }
    
    /**
     * When the loaded dataset has cases, computes the numbers of test and training cases from the test
     * fraction and enables the options and the OK button; otherwise shows an error.
     */
    private void enableOptions() {
        if (numCases != 0) {
            testFractionSpinner.setEnabled(true);
            double fraction = testFractionSpinner.getCurrentValue();
            double numTestDouble = (numCases * fraction) / 100.;
            int numTest = (int) (numTestDouble);
            int numTrain = numCases - numTest;
            testNumberSpinner.setCurrentValue(numTest);
            trainNumberSpinner.setCurrentValue(numTrain);
            totalNumberText.setText(((Integer) numCases).toString());
            testNumberSpinner.setEnabled(true);
            trainNumberSpinner.setEnabled(true);
            firstCasesButton.setEnabled(true);
            randomCasesButton.setEnabled(true);
            lastCasesButton.setEnabled(true);
            getOKButton().setEnabled(true);
        } else {
            JOptionPane.showMessageDialog(this,
                                          "There are no cases in file",
                                          "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    /** Updates the numbers of test and training cases when the test fraction changes. */
    private void testFractionComboBoxActionPerformed() {
        float fraction = testFractionSpinner.getCurrentValue();
        float numTestDouble = (numCases * fraction) / 100.0f;
        int numTest = (int) (numTestDouble);
        int numTrain = numCases - numTest;
        setNumOfTestsTrainsAndFraction(numTest, numTrain, fraction);
    }
    
    private void setNumOfTestsTrainsAndFraction(int numTest, int numTrain, float fraction) {
        testNumberSpinner.executeWithoutListeners(() -> testNumberSpinner.setCurrentValue(numTest));
        trainNumberSpinner.executeWithoutListeners(() -> trainNumberSpinner.setCurrentValue(numTrain));
        testFractionSpinner.executeWithoutListeners(() -> testFractionSpinner.setCurrentValue(fraction));
    }
    
    /** Updates the number of test cases and the test fraction when the number of training cases changes. */
    private void trainNumberTextActionPerformed() {
        int numTrain = trainNumberSpinner.getCurrentValue();
        int numTest = numCases - numTrain;
        float fraction = (100.0f * numTest / numCases);
        setNumOfTestsTrainsAndFraction(numTest, numTrain, fraction);
    }
    
    /** Updates the number of training cases and the test fraction when the number of test cases changes. */
    private void testNumberTextActionPerformed() {
        int numTest = testNumberSpinner.getCurrentValue();
        int numTrain = numCases - numTest;
        float fraction = (100.0f * numTest / numCases);
        setNumOfTestsTrainsAndFraction(numTest, numTrain, fraction);
    }
    
    
    /**
     * Splits the dataset, asks where to save the test set and the training set, saves them and shows
     * the split. Returns {@code false}, keeping the dialog open, if the user cancels a save dialog.
     */
    @Override protected boolean doOkClickBeforeHide() throws Exception {
        SplitSetManager splitSetManager = new SplitSetManager(this.dbOpenerPanel.getDatabase());
        int numTest = testNumberSpinner.getCurrentValue();
        int numTrain = trainNumberSpinner.getCurrentValue();
        SplitSetManager.GenerationOrder generationOrder = randomCasesButton.isSelected() ? SplitSetManager.GenerationOrder.Random
                : firstCasesButton.isSelected() ? SplitSetManager.GenerationOrder.TestsFirst
                : SplitSetManager.GenerationOrder.TestsLast;
        
        sets = splitSetManager.generateTestSet(numTest, generationOrder);
        
        
        String casesDescription = casesDescription(generationOrder, numTest, numTrain, numCases);
        sets.setTitle("<html>The " + numCases + " cases in the original dataset have been split as follows:<ul>" + casesDescription + "</ul></html>");
        CaseDatabaseManager caseDbManager = new CaseDatabaseManager();
        
        String extension = FilenameUtils.getExtension(this.dbOpenerPanel.getDatabaseFile().getName());
        String name = FilenameUtils.getBaseName(this.dbOpenerPanel.getDatabaseFile().getName());
        File path = this.dbOpenerPanel.getDatabaseFile().getAbsoluteFile();
        
        this.testWriter.setSelectedFile(new File(path.getParentFile(), name + " - Test." + extension));
        if (this.testWriter.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return false;
        }
        var testFile = this.testWriter.getSelectedFile();
        
        this.trainWriter.setSelectedFile(new File(path.getParentFile(), name + " - Train." + extension));
        if (this.trainWriter.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return false;
        }
        var trainFile = this.trainWriter.getSelectedFile();
        
        ResultsDialog resultsDialog = new ResultsDialog(owner, sets);
        caseDbManager.getWriter(FilenameUtils.getExtension(testFile.getName())).save(testFile, sets.getTestDatabase());
        caseDbManager.getWriter(FilenameUtils.getExtension(trainFile.getName()))
                     .save(trainFile, sets.getTrainDatabase());
        
        resultsDialog.setVisible(true);
        this.setVisible(false);
        return super.doOkClickBeforeHide();
    }
    

    /**
     * Returns the items, in HTML, that say how many cases go to testing and to training, with their
     * percentages.
     */
    static String casesDescription(SplitSetManager.GenerationOrder generationOrder, int numTest, int numTrain,
                                   int numCases) {
        double testFraction = 100. * numTest / numCases;
        String test = numTest + String.format(Locale.ROOT, " (%.2f%%)", testFraction);
        String train = numTrain + String.format(Locale.ROOT, " (%.2f%%)", 100. - testFraction);
        return switch (generationOrder) {
            case TestsFirst -> "<li>The first " + test + " cases for testing.</li><li>" + train
                               + " cases for training.</li>";
            case TestsLast -> "<li>The last " + test + " cases for testing.</li><li>" + train
                              + " cases for training.</li>";
            case Random -> "<li>" + test + " randomly selected cases for testing.</li><li>" + train
                           + " remaining cases for training.</li>";
        };
    }
}
