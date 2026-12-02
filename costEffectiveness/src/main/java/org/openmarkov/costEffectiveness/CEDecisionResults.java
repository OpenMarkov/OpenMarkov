/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.costEffectiveness;

import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.axis.ValueAxis;
import org.jfree.chart.labels.StandardXYToolTipGenerator;
import org.jfree.chart.labels.XYToolTipGenerator;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.renderer.xy.XYItemRenderer;
import org.jfree.chart.renderer.xy.XYLineAndShapeRenderer;
import org.jfree.chart.ui.RectangleEdge;
import org.jfree.data.xy.XYDataset;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.inference.tasks.CEAnalysis;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.network.CEP;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Util;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.GTablePotential;
import org.openmarkov.core.model.network.potential.StrategyTree;
import org.openmarkov.gui.commonComponents.JComboBoxFunctionRender;
import org.openmarkov.gui.configuration.GUIColors;
import org.openmarkov.gui.dialog.costeffectiveness.InterventionDialog;
import org.openmarkov.gui.loader.element.OpenMarkovLogoIcon;
import org.openmarkov.gui.window.OMTabbedPane;
import org.openmarkov.inference.algorithm.variableElimination.operation.CEBaseOperations;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VECEAnalysis;

import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.DefaultCellEditor;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableColumn;
import javax.swing.table.TableColumnModel;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.FlowLayout;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EventObject;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.Locale;

/**
 * Dialog with the results of the cost-effectiveness analysis of a network for each option of a decision. Its three
 * tabs show a table with the cost, the effectiveness and, if there are any, the intervention of each option; the
 * cost-effectiveness plane, in absolute values or relative to one option; and the options on the frontier with their
 * incremental cost-effectiveness ratios (ICER). When the results depend on the willingness to pay, a list on the left
 * of each tab lets the user choose the interval of thresholds shown.
 *
 * @author jperez-martin
 */
public class CEDecisionResults extends JDialog {
    
    private static final int COLUMN_STATE_NAME = 0;
    private static final int COLUMN_COST = 1;
    private static final int COLUMN_EFFECTIVENESS = 2;
    private static final int COLUMN_INTERVENTION = 3;
    private static final int COLUMN_ICER = 3;
    private static final String CLICKABLE_COLUMN_COLOR = "#DDF5D8";
    private static final int DEFAULT_NUM_SIGNIFICANT_NUMBERS = 6;
	private ProbNet probNet;
	/**
	 * Cost-effectiveness task (conditioned on the decision variable)
	 */
	private CEAnalysis veceAnalysis;
	/**
	 * Conditioning decision variable
	 */
	private Variable decisionVariable;
	private OMTabbedPane tabbedPane;
	private StringDatabase stringDatabase = StringDatabase.getUniqueInstance();
	/**
	 * Selected minimal threshold of the cost-effectiveness partition
	 */
	private double selectedMinThreshold;
	/**
	 * Selected maximal threshold of the cost-effectiveness partition
	 */
	private double selectedMaxThreshold;
	/**
	 * Mean of min and max selected thresholds
	 */
	private double meanThreshold;
	/**
	 * Resulting cepsForDecision (one per decision state)
	 */
	private CEP[] cepsForDecision;
	/**
	 * Resulting GTablePotential
	 */
	private GTablePotential gtablePotentialResult;
	/**
	 * Thresholds of the options in increasing order: the bounds of the intervals the user chooses from. Set only
	 * when there is more than one interval.
	 */
	private List<Double> thresholdList;
	/**
	 * GUI controls
	 */
	private JRadioButton absoluteRadioButton;
	private JRadioButton relativeRadioButton;
	private JComboBox<State> relativeDecisionSelector;
	private List<JCheckBox> cePlaneShowHideCheckBoxes;
	private List<JCheckBox> frontierInterventionsShowHideCheckBoxes;
	private ChartPanel ceChartPanel;
	private List<JRadioButton> analysisThresholdsRadioButtons;
	private List<JRadioButton> cePlanethresholdsRadioButtons;
	private List<JRadioButton> frontierInterventionsthresholdsRadioButtons;
	private JPanel analysisTablePanel;
	private JPanel analysisPanel;
	private JPanel cePlanePanel;
	private JPanel frontierInterventionsPanel;
	private JPanel frontierInterventionsTablePanel;
	private boolean hasInterventions;

	/**
	 * Runs the cost-effectiveness analysis of {@code probNet} with {@code evidenceCase} for each option of
	 * {@code decisionVariable}, and shows the dialog.
	 *
	 * @throws IncompatibleEvidenceException if the evidence is impossible with every option
	 */
	public CEDecisionResults(Window owner, ProbNet probNet, EvidenceCase evidenceCase, Variable decisionVariable)
            throws NonProjectablePotentialException, IncompatibleEvidenceException, NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
		super(owner);
		this.probNet = probNet;
		this.decisionVariable = decisionVariable;

		// Run the task

