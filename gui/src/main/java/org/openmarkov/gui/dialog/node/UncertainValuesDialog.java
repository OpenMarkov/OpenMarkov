/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.node;

import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.modelUncertainty.ComplementFamily;
import org.openmarkov.core.model.network.modelUncertainty.ComplementFunction;
import org.openmarkov.core.model.network.modelUncertainty.DirichletFamily;
import org.openmarkov.core.model.network.modelUncertainty.DirichletFunction;
import org.openmarkov.core.model.network.modelUncertainty.FamilyDistribution;
import org.openmarkov.core.model.network.modelUncertainty.ProbDensFunction;
import org.openmarkov.core.model.network.modelUncertainty.ProbDensFunctionManager;
import org.openmarkov.core.model.network.modelUncertainty.ProbDensFunctionType;
import org.openmarkov.core.model.network.modelUncertainty.SystematicSampling;
import org.openmarkov.core.model.network.modelUncertainty.Tools;
import org.openmarkov.core.model.network.modelUncertainty.UncertainParameter;
import org.openmarkov.core.model.network.modelUncertainty.UncertainValue;
import org.openmarkov.core.model.network.potential.DistributionsOfAColumn;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.TableWithEvents;
import org.openmarkov.gui.commonComponents.JComboBoxFunctionRender;
import org.openmarkov.gui.dialog.common.DistributionTexts;
import org.openmarkov.gui.dialog.common.OkCancelDialog;
import org.openmarkov.gui.exception.FamilyDistributionRuleBrokenException;

import javax.swing.DefaultCellEditor;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ToolTipManager;
import javax.swing.border.TitledBorder;
import javax.swing.event.TableModelEvent;
import javax.swing.event.TableModelListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableColumn;
import javax.swing.table.TableColumnModel;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Vector;
import java.util.stream.Collectors;

/**
 * Dialog to give the uncertainty of one column of a table potential, the column of a configuration of the parents:
 * one row per state of the variable, last state first, with its distribution, its parameters and the name of the
 * parameter. OK checks the parameters and the names, and keeps the uncertain values and their reference values for
 * the caller.
 */
public class UncertainValuesDialog extends OkCancelDialog {
    
    private static final int STATE_COLUMN_INDEX = 0;
    private static final int DISTRIBUTION_COLUMN_INDEX = 1;
    private static final int PARAMETERS_COLUMN_INDEX = 2;
    private static final int NAME_COLUMN_INDEX = 3;
    /** Name of the Complement distribution, as declared in its {@code @ProbDensFunctionType}. */
    private static final String COMPLEMENT_DISTRIBUTION_NAME =
            ComplementFunction.class.getAnnotation(ProbDensFunctionType.class).name();
    /** English help shown when hovering a Complement row, explaining its {@code nu} parameter. */
    private static final String NU_HELP_TOOLTIP =
            "<html><b>nu</b> &mdash; weight of this Complement entry.<br>"
            + "The probability mass left unused by the other entries in this column is shared among<br>"
            + "the Complement entries in proportion to their nu values, so the column still adds up to 1.<br>"
            + "If there is a single Complement entry, nu is not needed: it takes all the remaining mass.</html>";
    private static final long serialVersionUID = 1L;
    protected final StringDatabase stringDatabase = StringDatabase.getUniqueInstance();
    // Components related to the distributions box
    private DistributionTableModel distributionTableModel;
    private JTable distributionTable;
    private final JPanel distributionsPanel;
    private Variable variable;
    /** The distribution of each row of the table, in the order of the rows. */
    private final List<String> distributionTypes;
    private boolean isChanceVariable;
    // List of uncertain values
    private List<UncertainValue> uncertainColumn;
    // List of doubles calculated from uncertainColum by taking the mean value
    private List<Double> valuesColumn;
    // Base position for storing the array of uncertain values in the table
    // potential
    private final int posBase;
    
    // Begin DES uncertainty
    private boolean isDES = false;
    
    /** The names of the other parameters of the network, each with the node whose relation has it. */
    private Map<String, String> namesOfTheOtherParameters = Map.of();
    
