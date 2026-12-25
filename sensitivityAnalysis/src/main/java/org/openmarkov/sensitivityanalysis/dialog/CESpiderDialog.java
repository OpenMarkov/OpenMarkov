/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 license
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.sensitivityanalysis.dialog;

import org.jdesktop.swingx.VerticalLayout;
import org.jetbrains.annotations.NotNull;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.labels.StandardXYToolTipGenerator;
import org.jfree.chart.labels.XYToolTipGenerator;
import org.jfree.chart.plot.Marker;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.plot.ValueMarker;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.renderer.xy.XYLineAndShapeRenderer;
import org.jfree.chart.ui.RectangleEdge;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.network.CEP;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.modelUncertainty.AxisVariation;
import org.openmarkov.core.model.network.modelUncertainty.UncertainParameter;
import org.openmarkov.core.model.network.potential.GTablePotential;
import org.openmarkov.gui.commonComponents.JComboBoxFunctionRender;
import org.openmarkov.gui.component.NumericSpinner;
import org.openmarkov.gui.configuration.GUIColors;
import org.openmarkov.gui.loader.element.OpenMarkovLogoIcon;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VECESensAnSpider;
import org.openmarkov.sensitivityanalysis.model.SensitivityAnalysisModel;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JSeparator;
import javax.swing.JSlider;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Window;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

/**
 * Dialog that runs a cost-effectiveness spider analysis of the selected uncertain parameters and shows, for each
 * parameter, the effectiveness and the cost of an option of the decision at each point of the variation of the
 * parameter, either absolute or minus those of a reference option, at the willingness to pay (WTP) the user chooses.
 *
 * @author ahmed
 *
 */
public class CESpiderDialog extends JDialog {
    
    private static final long serialVersionUID = 2490213845932653160L;
    private static final int DEFAULT_LAMBDA = 30000;
    
    /**
     * Number of points/iterations in the sensitivity range of each parameter
     */
    private int iterations;
    /**
     * List of selected uncertain parameters
     */
    private List<UncertainParameter> uncertainParameters;
    /**
     * Variation of axis
     */
    private AxisVariation axisVariation;
    /**
     * Conditioned decision variable for the decision scope
     */
    private Variable decisionVariable;
    /**
     * Findings before the resolution, including those of the scenario with a decision scope
     */
    private EvidenceCase preResolutionEvidence;
    /**
     * ProbNet
     */
    private ProbNet probNet;
    /**
     * Panel for WTP selector
     */
    private JPanel WTPPanel;
    
    
    private VECESensAnSpider veCESensAnSpider = null;
    private HashMap<UncertainParameter, List<GTablePotential>> uncertainParametersPotentials;
    private StringDatabase stringDatabase = StringDatabase.getUniqueInstance();
    private double evaluationWTP;
    
    /**
     * GUI controls for 'interventions' and WTP
     */
    private JComboBox<State> interventionDecisionSelector;
    private JComboBox<State> relativeDecisionSelector;
    private ButtonGroup valuesDecisionSelector;
    private JRadioButton absoluteRadioButton;
    private JRadioButton relativeToRadioButton;
    private ChartPanel chartPanel;
    private JPanel spiderPanel;
    private JSlider spiderLambdaSelector;
    private NumericSpinner<Double> spiderLambdaSelectorTextField;
    private JPanel decisionSelectorPanel;
    
    // JFreeChart attributes definition
    private XYSeriesCollection dataset;
    private XYLineAndShapeRenderer renderer;
    private XYPlot plot;
    private JFreeChart chart;
    
