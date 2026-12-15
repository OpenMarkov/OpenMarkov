/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.common;

import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.ThereIsNoPotentialInNodeException;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.AugmentedProbTable;
import org.openmarkov.core.model.network.potential.AugmentedProbTablePotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.LinkRestrictionPotentialOperations;
import org.openmarkov.gui.component.AugmentedValuesTable;
import org.openmarkov.gui.component.AugmentedValuesTableModel;
import org.openmarkov.gui.component.PotentialsTablePanelOperations;
import org.openmarkov.gui.component.ValuesTable;
import org.openmarkov.gui.component.ValuesTableModel;
import org.openmarkov.gui.exception.BinomialPotentialWrongValueException;

import javax.swing.DefaultCellEditor;
import java.awt.BorderLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

/**
 * Panel for editing an {@link AugmentedProbTablePotential}: a table laid out like that of
 * {@link TablePotentialPanel}, with the parents and their states in the top rows and the states of the node in the
 * first column, whose data cells hold expressions over the parameter variables of the potential instead of numbers.
 *
 * @author carmenyago Apr/2017
 */

public class AugmentedProbTablePotentialPanel extends TablePotentialPanel {
    /**
     * Variables of the AugmentedProbTablePotential.
     * The attribute {@code variables} contains the variables of the AugmentedProbTable
     */
    protected List<Variable> potentialVariables;
    
    public AugmentedProbTablePotentialPanel() {
        super();
    }
    
    @Override public void setPotential(Potential potential) {
        super.setPotential(potential);
    }
    
    @Override public void setTablePotential(TablePotential tablePotential) {
        super.setTablePotential(tablePotential);
    }
    
    @Override public AugmentedProbTablePotential getPotential() {
        return (AugmentedProbTablePotential) super.getPotential();
    }
    
    @Override public AugmentedProbTable getTablePotential() {
        return (AugmentedProbTable) super.getTablePotential();
    }
    
    /**
     * Creates the panel, with an {@link AugmentedValuesTable} that shows the first potential of the node.
     *
     * @param node : node whose first potential is a AugmentedProbTablePotential
     */
    public AugmentedProbTablePotentialPanel(Node node) throws ThereIsNoPotentialInNodeException {
        super();
        this.tablePotentialsPanelOperations = new PotentialsTablePanelOperations();
        this.node = node;
        // This panel displays the first potential of the node
        setPotential(node.getPotential());
        //The table associated to tablePotential
        setTablePotential(getPotential().getAugmentedProbTable());
        
        //The list of variables of the AugmentedProbTablePotential
        potentialVariables = getPotential().getVariables();
        
        //The list of variables of the AugmentedProbTable of TablePotential
        variables = getTablePotential().getVariables();
        
        // Creating the table; class AugmentedValuesTable
        valuesTable = new AugmentedValuesTable(node, getTableModel(), modifiable);
        valuesTable.setName("PotentialsTablePanel.augmentedValuesTable");
        valuesTable.setVisible(true);
        modifiable = true;
        // Previous--&gt;Ok
        
        setData();
        
        setLayout(new BorderLayout());
        
        // If the ScrollPane is not created, initialise it and set the Viewport.
        // Then add the element to the Layout.
        add(getValuesTable(), BorderLayout.CENTER);
        
        setTableSpecificListeners();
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
        if ((valuesTable == null) || (valuesTable.getTableModel() == null)) {
            return new AugmentedValuesTableModel(data, columns, firstEditableRow);
        }
        return (AugmentedValuesTableModel) valuesTable.getModel();
        
    }
    
