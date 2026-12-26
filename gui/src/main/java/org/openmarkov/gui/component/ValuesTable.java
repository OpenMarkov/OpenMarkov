/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.component;

import org.jetbrains.annotations.UnknownNullability;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.PNEditListener;
import org.openmarkov.core.action.core.UncertainValuesEdit;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.ThereIsNoPotentialInNodeException;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.gui.action.TablePotentialValueEdit;
import org.openmarkov.gui.configuration.GUIColors;
import org.openmarkov.gui.dialog.common.KeyTable;
import org.openmarkov.gui.exception.MismatchedValueException;

import javax.swing.DefaultCellEditor;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.ToolTipManager;
import javax.swing.border.LineBorder;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import javax.swing.table.TableColumnModel;
import javax.swing.table.TableModel;
import javax.swing.table.TableRowSorter;
import java.awt.Color;
import java.awt.Component;
import java.io.Serial;
import java.util.Deque;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;

/**
 * Table that shows and edits the values of the potential of a node, a {@link TablePotential} or the table of an
 * {@link ExactDistrPotential}: the rows above the first editable row show the states of the parents, the first column
 * the names of the parents and the states of the node, and each other column the values for one configuration of the
 * parents. Editing a value executes a {@link TablePotentialValueEdit}, and the cells take the new values when the edit
 * tells this table. It can also hide rows to show only the independent parameters.
 *
 * @author jlgozalo
 * @author mpalacios
 * @version 3.0
 */
public class ValuesTable extends KeyTable implements PNEditListener {
    
    /**
     * first editable Column
     */
    public static final int FIRST_EDITABLE_COLUMN = 1;
    /**
     * default serial ID
     */
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * table model
     */
    private ValuesTableModel tableModel;
    /**
     * Boolean array with the rows and columns of the tableModel.
     * Each cell of the array is true if the data has been modified
     * boolean data model (to know if a value has been changed)
     */
    private boolean[][] dataModified = null;
    /**
     * Table Row Sorter/Filter
     */
    private TableRowSorter<ValuesTableModel> tableRowSorter = null;
    /**
     * type of node for this variable
     */
    protected NodeType nodeType = null;
    // default;
    /**
     * last editable row. By default, it is -1 until runtime initialisation
     */
    protected int lastEditableRow = -1;
    // Potential
    // by
    // default
    /**
     * String database
     */
    protected StringDatabase stringDatabase = StringDatabase.getUniqueInstance();
    protected Node node;
    /**
     * First potential of node
     */
    protected Potential potential = null;
    /**
     * True if the class of potential is ExactDistrPotential
     */
    private boolean isExactDistrPotential = false;
    /**
     * The table of the potential: the potential itself if it is a {@link TablePotential}, or its table if it is an
     * {@link ExactDistrPotential}.
     */
    protected TablePotential tablePotential = null;
    private ProbNet probNet;
    /**
     * Define the last column of the table that was modified
     */
    
    protected int lastCol = -1;
    /**
     * Define the priority list when potential values are edited
     */
    
    protected LinkedList<Integer> priorityList = new LinkedList<>();
    /**
     * first editable row. By default, it is zero until runtime initialisation
     */
    private int firstEditableRow = 0;
    
    
    /**
     * Creates the table and, when {@code node} is not null, makes it listen to the edits of the network of the node.
     *
     * @param node       - the node with the TablePotential or ExactDistrPotential
     * @param tableModel - the model of the TablePotential or ExactDistrPotential
     * @param modifiable - true if the table can be edited and modified
     */
    public ValuesTable(Node node, ValuesTableModel tableModel, final boolean modifiable) {
        super(tableModel, modifiable, false, true);
        this.tableModel = tableModel;
        if (node != null) {
            node.getProbNet().getPNESupport().addListener(this);
            this.node = node;
            this.probNet = node.getProbNet();
            this.potential = node.getPotential();
            //Adding the initialisation of getExactDistrPotential
            
            this.isExactDistrPotential = (node.getPotential() instanceof ExactDistrPotential);
            if (this.potential instanceof ExactDistrPotential exactDistr) {
                this.tablePotential = exactDistr.getTablePotential();
            } else if (this.potential instanceof TablePotential table) {
                this.tablePotential = table;
            }
        }
        //
        if (modifiable) {
            int numRowsModel = tableModel.getRowCount();
            int numColumsModel = tableModel.getColumnCount();
            this.dataModified = new boolean[numRowsModel][numColumsModel];
            this.initializeDataModified(false);
        }
        this.canGenerateEditorWhen((row, column)-> row >= getFirstEditableRow() && (row <= getLastEditableRow() || getLastEditableRow() == -1) && column >= FIRST_EDITABLE_COLUMN);
        
    }
    
