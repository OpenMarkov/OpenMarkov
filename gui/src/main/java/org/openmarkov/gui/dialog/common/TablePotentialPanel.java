/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.common;

import org.openmarkov.core.action.core.UncertainValuesEdit;
import org.openmarkov.core.action.core.UncertainValuesRemoveEdit;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.ThereIsNoPotentialInNodeException;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.PolicyType;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Util;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.LinkRestrictionPotentialOperations;
import org.openmarkov.gui.component.PotentialsTablePanelOperations;
import org.openmarkov.gui.component.ValuesTable;
import org.openmarkov.gui.component.ValuesTableCellRenderer;
import org.openmarkov.gui.component.ValuesTableModel;
import org.openmarkov.gui.component.ValuesTableOptimalPolicyCellRenderer;
import org.openmarkov.gui.component.ValuesTableWithLinkRestrictionCellRenderer;
import org.openmarkov.gui.dialog.node.PotentialEditPanel;
import org.openmarkov.gui.dialog.node.UncertainValuesDialog;
import org.openmarkov.gui.menutoolbar.common.ActionCommands;
import org.openmarkov.gui.menutoolbar.menu.UncertaintyContextualMenu;
import org.openmarkov.java.swing.ComponentUtilities;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.table.TableCellRenderer;
import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Arrays;
import java.util.List;

/**
 * Panel that shows and edits the table of the first potential of a node, a {@link TablePotential} or the table of an
 * {@link ExactDistrPotential}. The first rows hold the names of the parents and, in each column, their states; the
 * editable rows below hold the states of the node's variable (only the name of the node for an ExactDistrPotential)
 * and the values. A right click on a column offers to assign, edit or remove uncertain values for that configuration
 * of the parents; the cells of a column with uncertain values, and those forbidden by a link restriction, cannot be
 * edited.
 *
 * @author jlgozalo
 * @author myebra
 * @version 2
 */
//ExactDistrPotential) potential).getTablePotential() : (TablePotential
public class TablePotentialPanel extends ProbabilityTablePanel {
    /**
     * JTable where show the values.
     */
    protected ValuesTable valuesTable = null;
    /**
     * Indicates if the data of the table is modifiable.
     */
    protected boolean modifiable;
    /**
     * Panel to scroll the table.
     */
    protected JScrollPane valuesTableScrollPane = null;
    protected Node node;
    
    /**
     * First potential of the node: a TablePotential or an ExactDistrPotential.
     */
    private Potential potential = null;
    
    /**
     * When potential is an instance of TablePotential, tablePotential is potential casted as TablePotential
     * When potential is an instance of ExactDistrPotential, tablePotential=potential.getTablePotential()
     */
    private TablePotential tablePotential = null;
    
    /**
     * True if the potential is an ExactDistrPotential.
     */
    protected boolean isExactDistrPotential = false;
    
    /**
     * True if some parent has a link restriction to the node
     */
    protected boolean hasLinkRestriction;
    
    /**
     * For each data column, whether the potential has uncertain values for the configuration of the parents of that
     * column.
     */
    protected boolean[] uncertaintyInColumns;
    
    /**
     * Pseudo-util class with common operations used in potential tables
     */
    protected PotentialsTablePanelOperations tablePotentialsPanelOperations;
    
    /**
     * ContextualMenu to assign/remove uncertainty.
     */
    
    protected UncertaintyContextualMenu uncertaintyContextualMenu;
    
    public TablePotentialPanel() {
        super();
    }
    
    @Override protected void setFirstEditableRow(int firstEditableRow) {
        super.setFirstEditableRow(firstEditableRow);
        this.valuesTable.setFirstEditableRow(firstEditableRow);
    }
    
    
    private JComponent owner;
    
    /**
     * Creates the panel and the table for the first potential of the node. A TablePotential whose table size is
     * smaller than 2 gets its table size set to 2.
     *
     * @param node  node whose first potential is a TablePotential or an ExactDistrPotential
     * @param owner component that holds the panel; when it is a {@link PotentialEditPanel}, it reloads its potential
     *              panel after uncertain values are assigned
     */
    public TablePotentialPanel(Node node, JComponent owner) throws ThereIsNoPotentialInNodeException, IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther {
        super();
        this.owner = owner;
        this.tablePotentialsPanelOperations = new PotentialsTablePanelOperations();
        this.node = node;
        // This panel displays the first potential of the node
        potential = node.getPotential();
        isExactDistrPotential = potential instanceof ExactDistrPotential;
        if (potential instanceof ExactDistrPotential exactDistr) {
            tablePotential = exactDistr.getTablePotential();
        } else if (potential instanceof TablePotential table) {
            tablePotential = table;
            if(tablePotential.getTableSize() < 2){
                tablePotential.setTableSize(2);
            }
        }
        
        // The list of variables of potential
        variables = potential.getVariables();
        
        // Creating the table; class ValuesTable
        valuesTable = new ValuesTable(node, getTableModel(), false);
        valuesTable.setName("PotentialsTablePanel.valuesTable");
        valuesTable.setVisible(true);
        
        modifiable = true;
        
        // Previous--&gt;Ok
        
        setData();
        
        setLayout(new BorderLayout());
        
        // If the ScrollPane is not created, initialise it and set the Viewport.
        // Then add the element to the Layout.
        add(getValuesTable(), BorderLayout.CENTER);
        add(new JButton(), BorderLayout.NORTH);
        setTableSpecificListeners();
        
        repaint();
    }
    
