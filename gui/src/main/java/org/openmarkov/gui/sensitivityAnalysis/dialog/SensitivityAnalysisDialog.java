/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.sensitivityAnalysis.dialog;

import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.NotSupportedOperationException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.gui.configuration.GUIColors;
import org.openmarkov.gui.dialog.ExceptionDialog;
import org.openmarkov.gui.dialog.common.OkCancelDialog;
import org.openmarkov.gui.loader.element.OpenMarkovLogoIcon;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.sensitivityanalysis.exceptions.ScopeException;
import org.openmarkov.sensitivityanalysis.exceptions.UncertainParameterException;
import org.openmarkov.sensitivityanalysis.model.AnalysisType;
import org.openmarkov.sensitivityanalysis.model.ParameterType;
import org.openmarkov.sensitivityanalysis.model.SensitivityAnalysisConfiguration;

import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ScrollPaneConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Observable;
import java.util.Observer;

/**
 * Dialog where the user chooses the type of sensitivity analysis, its uncertain parameters, the variation of each axis,
 * the scope and the number of iterations or simulations. Pressing OK runs the analysis and opens a dialog with its
 * results, while this dialog stays open; Cancel also closes the dialogs with results.
 *
 * @author gobispo
 * @author jperez-martin
 */
public class SensitivityAnalysisDialog extends OkCancelDialog implements Observer {
    
    /**
     * Sensitivity analysis controller
     */
    private SensitivityAnalysisController controller;
    
    /**
     * GUI Label with the number of iterations or simulations required
     */
    private JLabel numberOfIterationsLabel;
    
    /**
     * GUI Label that says whether that number counts iterations or simulations
     */
    private JLabel iterationsOrSimulationsLabel;
    
    /**
     * Main panel of the dialog, inside a scroll pane
     */
    private JPanel mainPanel;

    /** The one on screen: the scenario is refreshed on it before each analysis. */
    private ScopePanel scopePanel;
    
    /**
     * Panel with the variation of each axis
     */
    private AxisVariationPanel axisVariationPanel;
    
    /**
     * Network name panel
     */
    private JPanel networkNamePanel;
    
    /**
     * Font of OpenMarkov
     */
    private Font openMarkovFont;
    
    /**
     * Analysis type selector
     */
    private JComboBox<String> analysisTypeSelector;
    
    /**
     * Panel with the number of iterations/simulations controls
     */
    private JPanel iterationSimulationsPanel;
    
    /** Every number with these digits fits in a long. */
    private static final int MAX_DIGITS_OF_THE_SEED = 18;
    private JTextField numSimulationsTextField;
    
    private JCheckBox chkUseMultiThreading;
    private JTextField seedTextField;
    /** What the multithreading box had before a seed switched it off. */
    private boolean multithreadingWithoutSeed = true;
    
    private StringDatabase stringDatabase = StringDatabase.getUniqueInstance();
    