    /**
     * Changes a value of the potential through a {@link TablePotentialValueEdit}, which, unless the potential is an
     * {@link ExactDistrPotential}, adjusts the other values of the column so that they sum to one; the cells take the
     * new values when the edit tells this table. Blank text changes nothing; what is not a finite number, or a negative
     * value when the potential is not an {@link ExactDistrPotential}, throws an {@link UnrecoverableException}.
     */
    @Override public void setValueAt(Object newValue, int row, int column, Object source) {
        Object oldValue = this.getValueAt(row, column, source);
        // The new value has to be transformed to double
        newValue = ValuesTable.resolveNewDouble(newValue, oldValue);
        if (oldValue == newValue || oldValue.equals(newValue)) {
            return;
        }
        // When is tablePotential, the value cannot be negative
        if (((Double) newValue) < 0 && !this.isExactDistrPotential) {
            throw new UnrecoverableException(new MismatchedValueException("a positive number", newValue));
        }
        //if (nodeType == NodeType.CHANCE || nodeType == NodeType.DECISION)
        if (!this.isExactDistrPotential) {
            if (this.lastCol != column) {
                this.priorityList.clear();
                this.lastCol = column;
            }
            
        }
        
        // Chance, decision and utility
        
        try {
            var realRow = switch (this) {
                case LinkRestrictionValuesTable _ -> row - 1;
                default -> row;
            };
            new TablePotentialValueEdit(this.node, (Double) newValue, realRow, column, this.priorityList,
                                        this.getTableModel().getNotEditablePositions())
                    .executeEdit();
        } catch (DoEditException e) {
            throw new UnrecoverableException(e);
        } catch (ThereIsNoPotentialInNodeException e) {
            throw new UnreachableException(e);
        }
        
        // UNCLEAR Should it be here?
        // Sets the value in case of ExactDistrPotential
        if (this.isExactDistrPotential) {
            super.setValueAt(newValue, row, column, source);
        }
    }
    
    /** Returns the finite number written, or {@code oldValue} for a blank text; for anything else it throws. */
    static Object resolveNewDouble(Object newValue, Object oldValue) {
        if (newValue instanceof String text && text.isBlank()) {
            return oldValue;
        }
        double number = switch (newValue) {
            case String text -> {
                try {
                    yield Double.parseDouble(text);
                } catch (NumberFormatException ex) {
                    yield Double.NaN;
                }
            }
            case Double value -> value;
            case Integer value -> value;
            case null, default -> Double.NaN;
        };
        if (!Double.isFinite(number)) {
            throw new UnrecoverableException(new MismatchedValueException("a number", newValue));
        }
        return number;
    }
    
    /**
     * Returns names for the columns in the style of a spreadsheet: A to Z, then AA to ZZ; the columns after ZZ get an
     * empty name.
     *
     * @param howManyColumns - number of columns of the table
     */
    public static String[] getColumnsIdsSpreadSheetStyle(int howManyColumns) {
        String[] columnsId = new String[howManyColumns];
        String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
        for (int columnPosition = 0; columnPosition < howManyColumns; columnPosition++) {
            String columnId = "";
            int firstLetterPosition = columnPosition % ALPHABET.length();
            int secondLetterPosition = columnPosition / ALPHABET.length() - 1;
            if (columnPosition >= (ALPHABET.length() * (ALPHABET.length() + 1))) {
            } else if (columnPosition >= ALPHABET.length()) {
                columnId = columnId + ALPHABET.charAt(secondLetterPosition) + ALPHABET
                        .charAt(firstLetterPosition);
            } else {
                columnId = columnId + ALPHABET.charAt(firstLetterPosition);
            }
            columnsId[columnPosition] = columnId;
        }
        return columnsId;
    }
    
