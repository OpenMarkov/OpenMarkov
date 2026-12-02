package org.openmarkov.gui.dialog.common;

import org.apache.logging.log4j.Logger;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.model.network.Configuration;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Util;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.TableWithEvents;
import org.openmarkov.core.model.network.potential.TableWithFunctions;
import org.openmarkov.gui.component.PotentialsTablePanelOperations;
import org.openmarkov.gui.component.TableWithEventsCellRenderer;
import org.openmarkov.gui.component.TableWithEventsModel;
import org.openmarkov.gui.component.ValuesTableWithEvents;
import org.openmarkov.gui.menutoolbar.common.ActionCommands;
import org.openmarkov.gui.menutoolbar.menu.TableWithEventsContextualMenu;

import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.table.TableCellRenderer;
import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

/**
 * Panel that shows and edits the table of a {@link TableWithEvents} potential. The first rows hold the variables of
 * that table after the first (the parents that are not events and, last, the variable that stands for the event
 * parents) and, in each column, their states; the editable rows below hold the states of the conditioned variable
 * (only its name when it is an event variable) and the values of the table, or its functions when the potential has a
 * table of functions.
 *
 * @author cmyago
 * @author carmenyago
 * @version 2 - cmyago - 29/08/2023 impossible configuration commented; doble click listener commented
 */