    /**
     * Runs the analysis and shows the dialog, with a WTP of 30000.
     *
     * @param owner                    Owner window
     * @param probNet                  ProbNet
     * @param preResolutionEvidence    findings before the resolution, including those of the scenario with a decision
     *                                 scope
     * @param sensitivityAnalysisModel Sensitivity model parameters
     */
    public CESpiderDialog(Window owner, ProbNet probNet, EvidenceCase preResolutionEvidence,
                          SensitivityAnalysisModel sensitivityAnalysisModel) throws IncompatibleEvidenceException, NotEvaluableNetworkException.NotApplicableNetwork, NotEvaluableNetworkException.UnsatisfiedConstraints, NonProjectablePotentialException, ConstraintViolatedException {
        super(owner);
        
        this.probNet = probNet;
        this.iterations = sensitivityAnalysisModel.getNumberOfIterationsSimulations();
        this.decisionVariable = sensitivityAnalysisModel.getDecisionVariable();
        this.uncertainParameters = sensitivityAnalysisModel.getSelectedUncertainParametersXAxis();
        this.axisVariation = sensitivityAnalysisModel.getHorizontalAxisVariation();
        this.preResolutionEvidence = preResolutionEvidence;
        this.evaluationWTP = DEFAULT_LAMBDA;
        runSensitivityAnalysisTask();
        initializeDialog(owner);
    }
    
    /**
     * Run the sensitivity analysis for each parameter with uncertainty
     */
    
    private void runSensitivityAnalysisTask() throws IncompatibleEvidenceException, NotEvaluableNetworkException.NotApplicableNetwork, NonProjectablePotentialException, ConstraintViolatedException {
        veCESensAnSpider = new VECESensAnSpider(probNet);
        veCESensAnSpider.setPreResolutionEvidence(preResolutionEvidence);
        veCESensAnSpider.setDecisionVariable(decisionVariable);
        veCESensAnSpider.setNumIterations(iterations);
        veCESensAnSpider.setUncertainParameters(uncertainParameters);
        veCESensAnSpider.setAxisVariation(axisVariation);
        
        this.uncertainParametersPotentials = SensitivityAnalysisController.compute(
                getOwner(), veCESensAnSpider.getProgress(), veCESensAnSpider::getCEPotentials);
        
    }
    
    /**
     * Initializes the dialog (set the main panel title, icon, and content) and shows it
     *
     */
    private void initializeDialog(Window owner) {
        this.setTitle("OpenMarkov - " + StringDatabase.getUniqueInstance().getString("SensitivityAnalysis.Title")
                              + " - " + probNet.getName());
        this.setIconImage(OpenMarkovLogoIcon.getUniqueInstance().getOpenMarkovLogoIconImage16());
        
        setContentPane(getCESpiderPanel());
        setDialogBounds(owner);
        setLocationRelativeTo(owner);
        setMinimumSize(new Dimension(getWidth(), getHeight() / 2));
        setResizable(true);
        pack();
        this.setVisible(true);
        
    }
    
    /**
     * Sets the size of the dialog to half the size of the screen, and its position from that of {@code owner}.
     */
    private void setDialogBounds(Window owner) {
        Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
        Rectangle bounds = owner.getBounds();
        int width = screenSize.width / 2;
        int height = screenSize.height / 2;
        int x = bounds.x / 2 - width / 2;
        int y = bounds.y / 2 - height / 2;
        this.setBounds(x, y, width, height);
        
    }
    
    /**
     * Gets the main panel with the spider chart and related controls
     *
     * @return content panel
     */
    public JPanel getCESpiderPanel() {
        spiderPanel = new JPanel();
        spiderPanel.setLayout(new BorderLayout());
        
        WTPPanel = getWTPpanel();
        spiderPanel.add(WTPPanel, BorderLayout.WEST);
        spiderPanel.add(getOptionsChartPanel(), BorderLayout.EAST);
        spiderPanel.add(getChartPanel(), BorderLayout.CENTER);
        
        // Initially set the visibility based on the radio button (that is initially 'relative to'
        WTPPanel.setVisible(relativeToRadioButton.isSelected());
        
        return spiderPanel;
    }
    
    /**
     * Builds the WTP panel, with a number field and a slider from 1 to 100000
     */
    public JPanel getWTPpanel() {
        JPanel WTPPanel = new JPanel(new BorderLayout());
        WTPPanel.setPreferredSize(new Dimension(120, 0));
        WTPPanel.setBorder(
                BorderFactory.createTitledBorder(stringDatabase.getString("SensitivityAnalysis.General.WTP")));
        
        WTPPanel.add(getWTPselectorTextField(), BorderLayout.NORTH);
        WTPPanel.add(getWTPslider(), BorderLayout.CENTER);
        
        return WTPPanel;
    }
    