		veceAnalysis = new VECEAnalysis(probNet);
		veceAnalysis.setPreResolutionEvidence(evidenceCase);
		veceAnalysis.setDecisionVariable(decisionVariable);
		gtablePotentialResult = veceAnalysis.getUtility();
		cepsForDecision = new CEP[gtablePotentialResult.elementTable.size()];
		for (int i = 0; i < cepsForDecision.length; i++) {
			cepsForDecision[i] = (CEP) gtablePotentialResult.elementTable.get(i);
		}
		checkSomeOptionIsPossible(cepsForDecision);

		hasInterventions = false;
		for (Object cep : gtablePotentialResult.elementTable) {
			StrategyTree[] strategyTrees = ((CEP) cep).getStrategyTrees();
			if (strategyTrees != null && strategyTrees.length != 0 && strategyTrees[0] != null) {
				hasInterventions = true;
				break;
			}
		}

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
                "OpenMarkov - " + stringDatabase.getString("CostEffectivenessResults.Title") + " - " + probNet
						.getName());
		this.setIconImage(OpenMarkovLogoIcon.getUniqueInstance().getOpenMarkovLogoIconImage16());
		setContentPane(getJContentPane());
		pack();
	}

	/**
	 * Gets the content pane with the tabbed pane
	 *
	 * @return content pane
	 */
	private JPanel getJContentPane() {
		JPanel jContentPane = new JPanel();
		jContentPane.setLayout(new BorderLayout());
		jContentPane.add(getTabbedPane(), BorderLayout.CENTER);
		return jContentPane;
	}

	/**
	 * Returns the tabbed pane with the analysis, the cost-effectiveness plane and the frontier interventions tabs,
	 * creating it the first time.
	 */
	private JTabbedPane getTabbedPane() {
		if (tabbedPane == null) {
			tabbedPane = new OMTabbedPane();
			tabbedPane
					.addTab(stringDatabase.getString("CostEffectivenessResults.Analysis.Tab"), null, getAnalysisPanel(),
							null);
			tabbedPane.addTab(stringDatabase.getString("CostEffectivenessResults.Plane.Tab"), null, getCEPlanePanel(),
					null);

			tabbedPane.addTab(stringDatabase.getString("CostEffectivenessResults.FrontierInterventions.Tab"), null,
					getFrontierInterventionsPanel(), null);
		}
		return tabbedPane;
	}

	/**
	 * Gets a JPanel with the cost-effectiveness results
	 *
	 * @return cost-effectiveness results
	 */
	private JPanel getAnalysisPanel() {
		analysisPanel = new JPanel();
		analysisPanel.setLayout(new BorderLayout());
		analysisPanel.add(getIntervalsPanel(AnalysisTab.ANALYSIS), BorderLayout.WEST);
		analysisPanel.add(getAnalysisTablePanel(), BorderLayout.CENTER);
		return analysisPanel;
	}

	/**
	 * Gets the cost-effectiveness plane
	 *
	 * @return cost-effectiveness plane
	 */
	public JPanel getCEPlanePanel() {
		cePlanePanel = new JPanel();
		cePlanePanel.setLayout(new BorderLayout());
		cePlanePanel.add(getIntervalsPanel(AnalysisTab.CEPLANE), BorderLayout.WEST);
		cePlanePanel.add(getAbsRelShowHidePanel(AnalysisTab.CEPLANE), BorderLayout.EAST);
		cePlanePanel.add(getCEPlaneChartPanel(), BorderLayout.CENTER);

		return cePlanePanel;
	}

	/**
	 * Gets the frontier interventions panel
	 *
	 * @return frontier interventions panel
	 */
	public JPanel getFrontierInterventionsPanel() {
		frontierInterventionsPanel = new JPanel();
		frontierInterventionsPanel.setLayout(new BorderLayout());
		frontierInterventionsPanel.add(getIntervalsPanel(AnalysisTab.FRONTIER_INTERVENTIONS), BorderLayout.WEST);
		frontierInterventionsPanel.add(getShowHidePanel(AnalysisTab.FRONTIER_INTERVENTIONS), BorderLayout.EAST);
		frontierInterventionsPanel.add(getFrontierInterventionsTablePanel(), BorderLayout.CENTER);

		return frontierInterventionsPanel;
	}

	/**
	 * Returns a scroll pane with a radio button for each interval between consecutive thresholds of the options, the
	 * first one selected; choosing another one updates the three tabs. The pane is empty when the results do not
	 * depend on the threshold.
	 */
	public JScrollPane getIntervalsPanel(final AnalysisTab analysisTab) {

		JPanel intervalsPanel = new JPanel();

		Set<Double> thresholds = thresholdsOf(cepsForDecision);
		boolean moreThanOneInterval = !thresholds.isEmpty();

		// If there are more than one interval, is necessary get the compact intervals and paint it into the panel
		if (moreThanOneInterval) {
			intervalsPanel
                    .setBorder(new TitledBorder(stringDatabase.getString("CostEffectivenessResults.Intervals")));
			intervalsPanel.setLayout(new BoxLayout(intervalsPanel, BoxLayout.PAGE_AXIS));

			thresholdList = new ArrayList<>(thresholds);
			Collections.sort(thresholdList);
			List<JRadioButton> thresholdsRadioButtons = new ArrayList<>();
			ButtonGroup buttonGroup = new ButtonGroup();
			double lowerBound = 0;

			for (double threshold : thresholdList) {
				JRadioButton intervalRadioButton = new JRadioButton(
						Util.roundWithSignificantFigures(lowerBound, DEFAULT_NUM_SIGNIFICANT_NUMBERS) + " - " + Util
								.roundWithSignificantFigures(threshold, DEFAULT_NUM_SIGNIFICANT_NUMBERS));
				buttonGroup.add(intervalRadioButton);
				thresholdsRadioButtons.add(intervalRadioButton);
				intervalsPanel.add(intervalRadioButton);
				intervalRadioButton.addActionListener(new ActionListener() {
					@Override public void actionPerformed(ActionEvent e) {
						thresholdChanged(analysisTab);
					}
				});
				lowerBound = threshold;
			}
			JRadioButton intervalRadioButton = new JRadioButton(
					Util.roundWithSignificantFigures(lowerBound, DEFAULT_NUM_SIGNIFICANT_NUMBERS) + " - "
							+ Double.POSITIVE_INFINITY);

			buttonGroup.add(intervalRadioButton);
			intervalRadioButton.addActionListener(new ActionListener() {
				@Override public void actionPerformed(ActionEvent e) {
					thresholdChanged(analysisTab);
				}
			});
			thresholdsRadioButtons.add(intervalRadioButton);
			intervalsPanel.add(intervalRadioButton);

			thresholdsRadioButtons.get(0).setSelected(true);

			// If the selected tab is "Analysis" are the radio buttons for analysis
			if (analysisTab == AnalysisTab.ANALYSIS) {
				analysisThresholdsRadioButtons = thresholdsRadioButtons;
			} else if (analysisTab == AnalysisTab.CEPLANE) {
				cePlanethresholdsRadioButtons = thresholdsRadioButtons;
			} else if (analysisTab == AnalysisTab.FRONTIER_INTERVENTIONS) {
				frontierInterventionsthresholdsRadioButtons = thresholdsRadioButtons;
			}

		} else {
			selectedMinThreshold = 0;
			selectedMaxThreshold = Double.POSITIVE_INFINITY;
		}

		JScrollPane scrollPane = new JScrollPane(intervalsPanel);
		scrollPane.setBorder(new EmptyBorder(2, 2, 2, 2));
		return scrollPane;
	}

	/**
	 * Get the Panel with the JTable
	 *
	 * @return Panel with the JTable
	 */
	public JPanel getAnalysisTablePanel() {
		analysisTablePanel = new JPanel();
		analysisTablePanel.add(new JScrollPane(getAnalysisTable()));
		return analysisTablePanel;
	}

	/**
	 * Get the Panel with the JTable
	 *
	 * @return Panel with the JTable
	 */
	public JPanel getFrontierInterventionsTablePanel() {
		frontierInterventionsTablePanel = new JPanel();
		frontierInterventionsTablePanel.add(new JScrollPane(getFrontierInterventionsTable()));
		return frontierInterventionsTablePanel;
	}

	/**
	 * Returns a table, which cannot be edited, with a row per option of the decision: its cost and effectiveness at
	 * the selected threshold and, if there are interventions, a cell that shows the intervention when clicked.
	 */
	public JTable getAnalysisTable() {
		int numColumns = getColumns(AnalysisTab.ANALYSIS).length;
		// Set data in jTable
		Object[][] values = analysisRows(decisionVariable, cepsForDecision, meanThreshold, numColumns, hasInterventions,
				stringDatabase.getString("CostEffectivenessResults.Impossible"));

		final JTable jtable = new JTable(values, getColumns(AnalysisTab.ANALYSIS)) {
			@Override public void doLayout() {
				if (tableHeader != null) {
					TableColumn resizingColumn = tableHeader.getResizingColumn();
					//  Viewport size changed. Increase last columns width

					if (resizingColumn == null) {
						TableColumnModel tcm = getColumnModel();
						int lastColumn = tcm.getColumnCount() - 1;
						tableHeader.setResizingColumn(tcm.getColumn(lastColumn));
					}
				}

				super.doLayout();
			}

			@Override public boolean getScrollableTracksViewportWidth() {
				return getPreferredSize().width < getParent().getWidth();
			}
		};

		jtable.addMouseListener(new MouseAdapter() {
			@Override public void mouseClicked(MouseEvent event) {
				int row = jtable.rowAtPoint(event.getPoint());
				int column = jtable.columnAtPoint(event.getPoint());
				if (column == COLUMN_INTERVENTION && !cepsForDecision[row].isZero()) {
					StrategyTree strategyTree = cepsForDecision[row].getIntervention(meanThreshold);

					if (strategyTree != null) {
                        InterventionDialog interventionDialog = new InterventionDialog(getOwner(), probNet, strategyTree);
                        interventionDialog.setVisible(true);
					}
				}
			}
		});

		DefaultCellEditor notEditableCellEditor = new DefaultCellEditor(new JTextField()) {
			@Override public boolean isCellEditable(EventObject anEvent) {
				return false;
			}
		};

		for (int columnIndex = 0; columnIndex < jtable.getColumnModel().getColumnCount(); columnIndex++) {
			jtable.getColumnModel().getColumn(columnIndex).setCellEditor(notEditableCellEditor);
			jtable.getColumnModel().getColumn(columnIndex).setCellRenderer(getDoubleCellRenderer());
		}

		DefaultTableCellRenderer headerRenderer = new DefaultTableCellRenderer();
		headerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
		jtable.getTableHeader().setDefaultRenderer(headerRenderer);
		// Set colors in jTable
		DefaultTableCellRenderer renderer = new DefaultTableCellRenderer();
		renderer.setBackground(Color.decode(CLICKABLE_COLUMN_COLOR));
		renderer.setForeground(Color.BLACK);

		if (hasInterventions) {
			jtable.getColumnModel().getColumn(COLUMN_INTERVENTION).setCellRenderer(renderer);
		}

		// The first column is wide enough for the name of an option that says it is impossible
		TableColumn names = jtable.getColumnModel().getColumn(COLUMN_STATE_NAME);
		FontMetrics metrics = jtable.getFontMetrics(jtable.getFont());
		for (int row = 0; row < values.length; row++) {
			if (cepsForDecision[row].isZero()) {
				int width = metrics.stringWidth(String.valueOf(values[row][COLUMN_STATE_NAME])) + 10;
				names.setMinWidth(Math.max(names.getMinWidth(), width));
			}
		}

		return jtable;
	}

	/** @throws IncompatibleEvidenceException.EvidenceIsImpossible if the evidence is impossible with every option */
	public static void checkSomeOptionIsPossible(CEP[] ceps) throws IncompatibleEvidenceException.EvidenceIsImpossible {
		if (Arrays.stream(ceps).allMatch(CEP::isZero)) {
			throw new IncompatibleEvidenceException.EvidenceIsImpossible();
		}
	}

	/**
	 * @return the thresholds of the options that have more than one interval. An option that is impossible with
	 * the evidence has none
	 */
	public static Set<Double> thresholdsOf(CEP[] ceps) {
		Set<Double> thresholds = new LinkedHashSet<>();
		for (CEP cep : ceps) {
			if (!cep.isZero() && cep.getNumIntervals() > 1) {
				for (double threshold : cep.getThresholds()) {
					thresholds.add(threshold);
				}
			}
		}
		return thresholds;
	}

	/**
	 * @return a row per option with its name, cost, effectiveness and, if asked, intervention at that threshold.
	 * An option that is impossible with the evidence says so after its name and has no values
	 */
	public static Object[][] analysisRows(Variable decisionVariable, CEP[] ceps, double threshold, int numColumns,
			boolean withInterventions, String impossible) {
		Object[][] values = new Object[ceps.length][numColumns];
		for (int row = 0; row < ceps.length; row++) {
			if (ceps[row].isZero()) {
				values[row][COLUMN_STATE_NAME] = decisionVariable.getStateName(row) + " (" + impossible + ")";
				values[row][COLUMN_COST] = "-";
				values[row][COLUMN_EFFECTIVENESS] = "-";
				continue;
			}
			values[row][COLUMN_STATE_NAME] = decisionVariable.getStateName(row);
			values[row][COLUMN_COST] = ceps[row].getCost(threshold);
			values[row][COLUMN_EFFECTIVENESS] = ceps[row].getEffectiveness(threshold);
			if (withInterventions) {
				values[row][COLUMN_INTERVENTION] = ceps[row].getIntervention(threshold);
			}
		}
		return values;
	}

	private DefaultTableCellRenderer getDoubleCellRenderer() {
		DefaultTableCellRenderer doubleCellRenderer = new DefaultTableCellRenderer() {
			@Override public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
					boolean hasFocus, int row, int column) {

				if (value instanceof Double) {
					value = Util.roundWithSignificantFigures((Double) value, DEFAULT_NUM_SIGNIFICANT_NUMBERS);
				}
				return super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
			}
		};
		return doubleCellRenderer;
	}

	/**
	 * Returns a table, which cannot be edited, with the options on the frontier among those checked in the frontier
	 * interventions tab, in frontier order: their cost and effectiveness at the selected threshold and their ICER with
	 * respect to the previous option on the frontier ({@code "--"} for the first one).
	 */
	public JTable getFrontierInterventionsTable() {

		// Named by position: two options with the same cost and effectiveness have equal partitions
		List<Integer> frontierOptions = frontierOptions(decisionVariable, cepsForDecision,
				selectedOptions(AnalysisTab.FRONTIER_INTERVENTIONS), meanThreshold);
		List<CEP> frontierInterventions = frontierOptions.stream().map(option -> cepsForDecision[option]).toList();
		String[] interventionsNames = new String[frontierInterventions.size()];
		for (int i = 0; i < frontierInterventions.size(); i++) {
			interventionsNames[i] = decisionVariable.getStateName(frontierOptions.get(i));
		}

		int numRows = frontierInterventions.size();
		int numColumns = getColumns(AnalysisTab.FRONTIER_INTERVENTIONS).length;
		// Set data in jTable
		Object[][] values = new Object[numRows][numColumns];

		double previousCost, actualCost = 0;
		double previousEffectiveness, actualEfectiveness = 0;

		for (int row = 0; row < numRows; row++) {
			// Set decision variable state name
			values[row][COLUMN_STATE_NAME] = interventionsNames[row];

			previousCost = actualCost;
			previousEffectiveness = actualEfectiveness;

			// Set costs and meanEffectiveness for that decision state
            actualCost = frontierInterventions.get(row).getCost(meanThreshold);
            values[row][COLUMN_COST] = actualCost;
            actualEfectiveness = frontierInterventions.get(row).getEffectiveness(meanThreshold);
            values[row][COLUMN_EFFECTIVENESS] = actualEfectiveness;

			// Set the ICER between the previous intervention and the current intervention
			double icer = 0.0;
			if (row != 0) {
				icer = (actualCost - previousCost) / (actualEfectiveness - previousEffectiveness);
			}
			values[row][COLUMN_ICER] = icer == 0.0 ? "--" : icer;
		}

		JTable jtable = new JTable(values, getColumns(AnalysisTab.FRONTIER_INTERVENTIONS));

		// Create a new default editor with non-editable cells
		DefaultCellEditor notEditableCellEditor = new DefaultCellEditor(new JTextField()) {
			@Override public boolean isCellEditable(EventObject anEvent) {
				return false;
			}
		};

		// Sets the editor into all columns
		for (int columnIndex = 0; columnIndex < jtable.getColumnModel().getColumnCount(); columnIndex++) {
			jtable.getColumnModel().getColumn(columnIndex).setCellEditor(notEditableCellEditor);
			jtable.getColumnModel().getColumn(columnIndex).setCellRenderer(getDoubleCellRenderer());

		}

		DefaultTableCellRenderer headerRenderer = new DefaultTableCellRenderer();
		headerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
		jtable.getTableHeader().setDefaultRenderer(headerRenderer);

		return jtable;
	}

	/**
	 * Calculates the frontier interventions among the options checked in the tab, at the selected threshold, with
	 * {@link #frontierOptions}.
	 *
	 * @return the CEPs of the options on the frontier, in frontier order
	 */
	public List<CEP> calculateFrontierInterventions(AnalysisTab analysisTab) {
		return frontierOptions(decisionVariable, cepsForDecision, selectedOptions(analysisTab), meanThreshold).stream()
				.map(option -> cepsForDecision[option]).toList();
	}

	/**
	 * @return the indices of the options whose box is checked in the tab
	 */
	private List<Integer> selectedOptions(AnalysisTab analysisTab) {
		List<Integer> selectedIndices = new ArrayList<>();
		for (int cepIndex = 0; cepIndex < cepsForDecision.length; cepIndex++) {
			boolean selected = (analysisTab == AnalysisTab.CEPLANE)
					? cePlaneShowHideCheckBoxes.get(cepIndex).isSelected()
					: frontierInterventionsShowHideCheckBoxes.get(cepIndex).isSelected();
			if (selected) {
				selectedIndices.add(cepIndex);
			}
		}
		return selectedIndices;
	}

	/**
	 * Calculates the frontier interventions using the same algorithm as the GLOBAL CEA path
	 * (CEBaseOperations.deterministicCEA), ensuring consistent results between both analysis modes.
	 *
	 * @return the indices of the options on the frontier, in frontier order
	 */
	public static List<Integer> frontierOptions(Variable decisionVariable, CEP[] cepsForDecision,
			List<Integer> selectedIndices, double threshold) {
		if (selectedIndices.isEmpty()) {
			return new ArrayList<>();
		}

		// Extract costs, effectivenesses, and strategy trees at the threshold
		int n = selectedIndices.size();
		double[] costs = new double[n];
		double[] effectivenesses = new double[n];
		StrategyTree[] strategyTrees = new StrategyTree[n];
		for (int i = 0; i < n; i++) {
			int idx = selectedIndices.get(i);
			costs[i] = cepsForDecision[idx].getCost(threshold);
			effectivenesses[i] = cepsForDecision[idx].getEffectiveness(threshold);
			strategyTrees[i] = new StrategyTree(decisionVariable, decisionVariable.getStates()[idx]);
		}

		// Delegate to the same deterministic CEA algorithm used by the GLOBAL path
		CEP resultCEP = CEBaseOperations.deterministicCEA(strategyTrees, costs, effectivenesses);

		// Map frontier interventions back to the options they come from
		List<Integer> frontierOptions = new ArrayList<>();
		for (int interval = 0; interval < resultCEP.getNumIntervals(); interval++) {
			StrategyTree intervention = resultCEP.getIntervention(interval);
			for (int j = 0; j < n; j++) {
				if (intervention == strategyTrees[j]) {
					frontierOptions.add(selectedIndices.get(j));
					break;
				}
			}
		}
		return frontierOptions;
	}

	/**
	 * Returns the column names of the table of the tab, or {@code null} for the cost-effectiveness plane tab, which
	 * has no table.
	 */
	public String[] getColumns(AnalysisTab analysisTab) {
		String[] columnNames;

		if (analysisTab == AnalysisTab.ANALYSIS) {
			if (hasInterventions) {
				columnNames = new String[4];
				columnNames[3] = stringDatabase.getString("CostEffectivenessResults.Intervention");
			} else {
				columnNames = new String[3];
			}
		} else if (analysisTab == AnalysisTab.FRONTIER_INTERVENTIONS) {
			columnNames = new String[4];
			columnNames[3] = stringDatabase.getString("CostEffectivenessResults.ICER");
		} else {
			return null;
		}

		columnNames[0] = decisionVariable.getBaseName();
		columnNames[1] = stringDatabase.getString("CostEffectivenessResults.Cost");
		columnNames[2] = stringDatabase.getString("CostEffectivenessResults.Effectiveness");

		return columnNames;
	}

	/**
	 * Build the right column with both panels
	 *
	 * @return right column with both panels
	 */
	public JPanel getAbsRelShowHidePanel(AnalysisTab analysisTab) {
		JPanel absRelShowHidePanel = new JPanel();
		absRelShowHidePanel.setLayout(new BorderLayout());
		absRelShowHidePanel.add(getAbsoluteRelativePanel(), BorderLayout.NORTH);
		absRelShowHidePanel.add(getShowHidePanel(analysisTab));

		return absRelShowHidePanel;
	}

	/**
	 * Returns the panel where the user chooses to draw the plane in absolute values or relative to one option, chosen
	 * in a list of the options that are possible with the evidence.
	 */
	public JPanel getAbsoluteRelativePanel() {
		JPanel absoluteRelativePanel = new JPanel();
		absoluteRelativePanel
				.setBorder(new TitledBorder(stringDatabase.getString("CostEffectivenessResults.Controls.Display")));
		absoluteRelativePanel.setLayout(new BoxLayout(absoluteRelativePanel, BoxLayout.PAGE_AXIS));

		ButtonGroup buttonGroup = new ButtonGroup();
		absoluteRadioButton = new JRadioButton(stringDatabase.getString("CostEffectivenessResults.Controls.Absolute"));
		relativeRadioButton = new JRadioButton(stringDatabase.getString("CostEffectivenessResults.Controls.Relative"));
		absoluteRadioButton.setSelected(true);
		absoluteRadioButton.addActionListener(new ActionListener() {
			@Override public void actionPerformed(ActionEvent e) {
				relativeDecisionSelector.setEnabled(false);
				refreshChartPanel();
			}
		});

		relativeRadioButton.addActionListener(new ActionListener() {
			@Override public void actionPerformed(ActionEvent e) {
				relativeDecisionSelector.setEnabled(true);
				refreshChartPanel();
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
		relativeDecisionSelector.setRenderer(new JComboBoxFunctionRender<>(State::getName));
		for (int option = 0; option < cepsForDecision.length; option++) {
			if (!cepsForDecision[option].isZero()) {
				relativeDecisionSelector.addItem(decisionVariable.getStates()[option]);
			}
		}
		relativeDecisionSelector.setEnabled(false);
		relativeDecisionSelector.addActionListener(new ActionListener() {
			@Override public void actionPerformed(ActionEvent e) {
				refreshChartPanel();
			}
		});

		absoluteRelativePanel.add(relativeDecisionSelector);
		absoluteRelativePanel.add(new JPanel());

		return absoluteRelativePanel;
	}

	/**
	 * Returns a scroll pane with a check box for each option, which shows or hides it in the tab. The options that are
	 * impossible with the evidence are unchecked and disabled.
	 */
	public JScrollPane getShowHidePanel(final AnalysisTab analysisTab) {
		JPanel showHidePanel = new JPanel();
		showHidePanel
				.setBorder(new TitledBorder(stringDatabase.getString("CostEffectivenessResults.Controls.ShowHide")));
		showHidePanel.setLayout(new BoxLayout(showHidePanel, BoxLayout.PAGE_AXIS));

		ArrayList<JCheckBox> checkBoxesList = new ArrayList();

		for (int option = 0; option < cepsForDecision.length; option++) {
			boolean possible = !cepsForDecision[option].isZero();
			JCheckBox stateCheckbox = new JCheckBox(decisionVariable.getStateName(option));
			stateCheckbox.addActionListener(new ActionListener() {
				@Override public void actionPerformed(ActionEvent e) {
					if (analysisTab == AnalysisTab.CEPLANE) {
						refreshChartPanel();
					} else if (analysisTab == AnalysisTab.FRONTIER_INTERVENTIONS) {
						refreshFrontierInterventionsTablePanel();
					}
				}
			});
			stateCheckbox.setSelected(possible);
			stateCheckbox.setEnabled(possible);
			checkBoxesList.add(stateCheckbox);
			showHidePanel.add(stateCheckbox);
		}

		if (analysisTab == AnalysisTab.CEPLANE) {
			cePlaneShowHideCheckBoxes = checkBoxesList;
		} else if (analysisTab == AnalysisTab.FRONTIER_INTERVENTIONS) {
			frontierInterventionsShowHideCheckBoxes = checkBoxesList;
		}

		JScrollPane scrollPane = new JScrollPane(showHidePanel);
		scrollPane.setBorder(new EmptyBorder(5, 5, 5, 5));
		scrollPane.setPreferredSize(new Dimension(150, 0));
		return scrollPane;
	}

	/**
	 * Action performed when a threshold has changed
	 */
	private void thresholdChanged(AnalysisTab analysisTab) {
		List<JRadioButton> currentTabRadioButtons = null;

		// If the selected tab is "Analysis", the selected radio button is from analysis
		if (analysisTab == AnalysisTab.ANALYSIS) {
			currentTabRadioButtons = analysisThresholdsRadioButtons;
		} else if (analysisTab == AnalysisTab.CEPLANE) {
			currentTabRadioButtons = cePlanethresholdsRadioButtons;
		} else if (analysisTab == AnalysisTab.FRONTIER_INTERVENTIONS) {
			currentTabRadioButtons = frontierInterventionsthresholdsRadioButtons;
		}

		for (int i = 0; i < currentTabRadioButtons.size(); i++) {
			if (currentTabRadioButtons.get(i).isSelected()) {
				// Update the selected threshold
				if (i == 0) {
					this.selectedMinThreshold = 0;
					this.selectedMaxThreshold = thresholdList.get(0);
				} else if (i == currentTabRadioButtons.size() - 1) {
					this.selectedMinThreshold = thresholdList.get(i - 1);
					this.selectedMaxThreshold = Double.POSITIVE_INFINITY;
				} else {
					this.selectedMinThreshold = thresholdList.get(i - 1);
					this.selectedMaxThreshold = thresholdList.get(i);
				}

				// Mark as selected the same thresholds of the other tab
				analysisThresholdsRadioButtons.get(i).setSelected(true);
				cePlanethresholdsRadioButtons.get(i).setSelected(true);
				frontierInterventionsthresholdsRadioButtons.get(i).setSelected(true);

				this.meanThreshold = selectedMinThreshold + (selectedMaxThreshold - selectedMinThreshold) / 2;

				break;
			}
		}

		refreshChartPanel();
		refreshAnalysisTablePanel();
		refreshFrontierInterventionsTablePanel();
	}

	/**
	 * Repaint and refresh the chart panel and its components
	 */
	private void refreshChartPanel() {
		this.setVisible(false);
		cePlanePanel.remove(ceChartPanel);
		cePlanePanel.add(getCEPlaneChartPanel(), BorderLayout.CENTER);
		this.setVisible(true);
	}

	/**
	 * Repaint and refresh the analysisTablePanel and its components
	 */
	private void refreshAnalysisTablePanel() {
		this.setVisible(false);
		analysisPanel.remove(analysisTablePanel);
		analysisPanel.add(getAnalysisTablePanel(), BorderLayout.CENTER);
		this.setVisible(true);
	}

	/**
	 * Repaint and refresh the frontierInterventionsPanel and its components
	 */
	private void refreshFrontierInterventionsTablePanel() {
		this.setVisible(false);
		frontierInterventionsPanel.remove(frontierInterventionsTablePanel);
		frontierInterventionsPanel.add(getFrontierInterventionsTablePanel(), BorderLayout.CENTER);
		this.setVisible(true);
	}

	/**
	 * Builds the chart of the cost-effectiveness plane: a point for each option checked in the plane tab and the line
	 * of the frontier, at the selected threshold. The user can zoom with the mouse, and the tooltip of a point gives
	 * its coordinates.
	 */
	public ChartPanel getCEPlaneChartPanel() {
		// JFreeChart attributes definition
		XYSeriesCollection scatterPlotDataset = getScatterPlotData();

		XYPlot plot = new XYPlot();
		XYItemRenderer renderer1 = new XYLineAndShapeRenderer(false, true);
		ValueAxis domain = new NumberAxis(stringDatabase.getString("CostEffectivenessResults.Effectiveness"));
		ValueAxis range = new NumberAxis(stringDatabase.getString("CostEffectivenessResults.Cost"));

		plot.setDataset(0, scatterPlotDataset);
		plot.setRenderer(0, renderer1);
		plot.setDomainAxis(0, domain);
		plot.setRangeAxis(0, range);

		// Create the line data and renderer
		XYDataset collection2 = getLineFrontierInterventionsData();
		XYItemRenderer renderer2 = new XYLineAndShapeRenderer(true, false);   // Lines only
        renderer2.setSeriesPaint(0, GUIColors.CostEffectiveness.WTP_SLOPE.getColor());
		BasicStroke stroke = new BasicStroke();
		renderer2.setSeriesStroke(0,
				new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1.0f, new float[] { 6.0f, 6.0f },
						0.0f));

		// Set the line data and renderer into plot
		plot.setDataset(1, collection2);
		plot.setRenderer(1, renderer2);
        JFreeChart chart = new JFreeChart(stringDatabase.getString("CostEffectivenessResults.Plane"), plot);

		// Set general aspects
		chart.getLegend().setPosition(RectangleEdge.RIGHT);

		ceChartPanel = new ChartPanel(chart);
		ceChartPanel.setAutoscrolls(true);
		ceChartPanel.setDisplayToolTips(true);
		ceChartPanel.setMouseZoomable(true);
		//        XYPlot plot = (XYPlot) chart.getPlot ();
		XYItemRenderer renderer = plot.getRenderer();
		NumberFormat format = new DecimalFormat("0.00", new DecimalFormatSymbols(Locale.US));
		XYToolTipGenerator generator = new StandardXYToolTipGenerator("{0}: ({1}, {2})", format, format);
        //renderer.setBaseToolTipGenerator(generator);
        renderer.setDefaultToolTipGenerator(generator);

		return ceChartPanel;
	}

	/**
	 * Returns a series for each option checked in the plane tab, with its effectiveness and cost at the selected
	 * threshold; in the relative display, those of the chosen option are subtracted.
	 */
	public XYSeriesCollection getScatterPlotData() {
		XYSeriesCollection dataset = new XYSeriesCollection();

		double baseCost;
		double baseEffectiveness;

		// Relative
		if (relativeRadioButton.isSelected()) {
			int indexSelected = decisionVariable.getStateIndex((State) relativeDecisionSelector.getSelectedItem());
			baseCost = cepsForDecision[indexSelected].getCost(meanThreshold);
			baseEffectiveness = cepsForDecision[indexSelected].getEffectiveness(meanThreshold);

			// Absolute
		} else {
			baseCost = 0;
			baseEffectiveness = 0;
		}

		for (int cepIndex = 0; cepIndex < cepsForDecision.length; cepIndex++) {

			// If the serie is hidden, skip it from JFreeChart
			if (!cePlaneShowHideCheckBoxes.get(cepIndex).isSelected()) {
				continue;
			}
			XYSeries series = new XYSeries(decisionVariable.getStateName(cepIndex));

			double cost = cepsForDecision[cepIndex].getCost(meanThreshold);
			cost -= baseCost;

			double effectiveness = cepsForDecision[cepIndex].getEffectiveness(meanThreshold);
			effectiveness -= baseEffectiveness;

			series.add(effectiveness, cost);

			dataset.addSeries(series);
		}

		return dataset;
	}

	/**
	 * Returns the series of the frontier among the options checked in the plane tab, with the same coordinates as
	 * {@link #getScatterPlotData()}.
	 */
	public XYSeriesCollection getLineFrontierInterventionsData() {
		XYSeriesCollection dataset = new XYSeriesCollection();
		XYSeries frontierInterventionsSerie = new XYSeries(
				stringDatabase.getString("CostEffectivenessResults.FrontierInterventions.Tab"));

		double baseCost;
		double baseEffectiveness;

		if (relativeRadioButton.isSelected()) {
			int indexSelected = decisionVariable.getStateIndex((State) relativeDecisionSelector.getSelectedItem());
			baseCost = cepsForDecision[indexSelected].getCost(meanThreshold);
			baseEffectiveness = cepsForDecision[indexSelected].getEffectiveness(meanThreshold);

			// Absolute
		} else {
			baseCost = 0;
			baseEffectiveness = 0;
		}

		for (CEP cep : calculateFrontierInterventions(AnalysisTab.CEPLANE)) {
			double cost = cep.getCost(meanThreshold);
			cost -= baseCost;

			double effectiveness = cep.getEffectiveness(meanThreshold);
			effectiveness -= baseEffectiveness;

			frontierInterventionsSerie.add(effectiveness, cost);
		}

		dataset.addSeries(frontierInterventionsSerie);

		return dataset;
	}

	private enum AnalysisTab {
		ANALYSIS, CEPLANE, FRONTIER_INTERVENTIONS
	}
 
}
