/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.costeffectiveness;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.labels.StandardXYToolTipGenerator;
import org.jfree.chart.labels.XYToolTipGenerator;
import org.jfree.chart.axis.ValueAxis;
import org.jfree.chart.plot.Marker;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.plot.ValueMarker;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.renderer.xy.XYItemRenderer;
import org.jfree.chart.renderer.xy.XYLineAndShapeRenderer;
import org.jfree.chart.ui.RectangleAnchor;
import org.jfree.chart.ui.RectangleEdge;
import org.jfree.chart.ui.TextAnchor;
import org.jfree.data.xy.XYDataset;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;
import org.openmarkov.core.inference.CEPSAResults;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.network.CEP;
import org.openmarkov.gui.component.TitledPanel;
import org.openmarkov.gui.configuration.GUIColors;
import org.openmarkov.gui.window.OMTabbedPane;

import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.event.ChangeListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.geom.Ellipse2D;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

/**
 * The scatter plot on the cost-effectiveness plane and the acceptability curve of the results of a probabilistic
 * cost-effectiveness analysis, in two tabs, with the values relative to the first option and a willingness to pay
 * (WTP) of 30000.
 *
 * <p>With the results of a single series of a simulation, {@link #ofOneSeries}, the plane has one point per option, the
 * mean of its individuals, who can be shown too; the values are absolute, and the acceptability curve is disabled.
 *
 * @author jperez-martin
 * @author Manuel Arias
 */
public class CEProbabilisticPanel extends JPanel {

    private static final int DEFAULT_LAMBDA = 30000;

    private final CEPSAResults results;

    /** The individuals of the only series, one per sample, or null when the results are not those of one series. */
    private final CEPSAResults individuals;

    /** The box that shows the individuals, or null when there are none. */
    private JCheckBox individualsCheckBox;

    private final StringDatabase stringDatabase = StringDatabase.getUniqueInstance();

    private double evaluationWTP = DEFAULT_LAMBDA;

    private double referenceWTP = DEFAULT_LAMBDA;

    /** Whether each option is shown, in both tabs. */
    private final boolean[] selectedStates;

    /** The show/hide check boxes of each tab, one per option */
    private final List<List<JCheckBox>> showHideCheckBoxSets = new ArrayList<>();

    private JRadioButton absoluteRadioButton;

    private JRadioButton relativeRadioButton;

    private JComboBox<String> relativeDecisionSelector;

    /** The options that {@link #relativeDecisionSelector} offers: those that are possible with the findings. */
    private final List<Integer> referenceOptions;

    private ChartPanel ceChartPanel;

    private ChartPanel ceacChartPanel;

    private JPanel cePlanePanel;

    private JPanel ceacPanel;

    private JSlider cePlaneLambdaSelector;

    private JSlider ceacLambdaSelector;

    private JTextField cePlaneLambdaSelectorTextField;

    private JTextField ceacLambdaSelectorTextField;

    public CEProbabilisticPanel(CEPSAResults results) {
        this(results, null);
    }

    /**
     * The panel of one series of a simulation.
     *
     * @param means       the results of the series, in one sample
     * @param individuals the results of each individual, with the same options, one sample per individual
     */
    public static CEProbabilisticPanel ofOneSeries(CEPSAResults means, CEPSAResults individuals) {
        return new CEProbabilisticPanel(means, individuals);
    }

    private CEProbabilisticPanel(CEPSAResults results, CEPSAResults individuals) {
        super(new BorderLayout());
        this.results = results;
        this.individuals = individuals;
        this.selectedStates = new boolean[results.getNumOptions()];
        this.referenceOptions = IntStream.range(0, results.getNumOptions()).filter(results::isPossible).boxed().toList();
        OMTabbedPane tabbedPane = new OMTabbedPane();
        tabbedPane.addTab(stringDatabase.getString("SensitivityAnalysis.Type.CEPlane"), null, getCEPlanePanel(), null);
        tabbedPane.addTab(stringDatabase.getString("SensitivityAnalysis.Type.AcceptabilityCurve"), null,
                          getAcceptabilityCurvePanel(), null);
        add(tabbedPane, BorderLayout.CENTER);
        // With a single possible option there is no other one to compare it with
        boolean comparable = referenceOptions.size() > 1;
        boolean relative = comparable && individuals == null;
        relativeRadioButton.setEnabled(comparable);
        relativeRadioButton.setSelected(relative);
        relativeDecisionSelector.setEnabled(relative);
        if (individuals != null) {
            int curveTab = tabbedPane.indexOfComponent(ceacPanel);
            tabbedPane.setEnabledAt(curveTab, false);
            tabbedPane.setToolTipTextAt(curveTab, stringDatabase.getString("CostEffectivenessPlane.CurveNeedsSeries"));
        }
        refreshChartPanels();
    }