    /**
     * Creates the number field for WTP selection.
     */
    private NumericSpinner getWTPselectorTextField() {
        spiderLambdaSelectorTextField = new NumericSpinner<Double>(Double.class);
        spiderLambdaSelectorTextField.setMinimum(1.0);
        spiderLambdaSelectorTextField.setValue(DEFAULT_LAMBDA);
        //spiderLambdaSelectorTextField.setHorizontalAlignment(SwingConstants.CENTER);
        spiderLambdaSelectorTextField.addChangeListener(e -> updateWTPselector());
        return spiderLambdaSelectorTextField;
    }
    
    /**
     * Takes the WTP from the number field, moves the slider to it and rebuilds the chart.
     */
    private void updateWTPselector() {
        spiderLambdaSelector.removeChangeListener(sliderChangeListener);
        evaluationWTP = spiderLambdaSelectorTextField.getCurrentValue();
        spiderLambdaSelector.setValue((int) evaluationWTP);
        spiderLambdaSelector.addChangeListener(sliderChangeListener);
        refreshChartPanels();
    }
    
    /**
     * Creates the slider for WTP selection.
     */
    private JSlider getWTPslider() {
        spiderLambdaSelector = new JSlider(SwingConstants.VERTICAL, 1, 100000, DEFAULT_LAMBDA);
        spiderLambdaSelector.addChangeListener(sliderChangeListener);
        spiderLambdaSelector.setForeground(GUIColors.CostEffectiveness.WTP_SLOPE.getColor());
        return spiderLambdaSelector;
    }
    
    /**
     * Change listener for the WTP slider.
     */
    private final ChangeListener sliderChangeListener = new ChangeListener() {
        @Override
        public void stateChanged(ChangeEvent e) {
            if (!spiderLambdaSelector.getValueIsAdjusting()) {
                evaluationWTP = spiderLambdaSelector.getValue();
                spiderLambdaSelectorTextField.setValue(evaluationWTP);
                refreshChartPanels();
            }
        }
    };
    
    /**
     * Builds the right panel for the chart, including decision selectors, on the first call; later calls return the
     * same panel
     */
    public JPanel getOptionsChartPanel() {
        if(optionsChartPanel != null) {
            return optionsChartPanel;
        }
        optionsChartPanel = new JPanel();
        optionsChartPanel.setMinimumSize(new Dimension(140, 0));
        optionsChartPanel.setMaximumSize(new Dimension(240, Integer.MAX_VALUE));
        optionsChartPanel.setLayout(new VerticalLayout());
        
        // Panel for interventions an values
        decisionSelectorPanel = new JPanel();
        decisionSelectorPanel.setBorder(BorderFactory.createEmptyBorder(10,10,10,10));
        decisionSelectorPanel.setLayout(new BoxLayout(decisionSelectorPanel, BoxLayout.Y_AXIS));
        List<State> possibleOptions = possibleOptions();
        // With a single possible option there is no other one to compare it with
        boolean comparable = possibleOptions.size() > 1;
        // Options for interventions and values
        if (interventionDecisionSelector == null) {
            interventionDecisionSelector = createComboBox(possibleOptions, comparable ? 1 : 0);
        }
        
        decisionSelectorPanel.add(createLabel("Decision"));
        JTextField decisionVariableName = new JTextField(this.decisionVariable.getName());
        decisionVariableName.setBackground(Color.WHITE);
        decisionVariableName.setEditable(false);
        decisionSelectorPanel.add(decisionVariableName);
        decisionSelectorPanel.add(generateSeparator(JSeparator.HORIZONTAL, 10));
        
        
        decisionSelectorPanel.add(createLabel("intervention"));
        
        decisionSelectorPanel.add(interventionDecisionSelector);
        
        decisionSelectorPanel.add(generateSeparator(JSeparator.HORIZONTAL, 20));
        decisionSelectorPanel.add(createLabel("values"));

        absoluteRadioButton = createRadioButton("absolute", !comparable);
        relativeToRadioButton = createRadioButton("relativeTo", comparable);
        relativeToRadioButton.setEnabled(comparable);
        
        JPanel relativenessPanel = new JPanel(new VerticalLayout());
        relativenessPanel.add(absoluteRadioButton);
        relativenessPanel.add(relativeToRadioButton);
        
        decisionSelectorPanel.add(relativenessPanel);
        
        valuesDecisionSelector = new ButtonGroup();
        valuesDecisionSelector.add(absoluteRadioButton);
        valuesDecisionSelector.add(relativeToRadioButton);
        
        relativeDecisionSelector = createComboBox(possibleOptions, 0);
        relativeDecisionSelector.setEnabled(comparable);
        decisionSelectorPanel.add(relativeDecisionSelector);
        
        optionsChartPanel.add(decisionSelectorPanel, BorderLayout.NORTH);
        return optionsChartPanel;
    }
    