    /**
     * Builds the dialog, not modal; its contents are built only when {@code controller} has a network. It also sets
     * US English as the default locale of the Java virtual machine, so that numbers are written with a dot.
     *
     * @param owner window that owns the dialog.
     */
    public SensitivityAnalysisDialog(Window owner, SensitivityAnalysisController controller) {
        super(owner);
        this.setTitle(stringDatabase.getString("SensitivityAnalysis.Title"));
        this.setModal(false);
        this.setResizable(true);
        this.controller = controller;
        controller.getSensitivityAnalysisModel().addObserver(this);
        
        setIconImage(OpenMarkovLogoIcon.getUniqueInstance().getOpenMarkovLogoIconImage16());
        
        for (ActionListener actionListener : getOKButton().getActionListeners()) {
            getOKButton().removeActionListener(actionListener);
        }
        getOKButton().addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                try {
                    doOkClick();
                } catch (NonProjectablePotentialException | IncompatibleEvidenceException |
                         NotSupportedOperationException | NotEvaluableNetworkException.NotApplicableNetwork |
                         NotEvaluableNetworkException.UnsatisfiedConstraints | ConstraintViolatedException ex) {
                    throw new UnrecoverableException(ex);
                }
            }
        });
        
        // Set locale "." as decimal separator
        Locale.setDefault(new Locale("en", "US"));
        
        mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.PAGE_AXIS));
        
        // Scrolling panel containing main panel
        JScrollPane jScrollPane = new JScrollPane(mainPanel);
        jScrollPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        jScrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        
        // Panel show
        getComponentsPanel().add(jScrollPane);
        
        openMarkovFont = MainGUI.INSTANCE.mainPanel.getFont();
        
        if (controller.getProbNet() != null) {
            getContentFrame();
        }
        
        // Center dialog
        Toolkit toolkit = Toolkit.getDefaultToolkit();
        Dimension screenSize = toolkit.getScreenSize();
        int x = (screenSize.width - this.getWidth()) / 2;
        int y = (screenSize.height - this.getHeight()) / 2;
        this.setLocation(x, y);
    }
    
    /**
     * Rebuilds the contents of the dialog for the selected analysis type. If the network has fewer uncertain
     * parameters than that type needs, or the type needs a decision and the network has none, it shows the error and
     * disables OK.
     */
    public void getContentFrame() {
        mainPanel.setVisible(false);
        mainPanel.removeAll();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.PAGE_AXIS));
        mainPanel.add(getNetworkNamePanel());
        mainPanel.add(getAnalysisTypePanel());
        
        int required = controller.getConfiguration().requiredUncertainParameters();
        if (controller.getUncertainParameters().size() < required) {
            ExceptionDialog.show(new UncertainParameterException.FewUncertainParameters(required, controller.getUncertainParameters()
                                                                                                     .size()));
            getOKButton().setEnabled(false);
        } else if (!controller.getConfiguration().isCanBeGlobal() && !controller.getConfiguration().isCanBeDecision()) {
            ExceptionDialog.show(new ScopeException.NoDecisionInTheNetwork(analysisTypeSelector.getSelectedItem()
                                                                                               .toString()));
            getOKButton().setEnabled(false);
        } else {
            ParametersPanel parametersPanel = new ParametersPanel(controller);
            mainPanel.add(parametersPanel);
            mainPanel.add(getAxisVariationPanel());
            mainPanel.add(getScopePanel());
            mainPanel.add(getProbabilityAbovePanel());
            mainPanel.add(getIterationsSimulationsRequiredPanel());
            getOKButton().setEnabled(true);
        }
        mainPanel.setVisible(true);
        this.pack();
    }
    
    /**
     * Gets/builds the panel with the network name
     *
     * @return network name panel
     */
    public JPanel getNetworkNamePanel() {
        if (networkNamePanel == null) {
            networkNamePanel = new JPanel();
            networkNamePanel.setLayout(new FlowLayout(FlowLayout.LEFT));
            JLabel networkLabel = new JLabel(stringDatabase.getString("SensitivityAnalysis.General.Network"));
            networkLabel.setFont(openMarkovFont.deriveFont(openMarkovFont.getStyle() | Font.BOLD));
            JLabel networkName = new JLabel(controller.getProbNet().getName());
            networkName.setFont(openMarkovFont.deriveFont(openMarkovFont.getStyle() | Font.BOLD));
            networkNamePanel.add(networkLabel);
            networkNamePanel.add(networkName);
        }
        return networkNamePanel;
    }
    
    /**
     * Gets/builds the panel with the analysis type controls
     *
     * @return analysis type panel
     */
    public JPanel getAnalysisTypePanel() {
        
        AnalysisType analysisType = controller.getSensitivityAnalysisModel().getAnalysisType();
        JPanel analysisTypePanel = new JPanel();
        analysisTypePanel.setLayout(new FlowLayout(FlowLayout.LEFT));
        
        JLabel analysisTypeLabel = new JLabel(stringDatabase.getString("SensitivityAnalysis.Type.Title"));
        analysisTypePanel.add(analysisTypeLabel);
        
        analysisTypeSelector = new JComboBox<>();
        List<String> filteredTypes = getFilteredTypes();
        for (String type : filteredTypes) {
            analysisTypeSelector.addItem(type);
        }
        if (analysisType != null) {
            analysisTypeSelector.setSelectedItem(stringDatabase.getString(analysisType.toString()));
            updateFlags();
        } else {
            analysisTypeSelector.setSelectedIndex(0);
            updateFlags();
            reloadFrame();
        }
        
        analysisTypeSelector.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                AnalysisType analysisType = controller.getSensitivityAnalysisModel().getAnalysisType();
                if (!analysisTypeSelector.getSelectedItem().toString().equals(analysisType.toString())) {
                    updateFlags();
                    reloadFrame();
                }
            }
        });
        
        analysisTypePanel.add(analysisTypeSelector);
        
        if (controller.getConfiguration().isDeterministic()) {
            JLabel analysisPointsPerParameterLabel = new JLabel(
                    stringDatabase.getString("SensitivityAnalysis.General.PointsPerParameter"));
            analysisTypePanel.add(analysisPointsPerParameterLabel);
            
            JComboBox<Integer> pointPerParameterSelector = new JComboBox<>();
            pointPerParameterSelector.addItem(10);
            pointPerParameterSelector.addItem(20);
            pointPerParameterSelector.addItem(50);
            pointPerParameterSelector.addItem(100);
            pointPerParameterSelector.addActionListener(new ActionListener() {
                @Override @SuppressWarnings("unchecked") public void actionPerformed(ActionEvent e) {
                    JComboBox<Integer> pointPerParameterSelector = (JComboBox<Integer>) e.getSource();
                    controller.getSensitivityAnalysisModel()
                              .setNumberOfIterationsSimulations((Integer) pointPerParameterSelector.getSelectedItem());
                }
            });
            pointPerParameterSelector.setSelectedItem(50);
            pointPerParameterSelector.setBackground(GUIColors.SensitivityAnalysis.POINT_PER_PARAMETER_BACKGROUND.getColor());
            pointPerParameterSelector.setEditable(true);
            
            analysisTypePanel.add(pointPerParameterSelector);
        } else {
            JLabel numSimulationsLabel = new JLabel(
                    stringDatabase.getString("SensitivityAnalysis.General.Simulations"));
            analysisTypePanel.add(numSimulationsLabel);
            
            numSimulationsTextField = new JTextField(8);
            numSimulationsTextField.addActionListener(new ActionListener() {
                @Override public void actionPerformed(ActionEvent e) {
                    JTextField numSimulationsTextField = (JTextField) e.getSource();
                    controller.getSensitivityAnalysisModel()
                              .setNumberOfIterationsSimulations(Integer.parseInt(numSimulationsTextField.getText()));
                }
            });
            
            numSimulationsTextField.addKeyListener(new KeyAdapter() {
                @Override public void keyTyped(KeyEvent e) {
                    char c = e.getKeyChar();
                    if (!Character.isDigit(c)) {
                        e.consume();
                    }
                }
            });
            
            numSimulationsTextField.setText("1000");
            controller.getSensitivityAnalysisModel()
                      .setNumberOfIterationsSimulations(Integer.parseInt(numSimulationsTextField.getText()));
            
            analysisTypePanel.add(numSimulationsTextField);
            
            chkUseMultiThreading = new JCheckBox(
                    stringDatabase.getString("SensitivityAnalysis.General.Multithreading"));
            chkUseMultiThreading.setSelected(true);
            controller.getSensitivityAnalysisModel()
                      .setMultithreading(chkUseMultiThreading.isSelected());
            
            analysisTypePanel.add(chkUseMultiThreading);
            
            String seedTooltip = stringDatabase.getString("SensitivityAnalysis.General.Seed.Tooltip");
            JLabel seedLabel = new JLabel(stringDatabase.getString("SensitivityAnalysis.General.Seed"));
            seedLabel.setToolTipText(seedTooltip);
            analysisTypePanel.add(seedLabel);
            seedTextField = new JTextField(8);
            seedTextField.setName("seedTextField");
            seedTextField.setToolTipText(seedTooltip);
            seedTextField.addKeyListener(new KeyAdapter() {
                @Override public void keyTyped(KeyEvent e) {
                    if (!Character.isDigit(e.getKeyChar()) || seedTextField.getText().length() >= MAX_DIGITS_OF_THE_SEED) {
                        e.consume();
                    }
                }
            });
            seedTextField.getDocument().addDocumentListener(new DocumentListener() {
                @Override public void insertUpdate(DocumentEvent e) {
                    seedChanged();
                }
                
                @Override public void removeUpdate(DocumentEvent e) {
                    seedChanged();
                }
                
                @Override public void changedUpdate(DocumentEvent e) {
                    seedChanged();
                }
            });
            analysisTypePanel.add(seedTextField);
        }
        
        return analysisTypePanel;
    }
    
    /**
     * Updates the frame
     */
    private void reloadFrame() {
        // Reload the frame
        getContentFrame();
    }
    
    /**
     * Update the configuration flags of the selected analysis type
     */
    private void updateFlags() {
        AnalysisType analysisType = controller.getSensitivityAnalysisModel().getAnalysisType();
        SensitivityAnalysisConfiguration config = controller.getConfiguration();
        String selectedItem = analysisTypeSelector.getSelectedItem().toString();
        
        if (selectedItem.equals(stringDatabase.getString(AnalysisType.TORNADO_SPIDER.toString()))) {
            analysisType = AnalysisType.TORNADO_SPIDER;
            config.setIsDeterministic(true);
            config.setIsBiaxial(false);
            config.setParameterType(ParameterType.MULTI_PARAMETER);
            config.setCanBeGlobal(true);
            config.setCanBeDecision(true);
        } else if (selectedItem.equals(stringDatabase.getString(AnalysisType.PLOT.toString()))) {
            analysisType = AnalysisType.PLOT;
            config.setIsDeterministic(true);
            config.setIsBiaxial(false);
            config.setParameterType(ParameterType.ONE_PARAMETER);
            config.setCanBeGlobal(true);
            config.setCanBeDecision(true);
        } else if (selectedItem.equals(stringDatabase.getString(AnalysisType.MAP.toString()))) {
            analysisType = AnalysisType.MAP;
            config.setIsDeterministic(true);
            config.setIsBiaxial(true);
            config.setParameterType(ParameterType.ONE_PARAMETER);
            config.setCanBeGlobal(true);
            config.setCanBeDecision(true);
        } else if (selectedItem.equals(stringDatabase.getString(AnalysisType.ACCEPTABILITY.toString()))) {
            analysisType = AnalysisType.ACCEPTABILITY;
            config.setIsDeterministic(false);
            config.setIsBiaxial(false);
            config.setParameterType(ParameterType.ONE_PARAMETER);
            config.setCanBeGlobal(false);
            config.setCanBeDecision(true);
        } else if (selectedItem.equals(stringDatabase.getString(AnalysisType.EVPI.toString()))) {
            analysisType = AnalysisType.EVPI;
            config.setIsDeterministic(false);
            config.setIsBiaxial(false);
            config.setParameterType(ParameterType.ONE_PARAMETER);
            config.setCanBeGlobal(true);
            config.setCanBeDecision(false);
        } else if (selectedItem.equals(stringDatabase.getString(AnalysisType.SPIDER_CE.toString()))) {
            analysisType = AnalysisType.SPIDER_CE;
            config.setIsDeterministic(true);
            config.setIsBiaxial(false);
            config.setParameterType(ParameterType.MULTI_PARAMETER);
            config.setCanBeGlobal(false);
            config.setCanBeDecision(true);
        } else if (selectedItem.equals(stringDatabase.getString(AnalysisType.ACCEPTABILITY_CURVE.toString()))) {
            analysisType = AnalysisType.ACCEPTABILITY_CURVE;
            config.setIsDeterministic(false);
            config.setIsBiaxial(false);
            config.setParameterType(ParameterType.NO_PARAMETER);
            config.setCanBeGlobal(false);
            config.setCanBeDecision(true);
        } else if (selectedItem.equals(stringDatabase.getString(AnalysisType.CEPLANE.toString()))) {
            analysisType = AnalysisType.CEPLANE;
            config.setIsDeterministic(false);
            config.setIsBiaxial(false);
            config.setParameterType(ParameterType.NO_PARAMETER);
            config.setCanBeGlobal(false);
            config.setCanBeDecision(true);
        }
        
        // Without decisions, the scope can only be global: the scope panel would choose a decision that is not there
        if (controller.getProbNet().getNodes(NodeType.DECISION).isEmpty()) {
            config.setCanBeDecision(false);
        }
        controller.getSensitivityAnalysisModel().setAnalysisType(analysisType);
    }
    
    /**
     * Gets the names of the analysis types offered: tornado/spider, plot and map for a unicriterion analysis;
     * cost-effectiveness plane and cost-effectiveness spider otherwise.
     *
     * @return Strings of filtered types
     */
    public List<String> getFilteredTypes() {
        List<String> filteredTypes = new ArrayList<>();
        if (controller.getConfiguration().isUnicriterion()) {
            filteredTypes.add(stringDatabase.getString(AnalysisType.TORNADO_SPIDER.toString()));
            filteredTypes.add(stringDatabase.getString(AnalysisType.PLOT.toString()));
            filteredTypes.add(stringDatabase.getString(AnalysisType.MAP.toString()));
            //filteredTypes.add(stringDatabase.getValuesInAString(AnalysisType.ACCEPTABILITY.toString()));
            //filteredTypes.add(stringDatabase.getValuesInAString(AnalysisType.EVPI.toString()));
        } else {
            filteredTypes.add(stringDatabase.getString(AnalysisType.CEPLANE.toString()));
            filteredTypes.add(stringDatabase.getString(AnalysisType.SPIDER_CE.toString()));
            //filteredTypes.add(stringDatabase.getValuesInAString(AnalysisType.EVPI.toString()));
        }
        
        return filteredTypes;
    }
    
    /**
     * Builds the axis variation panel
     *
     * @return axis variation panel
     */
    public AxisVariationPanel getAxisVariationPanel() {
        axisVariationPanel = new AxisVariationPanel(controller);
        return axisVariationPanel;
    }
    
    /**
     * Returns the scope panel, building it on the first call
     *
     * @return scope panel
     */
    public ScopePanel getScopePanel() {
        if (scopePanel == null) {
            scopePanel = new ScopePanel(controller);
        }
        return scopePanel;
    }
    
    /**
     * Builds the panel where the user chooses whether a probability above one is ignored or raises an error; the
     * choice is stored in the model
     *
     * @return ProbabilityAbove panel
     */
    public JPanel getProbabilityAbovePanel() {
        JPanel probabilityAbovePanel = new JPanel();
        probabilityAbovePanel.setLayout(new FlowLayout(FlowLayout.LEFT));
        
        probabilityAbovePanel
                .add(new JLabel(stringDatabase.getString("SensitivityAnalysis.General.ProbabilityAboveOne")));
        
        JComboBox<String> probabilityAboveOneSelector = new JComboBox<>();
        probabilityAboveOneSelector.addItem(stringDatabase.getString("SensitivityAnalysis.General.Ignore"));
        probabilityAboveOneSelector.addItem(stringDatabase.getString("SensitivityAnalysis.General.ThrowError"));
        probabilityAboveOneSelector.addActionListener(new ActionListener() {
            @Override @SuppressWarnings("unchecked") public void actionPerformed(ActionEvent e) {
                JComboBox<String> selector = (JComboBox<String>) e.getSource();
                controller.getSensitivityAnalysisModel()
                          .setThrowErrorMessageIfProbAboveOne(
                                  selector.getSelectedItem()
                                          .equals(stringDatabase.getString("SensitivityAnalysis.General.ThrowError")));
            }
        });
        probabilityAbovePanel.add(probabilityAboveOneSelector);
        
        return probabilityAbovePanel;
    }
    
    /**
     * Builds the iterations/simulations required panel
     *
     * @return iterations/simulations panel
     */
    public JPanel getIterationsSimulationsRequiredPanel() {
        iterationSimulationsPanel = new JPanel();
        iterationSimulationsPanel.setLayout(new FlowLayout(FlowLayout.CENTER));
        
        numberOfIterationsLabel = new JLabel(String.valueOf(0));
        iterationSimulationsPanel.add(numberOfIterationsLabel);
        
        iterationsOrSimulationsLabel = new JLabel(
                stringDatabase.getString("SensitivityAnalysis.General.IterationsRequired"));
        iterationSimulationsPanel.add(iterationsOrSimulationsLabel);
        
        updateIterationsSimulations();
        
        return iterationSimulationsPanel;
    }
    
    /**
     * Update the number of iterations/simulations given the number of parameters and the selected number of iterations/simulations
     */
    private void updateIterationsSimulations() {
        // Set number of iterations
        if (controller.getConfiguration().isDeterministic()) {
            int numIterations = 0;
            
            int numSelectedParametersXAxis;
            if (controller.getSensitivityAnalysisModel().getSelectedUncertainParametersXAxis() != null) {
                numSelectedParametersXAxis = controller.getSensitivityAnalysisModel()
                                                       .getSelectedUncertainParametersXAxis().size();
                numIterations = numSelectedParametersXAxis * controller.getSensitivityAnalysisModel()
                                                                       .getNumberOfIterationsSimulations();
            }
            
            if (controller.getConfiguration().isBiaxial()) {
                int numSelectedParametersYAxis = 1;
                if (controller.getSensitivityAnalysisModel().getSelectedUncertainParametersYAxis() != null) {
                    numSelectedParametersYAxis = controller.getSensitivityAnalysisModel()
                                                           .getSelectedUncertainParametersYAxis().size();
                    numSelectedParametersYAxis *= controller.getSensitivityAnalysisModel()
                                                            .getNumberOfIterationsSimulations();
                }
                
                numIterations *= numSelectedParametersYAxis;
            }
            
            numberOfIterationsLabel.setText(String.valueOf(numIterations));
            iterationsOrSimulationsLabel
                    .setText(stringDatabase.getString("SensitivityAnalysis.General.IterationsRequired"));
        } else {
            // Set number of simulations
            int numSimulations = controller.getSensitivityAnalysisModel().getNumberOfIterationsSimulations();
            numberOfIterationsLabel.setText(String.valueOf(numSimulations));
            iterationsOrSimulationsLabel
                    .setText(stringDatabase.getString("SensitivityAnalysis.General.SimulationsRequired"));
        }
    }
    
    /** With a seed, multithreading is switched off and cannot be chosen; without it, the box is as it was. */
    private void seedChanged() {
        boolean hasSeed = seedOf(seedTextField.getText()) != null;
        if (hasSeed && chkUseMultiThreading.isEnabled()) {
            multithreadingWithoutSeed = chkUseMultiThreading.isSelected();
        }
        chkUseMultiThreading.setSelected(!hasSeed && multithreadingWithoutSeed);
        chkUseMultiThreading.setEnabled(!hasSeed);
    }
    
    /** @return the seed written in {@code text}, or null if {@code text} is not a number of up to 18 digits */
    public static Long seedOf(String text) {
        String digits = text.trim();
        return digits.matches("\\d{1," + MAX_DIGITS_OF_THE_SEED + "}") ? Long.valueOf(digits) : null;
    }
    
    /**
     * Checks the variations of the axes, reads again the findings before the resolution and the scenario, stores in the
     * model the number of simulations, the multithreading choice and the seed of a probabilistic analysis, and runs
     * the analysis with those findings plus, with a decision scope, those of the scenario. If a variation is wrong, it
     * shows why and runs nothing.
     */
    protected void doOkClick() throws NonProjectablePotentialException, IncompatibleEvidenceException, NotSupportedOperationException, NotEvaluableNetworkException.NotApplicableNetwork, NotEvaluableNetworkException.UnsatisfiedConstraints, ConstraintViolatedException {
        String invalidVariation = axisVariationPanel == null ? null : axisVariationPanel.problemWithTheVariations();
        if (invalidVariation != null) {
            JOptionPane.showMessageDialog(this, invalidVariation,
                                          stringDatabase.getString("SensitivityAnalysis.Axis.Invalid"),
                                          JOptionPane.ERROR_MESSAGE);
            return;
        }
        // This dialog stays open between analyses, so the user may have set evidence in the network
        // since the scenario was built. Both are read again before they are mixed.
        controller.readPreResolutionEvidenceFromNetwork();
        if (scopePanel != null) {
            scopePanel.refreshScenarioFromEvidence();
        }
        if (!controller.getConfiguration().isDeterministic()) {
            controller.getSensitivityAnalysisModel()
                      .setNumberOfIterationsSimulations(Integer.parseInt(numSimulationsTextField.getText()));
            controller.getSensitivityAnalysisModel()
                      .setMultithreading(chkUseMultiThreading.isSelected());
            controller.getSensitivityAnalysisModel().setSeed(seedOf(seedTextField.getText()));
        }
        EvidenceCase evidence = new EvidenceCase(controller.getPreResolutionEvidence());
        if (this.controller.getSensitivityAnalysisModel().getDecisionVariable() != null
                && this.controller.getSensitivityAnalysisModel().getSelectedScenario() != null) {
            for (Finding finding : controller.getSensitivityAnalysisModel().getSelectedScenario()) {
                evidence.addFinding(finding);
            }
        }
        controller.runAnalysis(evidence);
    }
    
    @Override protected void doCancelClickBeforeHide() {
        controller.closeAllPlots();
    }
    
    @Override
    public void update(Observable o, Object arg) {
        if (iterationSimulationsPanel != null) {
            updateIterationsSimulations();
        }
    }
}