    /**
     * Sets a new table model with new data and new columns in valuesTable
     *
     * @param newData    new data for the table
     * @param newColumns new columns for the table
     */
    public void setDataInValuesTable(Object[][] newData, String[] newColumns) {
        
        // Table data
        data = newData.clone();
        // Table columns
        columns = newColumns.clone();
        
        // resets the tableModel
        valuesTable.resetModel();
        
        // Sets the valuesTable tableModel with columns, data
        valuesTable.setModel(new ValuesTableModel(data, columns, firstEditableRow));
        
        // Initialises a false an array which tells which data are modified
        valuesTable.initializeDataModified(false);
        
        valuesTable.setLastEditableRow(lastEditableRow);
        
        //show/hide rows based on the showingAllParameters attribute using a RowFilter mechanism.
        valuesTable.setShowingAllParameters(true);
        
        valuesTable.setNodeType(node.getNodeType());
    }
    
    /**
     * Sets the node and fills the table again with {@link #setData()}. The potential shown is still the one that the
     * constructor took from its node.
     */
    @Override
    public void setData(Node node) throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, ThereIsNoPotentialInNodeException {
        this.node = node;
        setData();
    }
    
    /**
     * Sets a new table model with new data and new columns based on three
     * items:
     * <ul>
     *     <li>the potential shown
     *     <li>states of the variable
     *     <li>parents of the variable
     * </ul>
     * This method obtains if the node has link restrictions and store it in hasLinkrestriction,
     * gives the network of the node to ValuesTable
     * fills the tableData (tableData consists of headers + data),
     * sets the columns name in a Excel mode (A,B,C,...AA,AB...),
     * sets the tableModel in valuesTable( tableData + column names),
     * sets uncertaintyInColumns with the columns with uncertainty,
     * sets the cell renders according to the type of node, and
     * in the tableMoel, sets the not editable cells due to links restrictions and uncertainty in columns.
     * Finally, this method adjust the size of the cells in valuesTable
     */
    // Using node sets in variable node
    // What to do with the exception
    public void setData() throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, ThereIsNoPotentialInNodeException {
        
        // true
        hasLinkRestriction = LinkRestrictionPotentialOperations.hasLinkRestriction(node);
        // Sets the probNet in the table
        
        valuesTable.setData(node);
        
        uncertaintyInColumns = null;
        
        // tableData contains the table to be displayed in ValuesTable
        Object[][] tableData = convertListPotentialsToTableFormat();
        
        // Sets the column names in Excel style: A, B, C,....AA,AB...
        // These column names aren't displayed
        String[] newColumns = ValuesTable.getColumnsIdsSpreadSheetStyle(tableData[0].length);
        
        //Calculated in convertListPotentialsToTableFormat--&gt;createEmptyTable()
        //setFirstEditableRow(tablePotentialsPanelOperations.calculateFirstEditableRow(node));
        //setLastEditableRow(tablePotentialsPanelOperations.calculateLastEditableRow(node));
        
        //Sets the table model in valuesTable
        setDataInValuesTable(tableData, newColumns);
        
        //uncertaintyInColums indicates the data columns which have uncertainty
        uncertaintyInColumns = getUncertaintyInColumns();
        
        // set the Cell Renders according to NodeType (a different renderer for some DECISON nodes) and the uncertainty
        setCellRenderers(uncertaintyInColumns);
        
        // getNotEditablePositions checked if there is any link restriction
        // which make the correspondent cells no editable and returns an array with the size of the table
        // with the not editable cells set to 1
        
        
        this.getValuesTable().onScrollableTable(table -> table.getModel().clearEditability());
        
        int rowCount = this.getTableModel().getRowCount();
        
        for (int column = 0; column < uncertaintyInColumns.length; column++) {
            if (uncertaintyInColumns[column]) {
                for (int row = 0; row < rowCount; row++) {
                    int finalColumn = column;
                    int finalRow = row;
                    this.getValuesTable().onScrollableTable(
                            table -> table.getModel().setEditabilityOfCell(finalRow, finalColumn, false)
                    );
                }
            }
        }
        
        Object[][] notEditablePositions = getNotEditablePositions();
        this.getTableModel().setNotEditablePositions(notEditablePositions);
        
        // Establish the column width
        valuesTable.fitColumnsWidthToContent();
    }
    