    /** The states of the decision that are possible with the findings at some point of the analysis. */
    private List<State> possibleOptions() {
        List<GTablePotential> points = uncertainParametersPotentials.values().stream().flatMap(List::stream).toList();
        return Arrays.stream(decisionVariable.getStates())
                     .filter(state -> points.isEmpty() || points.stream()
                             .anyMatch(point -> !partition(point, decisionVariable.getStateIndex(state)).isZero()))
                     .toList();
    }
    
    private static CEP partition(GTablePotential point, int option) {
        return (CEP) point.elementTable.get(option);
    }
    
    private static @NotNull JSeparator generateSeparator(int direction, int size) {
        JSeparator separator = new JSeparator();
        separator.setOrientation(direction);
        separator.setPreferredSize(new Dimension(size, size));
        separator.setBackground(GUIColors.General.TRANSPARENT.getColor());
        separator.setForeground(GUIColors.General.TRANSPARENT.getColor());
        return separator;
    }
    
    /**
     * Creates the main chart panel displaying the spider diagram, with the options chosen now.
     */
    public ChartPanel getChartPanel() {
        setChart();
        createDataset();
        return chartPanel;
    }
    
    private void setChart() {
        dataset = new XYSeriesCollection();
        renderer = new XYLineAndShapeRenderer();
        // Set the JFreeChart parameters call
        chart = ChartFactory.createScatterPlot(stringDatabase.getString("SensitivityAnalysis.Type.CESpiderDiagram"), // title
                                               stringDatabase.getString("SensitivityAnalysis.General.Effectiveness"), // X axis label
                                               stringDatabase.getString("SensitivityAnalysis.General.Cost"), // Y axis label
                                               dataset, PlotOrientation.VERTICAL, true, true, false);
        
        plot = (XYPlot) chart.getPlot();
        // Set general aspects
        chart.getLegend().setPosition(RectangleEdge.RIGHT);
        chart.setBackgroundPaint(GUIColors.CostEffectiveness.BACKGROUND.getColor());
        chartPanel = new ChartPanel(chart);
        chartPanel.setAutoscrolls(true);
        chartPanel.setDisplayToolTips(true);
        chartPanel.setMouseZoomable(true);
        plot.setOutlineVisible(false);
        plot.setBackgroundPaint(GUIColors.CostEffectiveness.BACKGROUND.getColor());
        plot.setRenderer(renderer);
        NumberFormat format = new DecimalFormat("0.00", new DecimalFormatSymbols(Locale.US));
        XYToolTipGenerator generator = new StandardXYToolTipGenerator("{0}: ({1}, {2})", format, format);
        renderer.setDefaultToolTipGenerator(generator);
        
        XYPlot plot = (XYPlot) chart.getPlot();
        
        Marker horizontalLine = new ValueMarker(0.0);
        horizontalLine.setPaint(Color.BLACK);
        horizontalLine.setStroke(new BasicStroke(0.5f));
        
        Marker verticalLine = new ValueMarker(0.0);
        verticalLine.setPaint(Color.BLACK);
        verticalLine.setStroke(new BasicStroke(0.5f));
        
        
        plot.addRangeMarker(horizontalLine);
        plot.addDomainMarker(verticalLine);
        
        plot.setDomainGridlinePaint(Color.LIGHT_GRAY);
        plot.setRangeGridlinePaint(Color.LIGHT_GRAY);
    }
    
