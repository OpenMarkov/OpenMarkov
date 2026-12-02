package org.openmarkov.gui.commonComponents;

import javax.swing.table.DefaultTableModel;
import java.util.Collection;

/**
 * A table model that adds the rows and columns needed when a value is set in a cell beyond its size.
 */
public class AutoResizedTableModel extends DefaultTableModel {
    
    
    public AutoResizedTableModel() {
        super();
    }
    
    public AutoResizedTableModel(Collection<?> columnNames) {
        this(columnNames.toArray());
    }
    
    public AutoResizedTableModel(Object[] columnNames) {
        super(columnNames, 0);
    }
    
    /**
     * Sets the value of a cell, first adding the rows and columns needed for the cell to exist.
     */
    @Override public void setValueAt(Object aValue, int row, int column) {
        if (row + 1 > this.getRowCount()) {
            this.setRowCount(row + 1);
        }
        if (column + 1 > this.getColumnCount()) {
            this.setColumnCount(column + 1);
        }
        super.setValueAt(aValue, row, column);
    }
}
