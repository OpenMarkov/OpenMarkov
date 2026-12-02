/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.desnets;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.labels.StandardXYToolTipGenerator;
import org.jfree.chart.labels.XYToolTipGenerator;
import org.jfree.chart.plot.Marker;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.plot.ValueMarker;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.renderer.xy.XYItemRenderer;
import org.jfree.chart.ui.RectangleEdge;
import org.jfree.chart.ui.TextAnchor;
import org.jfree.data.xy.XYDataset;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;
import org.openmarkov.core.model.network.EqualCriterion;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.gui.window.OMTabbedPane;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

/**
 * Dialog with the cost-effectiveness plane of a DES simulation with probabilistic sensitivity analysis: for each series
 * and each option of the decision, a point with the mean of the second criterion on the horizontal axis and the mean of
 * the first one on the vertical axis. Check boxes show or hide each option.
 *
 * @author jperez-martin
 */
public class CEDESDialog extends JDialog {

    private final int DEFAULT_LAMBDA = 30000;
    boolean moreThanOneInterval;
    /**
     * Tabbed pane
     */
    private OMTabbedPane tabbedPane;
    /**
     * Number of points/iterations in the sensitivity range of each parameter
     */
    private int iterations;
    /**
     * Variable of the first decision node of the network.
     */
    private Variable decisionVariable;
    /**
     * Selected scenario for the selected decision
     */
    private List<Finding> selectedScenario;
    /**
     * Network simulated.
     */
    private ProbNet probNet;

//    private StringDatabase stringDatabase = StringDatabase.getUniqueInstance();
    private double evaluationWTP;
    private double referenceWTP;
    /**
     * GUI controls
     */
    private JRadioButton absoluteRadioButton;
    private JRadioButton relativeRadioButton;
    private JComboBox<State> relativeDecisionSelector;
    private boolean[] selectedStates;
    private ChartPanel ceChartPanel;
    private ChartPanel ceacChartPanel;
    private JPanel cePlanePanel;
    private JPanel ceacPanel;
    private JSlider cePlaneLambdaSelector;
    private JSlider ceacLambdaSelector;
    private JTextField cePlaneLambdaSelectorTextField;
    private JTextField ceacLambdaSelectorTextField;

    private SimulationSummaryResults simulationSummaryResults;

    /**
     * Creates the dialog and shows it.
     *
     * @param owner                    Owner window
     * @param probNet                  network simulated, whose first decision node gives the options
     * @param simulationSummaryResults results of the simulation
     */
    public CEDESDialog(Window owner, ProbNet probNet, SimulationSummaryResults simulationSummaryResults) {
        super(owner);

        this.probNet = probNet;
        this.simulationSummaryResults = simulationSummaryResults;
        //Only one decision variable
        this.decisionVariable = probNet.getVariables(NodeType.DECISION).get(0);
        this.selectedStates = new boolean[decisionVariable.getNumStates()];

        // Run the task with uncertainty

        this.evaluationWTP = DEFAULT_LAMBDA;
        this.referenceWTP = DEFAULT_LAMBDA;

        initialize();

        Toolkit toolkit = Toolkit.getDefaultToolkit();
        Dimension screenSize = toolkit.getScreenSize();
        if (owner != null) {
            Rectangle bounds = owner.getBounds();
            int width = screenSize.width / 2;
            int height = screenSize.height / 2;
            // center point of the owner window
            int x = bounds.x / 2 - width / 2;
            int y = bounds.y / 2 - height / 2;
            this.setBounds(x, y, width, height);
            setLocationRelativeTo(owner);

            setMinimumSize(new Dimension(width, height / 2));
        } else setLocationRelativeTo(null);
        setResizable(true);
        repaint();
        pack();
        this.setVisible(true);
    }

