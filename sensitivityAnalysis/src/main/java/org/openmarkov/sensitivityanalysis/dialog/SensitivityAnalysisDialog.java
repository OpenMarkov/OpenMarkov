/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.sensitivityanalysis.dialog;

import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.NotSupportedOperationException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.modelUncertainty.UncertainParameter;
import org.openmarkov.gui.configuration.GUIColors;
import org.openmarkov.gui.dialog.ExceptionDialog;
import org.openmarkov.gui.dialog.common.OkCancelDialog;
import org.openmarkov.gui.loader.element.OpenMarkovLogoIcon;
import org.openmarkov.sensitivityanalysis.exceptions.ScopeException;
import org.openmarkov.sensitivityanalysis.exceptions.UncertainParameterException;
import org.openmarkov.sensitivityanalysis.model.AnalysisType;
import org.openmarkov.sensitivityanalysis.model.ParameterType;
import org.openmarkov.sensitivityanalysis.model.SensitivityAnalysisConfiguration;
import org.openmarkov.sensitivityanalysis.model.SensitivityAnalysisModel;

import javax.swing.UIManager;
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
    
    /** The one on screen: it is built again before each analysis with the parameters the network has then. */
    private ParametersPanel parametersPanel;
    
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
    private JComboBox<Integer> pointsPerParameterSelector;
    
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
                         NotEvaluableNetworkException.UnsatisfiedConstraints | ConstraintViolatedException |
                         UncertainParameterException.ProbabilityAboveOne ex) {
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
        
        openMarkovFont = UIManager.getFont("Panel.font");
        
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
            parametersPanel = new ParametersPanel(controller);
            mainPanel.add(parametersPanel);
            mainPanel.add(getAxisVariationPanel());
            mainPanel.add(getScopePanel());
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
            
            pointsPerParameterSelector = new JComboBox<>();
            pointsPerParameterSelector.addItem(10);
            pointsPerParameterSelector.addItem(20);
            pointsPerParameterSelector.addItem(50);
            pointsPerParameterSelector.addItem(100);
            pointsPerParameterSelector.addActionListener(e -> useIfValid(pointsPerParameterSelector.getSelectedItem()));
            pointsPerParameterSelector.setSelectedItem(50);
            pointsPerParameterSelector.setBackground(GUIColors.SensitivityAnalysis.POINT_PER_PARAMETER_BACKGROUND.getColor());
            pointsPerParameterSelector.setEditable(true);
            
            analysisTypePanel.add(pointsPerParameterSelector);
        } else {
            JLabel numSimulationsLabel = new JLabel(
                    stringDatabase.getString("SensitivityAnalysis.General.Simulations"));
            analysisTypePanel.add(numSimulationsLabel);
            
            numSimulationsTextField = new JTextField(8);
            numSimulationsTextField.addActionListener(e -> useIfValid(numSimulationsTextField.getText()));
            
            numSimulationsTextField.addKeyListener(new KeyAdapter() {
                @Override public void keyTyped(KeyEvent e) {
                    char c = e.getKeyChar();
                    if (!Character.isDigit(c)) {
                        e.consume();
                    }
                }
            });
            
            numSimulationsTextField.setText("1000");
            useIfValid(numSimulationsTextField.getText());
            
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
    
    /** Passes to the model the number of points or simulations written; OK says what is wrong with one that is not valid. */
    private void useIfValid(Object written) {
        Integer number = numberIn(written);
        if (number != null) {
            controller.getSensitivityAnalysisModel().setNumberOfIterationsSimulations(number);
        }
    }
    
    /** @return the whole number greater than 0 that is written, or null if it is not one */
    private static Integer numberIn(Object written) {
        try {
            int number = Integer.parseInt(String.valueOf(written).strip());
            return number > 0 ? number : null;
        } catch (NumberFormatException notANumber) {
            return null;
        }
    }
    
    /**
     * Passes to the model the number of points or simulations of the field on screen.
     *
     * @throws UnrecoverableException if it is not a whole number greater than 0; its cause names the field
     */
    private void readTheNumberOfPointsOrSimulations() {
        boolean isDeterministic = controller.getConfiguration().isDeterministic();
        Object written = isDeterministic ? pointsPerParameterSelector.getEditor().getItem()
                : numSimulationsTextField.getText();
        if (numberIn(written) == null) {
            throw new UnrecoverableException(new InvalidArgumentException(
                    written, stringDatabase.getString("SensitivityAnalysis.General."
                                                      + (isDeterministic ? "PointsPerParameter" : "Simulations")),
                    "it must be a whole number from 1 to " + Integer.MAX_VALUE));
        }
        useIfValid(written);
    }
    
    /**
     * Shows the uncertain parameters that the network has now, which may have changed since they were read, with the
     * same ones selected.
     *
     * @return false, after telling the user why, if too few parameters or none of those selected are left
     */
    private boolean refreshTheParameters() {
        SensitivityAnalysisModel model = controller.getSensitivityAnalysisModel();
        List<String> shown = controller.getOrderedUncertainParametersKeys();
        List<String> xAxis = labelsOf(model.getSelectedUncertainParametersXAxis());
        List<String> yAxis = labelsOf(model.getSelectedUncertainParametersYAxis());
        controller.readUncertainParametersFromNetwork();
        List<String> present = controller.getOrderedUncertainParametersKeys();
        if (present.size() < controller.getConfiguration().requiredUncertainParameters()) {
            getContentFrame();
            return false;
        }
        int position = mainPanel.getComponentZOrder(parametersPanel);
        mainPanel.remove(parametersPanel);
        parametersPanel = new ParametersPanel(controller);
        mainPanel.add(parametersPanel, position);
        // With all of them selected, new ones are too, as the panel starts with
        boolean areAllSelected = controller.getConfiguration().getParameterType() == ParameterType.MULTI_PARAMETER
                && xAxis.size() == shown.size();
        boolean isSelectionKept = areAllSelected || parametersPanel.select(xAxis, yAxis);
        if (!present.equals(shown)) {
            pack();
        }
        if (!isSelectionKept) {
            JOptionPane.showMessageDialog(this, stringDatabase.getString("SensitivityAnalysis.General.ParametersChanged"),
                                          getTitle(), JOptionPane.WARNING_MESSAGE);
        }
        return isSelectionKept;
    }
    
    private static List<String> labelsOf(List<UncertainParameter> parameters) {
        return parameters == null ? List.of() : parameters.stream().map(UncertainParameter::getLabel).toList();
    }
    
    /** @return the seed written in {@code text}, or null if {@code text} is not a number of up to 18 digits */
    public static Long seedOf(String text) {
        String digits = text.trim();
        return digits.matches("\\d{1," + MAX_DIGITS_OF_THE_SEED + "}") ? Long.valueOf(digits) : null;
    }
    
    /**
     * Checks the number of points or simulations and the variations of the axes, reads again the uncertain parameters,
     * the findings before the resolution and the scenario, stores in the model the multithreading choice and the seed
     * of a probabilistic analysis, and runs the analysis with those findings plus, with a decision scope, those of the
     * scenario. If something is wrong, it says why and runs nothing.
     */
    protected void doOkClick() throws NonProjectablePotentialException, IncompatibleEvidenceException, NotSupportedOperationException, NotEvaluableNetworkException.NotApplicableNetwork, NotEvaluableNetworkException.UnsatisfiedConstraints, ConstraintViolatedException, UncertainParameterException.ProbabilityAboveOne {
        readTheNumberOfPointsOrSimulations();
        String invalidVariation = axisVariationPanel == null ? null : axisVariationPanel.problemWithTheVariations();
        if (invalidVariation != null) {
            JOptionPane.showMessageDialog(this, invalidVariation,
                                          stringDatabase.getString("SensitivityAnalysis.Axis.Invalid"),
                                          JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (!refreshTheParameters()) {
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