    /**
     * Sets a new table model with new data and new columns based on three
     * items:
     * <ul>
     * <li>list of Potentials of the variable
     * <li>states of the variable
     * <li>parents of the variable
     * </ul>
     * This method obtains if the node has link restrictions and store it in hasLinkrestriction,
     * stores the probNet in ValuesTable
     * fills the tableData (tableData consists of headers + data),
     * sets the columns name in a Excel mode (A,B,C,...AA,AB...),
     * sets the tableModel in valuesTable( tableData + column names),
     * sets the cell renderers according to the type of node, with no column marked as uncertain,
     * and adjusts the width of the columns of valuesTable.
     * Unlike {@link TablePotentialPanel#setData()}, it neither computes the columns with uncertainty nor makes
     * cells not editable because of link restrictions.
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
     * Sets a new table model with new data and new columns in valuesTable.
     * The model is an {@link AugmentedValuesTableModel}, and the first and last editable rows are set in valuesTable.
     *
     * @param newData    new data for the table
     * @param newColumns new columns for the table
     */
    @Override public void setDataInValuesTable(Object[][] newData, String[] newColumns) {
        
        // Table data
        data = newData.clone();
        // Table columns
        columns = newColumns.clone();
        
        // resets the tableModel
        valuesTable.resetModel();
        
        // Sets the valuesTable tableModel with columns, data
        valuesTable.setModel(new AugmentedValuesTableModel(data, columns, firstEditableRow));
        
        // Initialises a false an array which tells which data are modified
        valuesTable.initializeDataModified(false);
        
        valuesTable.setLastEditableRow(lastEditableRow);
        valuesTable.setFirstEditableRow(firstEditableRow);
        
        //show/hide rows based on the showingAllParameters attribute using a RowFilter mechanism.
        valuesTable.setShowingAllParameters(true);
        
        valuesTable.setNodeType(node.getNodeType());
    }
    
    /**
     * Creates and empty array of empty objects with the [number_of_rows][number_of_columns] of the valuesTable:
     * a row for each parent and for each state of the node, and a column for each configuration of the parents
     * plus the first one. It also sets the first and last editable rows from the AugmentedProbTable.
     * Considers the potential is not null.
     */
    @Override protected Object[][] createEmptyTable() {
        
        int numColumns = 1; // Variables column
        AugmentedProbTable tablePotential = getTablePotential();
        // First editable row coincides with the number of parents
        firstEditableRow = PotentialsTablePanelOperations.calculateFirstEditableRow(tablePotential);
        
        // The baseIndexForCoordinates is the first editable row--&gt;What for--&gt;UNCLEAR
        // The property baseIndexForCoordinates is not Visible. baseIndexForCoordinates= row
        setBaseIndexForCoordinates(firstEditableRow);
        
        // Number of data elements of tablePotential
        int tableSize = tablePotential
                .getTableSize();//--&gt;UNCLEAR What happens when there is no parent (f.e. when Tree/ADD )
        
        // Number of states of the variable of the node; if isTableDeltaPotential numDimensions=1
        int numDimensions = tablePotential.getDimensions()[0];
        // Parent variables + states of node variable
        int numRows = firstEditableRow + numDimensions;
        lastEditableRow = numRows - 1;
        
        /*if (!isTableDeltaPotential) numRows++;*/ //--&gt; UNCLEAR Last row with the name of the variable and the state with '1' is REMOVED
        numColumns = numColumns + tableSize / numDimensions;
        
        // create the array of arrays
        return new Object[numRows][numColumns];
    }
    
    /**
     * Puts the expressions of the AugmentedProbTable in the data cells of oldValues.
     *
     * @param oldValues the table being filled
     *
     * @return oldValues, with the expressions in the positions where ValuesTable displays them
     */
    @Override protected Object[][] setPotentialDataInCentreArea(Object[][] oldValues) {
        Object[][] values = oldValues;
        
        int numColumns = values[0].length;
        
        AugmentedProbTable tablePotential = getTablePotential();
        VariableExpression[] initialValues = tablePotential.getFunctionValues();
        for (int j = 1; j <= numColumns - 1; j++) {
            
            // put the values on the table
            for (int i = getLastEditableRow(); i >= getFirstEditableRow(); i--) {
                int potentialIndex = PotentialsTablePanelOperations.getPotentialIndex(i, j, tablePotential);
                VariableExpression value = initialValues[potentialIndex];
                values[i][j] = value;
            }
        }
        return values;
    }
    
    /**
     * This method calculates the number of data cells and stores it in the attribute positions.
     * The number of data cells is the product of the numbers of states of the variables of the AugmentedProbTable.
     */
    @Override protected long setNumberOfPostions() {
        AugmentedProbTable tablePotential = getTablePotential();
        long numPositions = 1;
        for (Variable variable : tablePotential.getVariables()) {
            numPositions = numPositions * variable.getNumStates();
        }
        setPosition(numPositions);
        return numPositions;
    }
    
    /**
     * Returns the values table, creating a {@link ValuesTable} if there is none.
     */
    @Override public ValuesTable getValuesTable() {
        if (valuesTable == null) {
            valuesTable = new ValuesTable(node, getTableModel(), modifiable);
            valuesTable.setName("PotentialsTablePanel.valuesTable");
        }
        return valuesTable;
    }
    