    /**
     * Sets the columns that have uncertainty a true in a boolean array
     * To do that, this method extracts the uncertainty for every column configuration (parents state set)
     *
     * @return Boolean array that represents the columns (true = the column has
     * an uncertainty, false = the column has not an uncertainty). This array only contains the data columns
     */
    protected boolean[] getUncertaintyInColumns() throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, ThereIsNoPotentialInNodeException {
        
        int size = valuesTable.getColumnCount();
        
        // Column 0 contains the name of the states
        boolean[] newUncertaintyInColumns = new boolean[size - 1];
        
        for (int i = 1; i < size; i++) {
            // Returns an evidence case with one finding for every parent variable and its state in the column
            EvidenceCase configuration = getConfiguration(i);
            // If the column configuration has uncertainty hasUncertainty= true
            boolean hasUncertainty = tablePotential.hasUncertainty(configuration);
            
            // Indicates whether this column has uncertainty or not
            newUncertaintyInColumns[i - 1] = hasUncertainty;
        }
        return newUncertaintyInColumns;
    }
    
    /**
     * Returns the number of parents of the node plus the number of states of its variable.
     */
    protected static int howManyRows(Node n) {
        return n.getParents().size() + n.getVariable().getStates().length;
    }
    
    /**
     * Creates an array[number_of_rows][number_of_columns] with the objects displayed in the cells of valueTable,
     * and sets the first and last editable rows and the number of data cells.
     * Considers the potential is not null
     *
     * @return the table data to be set
     */
    protected Object[][] convertListPotentialsToTableFormat() throws ThereIsNoPotentialInNodeException {
        Object[][] values;
        
        // Empty array values[number_of_rows][number_of_colums]
        values = createEmptyTable();
        
        // Sets the names of the parent variables
        values = setParentsNameInUpperLeftCornerArea(values);
        
        // Set the states of the parents on  the top of the table
        // UNCLEAR--&gt; what happens when the parent variable is continuous????
        values = setParentsStatesInTopArea(values);
        // Set the states of the node variable on the left column
        values = setNodeStatesInLeftArea(values);
        
        // Set the data of tablePotential on values
        values = setPotentialDataInCentreArea(values);
        
        // The variable position stores the number o data cells
        setNumberOfPostions();
        return values;
    }
    
    /**
     * Creates and empty array of empty objects with the [number_of_rows][number_of_columns] of the valuesTable: one
     * row for each variable of the potential but the first, plus one for each state of the first (a single one for an
     * ExactDistrPotential), and one column for the names plus one for each configuration of the other variables. It
     * also sets the first and last editable rows.
     * Considers the potential is not null
     * <p>
     * Continuous variables have only one state
     * tableSize is always greater than 0
     */
    protected Object[][] createEmptyTable() throws ThereIsNoPotentialInNodeException {
        node.getPotential();
        int numColumns = 1; // Variables column
        
        // First editable row coincides with the number of parents
        firstEditableRow = tablePotentialsPanelOperations.calculateFirstEditableRow(node);
        setFirstEditableRow(firstEditableRow);
        // The baseIndexForCoordinates is the first editable row--&gt;What for--&gt;UNCLEAR
        // The property baseIndexForCoordinates is not Visible. baseIndexForCoordinates= row
        setBaseIndexForCoordinates(firstEditableRow);
        
        if (isExactDistrPotential)
            setBaseIndexForCoordinates(firstEditableRow - 1); //UNCLEAR
        
        // Number of data elements of tablePotential
        int tableSize = tablePotential
                .getTableSize();//--&gt;UNCLEAR What happens when there is no parent (f.e. when Tree/ADD )
        
        // Number of states of the variable of the node; if isExactDistrPotential numDimensions=1
        int numDimensions = 1;
        if (!isExactDistrPotential)
            numDimensions = tablePotential.getDimensions()[0];
        // Parent variables + states of node variable
        int numRows = firstEditableRow + numDimensions;
        lastEditableRow = numRows - 1;
        
        /*if (!isTableDeltaPotential) numRows++;*/
        numColumns = numColumns + tableSize / numDimensions;
        
        // create the array of arrays
        return new Object[numRows][numColumns];
    }
    