    /**
     * Creates the dialog for the column of the table of {@code tableWithEvents} selected by {@code configuration}.
     *
     * @param owner         window that owns the dialog, which is centred on it
     * @param configuration a finding for each parent, which selects the column
     */
    public UncertainValuesDialog(Window owner, EvidenceCase configuration, TableWithEvents tableWithEvents) throws NonProjectablePotentialException {
        super(owner);
        isDES = true;
        distributionTypes = new ArrayList<>();
        posBase = getDESPositionBaseUncertainValue(tableWithEvents.getTablePotential(), configuration);
        
        setResizable(true);
        JPanel componentsPanel = getComponentsPanel();
        // Panel of distributions
        distributionsPanel = new JPanel();
        fillDistributionsTableModel(tableWithEvents.getTablePotential().getConditionedVariable(), configuration, tableWithEvents.getTablePotential());
        distributionTable.getModel().addTableModelListener(new DistributionsTableListener());
        distributionTable.addMouseListener(new DistributionsTableMouseListener());
        distributionsPanel.setBorder(new TitledBorder("Distributions"));
        JScrollPane distributionsTablePane = new JScrollPane(distributionTable);
        distributionsPanel.add(distributionsTablePane);
        distributionsTablePane.setPreferredSize(new Dimension(300, 100));
        distributionsPanel.setPreferredSize(new Dimension(350, 150));
        componentsPanel.add(distributionsPanel);
        try {
            initialize();
        } catch (Throwable e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, stringDatabase.getString(e.getMessage()),
                                          stringDatabase.getString(e.getMessage()), JOptionPane.ERROR_MESSAGE);
        }
        