    /**
     * Builds the tab of the cost-effectiveness plane: the chart, the display and show/hide options on the right and,
     * when some result depends on the WTP, the WTP selector on the left.
     */
    private JPanel getCEPlanePanel() {
        cePlanePanel = new JPanel();
        cePlanePanel.setLayout(new BorderLayout());
        if (results.dependsOnWillingnessToPay()) {
            cePlanePanel.add(getIntervalsPanel(AnalysisTab.CEPLANE), BorderLayout.WEST);
        }
        cePlanePanel.add(getAbsRelShowHidePanel(), BorderLayout.EAST);
        cePlanePanel.add(getCEPlaneChartPanel(), BorderLayout.CENTER);
        if (individuals != null) {
            cePlanePanel.add(getIndividualsPanel(), BorderLayout.SOUTH);
        }
        return cePlanePanel;
    }

    /**
     * Builds the box that shows the individuals, with a note beside it: why there is no acceptability curve or, when
     * the individuals are shown, what they mean.
     */
    private JPanel getIndividualsPanel() {
        individualsCheckBox = new JCheckBox(stringDatabase.getString("CostEffectivenessPlane.ShowIndividuals"));
        JLabel note = new JLabel(stringDatabase.getString("CostEffectivenessPlane.CurveNeedsSeries"));
        note.setForeground(UIManager.getColor("Label.disabledForeground"));
        individualsCheckBox.addActionListener(e -> {
            note.setText(stringDatabase.getString(individualsCheckBox.isSelected()
                                                          ? "CostEffectivenessPlane.WhatIndividualsShow"
                                                          : "CostEffectivenessPlane.CurveNeedsSeries"));
            refreshChartPanels();
        });
        JPanel individualsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        individualsPanel.add(individualsCheckBox);
        individualsPanel.add(note);
        return individualsPanel;
    }

    /**
     * Builds the tab of the acceptability curve: the chart, the show/hide options on the right and the selector of
     * the reference WTP on the left.
     */
    private JPanel getAcceptabilityCurvePanel() {
        ceacPanel = new JPanel();
        ceacPanel.setLayout(new BorderLayout());
        ceacPanel.add(getCEACChartPanel(), BorderLayout.CENTER);
        ceacPanel.add(getShowHidePanel(), BorderLayout.EAST);
        ceacPanel.add(getIntervalsPanel(AnalysisTab.ACCEPTABILITY_CURVE), BorderLayout.WEST);
        return ceacPanel;
    }

