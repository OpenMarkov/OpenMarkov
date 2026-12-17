/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.common;

import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.GLMPotential;
import org.openmarkov.gui.component.OMTableModel;
import org.openmarkov.gui.configuration.GUIColors;

import javax.swing.JTable;
import javax.swing.event.ListSelectionEvent;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * Table panel for editing covariates and their coefficients in a
 * {@link GLMPotential} regression model. Double-clicking a covariate that is not mandatory opens a dialog to edit its
 * expression, and the Delete button is disabled on a mandatory covariate.
 */
@SuppressWarnings("serial") public class GLMPanel extends KeyTablePanel {
    
    private final List<ActionListener> listeners;
    private GLMPotential potential = null;
    
    public GLMPanel() {
        // The covariates are shown (error 158)
        super(new String[]{"Covariate", "Coefficient"}, new Object[0][2], true, true, true, false);
        getValuesTable().onTables(omjTable -> omjTable.setDefaultRenderer(String.class, new CoefficientTableCellRenderer()));
        listeners = new ArrayList<>();
        valuesTable.onStickyTable(table -> {
            table.addMouseListener(new CovariatesTableMouseListener());
            table.getModel().addEditabilityChecker((_, _) -> OMTableModel.Editability.NON_EDITABLE);
        });
        initialize();
    }
    
    /**
     * Invoked when the button 'add' is pressed: asks for the expression of a new covariate and inserts it, with
     * coefficient 0, below the selected row (at the top if no row is selected). The listeners are told even if the
     * user cancels.
     */
    @Override protected void actionPerformedAddValue(ActionEvent e) {
        ArithmeticExpressionDialog expressionDialog = new ArithmeticExpressionDialog(null, potential.getVariables(), null);
        expressionDialog.setVisible(true);
        if (expressionDialog.getSelectedOption() == OkCancelDialog.ChosenOption.Ok) {
            int selectedRow = valuesTable.getSelectedRow();
            int rowCount = valuesTable.getRowCount();
            tableModel.addRow(new Object[]{new VariableExpression(potential.getVariables(), expressionDialog.getExpression()), 0.0});
            tableModel.moveRow(rowCount, rowCount, selectedRow + 1);
            valuesTable.setRowSelectionInterval(selectedRow + 1, selectedRow + 1);
        }
        notifyActionListeners(new ActionEvent(this, 1, "Add"));
    }
    
    /**
     * Invoked when the button 'remove' is pressed.
     */
    @Override
    protected void actionPerformedRemoveValue(ActionEvent e) throws DoEditException {
        super.actionPerformedRemoveValue(e);
        notifyActionListeners(new ActionEvent(this, 2, "Remove"));
    }
    
    /**
     * Invoked when the button 'up' is pressed.
     */
    @Override protected void actionPerformedUpValue(ActionEvent e) throws DoEditException {
        super.actionPerformedUpValue(e);
        notifyActionListeners(new ActionEvent(this, 3, "Up"));
    }
    
    /**
     * Invoked when the button 'down' is pressed.
     */
    @Override protected void actionPerformedDownValue(ActionEvent e) throws DoEditException {
        super.actionPerformedDownValue(e);
        notifyActionListeners(new ActionEvent(this, 4, "Down"));
    }
    
    /**
     * Adds a listener that is told, with the commands {@code Add}, {@code Remove}, {@code Up} and {@code Down}, when
     * the user presses the buttons of the panel.
     */
    public void addActionListener(ActionListener listener) {
        listeners.add(listener);
    }
    
    public boolean removeActionListener(ActionListener listener) {
        return listeners.remove(listener);
    }
    
    private void notifyActionListeners(ActionEvent event) {
        for (ActionListener listener : listeners) {
            listener.actionPerformed(event);
        }
    }
    
    /**
     * Shows the covariates of {@code potential} with their coefficients; a covariate without a coefficient gets 0.
     */
    public void setData(GLMPotential potential) {
        this.potential = potential;
        double[] coefficients = potential.getCoefficients();
        VariableExpression[] covariates = potential.getCovariates();
        Object[][] data = new Object[covariates.length][2];
        for (int i = 0; i < covariates.length; ++i) {
            data[i][0] = covariates[i];
            data[i][1] = (i < coefficients.length) ? coefficients[i] : 0.0;
        }
        setData(data);
        valuesTable.onStickyTable(table -> table.getColumnModel().getColumn(0).setPreferredWidth(270));
    }
    
    public double[] getCoefficients() {
        int rowCount = tableModel.getRowCount();
        double[] coefficients = new double[rowCount];
        for (int i = 0; i < rowCount; ++i) {
            coefficients[i] = Double.parseDouble(tableModel.getValueAt(i, 1).toString());
        }
        return coefficients;
    }
    
    public VariableExpression[] getCovariates() {
        int rowCount = tableModel.getRowCount();
        VariableExpression[] covariates = new VariableExpression[rowCount];
        for (int i = 0; i < rowCount; ++i) {
            Object valueAt = tableModel.getValueAt(i, 0);
            covariates[i] = (VariableExpression) valueAt;
        }
        return covariates;
    }
    
    @Override public void valueChanged(ListSelectionEvent e) {
        super.valueChanged(e);
        int row = valuesTable.getSelectedRow();
        if (row >= 0 && row < tableModel.getRowCount()) {
            VariableExpression covariate = (VariableExpression) tableModel.getValueAt(row, 0);
            boolean isMandatory = false;
            VariableExpression[] mandatoryCovariates = potential.getMandatoryCovariatesOfThisPotential();
            for (VariableExpression mandatoryCovariate : mandatoryCovariates) {
                isMandatory |= mandatoryCovariate.asStringExpression().equals(covariate.asStringExpression());
            }
            // Only removing depends on the row (error 157)
            setEnabledRemoveValue(!isMandatory);
        }
    }
    
    private static class CoefficientTableCellRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                                 boolean hasFocus, int row, int column) {
            Color backgroundColor = GUIColors.Network.BACKGROUND.getColor();
            if (column == 0) {
                backgroundColor = GUIColors.Network.DecisionNode.BACKGROUND.getColor();
            }
            setBackground(backgroundColor);
            
            return super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
        }
    }
    
    private class CovariatesTableMouseListener extends MouseAdapter {
        @Override public void mouseClicked(MouseEvent e) {
            if (e.getClickCount() == 2 && valuesTable.getSelectedColumn(e.getSource()) == 0) {
                int selectedRow = valuesTable.getSelectedRow();
                VariableExpression covariate = (VariableExpression) tableModel.getValueAt(selectedRow, 0);
                boolean isMandatory = false;
                VariableExpression[] mandatoryCovariates = potential.getMandatoryCovariatesOfThisPotential();
                for (VariableExpression mandatoryCovariate : mandatoryCovariates) {
                    isMandatory |= mandatoryCovariate.asStringExpression().equals(covariate.asStringExpression());
                }
                if (!isMandatory) {
                    List<Variable> variables = potential.getVariables();
                    variables.remove(potential.getConditionedVariable());
                    ArithmeticExpressionDialog expressionDialog = new ArithmeticExpressionDialog(null, variables, covariate.asStringExpression());
                    expressionDialog.setVisible(true);
                    if (expressionDialog.getSelectedOption() == OkCancelDialog.ChosenOption.Ok) {
                        tableModel.setValueAt(new VariableExpression(variables, expressionDialog.getExpression()), selectedRow, 0);
                    }
                }
            }
        }
    }
}