    /**
     * This methods fills the Upper Left corner of the table with the name of
     * the parents of the node
     *
     * @param oldValues - the table that is being modified
     */
    protected Object[][] setParentsNameInUpperLeftCornerArea(Object[][] oldValues) {
        Object[][] values = oldValues;
        // Adding the parent
        // The first variable is always the node variable
        for (int i = 1; i < variables.size(); i++) {
            values[i - 1][0] = variables.get(i).getName();
        }
        return values;
    }
    
    /**
     * Sets the states of the parents in the top of the table
     * Potential is not null
     *
     * @param oldValues - the table that is being modified.
     *                  oldValues !=null and oldValues.lenght is always &gt; 0
     */
    protected Object[][] setParentsStatesInTopArea(Object[][] oldValues) {
        Object[][] values = oldValues;
        
        int numColumns = values[0].length;
        
        // Initialise the variable with the number of data columns
        int numRepetitions = numColumns - 1;
        int numParentVariables = variables.size() - 1;
        State[] states;
        
        for (int row = 0; row < numParentVariables; row++) {
            
            states = variables.get(row + 1).getStates();
            numRepetitions = numRepetitions / states.length;
            
            for (int column = 1; column < numColumns; column++) {
                // Find the index of the state. We start in zero position of the
                // array of states, and thus we need to substract a unit to
                // column
                // The ratio divides the table in sections and the module
                // get the position relative to the section.
                int stateIndex = ((column - 1) / numRepetitions) % states.length;
                State state = states[stateIndex];
                values[row][column] = state.getName();
            }
            
        }
        return values;
    }
    
    /**
     * Writes in the first column the states of the first variable of the potential, the first state in the last
     * editable row and the following ones in the rows above it, or the name of the node in the first editable row
     * when the potential is an ExactDistrPotential.
     *
     * @param oldValues - the table that is being modified
     */
    protected Object[][] setNodeStatesInLeftArea(Object[][] oldValues) {
        Object[][] values = oldValues;
        if (isExactDistrPotential)
            values[firstEditableRow][0] = node.getName();
        else {
            
            //int length = values.length - 2;
            int length = lastEditableRow;
            for (State state : variables.get(0).getStates()) {
                values[length][0] = state.getName();
                length--;
            }
        }
        return values;
    }
    
    /**
     * Writes in the data cells of oldValues the values of tablePotential, rounded to at most 10 decimals.
     *
     * @param oldValues the table that is being modified
     *
     * @return oldValues, with the values of tablePotential in the positions where ValuesTable displays them
     */
    protected Object[][] setPotentialDataInCentreArea(Object[][] oldValues) {
        Object[][] values = oldValues;
        
        int numColumns = values[0].length;
        
        // rounding initial values
        double[] initialValues = tablePotential.getValues();
        double[] roundedValues = new double[initialValues.length];
        int maxDecimals = 10;
        double epsilon = Math.pow(10, -(maxDecimals + 2));
        for (int i = 0; i < initialValues.length; i++) {
            roundedValues[i] = Util.roundAndReduce(initialValues[i], epsilon, maxDecimals);
        }
        // UNCLEAR--&gt;What for??
        //tablePotential.setValues(roundedValues);
        
        for (int j = 1; j <= numColumns - 1; j++) {
            
            // put the values on the table
            for (int i = getLastEditableRow(); i >= getFirstEditableRow(); i--) {
                int potentialIndex;
                try {
                    potentialIndex = tablePotentialsPanelOperations.getPotentialIndex(i, j, node);
                } catch (ThereIsNoPotentialInNodeException e) {
                    throw new UnreachableException(e);
                }
                double value = roundedValues[potentialIndex];
                values[i][j] = value;
            }
        }
        return values;
    }
    
    /**
     * This method calculates the number of data cells and stores it in the field position.
     * The number of data cell is the product of the number of states of all variables of the potential
     */
    protected long setNumberOfPostions() {
        long numPositions = 1;
        for (Variable variable : potential.getVariables()) {
            numPositions = numPositions * variable.getNumStates();
        }
        setPosition(numPositions);
        return numPositions;
    }
    