    /**
     * Creates the dialog, without owner, and does not show it; {@link #getJContentPane()} gives its content to be shown
     * elsewhere.
     */
    public CEDESDialog(ProbNet probNet, SimulationSummaryResults simulationSummaryResults) {
        super();

        this.probNet = probNet;
        this.simulationSummaryResults = simulationSummaryResults;
        //Only one decision variable
        this.decisionVariable = probNet.getVariables(NodeType.DECISION).get(0);
        this.selectedStates = new boolean[decisionVariable.getNumStates()];

        // Run the task with uncertainty

        this.evaluationWTP = DEFAULT_LAMBDA;
        this.referenceWTP = DEFAULT_LAMBDA;

        initialize();

        Toolkit toolkit = Toolkit.getDefaultToolkit();

        setResizable(true);
        repaint();
        pack();
    }

    /**
     * Sets the title and the content pane.
     */
    private void initialize() {
        this.setTitle(
                "OpenMarkov - " + "DES Sensitivity Analysis" + " - "
                        + probNet.getName());
//        this.setIconImage(OpenMarkovLogoIcon.getUniqueInstance().getOpenMarkovLogoIconImage16());
        setContentPane(getJContentPane());
        pack();
    }

    /**
     * Returns a new panel with the tabbed pane of the dialog.
     *
     * @return content pane
     */
    public JPanel getJContentPane() {
        JPanel jContentPane = new JPanel();
        jContentPane.setLayout(new BorderLayout());
        jContentPane.add(getTabbedPane(), BorderLayout.CENTER);
        return jContentPane;
    }

    /**
     * Returns the tabbed pane, with the tab of the cost-effectiveness plane, creating it the first time.
     *
     * @return tabbed pane
     */
    private JTabbedPane getTabbedPane() {
        if (tabbedPane == null) {
            tabbedPane = new OMTabbedPane();
            tabbedPane.addTab("Cost effectiveness plane", null, getCEPlanePanel(),
                    null);

//            tabbedPane.addTab(stringDatabase.getString("SensitivityAnalysis.Type.CEPlane"), null, getCEPlanePanel(),
//                    null);
//            tabbedPane.addTab(stringDatabase.getString("SensitivityAnalysis.Type.AcceptabilityCurve"), null,
//                    getAcceptabilityCurvePanel(), null);
        }
        return tabbedPane;
    }

    /**
     * Returns a new panel with the chart of the cost-effectiveness plane and, on its right, the check boxes that show
     * or hide each option of the decision.
     */
    public JPanel getCEPlanePanel() {
        cePlanePanel = new JPanel();
        cePlanePanel.setLayout(new BorderLayout());
        cePlanePanel.add(getAbsRelShowHidePanel(), BorderLayout.EAST);
        cePlanePanel.add(getCEPlaneChartPanel(), BorderLayout.CENTER);
        return cePlanePanel;

    }

    /**
     * Returns a new panel with the chart of the cost-effectiveness acceptability curve, the check boxes of the options
     * and the selector of the reference willingness to pay. The dialog does not show it, and the series of its chart
     * have no points.
     */
    public JPanel getAcceptabilityCurvePanel() {
        ceacPanel = new JPanel();
        ceacPanel.setLayout(new BorderLayout());
        ceacPanel.add(getCEACChartPanel(), BorderLayout.CENTER);
        JScrollPane showHideScrollPane = getShowHidePanel();
        showHideScrollPane.setPreferredSize(new Dimension(150, 0));
        ceacPanel.add(showHideScrollPane, BorderLayout.EAST);
        ceacPanel.add(getIntervalsPanel(AnalysisTab.ACCEPTABILITY_CURVE), BorderLayout.WEST);
        //        ceacPanel.add(getWTPShowHidePanel(), BorderLayout.EAST);
        return ceacPanel;
    }