    /**
     * This method returns the dataModified variable. If dataModified doesn't exist it is created
     *
     * @return dataModified
     *
     * @see #dataModified
     */
    private boolean[][] getDataModified() {
        if (this.dataModified == null) {
            int numRowsModel = this.tableModel.getRowCount();
            int numColumsModel = this.tableModel.getColumnCount();
            this.dataModified = new boolean[numRowsModel][numColumsModel];
        }
        return this.dataModified;
    }
    
    /**
     * This method initialises all the cells of dataModified to the boolean value given by isModified
     *
     * @param isModified - initial value for the cells is dataModified
     *
     * @see #dataModified
     */
    public void initializeDataModified(boolean isModified) {
        if (this.tableModel != null) {
            if (this.dataModified == null) {
                this.getDataModified();
            }
            for (int i = 0; i < this.tableModel.getRowCount(); i++) {
                for (int j = 0; j < this.tableModel.getColumnCount(); j++) {
                    this.dataModified[i][j] = isModified;
                }
            }
        }
    }
    
    /**
     * Default display configuration for this table
     */
    @Override protected void defaultConfiguration() {
        super.defaultConfiguration();
        this.setFirstColumnHidden(false); // key prefix column is shown
        this.setShowColumnHeader(false); // no column header here
        
        this.onTables(omjTable -> {
            omjTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
            omjTable.setRowSelectionAllowed(true);
            omjTable.setColumnSelectionAllowed(true);
            omjTable.setGridColor(GUIColors.Tables.ValuesTable.GRID_COLOR.getColor());
            omjTable.setDefaultRenderer(Double.class, new ValuesTableCellRenderer(this, firstEditableRow, null));
            omjTable.setDefaultRenderer(String.class, new ValuesTableCellRenderer(this, firstEditableRow, null));
            omjTable.setDefaultRenderer(Object.class, new ValuesTableCellRenderer(this, firstEditableRow, null));
            omjTable.setDefaultEditor(Double.class, textEditor());
            // next two lines is a cool trick to enhance table performance
            ToolTipManager.sharedInstance().unregisterComponent(omjTable);
            ToolTipManager.sharedInstance().unregisterComponent(omjTable.getTableHeader());
        });
        
    }
    
    /** Returns an editor that gives the text as written, so that {@link #setValueAt} says what is wrong with it. */
    private static TableCellEditor textEditor() {
        JTextField field = new JTextField();
        field.setName("Table.editor");
        field.setBorder(new LineBorder(Color.BLACK));
        return new DefaultCellEditor(field);
    }
    
    /**
     * Resets the model in use
     */
    public void resetModel() {
        this.tableModel = null;
        this.dataModified = null;
    }
    
    public ValuesTableModel getTableModel() {
        return this.tableModel;
    }
    
    /**
     * Sets the data model for this table and registers with it for listener notifications from the new data model.
     *
     * @param newDataModel the new data source for this table.
     */
    public void setModel(ValuesTableModel newDataModel) throws IllegalArgumentException {
        super.setModel(newDataModel);
        this.tableModel = newDataModel;
        this.tableRowSorter = new TableRowSorter<>(((ValuesTableModel) this.getModel()));
        // not display the last row where the cells has states and not values
        // and it is only required when displaying states values
    }
    
    private Variable getVariable() {
        return this.node.getVariable();
    }
    
    public NodeType getNodeType() {
        return this.nodeType;
    }
    
    public void setNodeType(NodeType nodeType) {
        this.nodeType = nodeType;
    }
    
    public int getLastEditableRow() {
        return this.lastEditableRow;
    }
    
    /**
     * Sets the last row whose cells get an editor; -1 means no limit.
     */
    public void setLastEditableRow(int lastEditableRow) {
        this.lastEditableRow = lastEditableRow;
    }
    