    /**
     * Calculates the position on valuesTable for a state combination
     *
     * @param stateIndices - indexes of the states, one per variable of {@code potential}
     * @param potential    the table whose configuration {@code stateIndices} is
     *
     * @return an array containing the row at the first position and the column
     * at the second position.
     */
    protected int[] getRowAndColumnForStateCombination(int[] stateIndices, TablePotential potential) {
        // The table of a utility has only its parents, not the variable of the node (error 154)
        List<Variable> tableVariables = potential.getVariables();
        boolean hasTheNode = !tableVariables.isEmpty() && tableVariables.getFirst().equals(node.getVariable());
        int numStates = hasTheNode ? node.getVariable().getNumStates() : 1;
        int position = potential.getPosition(stateIndices);
        int tempMultiplier = potential.getTableSize() / numStates;
        int tempColumnPosition = 0;
        
        // We start after the variable of the node, when the table has it, because its state is irrelevant for
        // obtain the column (only is relevant for the row)
        // We multiply the number of columns above each state and the index of
        // this variable (in wich state is)
        for (int i = hasTheNode ? 1 : 0; i < tableVariables.size(); i++) {
            Variable variable = tableVariables.get(i);
            tempMultiplier = tempMultiplier / variable.getNumStates();
            tempColumnPosition += stateIndices[i] * tempMultiplier;
        }
        
        // The column will be the column in the data structure plus one row at
        // the beginning
        int column = tempColumnPosition + 1;
        // The row will be the last row in the table minus the relative position
        // in the node state
        int row = getLastEditableRow() - (position % numStates);
        return new int[]{row, column};
    }
    
    /****
     * Calculates the positions of the table which are not editable due to a
     * link restriction or uncertainty in the columns.
     * If the position is not editable the position in the return array is set to 1, otherwise it contains a null value.
     *
     * @return a two dimensional array with the size of the table containing the
     *         information about the editable positions.
     */
    protected Object[][] getNotEditablePositions() throws ThereIsNoPotentialInNodeException {
        Object[][] notEditablePositions = createEmptyTable();
        //Bug #162 Applying restriction to utility Nodes
        //if (!isTableDeltaPotential && hasLinkRestriction){
        if (hasLinkRestriction) {
            List<int[]> statesWithRestriction = LinkRestrictionPotentialOperations
                    .getStateCombinationsWithLinkRestriction(node);
            
            for (int[] state : statesWithRestriction) {
                int[] position = getRowAndColumnForStateCombination(state, tablePotential);
                int row = position[0];
                int column = position[1];
                notEditablePositions[row][column] = 1;
            }
        }
        // I suppose it is calculated previously
        //	uncertaintyInColumns = getUncertaintyInColumns();
        for (int row = firstEditableRow; row < notEditablePositions.length; ++row) {
            for (int column = 1; column < notEditablePositions[0].length; ++column) {
                if (uncertaintyInColumns[column - 1]) {
                    notEditablePositions[row][column] = 1;
                }
            }
        }
        return notEditablePositions;
    }
    
    /**
     * This method generates the evidence based on the column selected on
     * the {@code valuesTable} object.
     * The evidence case has a finding for every parent of the node and its state in column
     *
     * @param col The column selected. Never is 0 , because the column 0 is the
     *            states column
     *
     * @return An evidence case object
     */
    protected EvidenceCase getConfiguration(int col) throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, ThereIsNoPotentialInNodeException {
        
        List<Variable> parents = variables.subList(1, potential.getNumVariables());
        
        EvidenceCase evidence = new EvidenceCase();
        
        /*
         * startPosition is 0 when the table of the potential has no dimensions
         */
        int startPosition = PotentialsTablePanelOperations.getPotentialStartIndexOfColumn(col, node);
        
        // gets the configuration of startPosition--&gt; the data position in tablePotential corresponding to
        // the beginning of the column
        // I suppose configuration=[Node Variable, parent_1,----,parent_n]
        int[] configuration = tablePotential.getConfiguration(startPosition);
        
        // Extracts the configuration of the parents from configuration
        // It is the same for every cell of the selected column
        int initialIndex = isExactDistrPotential ? 0 : 1; // the table of an ExactDistrPotential has only the parents
        int[] parentsConfiguration = null;
        
        int parentsSize = parents.size();
        if (parentsSize > 0) {
            parentsConfiguration = Arrays.copyOfRange(configuration, initialIndex, configuration.length);
        }
        
        // Adds to evidence a finding containing the parent and its configuration
        for (int j = 0; j < parentsSize; j++) {
            Finding finding = new Finding(parents.get(j), parentsConfiguration[j]);
            evidence.addFinding(finding);
        }
        return evidence;
    }
    
    /**
     * This method gets the Evidence Case from the selected column
     *
     * @return Evidence case
     */
    public final EvidenceCase getEvidenceCaseFromSelectedColumn() throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, ThereIsNoPotentialInNodeException {
        return getConfiguration(selectedColumn);
    }
    
