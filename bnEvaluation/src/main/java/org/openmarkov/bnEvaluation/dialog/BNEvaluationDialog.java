/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.bnEvaluation.dialog;

import java.io.File;
import org.openmarkov.bnEvaluation.view.ErrorText;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.bnEvaluation.Coherence;
import org.openmarkov.bnEvaluation.NetEvaluator;
import org.openmarkov.bnEvaluation.NetworkDatabaseCoherence;
import org.openmarkov.bnEvaluation.component.DBOpenerPanel;
import org.openmarkov.bnEvaluation.component.MeasuresPanel;
import org.openmarkov.bnEvaluation.exceptions.NetworkIsNotEvaluable;
import org.openmarkov.bnEvaluation.measures.MeasuresSet;
import org.openmarkov.bnEvaluation.view.BackgroundEvaluation;
import org.openmarkov.core.developmentStaticAnalysis.ToCheck;
import org.openmarkov.core.exception.ProbNetParserException;
import org.openmarkov.core.io.format.annotation.NoReaderForFileException;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.gui.dialog.common.OkCancelDialog;
import org.openmarkov.gui.dialog.io.NetsIO;
import org.openmarkov.gui.dialog.io.NetworkOMFileChooser;
import org.openmarkov.gui.exception.CorruptNetworkFile;
import org.openmarkov.gui.window.MainPanel;

import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.GroupLayout;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.Frame;
import java.awt.event.ItemEvent;
import java.io.IOException;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Dialog where the user chooses a Bayesian network (the one open in the main window or one loaded
 * from a file), a dataset and the measures to compute. On OK it evaluates the network on the
 * dataset in the background, asks where to save the results as an Excel file, saves them and opens
 * that file.
 *
 * @author evillar
 */
public final class BNEvaluationDialog extends OkCancelDialog {
    
    private @Nullable ProbNet probNet = null;
    private CaseDatabase netdatabase = null;
    private Coherence coherence = null;
    
    private JTextPane modelNetTextPane;
    private JButton loadModelNetButton;
    private JRadioButton fromFileRadioButton;
    private JRadioButton fromOpenMarkovRadioButton;
    
    private final DBOpenerPanel dbOpenerPanel;
    private final MeasuresPanel measuresPanel;
    
    private boolean currentlyOpenNetIsElegible;
    private final Frame owner;
    