    /**
     * Setting sensitivity analysis data in the chart. A point in which the intervention or the reference is impossible
     * is left out
     */
    private void createDataset() {
        // Setting reference values for referenced chart
        double baseCost;
        double baseEffectiveness;
        double maxCost = 0;
        double costWTP = 0;
        
        // Index of intervention and reference states of the decision; -1 if there is no reference
        int relativeDecisionIndex = relativeToRadioButton.isSelected() ? selectedOption(relativeDecisionSelector) : -1;
        int interventionDecisionIndex = selectedOption(interventionDecisionSelector);
        
        // For each parameter we get the cost and effectiveness in the uncertainty interval
        for (UncertainParameter uncertainParameter : uncertainParameters) {
            
            // Potentials for the uncertainty parameter
            List<GTablePotential> uncertParamPotentials = uncertainParametersPotentials.get(uncertainParameter);
            
            // For each state of the decision considered
            for (int cepIndex = 0; cepIndex < decisionVariable.getNumStates(); cepIndex++) {
                // No unselected state is displayed (intervention or reference)
                if (relativeDecisionIndex != cepIndex && interventionDecisionIndex != cepIndex)
                    continue;
                // No intervention matching reference decision is displayed
                if (cepIndex == relativeDecisionIndex)
                    continue;
                // One series for each parameter no considered
                XYSeries series = new XYSeries(uncertainParameter.getLabel());
                
                for (GTablePotential gTablePotential : uncertParamPotentials) {
                    // Potentials of the parameter considered
                    CEP cep = partition(gTablePotential, cepIndex);
                    if (cep.isZero()) {
                        continue;
                    }
                    // Reference state potentials
                    if (relativeToRadioButton.isSelected()) {
                        CEP reference = partition(gTablePotential, relativeDecisionIndex);
                        if (reference.isZero()) {
                            continue;
                        }
                        baseCost = reference.getCost(evaluationWTP);
                        baseEffectiveness = reference.getEffectiveness(evaluationWTP);
                    } else {
                        baseCost = 0;
                        baseEffectiveness = 0;
                    }
                    double cost = cep.getCost(evaluationWTP);
                    cost -= baseCost;
                    // WTP line (setting the line to cover the highest value of the cost of all series)
                    if (relativeToRadioButton.isSelected()) {
                        maxCost = Math.max(Math.abs(cost), maxCost);
                        if (Math.abs(cost) == maxCost) {
                            costWTP = cost;
                        }
                    }
                    double effectiveness = cep.getEffectiveness(evaluationWTP);
                    effectiveness -= baseEffectiveness;
                    
                    series.add(effectiveness, cost);
                }
                dataset.addSeries(series);
            }
        }
        // Showing WTP line for 'relative' chart
        if (relativeToRadioButton.isSelected()) {
            XYSeries wtpSeries = new XYSeries("WTP");
            
            wtpSeries.add(0, 0);
            wtpSeries.add(costWTP / evaluationWTP, costWTP);
            
            // Set properties for WTP line
            dataset.addSeries(wtpSeries);
            int wtpSeriesIndex = dataset.getSeriesIndex("WTP");
            renderer.setSeriesShapesVisible(wtpSeriesIndex, false);
            renderer.setSeriesVisibleInLegend(wtpSeriesIndex, false);
            renderer.setSeriesPaint(wtpSeriesIndex, GUIColors.CostEffectiveness.WTP_SLOPE.getColor());
            renderer.setSeriesStroke(wtpSeriesIndex, new BasicStroke(
                    3.0f,
                    BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND,
                    1.0f,
                    new float[]{2.0f, 9.0f},
                    0.0f
            ));
            

            
            // Making origin visible
            XYSeries referenceSeries = new XYSeries(stringDatabase.getString("SensitivityAnalysis.General.Reference"));
            dataset.addSeries(referenceSeries);
            referenceSeries.add(0, 0);
            int referenceSeriesIndex = dataset.getSeriesIndex(stringDatabase.getString("SensitivityAnalysis.General.Reference"));
            renderer.setSeriesShapesVisible(referenceSeriesIndex, false);
            renderer.setSeriesVisibleInLegend(referenceSeriesIndex, false);
            renderer.setSeriesShapesVisible(referenceSeriesIndex, false);
            
            renderer.setSeriesShapesVisible(wtpSeriesIndex, true);
            renderer.setSeriesVisibleInLegend(wtpSeriesIndex, true);
            renderer.setSeriesShapesVisible(wtpSeriesIndex, false);
            

            
            NumberAxis rangeAxis = (NumberAxis) plot.getRangeAxis();
            double lowerRangeBound = rangeAxis.getLowerBound();
            double upperRangeBound = rangeAxis.getUpperBound();
            if (lowerRangeBound == 0) {
                rangeAxis.setRange(lowerRangeBound - ((upperRangeBound - lowerRangeBound) * 0.02), upperRangeBound);
            }
            if (upperRangeBound == 0) {
                rangeAxis.setRange(lowerRangeBound, upperRangeBound + ((upperRangeBound - lowerRangeBound) * 0.02));
            }
        }
    }
    