    /**
     * Builds the panel where the user chooses a WTP, with a number field and a slider from 0 to 100000: for the
     * cost-effectiveness plane, the WTP at which costs and effectivenesses are taken; for the acceptability curve, the
     * reference WTP, which the chart marks and whose double is the end of the curve.
     */
    private JPanel getIntervalsPanel(final AnalysisTab analysisTab) {
        // TODO - Localize
        JPanel intervalsPanel = new TitledPanel(
                analysisTab == AnalysisTab.CEPLANE ? "WTP for evaluation" : "WTP of reference");

        final ChangeListener sliderChangeLister = e -> {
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
        };

        intervalsPanel.setLayout(new BorderLayout());
        JTextField lambdaSelectorTextField = new JTextField(10);
        lambdaSelectorTextField.setText(String.valueOf(DEFAULT_LAMBDA));
        lambdaSelectorTextField.setHorizontalAlignment(SwingConstants.CENTER);
        lambdaSelectorTextField.addKeyListener(new KeyAdapter() {
            @Override public void keyTyped(KeyEvent e) {
                char c = e.getKeyChar();
                if (!Character.isDigit(c) && c != '.' && c != 'E') {
                    e.consume();
                }
            }
        });
        lambdaSelectorTextField.addActionListener(e -> {
            Double typed = willingnessToPayIn(lambdaSelectorTextField);
            if (typed == null) {
                lambdaSelectorTextField.setText(
                        String.valueOf(analysisTab == AnalysisTab.CEPLANE ? evaluationWTP : referenceWTP));
                return;
            }
            JSlider lambdaSelector;
            if (analysisTab == AnalysisTab.CEPLANE) {
                lambdaSelector = cePlaneLambdaSelector;
                lambdaSelector.removeChangeListener(sliderChangeLister);
                evaluationWTP = typed;
                cePlaneLambdaSelector.setValue((int) evaluationWTP);
                lambdaSelector.addChangeListener(sliderChangeLister);
            } else if (analysisTab == AnalysisTab.ACCEPTABILITY_CURVE) {
                lambdaSelector = ceacLambdaSelector;
                lambdaSelector.removeChangeListener(sliderChangeLister);
                referenceWTP = typed;
                ceacLambdaSelector.setValue((int) referenceWTP);
                lambdaSelector.addChangeListener(sliderChangeLister);
            }
            refreshChartPanels();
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
        lambdaSelector.setValue(DEFAULT_LAMBDA);
        intervalsPanel.add(lambdaSelector, BorderLayout.CENTER);

        lambdaSelector.addChangeListener(sliderChangeLister);

        if (analysisTab == AnalysisTab.CEPLANE) {
            cePlaneLambdaSelector = lambdaSelector;
        } else if (analysisTab == AnalysisTab.ACCEPTABILITY_CURVE) {
            ceacLambdaSelector = lambdaSelector;
        }

        return intervalsPanel;
    }

    /** The number written in {@code field} if it is finite and not lower than 0, otherwise {@code null}. */
    private static Double willingnessToPayIn(JTextField field) {
        try {
            double value = Double.parseDouble(field.getText());
            return value >= 0 && Double.isFinite(value) ? value : null;
        } catch (NumberFormatException notANumber) {
            return null;
        }
    }

    /** Builds the right column with both panels: the display options and the show/hide check boxes */
    private JPanel getAbsRelShowHidePanel() {
        JPanel absRelShowHidePanel = new JPanel();
        absRelShowHidePanel.setLayout(new BorderLayout());
        absRelShowHidePanel.add(getAbsoluteRelativePanel(), BorderLayout.NORTH);
        absRelShowHidePanel.add(getShowHidePanel(), BorderLayout.SOUTH);
        return absRelShowHidePanel;
    }

    /**
     * Returns the panel where the user chooses whether the plane shows absolute values or values minus those of an
     * option of the decision
     */
    private JPanel getAbsoluteRelativePanel() {
        JPanel absoluteRelativePanel = new JPanel();
        // TODO - LOCALIZE
        absoluteRelativePanel.setBorder(new TitledBorder("Display:"));
        absoluteRelativePanel.setLayout(new BoxLayout(absoluteRelativePanel, BoxLayout.PAGE_AXIS));

        ButtonGroup buttonGroup = new ButtonGroup();
        absoluteRadioButton = new JRadioButton("Absolute");
        relativeRadioButton = new JRadioButton("Relative to:");
        absoluteRadioButton.setSelected(true);
        absoluteRadioButton.addActionListener(e -> {
            relativeDecisionSelector.setEnabled(false);
            refreshChartPanels();
        });
        relativeRadioButton.addActionListener(e -> {
            relativeDecisionSelector.setEnabled(true);
            refreshChartPanels();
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
        for (int option : referenceOptions) {
            relativeDecisionSelector.addItem(results.getOptionNames().get(option));
        }
        relativeDecisionSelector.setEnabled(false);
        relativeDecisionSelector.addActionListener(e -> refreshChartPanels());

        absoluteRelativePanel.add(relativeDecisionSelector);
        absoluteRelativePanel.add(new JPanel());

        return absoluteRelativePanel;
    }

    /**
     * Returns the scroll pane with a check box for each option, all of them selected except those that are impossible
     * with the findings, which are disabled. Hiding an option hides it in both tabs.
     */
    private JScrollPane getShowHidePanel() {
        // TODO - LOCALIZE
        JPanel showHidePanel = new TitledPanel("Show/hide interventions");
        showHidePanel.setLayout(new BoxLayout(showHidePanel, BoxLayout.PAGE_AXIS));

        List<JCheckBox> showHideCheckBoxes = new ArrayList<>();
        for (int option = 0; option < results.getNumOptions(); option++) {
            int shownOption = option;
            JCheckBox optionCheckbox = new JCheckBox(results.getOptionNames().get(option));
            optionCheckbox.addActionListener(e -> {
                boolean shown = ((JCheckBox) e.getSource()).isSelected();
                selectedStates[shownOption] = shown;
                for (List<JCheckBox> checkBoxes : showHideCheckBoxSets) {
                    checkBoxes.get(shownOption).setSelected(shown);
                }
                refreshChartPanels();
            });
            boolean possible = results.isPossible(option);
            optionCheckbox.setSelected(possible);
            optionCheckbox.setEnabled(possible);
            selectedStates[option] = possible;
            showHideCheckBoxes.add(optionCheckbox);
            showHidePanel.add(optionCheckbox);
        }
        showHideCheckBoxSets.add(showHideCheckBoxes);

        JScrollPane scrollPane = new JScrollPane(showHidePanel);
        scrollPane.setBorder(new EmptyBorder(2, 2, 2, 2));
        return scrollPane;
    }

    /** Rebuilds the charts of both tabs with the options chosen now */
    private void refreshChartPanels() {
        cePlanePanel.remove(ceChartPanel);
        cePlanePanel.add(getCEPlaneChartPanel(), BorderLayout.CENTER);
        ceacPanel.remove(ceacChartPanel);
        ceacPanel.add(getCEACChartPanel(), BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    /**
     * Get cost-effectiveness plane chart: for each option shown, a point for each sample with its effectiveness and
     * cost at the evaluation WTP, absolute or minus those of the reference option. A sample in which the option or the
     * reference is impossible has no point. The individuals, if they are shown, are small points of the same colours
     */
    private ChartPanel getCEPlaneChartPanel() {
        XYSeriesCollection dataset = pointsOf(results);

        // TODO - LOCALIZE
        JFreeChart chart = ChartFactory.createScatterPlot("Cost-effectiveness plane", results.getEffectivenessLabel(),
                                                          results.getCostLabel(), dataset, PlotOrientation.VERTICAL,
                                                          true, true, false);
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
        if (individuals != null) {
            showOneSeries(plot, (XYLineAndShapeRenderer) renderer);
        }
        return ceChartPanel;
    }

    /** Draws the means of the only series as big points and, if they are to be shown, the individuals behind them. */
    private void showOneSeries(XYPlot plot, XYLineAndShapeRenderer means) {
        XYLineAndShapeRenderer small = new XYLineAndShapeRenderer(false, true);
        means.setUseOutlinePaint(true);
        for (int series = 0; series < plot.getDataset().getSeriesCount(); series++) {
            Color colour = (Color) means.lookupSeriesPaint(series);
            means.setSeriesShape(series, new Ellipse2D.Double(-6, -6, 12, 12));
            means.setSeriesOutlinePaint(series, Color.BLACK);
            small.setSeriesPaint(series, new Color(colour.getRed(), colour.getGreen(), colour.getBlue(), 70));
            small.setSeriesShape(series, new Ellipse2D.Double(-2, -2, 4, 4));
            small.setSeriesVisibleInLegend(series, false);
        }
        if (individualsCheckBox != null && individualsCheckBox.isSelected()) {
            plot.setDataset(1, pointsOf(individuals));
            plot.setRenderer(1, small);
        }
        for (ValueAxis axis : List.of(plot.getDomainAxis(), plot.getRangeAxis())) {
            // Around a single value the axis would only have room for that value, with meaningless marks
            if (plot.getDataRange(axis) != null && plot.getDataRange(axis).getLength() == 0) {
                axis.setAutoRange(false);
                double value = plot.getDataRange(axis).getCentralValue();
                double margin = value == 0 ? 1 : Math.abs(value) / 2;
                axis.setRange(value - margin, value + margin);
            }
        }
    }

    /** For each option shown, the points of {@code samples}, as the plane draws them. */
    private XYSeriesCollection pointsOf(CEPSAResults samples) {
        XYSeriesCollection dataset = new XYSeriesCollection();
        for (int option = 0; option < results.getNumOptions(); option++) {
            if (!selectedStates[option]) {
                continue;
            }
            XYSeries series = new XYSeries(results.getOptionNames().get(option), false);
            for (int sample = 0; sample < samples.getNumSamples(); sample++) {
                CEP cep = samples.get(sample, option);
                if (cep.isZero()) {
                    continue;
                }
                double baseCost = 0;
                double baseEffectiveness = 0;
                if (relativeRadioButton.isSelected()) {
                    CEP reference = samples.get(sample, referenceOptions.get(relativeDecisionSelector.getSelectedIndex()));
                    if (reference.isZero()) {
                        continue;
                    }
                    baseCost = reference.getCost(evaluationWTP);
                    baseEffectiveness = reference.getEffectiveness(evaluationWTP);
                }
                series.add(cep.getEffectiveness(evaluationWTP) - baseEffectiveness,
                           cep.getCost(evaluationWTP) - baseCost);
            }
            dataset.addSeries(series);
        }
        return dataset;
    }

    /**
     * Builds the acceptability curve: for each option shown, the fraction of the samples in which it has the greatest
     * net monetary benefit among the options shown, at 1000 values of the WTP from 0 to twice the reference WTP,
     * which a line marks.
     */
    private ChartPanel getCEACChartPanel() {
        XYDataset dataset = createCEACDataset();
        JFreeChart chart = ChartFactory
                .createXYLineChart(stringDatabase.getString("CostEffectivenessResults.AcceptabilityCurve"),
                                   stringDatabase.getString("CostEffectivenessResults.AcceptabilityCurve.Horizontal"),
                                   stringDatabase.getString("CostEffectivenessResults.AcceptabilityCurve.Vertical"),
                                   dataset, PlotOrientation.VERTICAL, true, true, true);

        ceacChartPanel = new ChartPanel(chart);
        XYPlot plot = (XYPlot) chart.getPlot();

        Marker marker = new ValueMarker(referenceWTP);
        marker.setLabel("WTP");
        marker.setPaint(GUIColors.General.TEXT.getColor());
        marker.setLabelAnchor(RectangleAnchor.TOP_RIGHT);
        marker.setLabelTextAnchor(TextAnchor.TOP_LEFT);
        plot.addDomainMarker(marker);

        ceacChartPanel.setAutoscrolls(true);
        ceacChartPanel.setDisplayToolTips(true);
        ceacChartPanel.setMouseZoomable(true);

        XYItemRenderer renderer = plot.getRenderer();
        NumberFormat format = new DecimalFormat("0.00", new DecimalFormatSymbols(Locale.US));
        XYToolTipGenerator generator = new StandardXYToolTipGenerator("{0}: ({1}, {2})", format, format);
        renderer.setDefaultToolTipGenerator(generator);

        chart.getLegend().setPosition(RectangleEdge.RIGHT);
        return ceacChartPanel;
    }

    private XYDataset createCEACDataset() {
        XYSeriesCollection dataset = new XYSeriesCollection();
        List<Integer> shownOptions = new ArrayList<>();
        for (int option = 0; option < results.getNumOptions(); option++) {
            if (selectedStates[option]) {
                shownOptions.add(option);
                dataset.addSeries(new XYSeries(results.getOptionNames().get(option)));
            }
        }
        double maxLambda = referenceWTP * 2;
        for (int i = 0; i < 1000 && !shownOptions.isEmpty(); i++) {
            double lambda = maxLambda * i / 1000;
            double[] probabilities = results.probabilityOfBeingCostEffective(lambda, selectedStates);
            for (int series = 0; series < shownOptions.size(); series++) {
                dataset.getSeries(series).add(lambda, probabilities[shownOptions.get(series)]);
            }
        }
        return dataset;
    }

    private enum AnalysisTab {
        CEPLANE, ACCEPTABILITY_CURVE
    }
}
