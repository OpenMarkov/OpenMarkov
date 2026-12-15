/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.common;

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.ThereIsNoPotentialInNodeException;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.AugmentedProbTable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UnivariateDistrPotential;
import org.openmarkov.core.model.network.potential.operation.LinkRestrictionPotentialOperations;
import org.openmarkov.gui.component.AugmentedValuesTable;
import org.openmarkov.gui.component.AugmentedValuesTableModel;
import org.openmarkov.gui.component.PotentialsTablePanelOperations;
import org.openmarkov.gui.component.ValuesTable;
import org.openmarkov.gui.component.ValuesTableModel;

import javax.swing.DefaultCellEditor;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

/**
 * Panel for editing a {@link UnivariateDistrPotential}, displaying the distribution
 * parameters in a table similar to the standard CPT editor. Each data cell holds an expression on the parameter
 * variables of the potential.
 *
 * @author carmenyago
 */
@SuppressWarnings("serial") public class UnivariateDistrPotentialPanel extends TablePotentialPanel {
    
    protected List<Variable> pseudoVariablesDistribution = null;
    
    /**
     * Variables of the UnivariateDistrPotential.
     * The attribute {@code variables} contains the variables of its AugmentedProbTable
     */
    protected List<Variable> potentialVariables;
    
    /**
     * Name of the probability density function of the potential when the panel was created.
     */
    protected String previouslySelectedDistribution = "";
    
    @Override public void setPotential(Potential potential) {
        super.setPotential((UnivariateDistrPotential) potential);
    }
    
    @Override public AugmentedProbTable getTablePotential() {
        return (AugmentedProbTable) super.getTablePotential();
    }
    
    @Override public void setTablePotential(TablePotential tablePotential) {
        super.setTablePotential((AugmentedProbTable) tablePotential);
    }
    
    @Override public UnivariateDistrPotential getPotential() {
        return (UnivariateDistrPotential) super.getPotential();
    }
    
    /**
     * Creates, initialises and displays a table for the distribution table of the first potential of the node.
     *
     * @param node node whose first potential is a UnivariateDistrPotential
     */
    public UnivariateDistrPotentialPanel(Node node) throws ThereIsNoPotentialInNodeException {
        super();
        
        this.tablePotentialsPanelOperations = new PotentialsTablePanelOperations();
        
        this.node = node;
        setPotential(node.getPotential());
        //The list of variables of the UnivariateDistrPotential
        potentialVariables = getPotential().getVariables();
        setTablePotential(getPotential().getDistributionTable());
        
        //The list of variables of the AugmentedProbTable of TablePotential
        variables = getTablePotential().getVariables();
        
        pseudoVariablesDistribution = getPotential().getDistributionTable().getVariables();
        previouslySelectedDistribution = getPotential().getProbDensFunctionName();
        
        // Creating the table; class ValuesTable
        
        valuesTable = new AugmentedValuesTable(node, getTableModel(), getTablePotential(), modifiable);
        valuesTable.setName("PotentialUnivariatePanel.valuesTable");
        valuesTable.setVisible(true);
        modifiable = true;
        
        // Previous--&gt;Ok
        setTableSpecificListeners();
        
        setData();
        
        setLayout(new BorderLayout());
        
        // If the ScrollPane is not created, initialise it and set the Viewport.
        // Then add the element to the Layout.
        add(getValuesTable(), BorderLayout.CENTER);
        
        repaint();
    }
    
    /**
     * This method returns the tableModel of valuesTable. If valuesTable has not a tableModel, this method creates one.
     *
     * @return the tableModel of valuesTable.
     *
     * @see ValuesTable
     */
    @Override protected ValuesTableModel getTableModel() {
        AugmentedValuesTableModel tableModel;
        if ((valuesTable == null) || (valuesTable.getTableModel() == null))
            tableModel = new AugmentedValuesTableModel(data, columns, firstEditableRow);
        else
            tableModel = (AugmentedValuesTableModel) valuesTable.getModel();
        
        return tableModel;
    }
    
    /**
     * Fills the table from the distribution table of the potential. Unlike {@link TablePotentialPanel#setData()}, it
     * looks for no uncertain values and makes no cell non-editable.
     */
    @Override public void setData() throws ThereIsNoPotentialInNodeException {
        
        // true
        hasLinkRestriction = LinkRestrictionPotentialOperations.hasLinkRestriction(node);
        // Sets the probNet in the table
        
        valuesTable.setData(node);
        
        uncertaintyInColumns = null;
        
        // tableData contains the table to be displayed in ValuesTable
        // No override. Overriding some internal methos
        Object[][] tableData = convertListPotentialsToTableFormat();
        
        // Sets the column names in Excel style: A, B, C,....AA,AB...
        // These column names aren't displayed
        String[] newColumns = ValuesTable.getColumnsIdsSpreadSheetStyle(tableData[0].length);
        
        //Sets the table model in valuesTable
        //No override
        setDataInValuesTable(tableData, newColumns);
        
        // set the Cell Renders according to NodeType (a different renderer for some DECISON nodes) and the uncertainty
        setCellRenderers(uncertaintyInColumns);
        
        //this.getTableModel().setNotEditablePositions(getNotEditablePositions());
        
        // Establish the column width
        valuesTable.fitColumnsWidthToContent();
    }
    