    /**
     * Creates and shows the UncertainValuesDialog object for the selected column. When the user accepts, the uncertain
     * values are set in the node with an edit, the column is marked, the cells that cannot be edited are set again,
     * and the owner, if it is a {@link PotentialEditPanel}, reloads its potential panel.
     */
    public void showUncertaintyDialog() throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, ThereIsNoPotentialInNodeException, DoEditException, NonProjectablePotentialException {
        getValuesTable().stopCellEditing(); // puts in the node the number that the user is still writing
        // Generates the evidence based on the column
        // selected on the JTable object
        evidenceCase = getEvidenceCaseFromSelectedColumn();
        UncertainValuesDialog uncertDialog;
        // Each number written gives the node another potential, so the one in the field may be out of date
        if (node.getPotential() instanceof ExactDistrPotential exactDistr) {
            uncertDialog = new UncertainValuesDialog(ComponentUtilities.getOwner(this), evidenceCase, exactDistr);
        } else {
            uncertDialog = new UncertainValuesDialog(ComponentUtilities.getOwner(this), evidenceCase, (TablePotential) node.getPotential());
        }
        uncertDialog.refuseTheNamesOfTheOtherParameters(node.getProbNet());
        var button = uncertDialog.requestUncertainValues();
        if (button != OkCancelDialog.ChosenOption.Ok) {
            return;
        }
        UncertainValuesEdit uncertEdit = new UncertainValuesEdit(node, uncertDialog.getUncertainColumn(),
                                                                 uncertDialog.getValuesColumn(), uncertDialog.getPosBase(), selectedColumn,
                                                                 uncertDialog.isChanceVariable());
        uncertEdit.executeEdit();
        if (selectedColumn > 0) {
            valuesTable.onTables(omjTable -> ((ValuesTableCellRenderer) omjTable.getDefaultRenderer(Double.class)).setMark(selectedColumn - 1));
            getValuesTable().repaint();
            this.getTableModel().setNotEditablePositions(getNotEditablePositions());
        }
        if (owner instanceof PotentialEditPanel potentialEditPanel) {
            potentialEditPanel.reloadPotentialPanel();
        }
        
    }
    
    /**
     * Returns valuesTable, creating it if it does not exist yet.
     *
     * @return the values table.
     */
    public ValuesTable getValuesTable() {
        if (valuesTable == null) {
            valuesTable = new ValuesTable(node, getTableModel(), modifiable);
            valuesTable.setName("PotentialsTablePanel.valuesTable");
        }
        return valuesTable;
    }
    
    /**
     * special method to show/hide the values table
     */
    public void showValuesTable(final boolean visible) {
        getValuesTable().setVisible(visible);
    }
    
    /**
     * This method returns the tableModel of valuesTable. If valuesTable has not a tableModel, this method creates one.
     *
     * @return the tableModel of valuesTable.
     *
     * @see ValuesTable
     */
    protected ValuesTableModel getTableModel() {
        ValuesTableModel tableModel;
        if ((valuesTable == null) || (valuesTable.getTableModel() == null))
            tableModel = new ValuesTableModel(data, columns, firstEditableRow);
        else
            tableModel = (ValuesTableModel) valuesTable.getModel();
        
        return tableModel;
    }
    
    /**
     * Show/Hide all the parameters
     *
     * @param showAllParameters the showAllParameters to set
     */
    public void setShowAllParameters(boolean showAllParameters) {
        this.showAllParameters = showAllParameters;
        valuesTable.setShowingAllParameters(showAllParameters);
    }
    
    /**
     * Opens the dialog of uncertain values for the selected column, or removes its uncertain values, according to the
     * command chosen in the contextual menu.
     */
    @Override public void actionPerformed(ActionEvent e) {
        String actionCommand = e.getActionCommand();
        if (actionCommand.equals(ActionCommands.UNCERTAINTY_ASSIGN.getCommandName()) || actionCommand
                .equals(ActionCommands.UNCERTAINTY_EDIT.getCommandName())) {
            try {
                showUncertaintyDialog();
            } catch (IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther |
                     ThereIsNoPotentialInNodeException | DoEditException | NonProjectablePotentialException ex) {
                throw new UnrecoverableException(ex);
            }
        } else if (actionCommand.equals(ActionCommands.UNCERTAINTY_REMOVE.getCommandName())) {
            try {
                removeUncertainty();
            } catch (IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther |
                     ThereIsNoPotentialInNodeException | NonProjectablePotentialException | DoEditException ex) {
                throw new UnrecoverableException(ex);
            }
        }
    }
    
    /**
     * Removes the uncertain values of the configuration of the selected column with an edit, unmarks the column and
     * sets again the cells that cannot be edited.
     */
    public void removeUncertainty() throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, ThereIsNoPotentialInNodeException, DoEditException, NonProjectablePotentialException {
        evidenceCase = getEvidenceCaseFromSelectedColumn();
        UncertainValuesRemoveEdit uncertEdit = new UncertainValuesRemoveEdit(node, evidenceCase);
        uncertEdit.executeEdit();
        if (selectedColumn <= 0) {
            return;
        }
        valuesTable.onTables(omjTable -> ((ValuesTableCellRenderer) omjTable.getDefaultRenderer(Double.class)).unMark(selectedColumn - 1));
        getValuesTable().repaint();
        this.getTableModel().setNotEditablePositions(getNotEditablePositions());
    }
    
