/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.sensitivityanalysis.dialog;

import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.LegendItem;
import org.jfree.chart.LegendItemCollection;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.plot.DefaultDrawingSupplier;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.renderer.GrayPaintScale;
import org.jfree.chart.renderer.LookupPaintScale;
import org.jfree.chart.renderer.PaintScale;
import org.jfree.chart.renderer.xy.XYBlockRenderer;
import org.jfree.chart.title.PaintScaleLegend;
import org.jfree.chart.title.TextTitle;
import org.jfree.chart.ui.RectangleEdge;
import org.jfree.chart.ui.RectangleInsets;
import org.jfree.data.xy.DefaultXYZDataset;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.inference.InferenceProgress;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.modelUncertainty.AxisVariation;
import org.openmarkov.core.model.network.modelUncertainty.DeterministicAxisVariationType;
import org.openmarkov.core.model.network.modelUncertainty.UncertainParameter;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.gui.configuration.GUIColors;
import org.openmarkov.gui.dialog.inference.common.ScopeType;
import org.openmarkov.gui.loader.element.OpenMarkovLogoIcon;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VESensAnMap;
import org.openmarkov.sensitivityanalysis.model.AnalysisType;
import org.openmarkov.sensitivityanalysis.model.SensitivityAnalysisModel;

import javax.swing.JDialog;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.Toolkit;
import java.awt.Window;
import java.text.DecimalFormat;
import java.util.List;

/**
 * Dialog that runs a map sensitivity analysis of two uncertain parameters and shows a grid over their variations.
 * With a global scope, the grey level of each cell gives the global utility; with a decision scope, its colour says
 * which option of the decision has the greatest utility, or that two or more share it.
 *
 * @author jperez-martin
 * @author Manuel Arias
 */
public class MapDialog extends JDialog {
    
    /**
     * Sensitivity Analysis Map task
     */
    private VESensAnMap veSensAnMap;
    
    /**
     * Uncertain parameter of first axis
     */
    private UncertainParameter hUncertainParameter;
    
    /**
     * Uncertain parameter of second axis
     */
    private UncertainParameter vUncertainParameter;
    
    /**
     * Variation of the first uncertain parameter
     */
    private AxisVariation hAxisVariation;
    
    /**
     * Variation of the second uncertain parameter
     */
    private AxisVariation vAxisVariation;
    
    /**
     * Number of points/iterations in the sensitivity range of each parameter
     */
    private int iterations;
    
    /**
     * Conditioned decision variable for the decision scope
     */
    private Variable decisionVariable;
    
    /**
     * Selected scenario for the selected decision
     */
    private List<Finding> selectedScenario;
    
    /**
     * ProbNet
     */
    private ProbNet probNet;
    
    private StringDatabase stringDatabase = StringDatabase.getUniqueInstance();
    
    /**
     * Runs the analysis and shows the dialog.
     *
     * @param owner                    Owner window
     * @param probNet                  ProbNet
     * @param preResolutionEvidence    findings before the resolution, including those of the scenario with a decision
     *                                 scope
     * @param sensitivityAnalysisModel Sensitivity model parameters
     */
    public MapDialog(Window owner, ProbNet probNet, EvidenceCase preResolutionEvidence,
                     SensitivityAnalysisModel sensitivityAnalysisModel) throws IncompatibleEvidenceException, NotEvaluableNetworkException.NotApplicableNetwork, NonProjectablePotentialException, ConstraintViolatedException {
        super(owner);
        
        this.probNet = probNet;
        this.hUncertainParameter = sensitivityAnalysisModel.getSelectedUncertainParametersXAxis().get(0);
        this.vUncertainParameter = sensitivityAnalysisModel.getSelectedUncertainParametersYAxis().get(0);
        this.hAxisVariation = sensitivityAnalysisModel.getHorizontalAxisVariation();
        this.vAxisVariation = sensitivityAnalysisModel.getVerticalAxisVariation();
        this.iterations = sensitivityAnalysisModel.getNumberOfIterationsSimulations();
        this.decisionVariable = sensitivityAnalysisModel.getDecisionVariable();
        this.selectedScenario = sensitivityAnalysisModel.getSelectedScenario();
        
        InferenceProgress progress = new InferenceProgress();
        veSensAnMap = SensitivityAnalysisController.compute(
                owner, progress,
                () -> new VESensAnMap(probNet, preResolutionEvidence, hUncertainParameter, hAxisVariation,
                                      vUncertainParameter, vAxisVariation, iterations, decisionVariable, progress));
        
        initialize();
        
        Toolkit toolkit = Toolkit.getDefaultToolkit();
        Dimension screenSize = toolkit.getScreenSize();
        Rectangle bounds = owner.getBounds();
        int width = screenSize.width / 2;
        int height = screenSize.height / 2;
        int x = bounds.x / 2 - width / 2;
        int y = bounds.y / 2 - height / 2;
        this.setBounds(x, y, width, height);
        setLocationRelativeTo(owner);
        setMinimumSize(new Dimension(width, height / 2));
        setResizable(true);
        repaint();
        pack();
        this.setVisible(true);
    }
    