    /** This panel shows no uncertain values: no column has them. */
    @Override protected boolean[] getUncertaintyInColumns() {
        return null;
    }
    
    /**
     * Sets a new table model with new data and new columns in valuesTable, an {@link AugmentedValuesTableModel}
     *
     * @param newData    new data for the table
     * @param newColumns new columns for the table
     */
    @Override public void setDataInValuesTable(Object[][] newData, String[] newColumns) {
        
        super.setDataInValuesTable(newData, newColumns);
        // Sets the valuesTable tableModel with columns, data
        valuesTable.setModel(new AugmentedValuesTableModel(data, columns, firstEditableRow));
        
    }
    
    /**
     * Creates and empty array of empty objects with the [number_of_rows][number_of_columns] of the valuesTable: one
     * row for each variable of the distribution table but the first, plus one for each state of the first, and one
     * column for the names plus one for each configuration of the other variables. It also sets the first and last
     * editable rows.
     * Considers the potential is not null
     * <p>
     * Continuous variables have only one state
     * tableSize is always greater than 0
     */
    @Override protected Object[][] createEmptyTable() {
        
        int numColumns = 1; // Variables column
        
        // First editable row coincides with the number of parents
        firstEditableRow = PotentialsTablePanelOperations.calculateFirstEditableRow(getTablePotential());
        
        // The baseIndexForCoordinates is the first editable row--&gt;What for--&gt;UNCLEAR
        // The property baseIndexForCoordinates is not Visible. baseIndexForCoordinates= row
        setBaseIndexForCoordinates(firstEditableRow);
        
        // Number of data elements of tablePotential
        int tableSize = getTablePotential()
                .getTableSize();//--&gt;UNCLEAR What happens when there is no parent (f.e. when Tree/ADD )
        
        // Number of states of the first variable of the distribution table
        int numDimensions = getTablePotential().getDimensions()[0];
        // Parent variables + states of node variable
        int numRows = firstEditableRow + numDimensions;
        lastEditableRow = numRows - 1;
        
        /*if (!isTableDeltaPotential) numRows++;*/
        numColumns = numColumns + tableSize / numDimensions;
        
        // create the array of arrays
        return new Object[numRows][numColumns];
        
    }
    
    /**
     * Writes in the data cells of oldValues the expressions of the distribution table.
     *
     * @param oldValues the table that is being modified
     *
     * @return oldValues, with the expressions in the positions where ValuesTable displays them
     */
    @Override protected Object[][] setPotentialDataInCentreArea(Object[][] oldValues) {
        Object[][] values = oldValues;
        
        int numColumns = values[0].length;
        
        // expressions of the distribution table
        VariableExpression[] initialValues = getTablePotential().getFunctionValues();
        for (int j = 1; j <= numColumns - 1; j++) {
            
            // put the values on the table
            for (int i = getLastEditableRow(); i >= getFirstEditableRow(); i--) {
                int potentialIndex = PotentialsTablePanelOperations.getPotentialIndex(i, j, getTablePotential());
                VariableExpression value = initialValues[potentialIndex];
                values[i][j] = value;
            }
        }
        return values;
    }
    