    /**
     * Repaint and refresh the chart panels and its components
     */
    private void refreshChartPanels() {
        spiderPanel.remove(chartPanel);
        spiderPanel.add(getChartPanel(), BorderLayout.CENTER);
        //this.setVisible(false);
        //this.setVisible(true);
        this.revalidate();
    }
    
    /**
     * Creates a JPanel with the text of the key {@code "SensitivityAnalysis.General." + label}
     */
    private JPanel createLabel(String label) {
        JPanel labelPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        labelPanel.add(new JLabel(stringDatabase.getString("SensitivityAnalysis.General." + label)));
        return labelPanel;
    }
    
    /**
     * Creates one of the radio buttons 'absolute' and 'relative to'. When either is chosen, the reference selector and
     * the controls of the WTP panel are enabled only if 'relative to' is selected, and the chart is rebuilt
     *
     * @param label          last part of the key of its text
     * @param selectedButton whether it starts selected
     */
    private JRadioButton createRadioButton(String label, boolean selectedButton) {
        JRadioButton radioButton = new JRadioButton(stringDatabase.getString("SensitivityAnalysis.General." + label),
                                                    selectedButton);
        
        radioButton.addActionListener(e -> {
            boolean isRelativeSelected = relativeToRadioButton.isSelected();
            relativeDecisionSelector.setEnabled(isRelativeSelected);
            // Enable or disable the WTP panel
            setPanelComponentsEnabled(WTPPanel, isRelativeSelected);
            
            refreshChartPanels();
        });
        return radioButton;
    }
    
    private static void setPanelComponentsEnabled(JPanel panel, boolean enabled) {
        Component[] components = panel.getComponents();
        for (Component component : components) {
            component.setEnabled(enabled);
        }
    }
    
    /** The index in the decision of the state selected in {@code selector}. */
    private int selectedOption(JComboBox<State> selector) {
        return decisionVariable.getStateIndex((State) selector.getSelectedItem());
    }
    
    private JComboBox<State> createComboBox(List<State> options, int selectedOption) {
        JComboBox<State> comboBox = new JComboBox<>();
        comboBox.setRenderer(new JComboBoxFunctionRender<>(State::getName));
        options.forEach(comboBox::addItem);
        comboBox.setSelectedIndex(selectedOption);
        comboBox.setEnabled(true);
        comboBox.addActionListener(e -> {
            @SuppressWarnings("unchecked")
            JComboBox<State> source = (JComboBox<State>) e.getSource();
            JComboBox<State> other = (source == interventionDecisionSelector) ? relativeDecisionSelector
                    : interventionDecisionSelector;
            if (source.getSelectedIndex() == other.getSelectedIndex() && other.getItemCount() > 1) {
                other.setSelectedIndex((other.getSelectedIndex() + 1) % other.getItemCount());
            }
            refreshChartPanels();
        });
        return comboBox;
    }
    
    
    private JPanel optionsChartPanel;
}