    /**
     * Returns a panel with a text field and a vertical slider to choose the willingness to pay, for evaluation in the
     * cost-effectiveness plane or of reference in the acceptability curve; a change redraws the chart.
     */
    public JPanel getIntervalsPanel(final AnalysisTab analysisTab) {

        JPanel intervalsPanel = new JPanel();
        intervalsPanel.setPreferredSize(new Dimension(120, 0));

        // TODO - Localize
        if (analysisTab == AnalysisTab.CEPLANE) {
            intervalsPanel.setBorder(BorderFactory.createTitledBorder("WTP for evaluation"));
        } else {
            intervalsPanel.setBorder(BorderFactory.createTitledBorder("WTP of reference"));
        }

        final ChangeListener sliderChangeLister = new ChangeListener() {
            @Override
            public void stateChanged(ChangeEvent e) {
                JSlider source = (JSlider) e.getSource();
                if (!source.getValueIsAdjusting()) {
                    if (analysisTab == AnalysisTab.CEPLANE) {
                        evaluationWTP = source.getValue();
                        cePlaneLambdaSelectorTextField.setText(String.valueOf(evaluationWTP));
                    } else if (analysisTab == AnalysisTab.ACCEPTABILITY_CURVE) {
                        referenceWTP = source.getValue();
                        ceacLambdaSelectorTextField.setText(String.valueOf(referenceWTP));
                    }
                    refreshChartPanels();
                }
            }
        };

        intervalsPanel.setLayout(new BorderLayout());
        JTextField lambdaSelectorTextField = new JTextField(10);
        lambdaSelectorTextField.setText(String.valueOf(DEFAULT_LAMBDA));
        lambdaSelectorTextField.setHorizontalAlignment(SwingConstants.CENTER);
        lambdaSelectorTextField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                char c = e.getKeyChar();
                if (!Character.isDigit(c) && c != '.' && c != 'E') {
                    e.consume();
                }
            }
        });
        lambdaSelectorTextField.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                JSlider lambdaSelector;
                if (analysisTab == AnalysisTab.CEPLANE) {
                    lambdaSelector = cePlaneLambdaSelector;
                    lambdaSelector.removeChangeListener(sliderChangeLister);
                    evaluationWTP = Double.parseDouble(cePlaneLambdaSelectorTextField.getText());
                    cePlaneLambdaSelector.setValue((int) evaluationWTP);
                    lambdaSelector.addChangeListener(sliderChangeLister);
                } else if (analysisTab == AnalysisTab.ACCEPTABILITY_CURVE) {
                    lambdaSelector = ceacLambdaSelector;
                    lambdaSelector.removeChangeListener(sliderChangeLister);
                    referenceWTP = Double.parseDouble(ceacLambdaSelectorTextField.getText());
                    ceacLambdaSelector.setValue((int) referenceWTP);
                    lambdaSelector.addChangeListener(sliderChangeLister);
                }
                refreshChartPanels();
            }
        });

        intervalsPanel.add(lambdaSelectorTextField, BorderLayout.NORTH);
        if (analysisTab == AnalysisTab.CEPLANE) {
            cePlaneLambdaSelectorTextField = lambdaSelectorTextField;
        } else if (analysisTab == AnalysisTab.ACCEPTABILITY_CURVE) {
            ceacLambdaSelectorTextField = lambdaSelectorTextField;
        }

        JSlider lambdaSelector = new JSlider();
        lambdaSelector.setOrientation(SwingConstants.VERTICAL);
        lambdaSelector.setMinimum(0);
        lambdaSelector.setMaximum(100000);
        lambdaSelector.setValue((int) DEFAULT_LAMBDA);
        intervalsPanel.add(lambdaSelector, BorderLayout.CENTER);

        lambdaSelector.addChangeListener(sliderChangeLister);

        if (analysisTab == AnalysisTab.CEPLANE) {
            cePlaneLambdaSelector = lambdaSelector;
        } else if (analysisTab == AnalysisTab.ACCEPTABILITY_CURVE) {
            ceacLambdaSelector = lambdaSelector;
        }

        return intervalsPanel;
    }

    /**
     * Returns the right column of the cost-effectiveness plane, with the check boxes that show or hide each option of
     * the decision.
     */
    public JPanel getAbsRelShowHidePanel() {
        JPanel absRelShowHidePanel = new JPanel();
        absRelShowHidePanel.setPreferredSize(new Dimension(150, 0));
        absRelShowHidePanel.setLayout(new BorderLayout());
//        absRelShowHidePanel.add(getAbsoluteRelativePanel(), BorderLayout.NORTH);
        absRelShowHidePanel.add(getShowHidePanel(), BorderLayout.SOUTH);

        return absRelShowHidePanel;
    }

    /**
     * Returns a panel to choose between absolute values and values relative to an option of the decision. The dialog
     * does not show it, and the chart does not use the choice.
     */
    public JPanel getAbsoluteRelativePanel() {
        JPanel absoluteRelativePanel = new JPanel();
        // TODO - LOCALIZE
        absoluteRelativePanel.setBorder(new TitledBorder("Display:"));
        absoluteRelativePanel.setLayout(new BoxLayout(absoluteRelativePanel, BoxLayout.PAGE_AXIS));

        ButtonGroup buttonGroup = new ButtonGroup();
        absoluteRadioButton = new JRadioButton("Absolute");
        relativeRadioButton = new JRadioButton("Relative to:");
        absoluteRadioButton.setSelected(true);
        absoluteRadioButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                relativeDecisionSelector.setEnabled(false);
                refreshChartPanels();
            }
        });

        relativeRadioButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                relativeDecisionSelector.setEnabled(true);
                refreshChartPanels();
            }
        });

        JPanel absoluteRadioButtonPanel = new JPanel();
        absoluteRadioButtonPanel.setLayout(new FlowLayout(FlowLayout.LEFT));
        absoluteRadioButtonPanel.add(absoluteRadioButton);
        absoluteRelativePanel.add(absoluteRadioButtonPanel);

        JPanel relativeRadioButtonPanel = new JPanel();
        relativeRadioButtonPanel.setLayout(new FlowLayout(FlowLayout.LEFT));
        relativeRadioButtonPanel.add(relativeRadioButton);
        absoluteRelativePanel.add(relativeRadioButtonPanel);

        buttonGroup.add(absoluteRadioButton);
        buttonGroup.add(relativeRadioButton);

        relativeDecisionSelector = new JComboBox<>();
        for (State state : decisionVariable.getStates()) {
            relativeDecisionSelector.addItem(state);
        }
        relativeDecisionSelector.setEnabled(false);
        relativeDecisionSelector.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                refreshChartPanels();
            }
        });

        absoluteRelativePanel.add(relativeDecisionSelector);
        absoluteRelativePanel.add(new JPanel());

        return absoluteRelativePanel;
    }

    /**
     * Returns a scroll pane with a check box, selected, for each option of the decision, which shows or hides it in
     * the chart.
     */
    public JScrollPane getShowHidePanel() {
        JPanel showHidePanel = new JPanel();
        // TODO - LOCALIZE
        showHidePanel.setBorder(new TitledBorder("Show/hide interventions"));
        showHidePanel.setLayout(new BoxLayout(showHidePanel, BoxLayout.PAGE_AXIS));

        List<JCheckBox> showHideCheckBoxes = new ArrayList();
        for (int stateIndex = 0; stateIndex < decisionVariable.getNumStates(); stateIndex++) {
            JCheckBox stateCheckbox = new JCheckBox(decisionVariable.getStateName(stateIndex));
            stateCheckbox.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    JCheckBox checkBox = (JCheckBox) e.getSource();
                    // Update selected (show) or unselected (hide) states of the decision
                    for (int stateIndex = 0; stateIndex < decisionVariable.getNumStates(); stateIndex++) {
                        if (decisionVariable.getStateName(stateIndex).equals(checkBox.getText())) {
                            selectedStates[stateIndex] = checkBox.isSelected();
                        }
                    }
                    refreshChartPanels();
                }
            });
            stateCheckbox.setSelected(true);
            selectedStates[stateIndex] = true;
            showHideCheckBoxes.add(stateCheckbox);
            showHidePanel.add(stateCheckbox);
        }

        JScrollPane scrollPane = new JScrollPane(showHidePanel);
        scrollPane.setBorder(new EmptyBorder(2, 2, 2, 2));
        //        scrollPane.setPreferredSize(new Dimension(150,0));
        return scrollPane;
    }

    /**
     * Replaces the chart of the cost-effectiveness plane with a new one, then hides and shows the dialog.
     */
    private void refreshChartPanels() {

        cePlanePanel.remove(ceChartPanel);
        cePlanePanel.add(getCEPlaneChartPanel(), BorderLayout.CENTER);

//        ceacPanel.remove(ceacChartPanel);
//        ceacPanel.add(getCEACChartPanel(), BorderLayout.CENTER);
        this.setVisible(false);
        this.setVisible(true);
    }

    /**
     * Returns a new chart of the cost-effectiveness plane, with the options of the decision that are shown.
     */
    public ChartPanel getCEPlaneChartPanel() {
        // JFreeChart attributes definition
        XYSeriesCollection dataset = new XYSeriesCollection();
        simulationSummaryResults.getSeriesList();
        double baseCost;
        double baseEffectiveness;
        String yAxisName ="";
        String xAxisName= "";

        // For each state of the decision
        for (int stateIndex = 0; stateIndex < decisionVariable.getNumStates(); stateIndex++) {
            if (!selectedStates[stateIndex]) continue;
            XYSeries series = new XYSeries(decisionVariable.getStateName(stateIndex));

            for (HashMap<String, CriteriaValues> seriesList : simulationSummaryResults.getSeriesList()) {
                CriteriaValues criteriaValues = seriesList.get(decisionVariable.getStateName(stateIndex));

                //FIXME this is assumming there are two criteria:
                List<EqualCriterion> criteria = criteriaValues.getCriteria();
                double xValue=  criteriaValues.getSimulationResults(criteria.get(1)).getMean();
                double yValue=  criteriaValues.getSimulationResults(criteria.get(0)).getMean();
                series.add(xValue,yValue);
                xAxisName= criteria.get(1).getCriterionName();
                yAxisName= criteria.get(0).getCriterionName();
            }

            dataset.addSeries(series);

        }
        // Set the JFreeChart parameters call
        // TODO - LOCALIZE
        JFreeChart chart = ChartFactory.createScatterPlot("Cost-effectiveness plane", // Chart title
                xAxisName,                                                    // X axis label
                yAxisName,                                               // Y axis label
                dataset,                                            // data
                PlotOrientation.VERTICAL,                            // Orientation
                true,                                                // Legend
                true,                                                // ToolTips
                false                                                // Urls
        );

        // Set general aspects
        chart.getLegend().setPosition(RectangleEdge.RIGHT);

        ceChartPanel = new ChartPanel(chart);
        ceChartPanel.setAutoscrolls(true);
        ceChartPanel.setDisplayToolTips(true);
        ceChartPanel.setMouseZoomable(true);
        XYPlot plot = (XYPlot) chart.getPlot();
        XYItemRenderer renderer = plot.getRenderer();
        NumberFormat format = new DecimalFormat("0.00", new DecimalFormatSymbols(Locale.US));
        XYToolTipGenerator generator = new StandardXYToolTipGenerator("{0}: ({1}, {2})", format, format);
        renderer.setDefaultToolTipGenerator(generator);

        return ceChartPanel;
    }

    /**
     * Returns a new chart of the cost-effectiveness acceptability curve, with a mark at the reference willingness to
     * pay. Its series have no points.
     */
    public ChartPanel getCEACChartPanel() {
        // JFreeChart attributes definition
        XYDataset dataset = createCEACDataset();

        // Set the JFreeChart parameters call
//        JFreeChart chart = ChartFactory
//                .createXYLineChart(stringDatabase.getString("CostEffectivenessResults.AcceptabilityCurve.Label"),
//                        stringDatabase.getString("CostEffectivenessResults.AcceptabilityCurve.Horizontal"),
//                        stringDatabase.getString("CostEffectivenessResults.AcceptabilityCurve.Vertical"), dataset,
//                        PlotOrientation.VERTICAL, true, true, true);


        JFreeChart chart = ChartFactory
                .createXYLineChart("CEAC","Willingness to pay","Probability cost effective", dataset,
                        PlotOrientation.VERTICAL, true, true, true);

        ceacChartPanel = new ChartPanel(chart);
        XYPlot plot = (XYPlot) chart.getPlot();

        Marker marker = new ValueMarker(referenceWTP);
        marker.setLabel("WTP");
        marker.setPaint(Color.BLACK);
        marker.setLabelTextAnchor(TextAnchor.BASELINE_CENTER);
        plot.addDomainMarker(marker);

        ceacChartPanel.setAutoscrolls(true);
        ceacChartPanel.setDisplayToolTips(true);
        ceacChartPanel.setMouseZoomable(true);

        XYItemRenderer renderer = plot.getRenderer();
        NumberFormat format = new DecimalFormat("0.00", new DecimalFormatSymbols(Locale.US));
        XYToolTipGenerator generator = new StandardXYToolTipGenerator("{0}: ({1}, {2})", format, format);
        renderer.setDefaultToolTipGenerator(generator);

        // Set general aspects
        chart.getLegend().setPosition(RectangleEdge.RIGHT);

        return ceacChartPanel;
    }

    private XYDataset createCEACDataset() {
        XYSeriesCollection dataset = new XYSeriesCollection();

        boolean atLeastOneSerie = false;
        for (int stateIndex = 0; stateIndex < decisionVariable.getNumStates(); stateIndex++) {
            if (selectedStates[stateIndex]) {
                atLeastOneSerie = true;
                XYSeries series = new XYSeries(decisionVariable.getStateName(stateIndex));
                dataset.addSeries(series);
            }
        }

        if (!atLeastOneSerie) {
            return dataset;
        }

        double maxLambda = referenceWTP * 2;
//        for (HashMap<String, CriteriaValues> seriesList : simulationSummaryResults.getSeriesList()) {
//            CriteriaValues criteriaValues = seriesList.get(decisionVariable.getStateName(stateIndex));
//
//            //FIXME this is assumming there are two criteria:
//            List<EqualCriterion> criteria = criteriaValues.getCriteria();
//            double xValue=  criteriaValues.getSimulationResults(criteria.get(1)).getMean();
//            double yValue=  criteriaValues.getSimulationResults(criteria.get(0)).getMean();
//            series.add(xValue,yValue);
//            xAxisName= criteria.get(1).getCriterionName();
//            yAxisName= criteria.get(0).getCriterionName();
//        }
//
//        //i series number
//		for (int i = 0; i < 1000; i++) {
//			double lambda = maxLambda * i / 1000;
//
//			double[] winnersForEachSerie = new double[dataset.getSeries().size()];
//
//			for (GTablePotential gTablePotential : psaResults) {
//
//				int bestSeriesIndex = -1;
//				double maxNetMonetaryBenefit = Double.NEGATIVE_INFINITY;
//
//				int seriesIndex = 0;
//				for (int stateIndex = 0; stateIndex < decisionVariable.getNumStates(); stateIndex++) {
//					if (selectedStates[stateIndex]) {
//						double netMonetaryBenefit = ((CEP) gTablePotential.elementTable.get(stateIndex))
//								.getNetMonetaryBenefit(lambda);
//
//						if (netMonetaryBenefit > maxNetMonetaryBenefit) {
//							maxNetMonetaryBenefit = netMonetaryBenefit;
//							bestSeriesIndex = seriesIndex;
//						}
//						seriesIndex++;
//					}
//				}
//				if (bestSeriesIndex != -1) {
//					winnersForEachSerie[bestSeriesIndex]++;
//				}
//			}
//
//			for (int seriesIndex = 0; seriesIndex < dataset.getSeries().size(); seriesIndex++) {
//				((XYSeries) dataset.getSeries().get(seriesIndex)).add(lambda,
//						winnersForEachSerie[seriesIndex] / sensitivityAnalysisModel.getNumberOfIterationsSimulations());
//			}
//
//		}
        return dataset;
    }

    private enum AnalysisTab {
        CEPLANE, ACCEPTABILITY_CURVE
    }
}