    //	/**
    //	 * Handles an action performed
    //	 * revised--&gt;not changed
    //	 */
    //	public void actionPerformed(ActionEvent e) {
    //		String actionCommand = e.getActionCommand();
    //		if (actionCommand.equals(ActionCommands.UNCERTAINTY_ASSIGN)
    //				|| actionCommand.equals(ActionCommands.UNCERTAINTY_EDIT)) {
    //			try {
    //				showUncertaintyDialog();
    //			} catch (WrongCriterionException e1) {
    //				e1.printStackTrace();
    //				JOptionPane.showMessageDialog(this,
    //						stringDatabase.getValuesInAString(e1.getMessage()),
    //						stringDatabase.getValuesInAString(e1.getMessage()),
    //						JOptionPane.ERROR_MESSAGE);
    //			}
    //		} else if (actionCommand.equals(ActionCommands.UNCERTAINTY_REMOVE)) {
    //			try {
    //				removeUncertainty();
    //			} catch (WrongCriterionException e1) {
    //				e1.printStackTrace();
    //				JOptionPane.showMessageDialog(this,
    //						stringDatabase.getValuesInAString(e1.getMessage()),
    //						stringDatabase.getValuesInAString(e1.getMessage()),
    //						JOptionPane.ERROR_MESSAGE);
    //			}
    //		}
    //	}
    
    /**
     * Makes every cell be edited with a {@link VariableExpressionTextField} that offers the parameter variables of
     * the potential and does not let the editing end while the expression is not valid.
     */
    @Override protected void setTableSpecificListeners() {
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
            omjTable.setCellEditor(defaultCellEditor);
            var columnModel = omjTable.getColumnModel();
            for (int i = 0; i < columnModel.getColumnCount(); i++) {
                columnModel.getColumn(i).setCellEditor(defaultCellEditor);
            }
            omjTable.onPrepareEditor((editorComponent, row, column) -> {
                var variableExpressingEditor = (VariableExpressionTextField) editorComponent;
                VariableExpression value = (VariableExpression) valuesTable.getValueAt(row, column, omjTable);
                AugmentedProbTablePotential potential = getPotential();
                List<Variable> parameterVariables = potential.getParameterVariables();
                variableExpressingEditor.setupWith(parameterVariables, value.asStringExpression());
                
                var bounds = editorComponent.getBounds();
                editorComponent.setBounds(bounds.x, bounds.y, 500, bounds.height);
            });
            
        });
    }
    
    
    @Override
    public boolean saveChanges() throws BinomialPotentialWrongValueException.ThetaValueIsWrong, BinomialPotentialWrongValueException.NValuesIsWrong, DoEditException {
        return super.saveChanges();
    }
    
    @Override public void close() {
        super.close();
    }
    
    /**
     * Mouse listener that, on a single click on a cell, opens an {@link ArithmeticExpressionDialog} to edit its
     * expression. This class does not register it on any table.
     */
    private class MouseClickedListener extends MouseAdapter {
        
        @Override public void mouseClicked(MouseEvent e) {
            if (e.getClickCount() == 1) {
                int row = valuesTable.rowAtPoint(e.getPoint(), e.getSource());
                int column = valuesTable.columnAtPoint(e.getPoint(), e.getSource());
                var expression = valuesTable.getValueAt(row, column, e.getSource()).toString();
                AugmentedProbTablePotential potential = getPotential();
                List<Variable> parameterVariables = potential.getParameterVariables();
                ArithmeticExpressionDialog expressionDialog =
                        new ArithmeticExpressionDialog(null, parameterVariables, expression);
                expressionDialog.setVisible(true);
                if (expressionDialog.getSelectedOption() == OkCancelDialog.ChosenOption.Ok) {
                    valuesTable.setValueAt(new VariableExpression(parameterVariables, expressionDialog.getExpression()), row, column, e.getSource());
                    //TODO: Continue here changing String expressions to VariableExpression expressions.
                    //valuesTable.setValueAt(new VariableExpression(parameterVariables, expressionDialog.getExpression()), row, column);
                }
            }
            if (e.getClickCount() == 2) {
                //TODO; now it does nothing
            }
        }
    }
    
}