    /**
     * Set title, icon and contentPane
     */
    private void initialize() {
        this.setTitle(
                "OpenMarkov - " + StringDatabase.getUniqueInstance().getString("SensitivityAnalysis.Title") + " - "
                        + probNet.getName());
        this.setIconImage(OpenMarkovLogoIcon.getUniqueInstance().getOpenMarkovLogoIconImage16());
        setContentPane(getJContentPane());
        pack();
    }
    
    /**
     * Gets the content pane with all panels
     */
    private JPanel getJContentPane() {
        JPanel jContentPane = new JPanel();
        jContentPane.setLayout(new BorderLayout());
        jContentPane.add(getMapPanel(), BorderLayout.CENTER);
        return jContentPane;
    }
    
    /**
     * Gets a JPanel with the chart
     */
    private JPanel getMapPanel() {
        JFreeChart mapChart = getMapChart();
        return new ChartPanel(mapChart);
    }
    
    /** The range of the scale of utilities; when the utility is the same in the whole map, a little around it. */
    public static double[] scaleRange(double minUtility, double maxUtility) {
        if (minUtility < maxUtility) {
            return new double[]{ minUtility, maxUtility };
        }
        double margin = minUtility == 0 ? 1 : Math.abs(minUtility) / 100;
        return new double[]{ minUtility - margin, minUtility + margin };
    }
    
    /** The index of the option of greatest utility, or -1 when two or more options share it. */
    public static int bestOption(double[] utilities) {
        int bestOption = 0;
        boolean draw = false;
        for (int option = 1; option < utilities.length; option++) {
            if (utilities[option] > utilities[bestOption]) {
                bestOption = option;
                draw = false;
            } else if (utilities[option] == utilities[bestOption]) {
                draw = true;
            }
        }
        return draw ? -1 : bestOption;
    }
    