    /**
     * Enables in the contextual menu the option to assign uncertain values when the selected column has none, or the
     * options to edit and remove them when it has, provided the first potential of the node is a TablePotential or an
     * ExactDistrPotential.
     */
    protected void updateContextualMenuOptions() throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, ThereIsNoPotentialInNodeException {
        if (node.getPotentials().isEmpty()) {
            return;
        }
        TablePotential tablePotential = switch (node.getPotentials().getFirst()) {
            case TablePotential table -> table;
            case ExactDistrPotential exactDistr -> exactDistr.getTablePotential();
            default -> null;
        };
        if (tablePotential != null) {
            boolean hasUncertainty = tablePotential.hasUncertainty(getEvidenceCaseFromSelectedColumn());
            if (hasUncertainty) {
                getUncertaintyContextualMenu().getJComponentActionCommand(ActionCommands.UNCERTAINTY_ASSIGN.getCommandName())
                                              .setEnabled(false);
                getUncertaintyContextualMenu().getJComponentActionCommand(ActionCommands.UNCERTAINTY_EDIT.getCommandName())
                                              .setEnabled(true);
                getUncertaintyContextualMenu().getJComponentActionCommand(ActionCommands.UNCERTAINTY_REMOVE.getCommandName())
                                              .setEnabled(true);
            } else {
                getUncertaintyContextualMenu().getJComponentActionCommand(ActionCommands.UNCERTAINTY_ASSIGN.getCommandName())
                                              .setEnabled(true);
                getUncertaintyContextualMenu().getJComponentActionCommand(ActionCommands.UNCERTAINTY_EDIT.getCommandName())
                                              .setEnabled(false);
                getUncertaintyContextualMenu().getJComponentActionCommand(ActionCommands.UNCERTAINTY_REMOVE.getCommandName())
                                              .setEnabled(false);
            }
        }
    }
    
    /**
     * Opens the dialog of uncertain values when the double-clicked column has uncertain values and the potential of
     * the node is a TablePotential.
     */
    protected void doubleClickEvent(MouseEvent evt) throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther {
        if (node.getPotentials().isEmpty()) return;
        try {
            if (!(node.getPotential() instanceof TablePotential tablePotential)) {
                return;
            }
            int selectedColumn = valuesTable.columnAtPoint(evt.getPoint(), evt.getSource());
            EvidenceCase configuration = getConfiguration(selectedColumn);
            boolean hasUncertainty = tablePotential.hasUncertainty(configuration);
            if (hasUncertainty) {
                showUncertaintyDialog();
            }
        } catch (ThereIsNoPotentialInNodeException e) {
            throw new UnreachableException(e);
        } catch (DoEditException | NonProjectablePotentialException e) {
            throw new UnrecoverableException(e);
        }
    }
    
    /**
     * This method initialises uncertaintyContextualMenu.
     *
     * @return the node contextual menu.
     */
    protected UncertaintyContextualMenu getUncertaintyContextualMenu() {
        if (uncertaintyContextualMenu == null) {
            uncertaintyContextualMenu = new UncertaintyContextualMenu(this);
            uncertaintyContextualMenu.setName("uncertaintyContextualMenu");
        }
        return uncertaintyContextualMenu;
    }
    
    /**
     * Sets the cell renderer of the table. A decision node uses the optimal-policy renderer when its policy type is
     * optimal and its first potential is not additive (or it has none), or when it is read only and its first potential
     * is additive; otherwise it uses the plain renderer. The other nodes use the plain renderer, or the one that shows
     * link restrictions when the node has any.
     *
     * @param uncertaintyInColumns for each data column, whether it has uncertain values; may be null
     */
    protected void setCellRenderers(boolean[] uncertaintyInColumns) {
        
        TableCellRenderer cellRenderer;
        
        if (node.getNodeType() != NodeType.DECISION) {
            // Creates the TableCellRenderer distinguishing if the node has or not link restrictions
            if (!hasLinkRestriction) {
                cellRenderer = new ValuesTableCellRenderer(valuesTable, firstEditableRow, uncertaintyInColumns);
            } else {
                cellRenderer = new ValuesTableWithLinkRestrictionCellRenderer(valuesTable, firstEditableRow, uncertaintyInColumns);
            }
            
        } else { // node.getNodeType() == NodeType.DECISION)
            if ((node.getPolicyType() == PolicyType.OPTIMAL) && (
                    node.getPotentials().isEmpty() || (
                            !node.getPotentials().getFirst().isAdditive()
                    )
            )) {
                // UNCLEAR--&gt; When ReadOnly is se?
                // A node has policy if is a decision node with a non uniform potential
                boolean imposingPolicyByUser = node.hasPolicy() && !isReadOnly();
                cellRenderer = new ValuesTableOptimalPolicyCellRenderer(valuesTable, firstEditableRow, uncertaintyInColumns
                );
            } else {
                boolean showingOptimalPolicy = node.getPotentials().getFirst().isAdditive() && isReadOnly();
                if (!showingOptimalPolicy) {
                    cellRenderer = new ValuesTableCellRenderer(valuesTable, firstEditableRow, uncertaintyInColumns);
                } else {
                    // When showing the expected utility we want the color of the cells to be green
                    cellRenderer = new ValuesTableOptimalPolicyCellRenderer(valuesTable, firstEditableRow, uncertaintyInColumns
                    );
                }
            }
        }
        valuesTable.onTables(omjTable -> {
            omjTable.setDefaultRenderer(Double.class, cellRenderer);
            omjTable.setDefaultRenderer(String.class, cellRenderer);
        });
        

    }
    