public class TableWithEventsPanel
        extends ProbabilityTablePanel {
    protected Logger logger;
    /**
     * JTable where show the values.
     */
    protected ValuesTableWithEvents valuesTableWithEvents = null;
    /**
     * Indicates if the data of the table is modifiable.
     */
    protected boolean modifiable = true;
    
    /**
     * Selected row
     * SelectedColum is in ProbabilityTablePanel
     */
    protected int selectedRow = -1;
    
    
    /**
     * Panel to scroll the table.
     */
    protected JScrollPane valuesTableScrollPane = null;
    protected Node node;
    
    /**
     * The potential shown in the panel.
     */
    protected TableWithEvents tableWithEvents = null;
    
    
    /**
     * Table of tableWithEvents.
     */
    
    protected TablePotential tablePotential = null;
    
    
    /**
     * Table of functions of tableWithEvents, or null when it has none; when there is one, the panel shows it instead of
     * tablePotential.
     */
    
    protected TableWithFunctions tableWithFunctions = null;
    
    
    /**
     * Variables that the functions written in the cells may use.
     */
    protected List<Variable> functionParameters = null;
    
    
    /**
     * True if the contextual menu to write a function in a cell may be shown.
     */
    private boolean hasFunctions = true;
    
    /**
     * Variables of tablePotential.
     */
    protected List<Variable> tableVariables = null;
    
    
    /**
     * Pseudo-util class with common operations used in potential tables
     */
    protected PotentialsTablePanelOperations tablePotentialsPanelOperations;
    
    /**
     * Last contextual menu created, which offers to write a function in a cell.
     */
    
    protected TableWithEventsContextualMenu tableWithEventsContextualMenu;


//    /**
//     *
//     */
//    protected boolean[] impossibleColumns;
    
    
    public TableWithEventsPanel() {
        super();
    }
    
    
    /**
     * Creates the panel for {@code tableWithEvents}, the potential of {@code node}, with no variables for the functions.
     *
     * @param hasFunctions whether the contextual menu to write a function in a cell may be shown
     */
    public TableWithEventsPanel(Node node, TableWithEvents tableWithEvents, boolean hasFunctions) {
        this(node, tableWithEvents, null);
        this.hasFunctions = hasFunctions;
        
    }
    
    /**
     * Creates the panel for {@code tableWithEvents}, the potential of {@code node}, and fills the table.
     *
     * @param functionParameters variables that the functions written in the cells may use
     */
    public TableWithEventsPanel(Node node, TableWithEvents tableWithEvents, List<Variable> functionParameters) {
        super();
        
        this.node = node;
        this.tablePotentialsPanelOperations = new PotentialsTablePanelOperations();
        
        this.tableWithEvents = tableWithEvents;
        this.functionParameters = functionParameters;
        initialize();
        
    }
    
    
    /**
     * Takes the tables and variables of tableWithEvents, creates the table and its mouse listener, fills it and adds
     * it to the panel. The constructors call it.
     */
    public void initialize() {
        tablePotential = tableWithEvents.getTablePotential();
        tableWithFunctions = tableWithEvents.getTableWithFunctions();
        
        
        // The list of variables of eventTablePotential
        variables = tableWithEvents.getVariables();
        
        // The list of variables of the tablePotential of EventTablePotential
        tableVariables = tableWithEvents.getTableVariables();
        
        
        valuesTableWithEvents = new ValuesTableWithEvents(node, tableWithEvents, new TableWithEventsModel(data, columns, firstEditableRow), modifiable);
        valuesTableWithEvents.setName("EventPotentialsTablePanel.valuesTableWithEvents");
        valuesTableWithEvents.setVisible(true);
        
        
        setTableSpecificListeners();
        
        setData();
        
        setLayout(new BorderLayout());
        
        // If the ScrollPane is not created, initialise it and set the Viewport.
        // Then add the element to the Layout.
        add(getValuesTableScrollPane(), BorderLayout.CENTER);
        
        repaint();
        
    }
    
    
    /**
     * Sets a new table model with new data and new columns in valuesTableWithEvents
     *
     * @param newData    new data for the table
     * @param newColumns new columns for the table
     */
    public void setDataInValuesTable(Object[][] newData, String[] newColumns) {
        
        // Table data
        data = newData.clone();
        // Table columns
        columns = newColumns.clone();
        
        // resets the tableWithEventsModel
        valuesTableWithEvents.resetModel();
        
        // Sets the valuesTableWithEvents tableWithEventsModel with columns, data
        valuesTableWithEvents.setModel(new TableWithEventsModel(data, columns, firstEditableRow));
        
        // Initialises a false an array which tells which data are modified
        valuesTableWithEvents.initializeDataModified(false);
        
        valuesTableWithEvents.setLastEditableRow(lastEditableRow);
        
        //show/hide rows based on the showingAllParameters attribute using a RowFilter mechanism.
        valuesTableWithEvents.setShowingAllParameters(true);
        
        valuesTableWithEvents.setNodeType(node.getNodeType());
    }
    
    /**
     * Sets the node and fills the table again with {@link #setData()}. The potential shown is still the one given to
     * the constructor.
     */
    public void setData(Node node) {
        this.node = node;
//		try {
//			tablePotentialsPanelOperations.checkIfNoPotential(node.getPotentials());
//
//		} catch (Exception e) {
//			e.printStackTrace();
//			JOptionPane.showMessageDialog(this, stringDatabase.getString(e.getMessage()),
//					stringDatabase.getString(e.getMessage()), JOptionPane.ERROR_MESSAGE);
//			return;
//		}
        setData();
    }
    
    /**
     * Sets a new table model with new data and new columns based on the potential, the states of the variable and the
     * parents of the variable.
     * This method gives the network of the node to ValuesTableWithEvents,
     * fills the tableData (tableData consists of headers + data),
     * sets the columns name in a Excel mode (A,B,C,...AA,AB...),
     * sets the tableWithEventsModel in valuesTableWithEvents( tableData + column names),
     * and sets the cell renderer.
     * Finally, this method adjust the size of the cells in valuesTableWithEvents
     */
    // Using node sets in variable node
    // What to do with the exception
    public void setData() {
        
        // Sets the probNet in the table
        
        valuesTableWithEvents.setData(node);
        
        Object[][] tableData = null;
        String[] newColumns = null;
        
        // tableData contains the table to be displayed in ValuesTableWithEvents
        tableData = convertListPotentialsToTableFormat();
        
        // Sets the column names in Excel style: A, B, C,....AA,AB...
        // These column names aren't displayed
        newColumns = ValuesTableWithEvents.getColumnsIdsSpreadSheetStyle(tableData[0].length);
        
        
        //Sets the table model in valuesTableWithEvents
        setDataInValuesTable(tableData, newColumns);
//        impossibleColumns= getImpossibleColumns();
        
        // set the Cell Renders according to NodeType (a different renderer for some DECISON nodes) and the uncertainty
//		setCellRenderers(impossibleColumns);
        setCellRenderers();
        
        
        // Establish the column width
        valuesTableWithEvents.fitColumnsWidthToContent();
    }

//	/**
//	 * Sets the columns that have uncertainty a true in a boolean array
//	 * To do that, this method extracts the uncertainty for every column configuration (parents state set)
//	 * <p>
//	 * UNCLEAR-->When we reach this method eventTablePotential!=null
//	 *
//	 * @return Boolean array that represents the columns (true = the column has
//	 * an uncertainty, false = the column has not an uncertainty). This array only contains the data columns
//	 * @author carmenyago
//	 */
//	protected boolean[] getImpossibleColumns() {
//
//		int size = valuesTableWithEvents.getColumnCount();
//
//		// Column 0 contains the name of the states
//		boolean[] newImpossibleColumns = new boolean[size - 1];
//
//		for (int i = 1; i < size; i++) {
//			boolean isImpossible = false;
//			try {
//				// Returns an evidence case with one finding for every parent variable and its state in the column
//				Configuration configuration = getConfiguration(i);
//				// If the column configuration has uncertainty hasUncertainty= true
////				isImpossible = tableWithEvents.isImpossibleConfiguration(configuration);
//			} catch (InvalidStateException | IncompatibleEvidenceException e) {
//				e.printStackTrace();
//				JOptionPane.showMessageDialog(this, stringDatabase.getString(e.getMessage()),
//						stringDatabase.getString(e.getMessage()), JOptionPane.ERROR_MESSAGE);
//			}
//			// Indicates whether this column has uncertainty or not
//			newImpossibleColumns[i - 1] = isImpossible;
//		}
//		return newImpossibleColumns;
//	}
    
    
    /**
     * Creates an array[number_of_rows][number_of_columns] with the objects displayed in the cells of valueTable,
     * and sets the first and last editable rows and the number of data cells.
     * Considers the eventTablePotential is not null
     *
     * @return the table data to be set
     */
    protected Object[][] convertListPotentialsToTableFormat() {
        Object[][] values = null;
        
        // Empty array values[number_of_rows][number_of_colums]
        values = createEmptyTable();
        
        // Sets the parent variables
        values = setParentsNameInUpperLeftCornerArea(values);
        
        // Set the states of the parents on  the top of the table
        // UNCLEAR--> what happens when the parent variable is continuous????
        values = setParentsStatesInTopArea(values);
        // Set the states of the node variable on the left column
        values = setNodeStatesInLeftArea(values);
        
        // Set the values, or the functions, of the potential
        if (tableWithFunctions == null) {
            values = setPotentialDataInCentreArea(values);
        } else {
            values = setPotentialFunctionDataInCentreArea(values);
        }
        
        // The variable position stores the number o data cells
        setNumberOfPostions();
        return values;
    }
    
    /**
     * Creates and empty array of empty objects with the [number_of_rows][number_of_columns] of the valuesTableWithEvents:
     * one row for each variable of tablePotential but the first, plus one for each state of the first, and one column
     * for the names plus one for each configuration of the other variables. It also sets the first and last editable
     * rows.
     * Considers the eventTablePotential is not null
     * <p>
     * Continuous variables have only one state
     * tableSize is always &gt;0
     */
    protected Object[][] createEmptyTable() {
        
        // If there is no eventTablePotential
        int numRows = 0;
        int numColumns = 1; // Variables column
        
        // First editable row coincides with the number of parents
        firstEditableRow = PotentialsTablePanelOperations.calculateFirstEditableRow(tablePotential);
        
        // The baseIndexForCoordinates is the first editable row-->What for-->UNCLEAR
        // The property baseIndexForCoordinates is not Visible. baseIndexForCoordinates= row
        setBaseIndexForCoordinates(firstEditableRow);
        
        
        // Number of data elements of tablePotential
        int tableSize = tablePotential
                .getTableSize();//-->UNCLEAR What happens when there is no parent (f.e. when Tree/ADD )
        
        // Number of states of the variable of the node
        int numDimensions = 1;
        numDimensions = tablePotential.getDimensions()[0];
        
        // Parent variables + states of node variable
        numRows = firstEditableRow + numDimensions;
        lastEditableRow = numRows - 1;
        
        /*if (!isTableDeltaPotential) numRows++;*/
        numColumns = numColumns + tableSize / numDimensions;
        
        // create the array of arrays
        return new Object[numRows][numColumns];
    }
    
    /**
     * This methods fills the Upper Left corner of the table with the variables of tablePotential after the first
     *
     * @param oldValues - the table that is being modified
     */
    protected Object[][] setParentsNameInUpperLeftCornerArea(Object[][] oldValues) {
        Object[][] values = oldValues;
        // Adding the parent
        // The first variable is always the node variable
        for (int i = 1; i < tableVariables.size(); i++) {
            values[i - 1][0] = tableVariables.get(i);
        }
        return values;
    }
    
    /**
     * Sets the states of the parents in the top of the table
     * Potential is not null
     *
     * @param oldValues - the table that is being modified. oldValues !=null and oldValues.lenght is always &gt; 0
     */
    protected Object[][] setParentsStatesInTopArea(Object[][] oldValues) {
        Object[][] values = oldValues;
        
        int numColumns = values[0].length;
        
        // Initialise the variable with the number of data columns
        int numRepetitions = numColumns - 1;
        int numParentVariables = tableVariables.size() - 1;
        State[] states;
        
        for (int row = 0; row < numParentVariables; row++) {
            
            states = tableVariables.get(row + 1).getStates();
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
     * Writes in the first column the states of the first variable of tablePotential, the first state in the last
     * editable row and the following ones in the rows above it, or only its name in the last editable row when it is an
     * event variable.
     *
     * @param oldValues - the table that is being modified
     */
    protected Object[][] setNodeStatesInLeftArea(Object[][] oldValues) {
        Object[][] values = oldValues;
        Variable leftVariable = tableVariables.get(0);
        int length = lastEditableRow;
        if (leftVariable.getVariableType() == VariableType.EVENT) {
            values[length][0] = leftVariable.getName();
            
        } else {
            
            for (State state : leftVariable.getStates()) {
                values[length--][0] = state.getName();
            }
        }
        return values;
    }
    
    /**
     * Writes in the data cells of oldValues the values of tablePotential, rounded to at most 10 decimals.
     *
     * @param oldValues the table that is being modified
     *
     * @return oldValues, with the values of tablePotential in the positions where ValuesTableWithEvents displays them
     */
    protected Object[][] setPotentialDataInCentreArea(Object[][] oldValues) {
        Object[][] values = oldValues;
        
        int numColumns = values[0].length;
        
        // rounding initial values
        double[] initialValues = tablePotential.getValues();
        double[] roundedValues = new double[initialValues.length];
        int maxDecimals = 10;
        double epsilon;
        epsilon = Math.pow(10, -(maxDecimals + 2));
        for (int i = 0; i < initialValues.length; i++) {
            roundedValues[i] = Util.roundAndReduce(initialValues[i], epsilon, maxDecimals);
        }
        // UNCLEAR-->What for??
        //tablePotential.setValues(roundedValues);
        
        for (int j = 1; j <= numColumns - 1; j++) {
            
            // put the values on the table
            for (int i = getLastEditableRow(); i >= getFirstEditableRow(); i--) {
                int potentialIndex = PotentialsTablePanelOperations.getPotentialIndex(i, j, tablePotential);
                double value = roundedValues[potentialIndex];
                values[i][j] = value;
            }
        }
        return values;
    }
    
    
    /**
     * Writes in the data cells of oldValues the functions of tableWithFunctions.
     */
    protected Object[][] setPotentialFunctionDataInCentreArea(Object[][] oldValues) {
        Object[][] values = oldValues;
        
        int numColumns = values[0].length;
        
        
        for (int j = 1; j <= numColumns - 1; j++) {
            
            // put the values on the table
            for (int i = getLastEditableRow(); i >= getFirstEditableRow(); i--) {
                int potentialIndex = PotentialsTablePanelOperations.getPotentialIndex(i, j, tablePotential);
                values[i][j] = tableWithFunctions.getFunctionValues()[potentialIndex];
            }
        }
        return values;
    }
    
    
    /**
     * This method calculates the number of data cells and stores it in the field position.
     * The number of data cell is the product of the number of states of all variables of tablePotential
     */
    protected int setNumberOfPostions() {
        int numPositions = 1;
        try {
            for (Variable variable : tableVariables) {
                numPositions = numPositions * variable.getNumStates();
            }
        } catch (NullPointerException exception) {
            numPositions = 0;
            logger.error("not enough memory");
        }
        setPosition(numPositions);
        return numPositions;
    }
    
    /**
     * Calculates the position on valuesTableWithEvents for a state combination
     *
     * @param stateIndices - indexes of the states, one per variable of {@code potential}
     * @param potential    the table whose configuration {@code stateIndices} is
     *
     * @return an array containing the row at the first position and the column
     * at the second position.
     */
    protected int[] getRowAndColumnForStateCombination(int[] stateIndices, TablePotential potential) {
        int numStates = node.getVariable().getNumStates();
        int position = potential.getPosition(stateIndices);
        int tempMultiplier = tablePotential.getTableSize() / numStates;
        int tempColumnPosition = 0;
        
        // We start at index 1 because the state of the node is irrelevant for
        // obtain the column (only is relevant for the row)
        // We multiply the number of columns above each state and the index of
        // this variable (in wich state is)
        for (int i = 1; i < potential.getVariables().size(); i++) {
            Variable var = potential.getVariables().get(i);
            tempMultiplier = tempMultiplier / var.getNumStates();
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
    
    
    /**
     * This method generates the configuration of the parents of the column selected on
     * the <code>valuesTableWithEvents</code> object.
     * The configuration has a finding for every variable of tablePotential after the first and its state in column
     *
     * @param col The column selected. Never is 0 , because the column 0 is the
     *            states column
     *
     * @return the configuration of the column
     */
    protected Configuration getConfiguration(int col) throws IncompatibleEvidenceException {
        //I don't know what to do
        List<Variable> parents = tableVariables.subList(1, tablePotential.getNumVariables());
        
        Configuration resultConfiguration = new Configuration();
        
        int[] parentsConfiguration = new int[parents.size()];
        
        /*
         * startPosition is 0 when tablePotential has no dimensions
         */
        int startPosition = PotentialsTablePanelOperations.getPotentialStartIndexOfColumn(col, tablePotential);
        
        // gets the configuration of startPosition--> the data position in tablePotential corresponding to
        // the beginning of the column
        // I suppose configuration=[Node Variable, parent_1,----,parent_n]
        int[] numericConfiguration = tablePotential.getConfiguration(startPosition);
        
        // Extracts the configuration of the parents from configuration
        // It is the same for every cell of the selected column
        
        for (int i = numericConfiguration.length - 1; i > 0; i--) {
            parentsConfiguration[i - 1] = numericConfiguration[i];
        }
        
        // Gets the resultConfiguration
        int j = 0;
        // Adds to resultConfiguration a finding containing the parent and its configuration
        Finding finding;
        for (Variable var : parents) {
            finding = new Finding(var, parentsConfiguration[j]);
            resultConfiguration.addFinding(finding);
            j++;
        }
        return resultConfiguration;
    }
    
    /**
     * Returns the configuration of the parents of the selected column.
     */
    public Configuration getConfigurationFromSelectedColumn() throws IncompatibleEvidenceException {
        return getConfiguration(selectedColumn);
    }
    
    
    public ValuesTableWithEvents getEventValuesTable() {
        
        return valuesTableWithEvents;
    }
    
    /**
     * Returns valuesTableScrollPane, creating it around the values table the first time.
     *
     * @return the values table scroll pane.
     */
    protected JScrollPane getValuesTableScrollPane() {
        if (valuesTableScrollPane == null) {
            valuesTableScrollPane = new JScrollPane();
            valuesTableScrollPane.setName("TablePotentialPanel.valuesTableScrollPane");
            valuesTableScrollPane.setViewportView(getEventValuesTable());
        }
        return valuesTableScrollPane;
    }
    
    /**
     * special method to show/hide the values table
     */
    public void showValuesTable(final boolean visible) {
        getEventValuesTable().setVisible(visible);
    }
    
    /**
     * This method returns the tableWithEventsModel of valuesTableWithEvents. If valuesTableWithEvents has not a tableWithEventsModel, this method creates one.
     *
     * @return the tableWithEventsModel of valuesTableWithEvents.
     *
     * @see ValuesTableWithEvents
     */
    protected TableWithEventsModel getTableModel() {
        TableWithEventsModel tableModel = null;
        if ((valuesTableWithEvents == null) || (valuesTableWithEvents.getEventValuesTableModel() == null))
            tableModel = new TableWithEventsModel(data, columns, firstEditableRow);
        else
            tableModel = (TableWithEventsModel) valuesTableWithEvents.getModel();
        
        return tableModel;
    }
    
    /**
     * Show/Hide all the parameters
     *
     * @param showAllParameters the showAllParameters to set
     */
    public void setShowAllParameters(boolean showAllParameters) {
        this.showAllParameters = showAllParameters;
        valuesTableWithEvents.setShowingAllParameters(showAllParameters);
    }

//	/**
//	 * Handles an action performed
//	 */
//	public void actionPerformed(ActionEvent e) {
//		String actionCommand = e.getActionCommand();
//		if (actionCommand.equals(ActionCommands.SET_IMPOSSIBLE_CONFIGURATION) ) {
//            try {
//                setImpossibleColumn();
//            } catch (WrongCriterionException ex) {
//                ex.printStackTrace();
//            }
//
//        } else if (actionCommand.equals(ActionCommands.UNSET_IMPOSSIBLE_CONFIGURATION)) {
//            try {
//                unSetImpossibleColumn();
//            } catch (WrongCriterionException ex) {
//                 ex.printStackTrace();
//            }
//         } else if (actionCommand.equals(ActionCommands.ADD_FUNCTION)){
//			try{
//				String functionString = valuesTableWithEvents.getValueAt(selectedRow,selectedColumn).toString();
//
//				ArithmeticExpressionDialog expressionDialog = new ArithmeticExpressionDialog(null,functionParameters , functionString);
//				expressionDialog.setVisible(true);
//				if (expressionDialog.getSelectedButton() == OkCancelHorizontalDialog.OK_BUTTON) {
//					functionString = expressionDialog.getExpression();
//					valuesTableWithEvents.setValueAt(functionString,selectedRow,selectedColumn);
//
//				}
//
//
//			}catch(Exception ex){
//				ex.printStackTrace();
//			}
//		}
//
//	}
    
    /**
     * When the command is the one to add a function, opens a dialog to edit the function of the selected cell and,
     * if the user accepts, writes the new function in the cell.
     */
    public void actionPerformed(ActionEvent e) {
        String actionCommand = e.getActionCommand();
        //29/08/2023 There will be more action commands (PSA)
        if (actionCommand.equals(ActionCommands.ADD_FUNCTION.getCommandName())) {
            String functionString = valuesTableWithEvents.getValueAt(selectedRow, selectedColumn, e.getSource())
                                                         .toString();
            ArithmeticExpressionDialog expressionDialog = new ArithmeticExpressionDialog(null, functionParameters, functionString);
            expressionDialog.setVisible(true);
            if (expressionDialog.getSelectedOption() == OkCancelDialog.ChosenOption.Ok) {
                functionString = expressionDialog.getExpression();
                valuesTableWithEvents.setValueAt(functionString, selectedRow, selectedColumn, e.getSource());
            }
        }
    }


//	protected void  setImpossibleColumn() throws WrongCriterionException {
//		// Generates the evidenceCase based on the column
//		// selected on the JTable object
//
//        valuesTableWithEvents.getImpossibleConfigurations().add( getConfigurationFromSelectedColumn());
//        impossibleColumns[selectedColumn -1] = true;
//
//        if (selectedColumn > 0) {
//					(
//							(TableWithEventsCellRenderer) getEventValuesTable().getDefaultRenderer(Double.class)
//					).setMark(selectedColumn - 1);
//					getEventValuesTable().repaint();
//				}
//
//
//	}


//    protected void  unSetImpossibleColumn() throws WrongCriterionException {
//        // Generates the evidenceCase based on the column
//        // selected on the JTable object
//
//        Configuration impossibleConfiguration= new Configuration(getConfigurationFromSelectedColumn());
//        valuesTableWithEvents.getImpossibleConfigurations().remove(impossibleConfiguration);
//        impossibleColumns[selectedColumn -1] = false;
//
//        if (selectedColumn > 0) {
//            (
//                    (TableWithEventsCellRenderer) getEventValuesTable().getDefaultRenderer(Double.class)
//            ).setUnMark(selectedColumn - 1);
//            getEventValuesTable().repaint();
//        }
//
//
//    }


//	/**
//	 * This method initialises uncertaintyContextualMenu.
//	 *
//	 * @return the node contextual menu.
//	 * revised-->not changed
//	 */
//	protected TableWithEventsContextualMenu getTableWithEventsContextualMenu(int row, int column) {
//// TODO Check if it is necessary to maintain the object created
////		if (tableWithEventsContextualMenu == null) {
////			tableWithEventsContextualMenu = new TableWithEventsContextualMenu(this);
////			tableWithEventsContextualMenu.setName("impossibleConfigurationContextualMenu");
////        }
////		return tableWithEventsContextualMenu;
//
//		if (valuesTableWithEvents.isCellEditable(row,column)){
//			tableWithEventsContextualMenu = new TableWithEventsContextualMenu(this);
//			tableWithEventsContextualMenu.setName("impossibleConfigurationContextualMenu");
//
//		} else {
//			tableWithEventsContextualMenu = new TableWithEventsContextualMenu(this, false);
//			tableWithEventsContextualMenu.setName("impossibleConfigurationContextualMenu");
//		}
//
////		boolean isImpossible = tableWithEvents.isImpossibleConfiguration(getConfigurationFromSelectedColumn());
////		if (isImpossible) {
////				tableWithEventsContextualMenu.getJComponentActionCommand(ActionCommands.SET_IMPOSSIBLE_CONFIGURATION.toString())
////						.setEnabled(false);
////				tableWithEventsContextualMenu.getJComponentActionCommand(ActionCommands.UNSET_IMPOSSIBLE_CONFIGURATION.toString())
////						.setEnabled(true);
////
////        } else {
//		tableWithEventsContextualMenu.getJComponentActionCommand(ActionCommands.SET_IMPOSSIBLE_CONFIGURATION.toString())
//				.setEnabled(true);
//		tableWithEventsContextualMenu.getJComponentActionCommand(ActionCommands.UNSET_IMPOSSIBLE_CONFIGURATION.toString())
//				.setEnabled(false);
////        }
//
//		return tableWithEventsContextualMenu;
//	}
    
    
    /**
     * Creates a new contextual menu when the cell at {@code row} and {@code column} is editable.
     *
     * @return the last contextual menu created, or null if none has been created yet.
     */
    protected TableWithEventsContextualMenu getTableWithEventsContextualMenu(int row, int column, MouseEvent e) {
        if (valuesTableWithEvents.isCellEditable(row, column, e.getSource())) {
            tableWithEventsContextualMenu = new TableWithEventsContextualMenu(this);
        }
        return tableWithEventsContextualMenu;
    }


//	/**
//	 * Currently only with Chance and event nodes and no link restrictions
//	 * If extended to Decision and Utility nodes then look at TablePotentialPanel
//	 *
//	 * @param impossibleColumns
//	 */
//	protected void setCellRenderers(boolean[] impossibleColumns) {
//
//		TableCellRenderer cellRenderer = null;
//
//		// Creates the TableCellRenderer distinguishing if the node has or not link restrictions
//		cellRenderer = new TableWithEventsCellRenderer(firstEditableRow, impossibleColumns);
//		cellRenderer = new TableWithEventsCellRenderer(firstEditableRow);
//		valuesTableWithEvents.setDefaultRenderer(Double.class, cellRenderer);
//		valuesTableWithEvents.setDefaultRenderer(String.class, cellRenderer);
//	}
    
    /**
     * Sets a {@link TableWithEventsCellRenderer} as the renderer of the cells. Unlike TablePotentialPanel, it does not
     * consider link restrictions or decision nodes.
     */
    protected void setCellRenderers() {
        
        TableCellRenderer cellRenderer = null;
        // Creates the TableCellRenderer
        cellRenderer = new TableWithEventsCellRenderer(firstEditableRow);
        TableCellRenderer finalCellRenderer = cellRenderer;
        valuesTableWithEvents.onTables(omjTable -> {
            omjTable.setDefaultRenderer(Double.class, finalCellRenderer);
            omjTable.setDefaultRenderer(String.class, finalCellRenderer);
        });
    }
    
    
    /**
     * Adds to the table pane a mouse listener that stores the clicked row and column, starts editing that cell on a
     * left click and, on a right click on a data cell of a panel that is not read only and allows functions, shows the
     * contextual menu. The row and column are computed for the pane itself, for which they are -1.
     */
    protected void setTableSpecificListeners() {
        valuesTableWithEvents.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                int row = valuesTableWithEvents.rowAtPoint(e.getPoint(), e.getSource());
                int column = valuesTableWithEvents.columnAtPoint(e.getPoint(), e.getSource());
                selectedColumn = column;
                selectedRow = row;
                if (SwingUtilities.isLeftMouseButton(e)) {
                    valuesTableWithEvents
                            .editCellAt(row, column,
                                        e);
                }
                if (SwingUtilities.isRightMouseButton(e)) {
                    
                    int selectedColumn = valuesTableWithEvents.columnAtPoint(e.getPoint(), e.getSource());
                    if ((row > -1) && (column > 0) && !isReadOnly()) {
//						if (getTableWithEventsContextualMenu() != null) {
//							updateContextualMenuOptions();
//							getTableWithEventsContextualMenu().show(valuesTableWithEvents, e.getX(), e.getY());
//
//                        }
                        if (hasFunctions)
                            getTableWithEventsContextualMenu(row, column, e).show(valuesTableWithEvents, e.getX(), e.getY());
                        
                    }
                }
            }
            
        });
//		valuesTableWithEvents.addMouseListener(new DoubleClickListener());
    }
    
    
    /**
     * Close the table
     */
    @Override public void close() {
        getEventValuesTable().close();
    }

//	/**
//	 * This method sets the attributes this.readOnly= readOnly and modifiable = !readOnly to indicate
//	 * if the table is read only (readOnly=true) or editable (readOnly = false).
//	 * It also changes the cell renderer according to readOnly
//	 *
//	 * @param readOnly - if true, all the table cells become not editable, if false the data cells become editable
//	 *                 revised-->minor changes; only changed the call to getUncertaintyInColumns
//	 */
//	@Override public void setReadOnly(boolean readOnly) {
//		boolean wasReadOnly = super.isReadOnly();
//		super.setReadOnly(readOnly);
//		/*
//		The read only attribute is set after the constructor is invoked and then,
//		after the setData(node) method is called. Thus, the cell renderer may need to be changed.
//		This is the case if the new read only value is different from the previous one.
//		 */
//		if (wasReadOnly != readOnly) {
//			if (node.getPotentials() != null) {
//			    setCellRenderers(impossibleColumns);
//			} else {
//				setCellRenderers(impossibleColumns);
//			}
//		}
//		getEventValuesTable().setModifiable(!readOnly);
//	}
    
    
    /**
     * This method sets the attribute this.readOnly= readOnly and makes the values table modifiable exactly when
     * readOnly is false, to indicate if the table is read only (readOnly=true) or editable (readOnly = false).
     * When the value changes, it also sets the cell renderer again
     *
     * @param readOnly - if true, all the table cells become not editable, if false the data cells become editable
     */
    @Override public void setReadOnly(boolean readOnly) {
        boolean wasReadOnly = super.isReadOnly();
        super.setReadOnly(readOnly);
		/*
		The read only attribute is set after the constructor is invoked and then,
		after the setData(node) method is called. Thus, the cell renderer may need to be changed.
		This is the case if the new read only value is different from the previous one.
		 */
        if (wasReadOnly != readOnly) {
            setCellRenderers();
        }
        getEventValuesTable().setModifiable(!readOnly);
    }


//	/**
//	 * This class overrides the double click listener calling the
//	 *
//	 * @see DoubleClickListener
//	 * revised-->not changed
//	 */
//	public class DoubleClickListener extends MouseAdapter {
//
//		@Override public void mouseClicked(MouseEvent e) {
//			if (e.getClickCount() == 2) {
//				doubleClickEvent(e);
//			}
//		}
//	}

}