    /** Build the chart */
    private JFreeChart getMapChart() {
        
        // Format domain axis
        // Set the domain axis format
        DecimalFormat hDecimalFormat = null;
        if (hAxisVariation.getVariationType() == DeterministicAxisVariationType.PORV || hAxisVariation
                .getVariationType() == DeterministicAxisVariationType.POPP) {
            hDecimalFormat = new DecimalFormat("+##.##%;-##.##%");
        } else if (hAxisVariation.getVariationType() == DeterministicAxisVariationType.RORV || hAxisVariation
                .getVariationType() == DeterministicAxisVariationType.UDIN) {
            hDecimalFormat = new DecimalFormat("0.000;-0.000");
        }
        
        // Get the minimum and maximum values of variation to define horizontal intervals
        double hMinVariationValue, hMaxVariationValue;
        if (hAxisVariation.getVariationType() == DeterministicAxisVariationType.UDIN) {
            hMinVariationValue = hAxisVariation.getVariationBounds()[0];
            hMaxVariationValue = hAxisVariation.getVariationBounds()[1];
        } else {
            hMinVariationValue = -hAxisVariation.getVariationValue() / 100;
            hMaxVariationValue = +hAxisVariation.getVariationValue() / 100;
        }
        
        // Size of every horizontal interval
        double hVariationInterval = (hMaxVariationValue - hMinVariationValue) / iterations;
        
        // Format range axis
        // Set the range axis format
        DecimalFormat vDecimalFormat = null;
        if (vAxisVariation.getVariationType() == DeterministicAxisVariationType.PORV || vAxisVariation
                .getVariationType() == DeterministicAxisVariationType.POPP) {
            vDecimalFormat = new DecimalFormat("+##.##%;-##.##%");
        } else if (vAxisVariation.getVariationType() == DeterministicAxisVariationType.RORV || vAxisVariation
                .getVariationType() == DeterministicAxisVariationType.UDIN) {
            vDecimalFormat = new DecimalFormat("0.000;-0.000");
        }
        
        // Get the minimum and maximum values of variation to define vertical intervals
        double vMinVariationValue, vMaxVariationValue;
        if (vAxisVariation.getVariationType() == DeterministicAxisVariationType.UDIN) {
            vMinVariationValue = vAxisVariation.getVariationBounds()[0];
            vMaxVariationValue = vAxisVariation.getVariationBounds()[1];
        } else {
            vMinVariationValue = -vAxisVariation.getVariationValue() / 100;
            vMaxVariationValue = +vAxisVariation.getVariationValue() / 100;
        }

        // Size of every vertical interval
        double vVariationInterval = (vMaxVariationValue - vMinVariationValue) / iterations;
        
        double minRangeUtility = Double.MAX_VALUE;
        double maxRangeUtility = Double.NEGATIVE_INFINITY;
        
        // get the potential
        TablePotential uncertainParameterPotential = veSensAnMap.getUncertainParametersPotentials()
                                                                .get(hUncertainParameter);
        
        int decisionVariableStates = 0;
        if (decisionVariable != null) {
            decisionVariableStates += decisionVariable.getNumStates();
        } else {
            decisionVariableStates = 1;
        }
        
        int totalIterations = iterations + 1;
        
        // Dimensions of the arrays
        double[] xvalues = new double[totalIterations * totalIterations];
        double[] yvalues = new double[totalIterations * totalIterations];
        double[] zvalues = new double[totalIterations * totalIterations];
        
        // iterate rows and columns of map
        for (int row = 0; row < totalIterations; row++) {
            for (int column = 0; column < totalIterations; column++) {
                int dataPosition = row * totalIterations + column;
                
                double zAxisValue = uncertainParameterPotential.getValues()[dataPosition];
                
                // If the result is conditioned on a decision, we need to confront the utilities of each state of the decision
                if (decisionVariable != null) {
                    double[] utilities = new double[decisionVariableStates];
                    for (int decisionVariableStateIndex = 0;
                         decisionVariableStateIndex < decisionVariableStates; decisionVariableStateIndex++) {
                        utilities[decisionVariableStateIndex] = uncertainParameterPotential.getValues()[
                                dataPosition + decisionVariableStateIndex * totalIterations * totalIterations];
                    }
                    zAxisValue = bestOption(utilities);
                }
                
                // Update minimum utility found
                if (zAxisValue < minRangeUtility) {
                    minRangeUtility = zAxisValue;
                }
                
                // Update maximum utility found
                if (zAxisValue > maxRangeUtility) {
                    maxRangeUtility = zAxisValue;
                }
                
                double xAxisValue = hMinVariationValue + (hVariationInterval * column);
                double yAxisValue = vMinVariationValue + (vVariationInterval * row);
                
                xvalues[dataPosition] = xAxisValue;
                yvalues[dataPosition] = yAxisValue;
                zvalues[dataPosition] = zAxisValue;
                
            }
        }
        
        double[][] data = new double[][]{xvalues, yvalues, zvalues};
        
        DefaultXYZDataset dataset = new DefaultXYZDataset();
        dataset.addSeries("Series 1", data);
        
        // Set the x axis format
        NumberAxis xAxis = new NumberAxis(hUncertainParameter.getLabel() + " - " + stringDatabase
                .getString(hAxisVariation.getVariationType().toString()));
        xAxis.setLowerMargin(0);
        xAxis.setUpperMargin(0);
        // A user defined interval may not reach zero, which a NumberAxis includes unless told otherwise
        xAxis.setAutoRangeIncludesZero(false);
        xAxis.setNumberFormatOverride(hDecimalFormat);
        
        // Set the y axis format
        NumberAxis yAxis = new NumberAxis(vUncertainParameter.getLabel() + " - " + stringDatabase
                .getString(vAxisVariation.getVariationType().toString()));
        yAxis.setLowerMargin(0);
        yAxis.setUpperMargin(0);
        yAxis.setAutoRangeIncludesZero(false);
        yAxis.setNumberFormatOverride(vDecimalFormat);
        
        XYBlockRenderer renderer = new XYBlockRenderer();
        renderer.setBlockWidth(hVariationInterval);
        renderer.setBlockHeight(vVariationInterval);
        
        XYPlot plot = new XYPlot(dataset, xAxis, yAxis, renderer);
        plot.setBackgroundPaint(GUIColors.SensitivityAnalysis.PLOT_BACKGROUND.getColor());
        plot.setDomainGridlinesVisible(false);
        plot.setRangeGridlinesVisible(false);
        
        JFreeChart chart = new JFreeChart(stringDatabase.getString(AnalysisType.MAP.toString()), plot);
        chart.setBackgroundPaint(GUIColors.SensitivityAnalysis.CHART_BACKGROUND.getColor());
        
        if (decisionVariable != null) {
            // If the result is conditioned on a decision variable we will paint each point with the color of the
            // winner decision state
            DefaultDrawingSupplier defaultDrawingSupplier = new DefaultDrawingSupplier();
            LegendItemCollection chartLegend = new LegendItemCollection();
            LookupPaintScale paintScale = new LookupPaintScale(-1.0, decisionVariableStates - 1,
                    GUIColors.SensitivityAnalysis.CHART_BACKGROUND.getColor());
            Shape shape = new Rectangle(10, 10);
            LegendItem drawLegendItem = new LegendItem(stringDatabase.getString("SensitivityAnalysis.General.Draw"),
                                                       // Legend label
                                                       "",     // Legend description
                                                       "",     // Tooltip
                                                       "",     // Url
                                                       shape,      // Shape
                                                       defaultDrawingSupplier.getNextPaint()); // Fill paint
            chartLegend.add(drawLegendItem);
            paintScale.add(-1.0, drawLegendItem.getFillPaint());
            
            for (int stateIndex = 0; stateIndex < decisionVariableStates; stateIndex++) {
                LegendItem legendItem = new LegendItem(
                        decisionVariable.getName() + " = " + decisionVariable.getStateName(stateIndex), // Legend label
                        "",     // Legend description
                        "",     // Tooltip
                        "",     // Url
                        shape,      // Shape
                        defaultDrawingSupplier.getNextPaint()); // Fill paint
                paintScale.add(stateIndex, legendItem.getFillPaint());
                chartLegend.add(legendItem);
            }
            plot.setFixedLegendItems(chartLegend);
            renderer.setPaintScale(paintScale);
        } else {
            // If the result is not conditioned on a decision variable we will paint an utility scale
            double[] range = scaleRange(minRangeUtility, maxRangeUtility);
            PaintScale paintScale = new GrayPaintScale(range[0], range[1]);
            renderer.setPaintScale(paintScale);
            
            NumberAxis scaleAxis = new NumberAxis(stringDatabase.getString("SensitivityAnalysis.General.Scale"));
            scaleAxis.setRange(range[0], range[1]);
            PaintScaleLegend psl = new PaintScaleLegend(paintScale, scaleAxis);
            psl.setAxisOffset(5.0);
            psl.setPosition(RectangleEdge.RIGHT);
            psl.setMargin(new RectangleInsets(5, 5, 5, 5));
            
            chart.removeLegend();
            chart.addSubtitle(psl);
        }
        
        // Adds the scope subtitle (global or decision scope)
        String scopeSubtitle;
        if (decisionVariable != null) {
            String decisionScopeSubtitle = stringDatabase.getString("ScopeSelector.Title") + " " + stringDatabase
                    .getString(ScopeType.DECISION.toString()).toLowerCase() + " - ";
            for (Finding finding : selectedScenario) {
                decisionScopeSubtitle += finding.getVariable().getName() + ": " + finding.getState() + ", ";
            }
            decisionScopeSubtitle = decisionScopeSubtitle.substring(0, decisionScopeSubtitle.length() - 2);
            
            scopeSubtitle = decisionScopeSubtitle;
            
        } else {
            scopeSubtitle = stringDatabase.getString("ScopeSelector.Title") + " " + stringDatabase
                    .getString(ScopeType.GLOBAL.toString()).toLowerCase();
            chart.removeLegend();
        }
        
        chart.addSubtitle(new TextTitle(scopeSubtitle));
        
        return chart;
    }
}