    /**
     * Adds the mouse listeners of the table: a left click starts editing the cell, a right click on a data cell of a
     * panel that is not read only shows the contextual menu of uncertain values, and a double click calls
     * {@link #doubleClickEvent(MouseEvent)}.
     */
    protected void setTableSpecificListeners() {
        valuesTable.onScrollableTable(omjTable -> {
            omjTable.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) {
                    int row = valuesTable.rowAtPoint(e.getPoint(), e.getSource());
                    int col = valuesTable.columnAtPoint(e.getPoint(), e.getSource());
                    selectedColumn = col;
                    if (SwingUtilities.isLeftMouseButton(e)) {
                        valuesTable
                                .editCellAt(valuesTable.rowAtPoint(e.getPoint(), e.getSource()), valuesTable.columnAtPoint(e.getPoint(), e.getSource()),
                                            e);
                    }
                    if (SwingUtilities.isRightMouseButton(e)) {
                        if ((row > -1) && (col > 0) && !isReadOnly()) {
                            if (getUncertaintyContextualMenu() != null) {
                                try {
                                    updateContextualMenuOptions();
                                } catch (IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther |
                                         ThereIsNoPotentialInNodeException ex) {
                                    throw new UnrecoverableException(ex);
                                } finally {
                                    getUncertaintyContextualMenu().show(valuesTable, e.getX(), e.getY());
                                }
                            }
                        }
                    }
                }
                
            });
            omjTable.addMouseListener(new DoubleClickListener());
        });
    }
    
    public void setPotential(Potential potential) {
        this.potential = potential;
    }
    
    public TablePotential getTablePotential() {
        return this.tablePotential;
    }
    
    public void setTablePotential(TablePotential tablePotential) {
        this.tablePotential = tablePotential;
    }
    
    public Potential getPotential() {
        return this.potential;
    }
    
    /**
     * Close the table
     */
    @Override public void close() {
        getValuesTable().close();
    }
    
    /**
     * This method sets the attribute this.readOnly= readOnly and makes the values table modifiable exactly when
     * readOnly is false, to indicate if the table is read only (readOnly=true) or editable (readOnly = false).
     * When the value changes, it also sets the cell renderer again, since it depends on readOnly
     *
     * @param readOnly - if true, all the table cells become not editable, if false the data cells become editable
     */
    @Override public void setReadOnly(boolean readOnly) {
        boolean wasReadOnly = super.isReadOnly();
		/*
		The read only attribute is set after the constructor is invoked and then,
		after the setData(node) method is called. Thus, the cell renderer may need to be changed.
		This is the case if the new read only value is different from the previous one.
		 */
        if (wasReadOnly != readOnly) {
            boolean[] uncertaintyInColumns;
            if (node.getPotentials() != null) {
                try {
                    uncertaintyInColumns = getUncertaintyInColumns();
                } catch (IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther |
                         ThereIsNoPotentialInNodeException e) {
                    throw new UnrecoverableException(e);
                }
                setCellRenderers(uncertaintyInColumns);
            } else {
                setCellRenderers(null);
            }
        }
        super.setReadOnly(readOnly);
        getValuesTable().setModifiable(!readOnly);
    }
    
    /**
     * Mouse listener that calls {@link #doubleClickEvent(MouseEvent)} on a double click.
     */
    public class DoubleClickListener extends MouseAdapter {
        
        @Override public void mouseClicked(MouseEvent e) {
            if (e.getClickCount() == 2) {
                try {
                    doubleClickEvent(e);
                } catch (IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther ex) {
                    throw new UnrecoverableException(ex);
                }
            }
        }
    }
    
}