    public BNEvaluationDialog(Frame owner) {
        super(owner);
        this.owner = owner;
        this.setTitle("Bayesian network evaluation");
        this.setMinimumSize(new Dimension(480, 390));
        this.setLocationRelativeTo(owner);
        try {
            BNEvaluationDialog.checkNetworkEvaluability(MainPanel.getCurrentProbNet());
            this.currentlyOpenNetIsElegible = true;
        } catch (NetworkIsNotEvaluable ignored) {
            this.currentlyOpenNetIsElegible = false;
        }
        
        this.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        
        JPanel mainPanel = new JPanel();
        mainPanel.setBorder(new EmptyBorder(10, 10, 10, 10));
        mainPanel.setPreferredSize(new Dimension(840, 520));
        // add components with a BoxLayout
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.PAGE_AXIS));
        mainPanel.add(this.getProbNetPanel());
        this.dbOpenerPanel = new DBOpenerPanel(this);
        mainPanel.add(this.dbOpenerPanel);
        this.dbOpenerPanel.onOpen((databaseFile, database) -> this.checkMeasuresComponents(EnableMeasuresTriger.FromSettingDatabase));
        this.measuresPanel = new MeasuresPanel();
        this.measuresPanel.setEnabled(false);
        this.measuresPanel.allMeasureRelatedCheckboxes()
                          .forEach(metricCheckbox -> metricCheckbox.addChangeListener(e -> this.checkOkButton()));
        mainPanel.add(this.measuresPanel);
        this.add(mainPanel);
        JRadioButton buttonToClick = currentlyOpenNetIsElegible ? this.fromOpenMarkovRadioButton : this.fromFileRadioButton;
        buttonToClick.setSelected(true);
        this.pack();
        setSize(new Dimension(864, 585));
    }
    
    /**
     * Updates the dialog for the network open in the main window, unless it is already the chosen
     * network. "Network already open" is enabled only if that network is a Bayesian network; if that
     * option was selected or no network had been chosen, the open network is chosen when it is a
     * Bayesian network, and "Load net from file" is selected otherwise.
     */
    public void reload() {
        if (MainPanel.getCurrentProbNet() == this.probNet) {
            return;
        }
        try {
            BNEvaluationDialog.checkNetworkEvaluability(MainPanel.getCurrentProbNet());
            this.currentlyOpenNetIsElegible = true;
        } catch (NetworkIsNotEvaluable ignored) {
            this.currentlyOpenNetIsElegible = false;
        }
        this.fromOpenMarkovRadioButton.setEnabled(this.currentlyOpenNetIsElegible);
        if (this.fromOpenMarkovRadioButton.isSelected() || this.probNet == null) {
            if (currentlyOpenNetIsElegible) {
                this.fromOpenMarkovRadioButton.setSelected(true);
                setProbnetToMainPanelProbNet();
            } else {
                this.fromFileRadioButton.setSelected(true);
            }
        }
    }
    
    /**
     * Builds the "Choose Net" panel, where the user chooses between the network open in the main
     * window and a network loaded from a file.
     */
    private JPanel getProbNetPanel() {
        JPanel probNetPanel = new JPanel();
        probNetPanel.setBorder(BorderFactory.createTitledBorder("Choose Net"));
        probNetPanel.setPreferredSize(new Dimension(840, 100));
        //create the components
        this.fromFileRadioButton = new JRadioButton();
        this.fromOpenMarkovRadioButton = new JRadioButton();
        ButtonGroup modelNetButtonGroup = new ButtonGroup();
        modelNetButtonGroup.add(this.fromFileRadioButton);
        modelNetButtonGroup.add(this.fromOpenMarkovRadioButton);
        this.modelNetTextPane = new JTextPane();
        JScrollPane jScrollProbNetTextPane = new JScrollPane();
        this.loadModelNetButton = new JButton();
        
        // component properties
        this.fromFileRadioButton.setText("Load net from file");
        this.fromFileRadioButton.addItemListener(this::fromFileRadioButtonActionPerformed);
        this.fromFileRadioButton.setEnabled(true);
        this.fromOpenMarkovRadioButton.setText("Network already open");
        this.fromOpenMarkovRadioButton.addItemListener(this::fromOpenMarkovRadioButtonActionPerformed);
        this.fromOpenMarkovRadioButton.setEnabled(this.currentlyOpenNetIsElegible);
        
        this.modelNetTextPane.setEditable(false);
        this.modelNetTextPane.setEnabled(false);
        jScrollProbNetTextPane.setViewportView(this.modelNetTextPane);
        
        this.loadModelNetButton.setText("Open");
        this.loadModelNetButton.setEnabled(false);
        this.loadModelNetButton.addActionListener(e -> {
            try {
                this.loadModelNetButtonActionPerformed();
            } catch (NoReaderForFileException | ProbNetParserException | IOException | CorruptNetworkFile |
                     NetworkIsNotEvaluable ex) {
                // A bad file, an unsupported format or a non-evaluable network are expectable user
                // errors; report them and keep the dialog open instead of aborting the application.
                JOptionPane.showMessageDialog(this,
                                              "The network could not be loaded: " + ErrorText.of(ex),
                                              "Network error", JOptionPane.ERROR_MESSAGE);
            }
        });
        
        // add components to Panel with a GroupLayout
        GroupLayout layout = new GroupLayout(probNetPanel);
        probNetPanel.setLayout(layout);
        layout.setHorizontalGroup(layout.createParallelGroup()
                                        .addGroup(layout.createSequentialGroup()
                                                        .addGap(10)
                                                        .addComponent(this.fromOpenMarkovRadioButton))
                                        .addGroup(layout.createSequentialGroup()
                                                        .addGap(10)
                                                        .addComponent(this.fromFileRadioButton)
                                                        .addGap(10)
                                                        .addComponent(this.loadModelNetButton,
                                                                      GroupLayout.PREFERRED_SIZE, 90, GroupLayout.PREFERRED_SIZE))
                                        .addGroup(layout.createSequentialGroup()
                                                        .addGap(10)
                                                        .addComponent(jScrollProbNetTextPane)
                                                        .addGap(10)));
        layout.setVerticalGroup(layout.createSequentialGroup()
                                      .addComponent(this.fromOpenMarkovRadioButton)
                                      .addGap(5)
                                      .addGroup(layout.createParallelGroup()
                                                      .addComponent(this.fromFileRadioButton)
                                                      .addComponent(this.loadModelNetButton))
                                      .addGap(5)
                                      .addComponent(jScrollProbNetTextPane, GroupLayout.PREFERRED_SIZE, 22, GroupLayout.PREFERRED_SIZE)
                                      .addGap(5));
        return probNetPanel;
    }
    
    /**
     * Takes the network open in the main window of OpenMarkov when the "Network already open" radio
     * button is selected.
     */
    private void fromOpenMarkovRadioButtonActionPerformed(ItemEvent e) {
        if (e.getStateChange() != ItemEvent.SELECTED) {
            return;
        }
        setProbnetToMainPanelProbNet();
    }
    
    private void setProbnetToMainPanelProbNet() {
        this.probNet = MainPanel.getCurrentProbNet();
        this.checkMeasuresComponents(EnableMeasuresTriger.FromSettingProbNet);
    }
    
    /**
     * Enables the Open button while "Load net from file" is selected; selecting it discards the
     * chosen network until a file is opened.
     */
    private void fromFileRadioButtonActionPerformed(ItemEvent e) {
        this.modelNetTextPane.setText(null);
        this.loadModelNetButton.setEnabled(e.getStateChange() == ItemEvent.SELECTED);
        if (e.getStateChange() != ItemEvent.SELECTED) {
            return;
        }
        this.probNet = null;
        this.checkMeasuresComponents(EnableMeasuresTriger.FromSettingProbNet);
    }
    
    /**
     * Lets the user choose a network file, opens it and checks that it can be evaluated; then
     * {@link #checkMeasuresComponents} checks its coherence with the dataset and enables the
     * measures.
     */
    private void loadModelNetButtonActionPerformed() throws NoReaderForFileException, ProbNetParserException, IOException, CorruptNetworkFile, NetworkIsNotEvaluable {
        NetworkOMFileChooser modelNetFileChooser = new NetworkOMFileChooser(); // COMMON_NETWORK_FILE_CHOOSER;
        //modelNetFileChooser.setDialogTitle(stringDatabase.getString("OpenNetwork.Title));
        if (modelNetFileChooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        String filePath = modelNetFileChooser.getSelectedFile().getAbsolutePath();
        ProbNet newNetwork = NetsIO.openNetworkFile(filePath).probNet();
        BNEvaluationDialog.checkNetworkEvaluability(newNetwork);
        this.probNet = newNetwork;
        this.modelNetTextPane.setText(this.probNet.getName());
        this.checkMeasuresComponents(EnableMeasuresTriger.FromSettingProbNet);
    }
    
    /**
     * Checks that the network exists and is a Bayesian network.
     *
     * @throws NetworkIsNotEvaluable if {@code networkToEvaluate} is {@code null} or not a Bayesian
     *                               network
     */
    private static void checkNetworkEvaluability(ProbNet networkToEvaluate) throws NetworkIsNotEvaluable {
        //check that it is a Bayesian network and that it has defined potentials
        if (networkToEvaluate == null || !(networkToEvaluate.getNetworkType() instanceof BayesianNetworkType)) {
            throw new NetworkIsNotEvaluable(networkToEvaluate);
        }
        @ToCheck(reasonKind = ToCheck.ReasonKind.PROBABLE_BUG, reasonDescription =
                "getPotentials always give a not null value. Did this mean to check whether the potentials list" +
                        "has a size superior to 0?")
        List<Potential> tabla = networkToEvaluate.getPotentials();
        if (tabla == null) {
            throw new NetworkIsNotEvaluable(networkToEvaluate);
        }
    }
    
    enum EnableMeasuresTriger {
        FromSettingProbNet,
        FromSettingDatabase,
    }
    
    /**
     * When both a network and a dataset are loaded, checks their coherence: it enables the measures
     * (with a warning if the coherence is weak) or, if there is no coherence, warns and discards the
     * network or the dataset that was just set. Otherwise it disables the measures and the OK button.
     *
     * @param trigger whether a network or a dataset was just set
     */
    private void checkMeasuresComponents(EnableMeasuresTriger trigger) {
        if (this.dbOpenerPanel.getDatabase() != null && this.probNet != null) {
            this.coherence = this.isConsistentProbNetCase();
            switch (this.coherence) {
                case STRONG -> this.measuresPanel.setEnabled(true);
                case WEAK -> {
                    JOptionPane.showMessageDialog(this,
                                                  "Weak coherence between network and dataset variables",
                                                  "Warning", JOptionPane.WARNING_MESSAGE);
                    this.measuresPanel.setEnabled(true);
                }
                case ZERO -> {
                    JOptionPane.showMessageDialog(this,
                                                  "There are not enough variables in database",
                                                  "Warning", JOptionPane.WARNING_MESSAGE);
                    switch (trigger) {
                        case FromSettingProbNet -> {
                            this.probNet = null;
                            this.modelNetTextPane.setText(null);
                        }
                        case FromSettingDatabase -> this.dbOpenerPanel.removeCurrentDB();
                    }
                }
            }
            this.checkOkButton();
            return;
        }
        this.measuresPanel.setEnabled(false);
        this.getOKButton().setEnabled(false);
    }
    
    private void checkOkButton() {
        boolean aMeasureIsSelected = this.measuresPanel.allMeasureRelatedCheckboxes()
                                                       .anyMatch(AbstractButton::isSelected);
        this.getOKButton()
            .setEnabled(aMeasureIsSelected && this.dbOpenerPanel.getDatabase() != null && this.probNet != null);
    }
    
    /**
     * Analyses the coherence between the network and the loaded database (delegating the pure
     * analysis to {@link NetworkDatabaseCoherence}), reports the outcome to the user, refreshes the
     * classification combo box and, when at least two variables match, stores the translated
     * database used for evaluation.
     *
     * @return the coherence level between the network and the database
     */
    private Coherence isConsistentProbNetCase() {
        NetworkDatabaseCoherence.Result result =
                NetworkDatabaseCoherence.analyze(this.probNet, this.dbOpenerPanel.getDatabase());
        if (!result.variablesWithIncompatibleStates().isEmpty()) {
            this.measuresPanel.changeVariables(Collections.emptyList());
            for (Variable incompatible : result.variablesWithIncompatibleStates()) {
                JOptionPane.showMessageDialog(this,
                                              "Dataset variable: " + incompatible.getName() +
                                                      " contains no-defined states in the network variable",
                                              "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
        this.measuresPanel.changeVariables(
                result.level() == Coherence.ZERO ? Collections.emptyList() : result.matchedVariableNames());
        if (!result.variablesNotInDatabase().isEmpty()) {
            JOptionPane.showMessageDialog(this, noticeOfTheVariablesNotIn(result.variablesNotInDatabase()),
                                          "Information", JOptionPane.INFORMATION_MESSAGE);
        }
        if (result.netDatabase() != null) {
            this.netdatabase = result.netDatabase();
        }
        return result.level();
    }
    
    /**
     * Checks the selection of measures, then evaluates the network in the background and lets the
     * user save the results; the dialog hides itself once they are saved. Always returns
     * {@code false}, so the dialog stays open meanwhile.
     */
    @Override
    protected boolean doOkClickBeforeHide() {
        boolean aMeasureIsSeleteced = this.measuresPanel.allMeasureRelatedCheckboxes()
                                                        .anyMatch(AbstractButton::isSelected);
        if (!aMeasureIsSeleteced) {
            JOptionPane.showMessageDialog(this,
                                          "There are no measures selected",
                                          "Error", JOptionPane.ERROR_MESSAGE);
            return false;
        }
        String measuresError = this.measuresPanel.validateSelection(this.netdatabase);
        if (measuresError != null) {
            JOptionPane.showMessageDialog(this, measuresError,
                                          "Invalid selection", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        String title = "Evaluation of the " + this.probNet.getName() + " network";
        MeasuresSet measuresSet = this.measuresPanel.measuresSet(title, this.coherence, this.netdatabase);
        NetEvaluator evaluator = new NetEvaluator(this.probNet, this.netdatabase, measuresSet);
        // Run off the event-dispatch thread so the window stays responsive (indeterminate progress + cancel).
        BackgroundEvaluation.run(this.owner, "Evaluation",
                                 progress -> evaluator.runEvaluator(),
                                 measures -> {
                                     File file;
                                     try {
                                         file = new ResultsDialog(this.owner, measures).exportButtonActionPerformed();
                                     } catch (IOException e) {
                                         // As the export button of the results: this window stays, to choose another file
                                         JOptionPane.showMessageDialog(this,
                                                 "The results could not be exported: " + ErrorText.of(e),
                                                 "Export error", JOptionPane.ERROR_MESSAGE);
                                         return;
                                     }
                                     if (file == null) {
                                         return;
                                     }
                                     String notice = noticeIfItCannotBeOpened(file, BNEvaluationDialog::openWithTheDesktop);
                                     if (notice != null) {
                                         JOptionPane.showMessageDialog(this, notice, "Results saved",
                                                                       JOptionPane.INFORMATION_MESSAGE);
                                     }
                                     this.setVisible(false);
                                 });
        return false;
    }

    /** Something that opens a file for the user to see it. */
    @FunctionalInterface interface FileOpener {
        void open(File file) throws IOException;
    }

    /** Opens the file with the program the system has for it. */
    private static void openWithTheDesktop(File file) throws IOException {
        if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
            throw new UnsupportedOperationException("the system cannot open files");
        }
        Desktop.getDesktop().open(file);
    }

    /**
     * Opens the file with {@code opener}. Returns {@code null} if it opens; if it cannot, returns the
     * notice that says where the results are.
     */
    static @Nullable String noticeIfItCannotBeOpened(File file, FileOpener opener) {
        try {
            opener.open(file);
            return null;
        } catch (IOException | UnsupportedOperationException e) {
            return "The results were saved in " + file.getAbsolutePath() + ", but the file could not be opened: "
                   + ErrorText.of(e);
        }
    }

    /** Returns the notice, in HTML, that lists the names of {@code variables}, sorted, each on its line. */
    static String noticeOfTheVariablesNotIn(Collection<Variable> variables) {
        return "<html>The following variable(s) are not included in the dataset:<ul>"
               + variables.stream()
                          .map(Variable::getName)
                          .sorted()
                          .map(name -> "<li>" + name.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                                       + "</li>")
                          .collect(Collectors.joining())
               + "</ul></html>";
    }
}