    public int getFirstEditableRow() {
        return this.firstEditableRow;
    }
    
    /**
     * Sets the first row whose cells get an editor and are painted as values.
     */
    public void setFirstEditableRow(int firstEditableRow) {
        this.firstEditableRow = firstEditableRow;
    }
    
    /**
     * Shows or hides rows with a row filter.
     * <ul>
     * <li>If true, the table is shown completely, with no row filter.</li>
     * <li>If not, the rows whose first cell contains the text of the first cell of the next-to-last row, or the name
     * of the variable, are hidden.</li>
     * </ul>
     *
     * @param showingAllParameters if true, show all; if false, show only
     *                             independent parameters
     */
    public void setShowingAllParameters(boolean showingAllParameters) {
        this.tableRowSorter = new TableRowSorter<>(((ValuesTableModel) this.getModel()));
        if (showingAllParameters) {
            this.onTables(omjTable -> omjTable.setRowSorter(null));
        } else {
            int lastRow = this.getModel().getRowCount() - 1 - 1;
            lastRow = (Math.max(lastRow, 0));
            Deque<RowFilter<Object, Object>> list = new LinkedList<>();
            list.add(RowFilter.notFilter(RowFilter.regexFilter((String) this.getModel().getValueAt(lastRow, 0), 0)));
            list.add(RowFilter.notFilter(RowFilter.regexFilter(this.getVariable().getName(), 0)));
            this.tableRowSorter.setRowFilter(RowFilter.andFilter(list));
            this.onTables(omjTable -> omjTable.setRowSorter(this.tableRowSorter));
        }
    }
    
    /**
     * Shows in the table the values that a {@link TablePotentialValueEdit} or an {@link UncertainValuesEdit} has
     * changed in its node.
     */
    @Override public void afterEditExecutes(@UnknownNullability PNEdit edit) {
        if (edit instanceof TablePotentialValueEdit tpEdit && this.isOfItsVariable(tpEdit.getNode())) {
            this.tablePotentialValueEditHappened(tpEdit);
        } else if (edit instanceof UncertainValuesEdit uvEdit && this.isOfItsVariable(uvEdit.getNode())) {
            this.uncertainValuesEditHappened(uvEdit);
        }
    }
    
    private boolean isOfItsVariable(Node edited) {
        return this.node != null && edited.getVariable() == this.node.getVariable();
    }
    
    /** Starts listening to the edits of the network again, if {@link #removeNotify()} had stopped it. */
    @Override public void addNotify() {
        super.addNotify();
        if (this.probNet != null) {
            this.probNet.getPNESupport().addListener(this);
        }
    }
    
    /** Stops listening to the edits of the network when the table leaves its window or the window is closed. */
    @Override public void removeNotify() {
        super.removeNotify();
        if (this.probNet != null) {
            this.close();
        }
    }
    
    /**
     * Updates the table if the edited column has uncertainty
     */
    private void uncertainValuesEditHappened(UncertainValuesEdit edit) {
        int row;
        int positionInValues;
        boolean isChance = edit.isChanceVariable();
        List<Variable> varsPotential = this.tablePotential.getVariables();
        int numVarsPotential = varsPotential.size();
        int numParents = numVarsPotential - (isChance ? 1 : 0);
        int col = edit.getSelectedColumn();
        TableModel superModel = super.getModel();
        double[] values = this.tablePotential.getValues();
        int basePosition = edit.getBasePosition();
        if (isChance) {
            int numStates = varsPotential.getFirst().getNumStates();
            int startRow = numParents + (numStates - 1);
            for (int i = 0; i < numStates; i++) {
                row = startRow - i;
                positionInValues = basePosition + i;
                superModel.setValueAt(values[positionInValues], row, col);
            }
        } else {
            row = numParents;
            //positionInValues = col - 1;
            positionInValues = basePosition;
            superModel.setValueAt(values[positionInValues], row, col);
        }
    }
    