        Point parentLocation = owner.getLocation();
        Dimension parentSize = owner.getSize();
        int x = (int) (parentLocation.getX() + parentSize.getWidth() / 2 - getSize().getWidth() / 2);
        int y = (int) (parentLocation.getY() + parentSize.getHeight() / 2 - getSize().getHeight() / 2);
        setLocation(new Point(x, y));
    }
    
    private int getDESPositionBaseUncertainValue(TablePotential potential, EvidenceCase configuration) {
        int[] coordinates;
        int sizeCoordinates;
        int pos;
        int sizeEvi = configuration.getFindings().size();
        //If there is only one state; then it is multiplied by 1
        sizeCoordinates = 1+ sizeEvi;
        coordinates = new int[sizeCoordinates];
        List<Variable> varsTable = potential.getVariables();
        for (int i = 1; i < sizeCoordinates; i++) {
            coordinates[i] = configuration.getFinding(varsTable.get(i)).getStateIndex();
        }
        pos = potential.getPosition(coordinates);
        return pos;
    }
    // End DES uncertainty
    
    
    /**
     * Creates the dialog for the column of the table of a chance node selected by {@code configuration}; the title
     * writes that column as a conditional probability.
     *
     * @param owner         window that owns the dialog, which is centred on it
     * @param configuration a finding for each parent, which selects the column
     * @param potential     table of the node, whose first variable is that of the node
     */
    public UncertainValuesDialog(Window owner, EvidenceCase configuration, TablePotential potential) throws NonProjectablePotentialException {
        super(owner);
        //This constructor is never called by a utility node
        /*
        isChanceVariable = !(potential.isUtility());
        */
        isChanceVariable = true;
        //
        distributionTypes = new ArrayList<>();
        //The variable of the node is always at potential.getVariable(0)
        /*
        variable = isChanceVariable ? potential.getVariable(0) : potential.getUtilityVariable();
        */
        variable = potential.getVariable(0);
        //
        setTitle(getConfigurationDescription(variable, isChanceVariable, configuration));
        posBase = getPositionBaseUncertainValue(potential, configuration);
        setResizable(true);
        JPanel componentsPanel = getComponentsPanel();
        // Panel of distributions
        distributionsPanel = new JPanel();
        fillDistributionsTableModel(variable, configuration, potential);
        distributionTable.getModel().addTableModelListener(new DistributionsTableListener());
        distributionTable.addMouseListener(new DistributionsTableMouseListener());
        distributionsPanel.setBorder(new TitledBorder("Distributions"));
        JScrollPane distributionsTablePane = new JScrollPane(distributionTable);
        distributionsPanel.add(distributionsTablePane);
        distributionsTablePane.setPreferredSize(new Dimension(300, 100));
        distributionsPanel.setPreferredSize(new Dimension(350, 150));
        componentsPanel.add(distributionsPanel);
        initialize();
        Point parentLocation = owner.getLocation();
        Dimension parentSize = owner.getSize();
        int x = (int) (parentLocation.getX() + parentSize.getWidth() / 2 - getSize().getWidth() / 2);
        int y = (int) (parentLocation.getY() + parentSize.getHeight() / 2 - getSize().getHeight() / 2);
        setLocation(new Point(x, y));
    }
    
    /**
     * Creates the UncertainValuesDialog for the column of an ExactDistrPotential selected by {@code configuration};
     * it does not show it.
     *
     * @param owner         window that owns the dialog, which is centred on it
     * @param configuration a finding for each parent, which selects the column
     * @param potential     - exactDistrPotential for which we will set uncertainty
     */
    public UncertainValuesDialog(Window owner, EvidenceCase configuration, ExactDistrPotential potential) throws NonProjectablePotentialException {
        super(owner);
        TablePotential tablePotential = potential.getTablePotential();
        //This constructor is always called in a utility node
        /*
        isChanceVariable = !(potential.isUtility());
        */
        isChanceVariable = false;
        //
        distributionTypes = new ArrayList<>();
        //The variable of the node is always at potential.getVariable(0)
        /*
        variable = isChanceVariable ? potential.getVariable(0) : potential.getUtilityVariable();
        */
        variable = potential.getVariable(0);
        setTitle(getConfigurationDescription(variable, isChanceVariable, configuration));
        posBase = getPositionBaseUncertainValue(tablePotential, configuration);
        setResizable(true);
        JPanel componentsPanel = getComponentsPanel();
        // Panel of distributions
        distributionsPanel = new JPanel();
        fillDistributionsTableModel(variable, configuration, tablePotential);
        distributionTable.getModel().addTableModelListener(new DistributionsTableListener());
        distributionTable.addMouseListener(new DistributionsTableMouseListener());
        distributionsPanel.setBorder(new TitledBorder("Distributions"));
        JScrollPane distributionsTablePane = new JScrollPane(distributionTable);
        distributionsPanel.add(distributionsTablePane);
        distributionsTablePane.setPreferredSize(new Dimension(300, 100));
        distributionsPanel.setPreferredSize(new Dimension(350, 150));
        componentsPanel.add(distributionsPanel);
        initialize();
        Point parentLocation = owner.getLocation();
        Dimension parentSize = owner.getSize();
        int x = (int) (parentLocation.getX() + parentSize.getWidth() / 2 - getSize().getWidth() / 2);
        int y = (int) (parentLocation.getY() + parentSize.getHeight() / 2 - getSize().getHeight() / 2);
        setLocation(new Point(x, y));
    }
    
    /**
     * Returns whether the array holds at least one uncertain value that is not {@code null}.
     */
    public static boolean hasUncertainValues(UncertainValue[] auxUncertainTable) {
        boolean hasUncertainValues;
        if ((auxUncertainTable == null) || (auxUncertainTable.length == 0)) {
            hasUncertainValues = false;
        } else {
            hasUncertainValues = false;
            for (int i = 0; (i < auxUncertainTable.length) && !hasUncertainValues; i++) {
                hasUncertainValues = (auxUncertainTable[i] != null);
            }
        }
        return hasUncertainValues;
    }
    
    /**
     * Returns the reference value of each uncertain value of a column: the mean of its distribution, where the
     * Complement distributions share the probability mass that the means of the others leave.
     */
    public static List<Double> calculateReferenceValues(List<UncertainValue> uncertainColumn) {
        List<Integer> complementIndexes = new ArrayList<Integer>();
        List<Integer> dirichletIndexes = new ArrayList<Integer>();
        List<Integer> otherIndexes = new ArrayList<Integer>();
        double[] refValues = new double[uncertainColumn.size()];
        ComplementFamily comp = new ComplementFamily(uncertainColumn);
        DirichletFamily dir = new DirichletFamily(uncertainColumn);
        for (int i = 0; i < uncertainColumn.size(); i++) {
            UncertainValue uncertainValue = uncertainColumn.get(i);
            if (uncertainValue.getProbDensFunction() instanceof ComplementFunction) {
                complementIndexes.add(i);
            } else if (uncertainValue.getProbDensFunction() instanceof DirichletFunction) {
                dirichletIndexes.add(i);
            } else {
                otherIndexes.add(i);
            }
        }
        List<UncertainValue> otherUncertain = getElementsFromIndexes(uncertainColumn, otherIndexes);
        // Process other
        FamilyDistribution other = new FamilyDistribution(otherUncertain);
        double[] meanOther = other.getMean();
        placeInArray(refValues, otherIndexes, meanOther);
        // Process Dirichlet
        double[] meanDir = dir.getMean();
        placeInArray(refValues, dirichletIndexes, meanDir);
        // Process complements
        double massForComp = 1.0 - (Tools.sum(meanOther) + Tools.sum(meanDir));
        comp.setProbMass(massForComp);
        double[] meanComp = comp.getMean();
        placeInArray(refValues, complementIndexes, meanComp);
        List<Double> ref = new ArrayList<Double>();
        for (int i = 0; i < refValues.length; i++) {
            ref.add(refValues[i]);
        }
        return ref;
    }
    
    private static void placeInArray(double[] refValue, List<Integer> indexes, double[] x) {
        for (int i = 0; i < indexes.size(); i++) {
            refValue[indexes.get(i)] = x[i];
        }
    }
    
    private static List<UncertainValue> getElementsFromIndexes(List<UncertainValue> column, List<Integer> index) {
        List<UncertainValue> list = new ArrayList<UncertainValue>();
        for (Integer aux : index) {
            list.add(column.get(aux));
        }
        return list;
    }
    
    private static List<UncertainValue> getUncertainValuesOfClasses(List<UncertainValue> uncertainValues,
                                                                    List<Class<? extends ProbDensFunction>> classes) {
        List<UncertainValue> filtered = new ArrayList<UncertainValue>();
        for (UncertainValue aux : uncertainValues) {
            boolean isInClasses = false;
            for (int i = 0; (i < classes.size()) && !isInClasses; i++) {
                isInClasses = classes.get(i).isAssignableFrom(aux.getProbDensFunction().getClass());
            }
            if (isInClasses) {
                filtered.add(aux);
            }
        }
        return filtered;
    }
    
    /**
     * @return the positions of the uncertain values whose distribution is an instance of one of {@code types}
     */
    private static int[] getIndexesUncertainValuesOfClasses(List<UncertainValue> uncertainValues,
                                                            List<Class<? extends ProbDensFunction>> types) {
        List<Integer> indexes = new ArrayList<Integer>();
        for (int i = 0; i < uncertainValues.size(); i++) {
            UncertainValue uncertainValue = uncertainValues.get(i);
            ProbDensFunction probDensFunction = uncertainValue.getProbDensFunction();
            boolean isInTypes = false;
            for (int j = 0; (j < types.size()) && !isInTypes; j++) {
                isInTypes = types.get(j).isAssignableFrom(probDensFunction.getClass());
            }
            if (isInTypes) {
                indexes.add(i);
            }
        }
        int numIndexesOfTypes = indexes.size();
        int[] intIndexes = new int[numIndexesOfTypes];
        for (int i = 0; i < numIndexesOfTypes; i++) {
            intIndexes[i] = indexes.get(i);
        }
        return intIndexes;
    }
    
    public static int[] getIndexesUncertainValuesOfClass(List<UncertainValue> uncertainValues,
                                                         Class<? extends ProbDensFunction> functionClass) {
        List<Class<? extends ProbDensFunction>> classes = new ArrayList<>();
        classes.add(functionClass);
        return getIndexesUncertainValuesOfClasses(uncertainValues, classes);
    }
    
    private static List<UncertainValue> getUncertainValuesOfClass(List<UncertainValue> arrayUncertain,
                                                                  Class<? extends ProbDensFunction> type) {
        List<Class<? extends ProbDensFunction>> types = new ArrayList<>();
        types.add(type);
        return getUncertainValuesOfClasses(arrayUncertain, types);
    }
    
    public ChosenOption requestUncertainValues() {
        setVisible(true);
        return this.getSelectedOption();
    }
    
    /**
     * Returns the reference value of each uncertain value accepted with OK, or {@code null} before that.
     */
    public List<Double> getValuesColumn() {
        return valuesColumn;
    }
    
    /**
     * Returns the uncertain values accepted with OK, in the order of the states of the variable, or {@code null}
     * before that.
     */
    public List<UncertainValue> getUncertainColumn() {
        return uncertainColumn;
    }
    
    /**
     * Makes OK refuse a name that another parameter of {@code probNet} already has, as the analyses tell parameters
     * apart by their names (error 308).
     */
    public void refuseTheNamesOfTheOtherParameters(ProbNet probNet) {
        List<String> namesOfThisColumn = new ArrayList<>();
        for (int row = 0; row < distributionTableModel.getRowCount(); row++) {
            namesOfThisColumn.add((String) distributionTableModel.getValueAt(row, NAME_COLUMN_INDEX));
        }
        namesOfTheOtherParameters = namesOfTheOtherParameters(SystematicSampling.getUncertainParameters(probNet),
                                                              variable, namesOfThisColumn);
    }
    
    /**
     * @param namesOfThisColumn the names the column being edited has in the network; each one, in the node of
     *                          {@code variable}, is not another parameter
     *
     * @return the names of the other parameters, each with the node whose relation has it
     */
    static Map<String, String> namesOfTheOtherParameters(List<UncertainParameter> parameters, Variable variable,
                                                         List<String> namesOfThisColumn) {
        List<String> ofThisColumn = new ArrayList<>(namesOfThisColumn);
        Map<String, String> nodeOfEachName = new HashMap<>();
        for (UncertainParameter parameter : parameters) {
            if (!parameter.isNamedParameter()) {
                continue;
            }
            String node = parameter.getPotential().getVariable(0).getName();
            if (variable != null && node.equals(variable.getName()) && ofThisColumn.remove(parameter.getName())) {
                continue;
            }
            nodeOfEachName.putIfAbsent(parameter.getName(), node);
        }
        return nodeOfEachName;
    }
    
    /**
     * @return what is wrong if a name of {@code uncertainValues} is that of another parameter of the network or is
     * repeated in the column, or null
     */
    static String repeatedName(List<UncertainValue> uncertainValues, Map<String, String> namesOfTheOtherParameters) {
        Set<String> namesOfThisColumn = new HashSet<>();
        for (UncertainValue uncertainValue : uncertainValues) {
            if (!uncertainValue.isNamedParameter()) {
                continue;
            }
            String name = uncertainValue.getName();
            String node = namesOfTheOtherParameters.get(name);
            if (node != null) {
                return "«" + name + "» is already the name of a parameter of " + node + ".\n"
                       + "Each parameter needs a name of its own.";
            }
            if (!namesOfThisColumn.add(name)) {
                return "«" + name + "» is the name of two parameters of this column.\n"
                       + "Each parameter needs a name of its own.";
            }
        }
        return null;
    }
    
    /**
     * Returns the position, in the values of the table, of the first cell of the column being edited.
     */
    public int getPosBase() {
        return posBase;
    }
    
    private int getPositionBaseUncertainValue(TablePotential potential, EvidenceCase configuration) {
        int sizeEvi = configuration.getFindings().size();
        int sizeCoordinates = sizeEvi + (isChanceVariable ? 1 : 0);
        int[] coordinates = new int[sizeCoordinates];
        List<Variable> varsTable = potential.getVariables();
        int startLoop;
        if (isChanceVariable) {
            coordinates[0] = 0;
            startLoop = 1;
        } else {
            startLoop = 0;
        }
        for (int i = startLoop; i < sizeCoordinates; i++) {
            coordinates[i] = configuration.getFinding(varsTable.get(i)).getStateIndex();
        }
        int pos = potential.getPosition(coordinates);
        return pos;
    }
    
    private String getColumnString(String column) {
        return stringDatabase.getString("UncertainValuesDialog.DistributionsTable.Columns." + column);
    }
    
    private void fillDistributionsTableModel(Variable variable, EvidenceCase configuration, TablePotential potential) throws NonProjectablePotentialException {
        potential.getUncertainValues();
        TablePotential projectedPotential = potential.tableProject(configuration, null);
        UncertainValue[] projectedUncertainTable = projectedPotential.getUncertainValues();
        // Get the table of uncertain values
        UncertainValue[] uncertainTable = !hasUncertainValues(projectedUncertainTable) ?
                createExactUncertainValuesFromDouble(projectedPotential) :
                projectedPotential.getUncertainColumn(0, projectedUncertainTable.length).toArray(UncertainValue[]::new);
        // Fill the table for the dialog
        
        String[] englishColumnNames = new String[]{"State", "Distribution", "Parameters", "Name"};
        int numColumns = englishColumnNames.length;
        String[] columnNames = new String[numColumns];
        for (int i = 0; i < numColumns; i++) {
            columnNames[i] = getColumnString(englishColumnNames[i]);
        }
        
        List<String> allowedDistributionTypes = ProbDensFunctionManager.getUniqueInstance()
                                                                       .getValidProbDensFunctionsAsString(isChanceVariable);
        State[] states = variable.getStates();
        int numStates = states.length;
        Object[][] initialData = new Object[numStates][columnNames.length];
        JComboBox<String> distributionTypesCombo = new JComboBox<String>();
        distributionTypesCombo.setRenderer(new JComboBoxFunctionRender<String>(DistributionTexts::ofDistribution));
        allowedDistributionTypes.stream()
                                .sorted(Comparator.comparing(DistributionTexts::ofDistribution))
                                .forEach(distributionTypesCombo::addItem);
        int lastPosStates = numStates - 1;
        for (int i = 0; i < numStates; i++) {
            UncertainValue uncertainValue = uncertainTable[i];
            ProbDensFunction probDensFunction = uncertainValue.getProbDensFunction();
            String distribution = probDensFunction.getClass().getAnnotation(ProbDensFunctionType.class).name();
            distributionTypes.addFirst(distribution);
            int iPosInitialData = lastPosStates - i;
            Object[] initialDataIPosInitialData = initialData[iPosInitialData];
            initialDataIPosInitialData[STATE_COLUMN_INDEX] = states[i].getName();
            initialDataIPosInitialData[DISTRIBUTION_COLUMN_INDEX] = distribution;
            initialDataIPosInitialData[PARAMETERS_COLUMN_INDEX] = getString(probDensFunction.getParameters());
            initialDataIPosInitialData[NAME_COLUMN_INDEX] = uncertainValue.getName();
        }
        distributionTableModel = new DistributionTableModel(initialData, columnNames);
        distributionTable = new JTable(distributionTableModel) {
            private static final long serialVersionUID = 1L;
            @Override public String getToolTipText(MouseEvent event) {
                Point point = event.getPoint();
                int row = rowAtPoint(point);
                int col = columnAtPoint(point);
                if (row >= 0 && (col == DISTRIBUTION_COLUMN_INDEX || col == PARAMETERS_COLUMN_INDEX)) {
                    Object distribution = getModel().getValueAt(row, DISTRIBUTION_COLUMN_INDEX);
                    if (distribution != null && COMPLEMENT_DISTRIBUTION_NAME.equals(distribution.toString())) {
                        return NU_HELP_TOOLTIP;
                    }
                }
                return super.getToolTipText(event);
            }
        };
        // Model for the column "Distribution"
        TableColumnModel columnModel = distributionTable.getColumnModel();
        TableColumn column = columnModel.getColumn(DISTRIBUTION_COLUMN_INDEX);
        column.setCellEditor(new DefaultCellEditor(distributionTypesCombo));
        column.setCellRenderer(new DefaultTableCellRenderer() {
            @Override protected void setValue(Object distribution) {
                super.setValue(distribution == null ? null : DistributionTexts.ofDistribution(distribution.toString()));
            }
        });
        columnModel.getColumn(0).setCellEditor(null);
        // Register the table so the per-cell getToolTipText override (the nu help) is shown on hover.
        ToolTipManager.sharedInstance().registerComponent(distributionTable);
    }
    
    private static String getString(double[] parameters) {
        return Arrays.stream(parameters).mapToObj(String::valueOf).collect(Collectors.joining(" "));
    }
    
    /**
     * @param projectedPotential Table potential which has no uncertain values. Its values are
     *                           used for creating the uncertain values
     *
     * @return An array of uncertain values
     */
    private static UncertainValue[] createExactUncertainValuesFromDouble(TablePotential projectedPotential) {
        double[] tableProjected = projectedPotential.getValues();
        UncertainValue[] uncertainTable = new UncertainValue[tableProjected.length];
        for (int i = 0; i < tableProjected.length; i++) {
            uncertainTable[i] = new UncertainValue(tableProjected[i]);
        }
        return uncertainTable;
    }
    
    private static String getConfigurationDescription(Variable variable, boolean isChanceVariable,
                                                      EvidenceCase configuration) {
        String conditions = configuration.getFindings().stream()
                                         .map(finding -> finding.getVariable().getName() + " = '" + finding.getState() + "'")
                                         .collect(Collectors.joining(", "));
        return (isChanceVariable ? "P" : "U")
                + "(" + variable.getName() + (conditions.isEmpty() ? "" : " | " + conditions) + ")";
    }
    
    /**
     * This method initializes this instance.
     */
    private void initialize() {
        setName("UncertainValuesDialog");
        configureButtonsPanel();
        setDefaultButton(getOKButton());
        quitIconsOfButtons();
        pack();
    }
    
    /**
     * This method carries out the actions when the user press the Ok button
     * before hide the dialog.
     *
     * @return true if the dialog box can be closed.
     */
    @Override
    protected boolean doOkClickBeforeHide() {
        TableCellEditor currentEditor = distributionTable.getCellEditor();
        if (currentEditor != null) {
            currentEditor.stopCellEditing();
        }
        List<UncertainValue> uncertainValues;
        try {
            uncertainValues = readDataFromTable();
        } catch (IllegalArgumentException wrong) {
            JOptionPane.showMessageDialog(this, wrong.getMessage(), "Invalid distribution parameter",
                                          JOptionPane.ERROR_MESSAGE);
            return false;
        }
        String repeated = repeatedName(uncertainValues, namesOfTheOtherParameters);
        if (repeated != null) {
            JOptionPane.showMessageDialog(this, repeated, "Repeated parameter name", JOptionPane.ERROR_MESSAGE);
            return false;
        }
        if (isChanceVariable) {
            String wrong = DistributionsOfAColumn.whatIsWrong(uncertainValues, statesOfTheTable());
            if (wrong != null) {
                JOptionPane.showMessageDialog(this, wrong, "These distributions cannot go together",
                                              JOptionPane.ERROR_MESSAGE);
                return false;
            }
        }
        uncertainColumn = reverse(uncertainValues);
        valuesColumn = calculateReferenceValues();
        return true;
    }
    
    private static List<UncertainValue> reverse(List<UncertainValue> list) {
        List<UncertainValue> rev = new ArrayList<UncertainValue>();
        for (int i = list.size() - 1; i >= 0; i--) {
            rev.add(list.get(i));
        }
        return rev;
    }
    
    private List<Double> calculateReferenceValues() {
        return calculateReferenceValues(uncertainColumn);
    }
    
    /** Tells the user which row of the table has parameters that its distribution does not admit, and why. */
    private String whatIsWrong(String state, String distribution, String reason) {
        String text = "The parameters of the distribution «" + DistributionTexts.ofDistribution(distribution) + "»"
                + (isChanceVariable ? " of the state «" + state + "»" : "") + " are not valid.\n" + reason;
        if (COMPLEMENT_DISTRIBUTION_NAME.equals(distribution)) {
            text += "\nFor the Complement distribution, nu must be a number greater than 0\n"
                    + "(it is only optional when there is a single Complement entry).";
        }
        return text;
    }
    
    @SuppressWarnings("unused")
    private static void doVerifyRule4(FamilyDistribution family) throws FamilyDistributionRuleBrokenException.Rule4Broken {
        List<UncertainValue> uncertainFamily = family.getFamily();
        int totalSizeFamily = uncertainFamily.size();
        List<UncertainValue> compUncertain = getUncertainValuesOfClass(uncertainFamily, ComplementFunction.class);
        boolean verify = (totalSizeFamily != compUncertain.size());
        if (!verify) {
            throw new FamilyDistributionRuleBrokenException.Rule4Broken(family);
        }
    }
    
    /** The names of the states, in the order of the rows of the table. */
    private List<String> statesOfTheTable() {
        List<String> states = new ArrayList<>();
        for (int row = 0; row < distributionTableModel.getRowCount(); row++) {
            states.add(distributionTableModel.getValueAt(row, STATE_COLUMN_INDEX).toString());
        }
        return states;
    }
    
    public boolean isChanceVariable() {
        return isChanceVariable;
    }
    
    /** @throws IllegalArgumentException with a text for the user, if a distribution does not admit its parameters */
    private List<UncertainValue> readDataFromTable() {
        Vector<?> data = distributionTableModel.getDataVector();
        int numRows = data.size();
        // A single Complement entry absorbs all the leftover probability mass, so its nu is irrelevant;
        // count the Complement rows to know whether nu may be defaulted.
        long complementCount = 0;
        for (int i = 0; i < numRows; i++) {
            Vector<?> row = (Vector<?>) data.get(i);
            if (COMPLEMENT_DISTRIBUTION_NAME.equals(row.get(DISTRIBUTION_COLUMN_INDEX).toString())) {
                complementCount++;
            }
        }
        boolean singleComplement = complementCount == 1;
        List<UncertainValue> uncertainValues = new ArrayList<UncertainValue>();
        ProbDensFunctionManager distributionManager = ProbDensFunctionManager.getUniqueInstance();
        for (int i = 0; i < numRows; i++) {
            Vector<?> row = (Vector<?>) data.get(i);
            String distributionType = row.get(DISTRIBUTION_COLUMN_INDEX).toString();
            try {
                double[] parameterArray;
                if (COMPLEMENT_DISTRIBUTION_NAME.equals(distributionType) && singleComplement) {
                    // Lone complement: nu is not needed (it takes all the remaining mass). Use 1 so the
                    // normalisation in ComplementFamily is well-defined regardless of what the user typed.
                    parameterArray = new double[] { 1.0 };
                } else {
                    parameterArray = parseParameters(row.get(PARAMETERS_COLUMN_INDEX).toString());
                }
                String[] parameterNames = distributionManager.getParameters(distributionType);
                if (parameterArray.length != parameterNames.length) {
                    throw new IllegalArgumentException("The parameters must be " + parameterNames.length + " ("
                                                       + String.join(", ", parameterNames) + "), not "
                                                       + parameterArray.length + ".");
                }
                String name = (String) row.get(NAME_COLUMN_INDEX);
                ProbDensFunction probDensFunction = distributionManager.newInstance(distributionType, parameterArray);
                UncertainValue uncertainValue = new UncertainValue(probDensFunction, name);
                uncertainValue.verifyParametersDomain(isChanceVariable);
                uncertainValues.add(uncertainValue);
            } catch (IllegalArgumentException wrong) {
                throw new IllegalArgumentException(
                        whatIsWrong(row.get(STATE_COLUMN_INDEX).toString(), distributionType, wrong.getMessage()), wrong);
            }
        }
        return uncertainValues;
    }

    /**
     * Parses the space-separated parameters of a distribution cell.
     *
     * @throws NumberFormatException if a value is missing or is not a number
     */
    private static double[] parseParameters(String cell) {
        String trimmed = cell.trim();
        if (trimmed.isEmpty()) {
            throw new NumberFormatException("The parameters are missing.");
        }
        String[] parameters = trimmed.split(" ");
        double[] parameterArray = new double[parameters.length];
        for (int j = 0; j < parameters.length; ++j) {
            try {
                parameterArray[j] = Double.parseDouble(parameters[j].trim());
            } catch (NumberFormatException _) {
                throw new NumberFormatException("«" + parameters[j] + "» is not a number.");
            }
        }
        return parameterArray;
    }
    
    private void quitIconsOfButtons() {
        this.getOKButton().setIcon(null);
        this.getCancelButton().setIcon(null);
    }
    
    /**
     * Sets up the panel where the buttons of the buttons panel will be appear.
     */
    private void configureButtonsPanel() {
        addButtonToButtonsPanel(getOKButton());
        // addButtonToButtonsPanel(getJButtonRemove());
        addButtonToButtonsPanel(getCancelButton());
    }
    
    /**
     * Listener of the distribution column: when the user picks another distribution for a row, it asks for its
     * parameters with a {@link DistributionParameterDialog}, and puts the previous distribution back if the user
     * cancels. A row that becomes a complement loses its name.
     */
    public class DistributionsTableListener implements TableModelListener {
        @Override public void tableChanged(TableModelEvent e) {
            if (e.getColumn() == DISTRIBUTION_COLUMN_INDEX) {
                int selectedRow = distributionTable.getSelectedRow();
                String distributionType = distributionTableModel.getValueAt(selectedRow, DISTRIBUTION_COLUMN_INDEX)
                                                                .toString();
                DistributionParameterDialog parameterDialog = new DistributionParameterDialog(getOwner(),
                                                                                              distributionType, null);
                if (!distributionTypes.get(selectedRow).equals(distributionType)) {
                    parameterDialog.setVisible(true);
                    if (parameterDialog.getSelectedOption() == ChosenOption.Ok) {
                        String parameterString = Arrays.stream(parameterDialog.getParameters())
                                                       .mapToObj(String::valueOf)
                                                       .map(v -> v + " ")
                                                       .collect(Collectors.joining());
                        distributionTableModel
                                .setValueAt(parameterString.toString(), selectedRow, PARAMETERS_COLUMN_INDEX);
                        distributionTypes.set(selectedRow, distributionType);
                        if (COMPLEMENT_DISTRIBUTION_NAME.equals(distributionType)) {
                            distributionTableModel.setValueAt(null, selectedRow, NAME_COLUMN_INDEX);
                        }
                    } else {
                        distributionTableModel
                                .setValueAt(distributionTypes.get(selectedRow), selectedRow, DISTRIBUTION_COLUMN_INDEX);
                    }
                }
            }
        }
    }
    
    /**
     * Listener that opens a {@link DistributionParameterDialog} to edit the parameters of a row when the user
     * double-clicks its parameters cell.
     */
    public class DistributionsTableMouseListener extends MouseAdapter {
        
        @Override public void mouseClicked(MouseEvent e) {
            if (e.getClickCount() == 2 && distributionTable.getSelectedColumn() == PARAMETERS_COLUMN_INDEX) {
                int selectedRow = distributionTable.getSelectedRow();
                String distributionType = distributionTableModel.getValueAt(selectedRow, DISTRIBUTION_COLUMN_INDEX)
                                                                .toString();
                String currentParameters = distributionTableModel.getValueAt(selectedRow, PARAMETERS_COLUMN_INDEX)
                                                                 .toString();
                double[] parameters = null;
                if (!currentParameters.isEmpty()) {
                    String[] parameterArray = currentParameters.split(" ");
                    parameters = new double[parameterArray.length];
                    for (int i = 0; i < parameters.length; ++i) {
                        parameters[i] = Double.parseDouble(parameterArray[i]);
                    }
                }
                DistributionParameterDialog parameterDialog = new DistributionParameterDialog(getOwner(),
                                                                                              distributionType, parameters);
                parameterDialog.setVisible(true);
                if (parameterDialog.getSelectedOption() == ChosenOption.Ok) {
                    String parameterString = Arrays.stream(parameterDialog.getParameters())
                                                   .mapToObj(String::valueOf)
                                                   .map(v -> v + " ")
                                                   .collect(Collectors.joining());
                    distributionTableModel.setValueAt(parameterString.toString(), selectedRow, PARAMETERS_COLUMN_INDEX);
                }
            }
        }
    }
    
    /**
     * Model of the table of distributions, where only the distribution and the name can be edited, and the name of a
     * complement cannot, as it is not a parameter of the analyses.
     */
    public static class DistributionTableModel extends DefaultTableModel {
        
        private static final long serialVersionUID = 1L;
        
        public DistributionTableModel(Object[][] initialData, String[] columnNames) {
            super(initialData, columnNames);
        }
        
        @Override public boolean isCellEditable(int row, int col) {
            return (col == DISTRIBUTION_COLUMN_INDEX)
                   || (col == NAME_COLUMN_INDEX
                       && !COMPLEMENT_DISTRIBUTION_NAME.equals(getValueAt(row, DISTRIBUTION_COLUMN_INDEX)));
        }
    }
    
}