    /**
     * This method calculates the number of data cells and stores it in the field position.
     * The number of data cell is the product of the number of states of all variables of the distribution table
     */
    @Override protected long setNumberOfPostions() {
        long numPositions = 1;
        for (Variable variable : getTablePotential().getVariables()) {
            numPositions = numPositions * variable.getNumStates();
        }
        setPosition(numPositions);
        return numPositions;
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
    @Override protected EvidenceCase getConfiguration(int col)
            throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, ThereIsNoPotentialInNodeException {
        
        List<Variable> parents = variables.subList(1, getPotential().getNumVariables());
        
        EvidenceCase evidence = new EvidenceCase();
        
        int[] parentsConfiguration = new int[parents.size()];
        
        /*
         * startPosition is 0 when the table of the potential has no dimensions
         */
        int startPosition = PotentialsTablePanelOperations.getPotentialStartIndexOfColumn(col, node);
        
        // gets the configuration of startPosition--&gt; the data position in tablePotential corresponding to
        // the beginning of the column
        // I suppose configuration=[Node Variable, parent_1,----,parent_n]
        int[] configuration = getTablePotential().getConfiguration(startPosition);
        
        // Extracts the configuration of the parents from configuration
        // It is the same for every cell of the selected column
        
        for (int i = configuration.length - 1; i > 0; i--) {
            parentsConfiguration[i - 1] = configuration[i];
        }
        
        // Gets the evidence
        int j = 0;
        // Adds to evidence a finding containing the parent and its configuration
        Finding finding;
        for (Variable variable : parents) {
            finding = new Finding(variable, parentsConfiguration[j]);
            evidence.addFinding(finding);
            j++;
        }
        return evidence;
    }
    
    /**
     * Returns valuesTable, creating it as an {@link AugmentedValuesTable} if it does not exist yet.
     *
     * @return the values table.
     */
    @Override public ValuesTable getValuesTable() {
        if (valuesTable == null) {
            valuesTable = new AugmentedValuesTable(node, getTableModel(), modifiable);
            valuesTable.setName("PotentialsTablePanel.valuesTable");
        }
        return valuesTable;
    }
    
    /**
     * Adds to the table pane a mouse listener that calls {@link #doubleClickEvent(MouseEvent)} on a double click, and
     * edits each cell that holds an expression with a {@link VariableExpressionTextField} on the parameter variables of
     * the potential, which refuses to stop editing while the expression is not valid.
     */
    @Override protected void setTableSpecificListeners() {
        //	        valuesTable.addMouseListener(new java.awt.event.MouseAdapter() {
        //	            public void mouseClicked(java.awt.event.MouseEvent e) {
        //	                int row = valuesTable.rowAtPoint(e.getPoint());
        //	                int col = valuesTable.columnAtPoint(e.getPoint());
        //	                selectedColumn = col;
        //	                if ((SwingUtilities.isLeftMouseButton(e))&& (e.getClickCount()==1)) {
        //	                    valuesTable.editCellAt(
        //	                            valuesTable.rowAtPoint(e.getPoint()),
        //	                            valuesTable.columnAtPoint(e.getPoint()), e);
        //	                }
        //	                if ((SwingUtilities.isLeftMouseButton(e))&& (e.getClickCount()==2)) {
        //	                    System.err.println( "Entro" );
        //
        //                    }
        //	            }
        //
        //	        });
        valuesTable.addMouseListener(new MouseClickedListener());
        valuesTable.onScrollableTable(omjTable -> {
            VariableExpressionTextField variableExpressionTextField = new VariableExpressionTextField();
            variableExpressionTextField.setMinWidthOnEditing(200);
            DefaultCellEditor defaultCellEditor = new DefaultCellEditor(variableExpressionTextField) {
                @Override public boolean stopCellEditing() {
                    if (variableExpressionTextField.isShowing() && !variableExpressionTextField.isValidExpression()) {
                        return false;
                    }
                    return super.stopCellEditing();
                }
            };
            omjTable.setDefaultEditor(Object.class, defaultCellEditor);
            omjTable.canGenerateEditorWhen(
                    (row, column) -> valuesTable.getValueAt(row, column, omjTable) instanceof VariableExpression);
            omjTable.onPrepareEditor((editorComponent, row, column) -> {
                VariableExpression value = (VariableExpression) valuesTable.getValueAt(row, column, omjTable);
                ((VariableExpressionTextField) editorComponent).setupWith(getPotential().getParameterVariables(),
                                                                           value.asStringExpression());
            });
        });
    }
    
    /**
     * Opens a dialog to edit the expression of the double-clicked cell and, if the user accepts, writes the new
     * expression in the cell.
     */
    @Override protected void doubleClickEvent(MouseEvent e) {
        
        List<Variable> parameterVariables = getPotential().getParameterVariables();
        int row = valuesTable.rowAtPoint(e.getPoint(), e.getSource());
        int column = valuesTable.columnAtPoint(e.getPoint(), e.getSource());
        VariableExpression function = (VariableExpression) valuesTable.getValueAt(row, column, e.getSource());
        ArithmeticExpressionDialog expressionDialog = new ArithmeticExpressionDialog(null, parameterVariables, function.asStringExpression());
        expressionDialog.setVisible(true);
        if (expressionDialog.getSelectedOption() == OkCancelDialog.ChosenOption.Ok) {
            function = new VariableExpression(parameterVariables, expressionDialog.getExpression());
            //int row = valuesTable.rowAtPoint(e.getPoint());
            //int column = valuesTable.columnAtPoint(e.getPoint());
            valuesTable.setValueAt(function, row, column, e.getSource());
        }
    }
    
    /**
     * Mouse listener that calls {@link #doubleClickEvent(MouseEvent)} when a button is pressed for the second time in a
     * double click.
     */
    private class MouseClickedListener extends MouseAdapter {
        
        @Override public void mousePressed(MouseEvent e) {
            
            if (e.getClickCount() == 2) {
                doubleClickEvent(e);
            }
        }
    }
    
}