    /**
     * Sets the values in the edited column
     */
    private void tablePotentialValueEditHappened(TablePotentialValueEdit edit) {
        int position;
        TablePotential editPotential = edit.getPotential();
        if (!edit.getExactDistrPotential()) {
            this.priorityList = edit.getPriorityList();
            ListIterator<Integer> listIterator = this.priorityList.listIterator();
            double[] values = editPotential.getValues();
            while (listIterator.hasNext()) {
                position = listIterator.next();
                int rowPosition = edit.getRowPosition(position);
                int columnPosition = edit.getColumnPosition();
                super.getModel().setValueAt(values[position], rowPosition, columnPosition);
            }
        } else {
            position = edit.getColumnPosition() - 1;
            super.getModel()
                 .setValueAt(editPotential.getValues()[position], edit.getRowPosition(), edit.getColumnPosition());
        }
    }
    
    /**
     * Writes in the cells of the edited column the values of the potential returned by
     * {@link TablePotentialValueEdit#getPotential()}.
     */
    @Override public void afterUndoingEdit(PNEdit edit) {
        if (edit instanceof TablePotentialValueEdit tpEdit && this.isOfItsVariable(tpEdit.getNode())) {
            TablePotential editPotential = tpEdit.getPotential();
            if (!tpEdit.getExactDistrPotential()) {
                this.priorityList = tpEdit.getPriorityList();
                for (Integer position : this.priorityList) {
                    super.getModel().setValueAt(editPotential.getValues()[position], tpEdit.getRowPosition(position),
                                                tpEdit.getColumnPosition());
                }
            } else {
                int position = tpEdit.getColumnPosition() - 1;
                super.getModel()
                     .setValueAt(editPotential.getValues()[position], tpEdit.getRowPosition(), tpEdit.getColumnPosition());
            }
        }
    }
    
    
    /**
     * Makes this table listen to the edits of the network of {@code node} instead of those of its current network.
     *
     * @param node the node whose potential is being displayed
     */
    public void setData(Node node) {
        if (this.probNet.getPNESupport() != node.getProbNet().getPNESupport()) {
            this.probNet.getPNESupport().removeListener(this);
            node.getProbNet().getPNESupport().addListener(this);
        }
        this.probNet = node.getProbNet();
    }
    
    /**
     * Stops listening to the edits of the network.
     */
    public void close() {
        this.probNet.getPNESupport().removeListener(this);
    }
    
    /**
     * Adjusts columns width to its content
     */
    public void fitColumnsWidthToContent() {
        this.onTables(omjTable -> {
            JTableHeader header = omjTable.getTableHeader();
            
            TableCellRenderer headerRenderer = null;
            
            if (header != null) {
                headerRenderer = header.getDefaultRenderer();
            }
            
            TableColumnModel columns = omjTable.getColumnModel();
            TableModel tableModel = omjTable.getModel();
            int margin = columns.getColumnMargin();
            int rowCount = tableModel.getRowCount();
            int columnCount = tableModel.getColumnCount();
            
            for (int columnIndex = 0; columnIndex < columnCount; ++columnIndex) {
                TableColumn column = columns.getColumn(columnIndex);
                column.setMinWidth(60);
                int width = -1;
                
                TableCellRenderer tableCellRenderer = column.getHeaderRenderer();
                
                if (tableCellRenderer == null) {
                    tableCellRenderer = headerRenderer;
                }
                
                if (tableCellRenderer != null) {
                    Component component = tableCellRenderer
                            .getTableCellRendererComponent(omjTable, column.getHeaderValue(), false, false, -1, columnIndex);
                    
                    width = component.getPreferredSize().width;
                }
                
                for (int rowIndex = 0; rowIndex < rowCount; ++rowIndex) {
                    TableCellRenderer cellRenderer = omjTable.getCellRenderer(rowIndex, columnIndex);
                    
                    Component c = cellRenderer
                            .getTableCellRendererComponent(omjTable, tableModel.getValueAt(rowIndex, columnIndex), false, false,
                                                           rowIndex, columnIndex);
                    
                    width = Math.max(width, c.getPreferredSize().width);
                }
                
                if (width >= 0) {
                    column.setMinWidth(width + margin);
                }
            }
        });
        
    }
    
}