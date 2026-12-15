package org.openmarkov.gui.component;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.gui.configuration.GUIColors;
import org.openmarkov.java.swing.ComponentUtilities;

import javax.swing.DropMode;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.event.TableModelEvent;
import javax.swing.event.TableModelListener;
import javax.swing.table.TableColumn;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.Point;
import java.util.Objects;
import java.util.Optional;
import java.util.Vector;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Scroll pane that shows a table model in two tables side by side: the first columns stay in place while the others
 * scroll horizontally. Each table has a model of its own, made by splitting the main model, and a change in any of the
 * three models is copied to the others; both tables share the selection and the row height.
 * <p>
 * Methods that take a {@code source} read the row and the column as indexes of the table, or of the model of the
 * table, that {@code source} is; for any other source, as indexes of the main model.
 * <p>
 * The first diagram shows the classes: {@link org.openmarkov.gui.dialog.common.KeyTable} keeps its first column in
 * place, and {@link ValuesTable} and its subclasses edit the values of a potential. The second shows the two tables
 * and the three models of a {@link ValuesTable}.
 * <p>
 * <img src="doc-files/sticky-columns-classes.png" alt="Class diagram of the tables with fixed columns"
 *      style="max-width:100%">
 * <p>
 * <img src="doc-files/sticky-columns-objects.png"
 *      alt="Object diagram of the two tables and the three models of a values table" style="max-width:100%">
 */
public class StickyColumnsTablePane extends JScrollPane {
    
    private final OMJTable stickyTable;
    private final OMJTable scrollableTable;
    private OMTableModel stickyTableModel;
    private OMTableModel scrollableTableModel;
    private OMTableModel model;
    private final int frozenColumns;
    private boolean tableModelListenersAreEnabled;
    private final TableModelListener onModelChange;
    
    private @Nullable RowMoveTransferHandler rowMoveTransferHandler;
    
    enum Source {
        MAIN, STICKY, SCROLLABLE
    }
    
    /**
     * @param baseModel     the main model
     * @param frozenColumns how many of its first columns stay in place
     */
    public StickyColumnsTablePane(OMTableModel baseModel, int frozenColumns) {
        this.frozenColumns = frozenColumns;
        this.onModelChange = this::onModelChange;
        this.stickyTable = new OMJTable(OMTableModel.emptyModel()) {
            @Override public void setValueAt(Object newValue, int row, int col) {
                StickyColumnsTablePane.this.setValueAt(newValue, row, col, StickyColumnsTablePane.this.model);
            }
            
            @Override public Dimension getPreferredScrollableViewportSize() {
                return this.getPreferredSize();
            }
        };
        this.scrollableTable = new OMJTable(OMTableModel.emptyModel()) {
            @Override public void setValueAt(Object newValue, int row, int col) {
                StickyColumnsTablePane.this.setValueAt(newValue, row, col + frozenColumns, StickyColumnsTablePane.this.model);
            }
        };
        this.setModel(baseModel);
        this.stickyTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        this.scrollableTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        
        this.stickyTable.setSelectionModel(this.scrollableTable.getSelectionModel());
        this.stickyTable.setRowHeight(this.scrollableTable.getRowHeight());
        
        this.setViewportView(this.scrollableTable);
        this.setRowHeaderView(this.stickyTable);
        this.setCorner(JScrollPane.UPPER_LEFT_CORNER, this.stickyTable.getTableHeader());
        
        this.scrollableTable.addPropertyChangeListener("rowHeight", _ -> {
            if (this.stickyTable.getRowHeight() != this.scrollableTable.getRowHeight()) {
                this.stickyTable.setRowHeight(this.scrollableTable.getRowHeight());
            }
        });
        
        this.stickyTable.addPropertyChangeListener("rowHeight", _ -> {
            if (this.scrollableTable.getRowHeight() != this.stickyTable.getRowHeight()) {
                this.scrollableTable.setRowHeight(this.stickyTable.getRowHeight());
            }
        });
        onTables(omjTable -> omjTable.setBackground(GUIColors.Tables.KeyTable.BACKGROUND_COLOR.getColor()));
    }
    
    /**
     * Lets the user select several rows and move them by dragging, and returns the handler that moves them, to which
     * listeners of the moves can be added. Without a display, dragging is not enabled.
     */
    public RowMoveTransferHandler makeRowsMovable() {
        ListSelectionModel sharedSelectionModel = this.scrollableTable.getSelectionModel();
        this.stickyTable.setSelectionModel(sharedSelectionModel);
        
        sharedSelectionModel.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        
        // Enabling mouse drag demands a display by contract (setDragEnabled throws without one),
        // and without a display there is no mouse: in a headless environment ---the tests of the
        // continuous integration--- the rows are simply not draggable.
        if (!GraphicsEnvironment.isHeadless()) {
            this.stickyTable.setDragEnabled(true);
            this.scrollableTable.setDragEnabled(true);

            this.stickyTable.setDropMode(DropMode.INSERT_ROWS);
            this.scrollableTable.setDropMode(DropMode.INSERT_ROWS);
        }

        this.rowMoveTransferHandler = new RowMoveTransferHandler(
                this::getModel, this::getSelectedRows, this::setRowSelectionInterval);
        this.stickyTable.setTransferHandler(this.rowMoveTransferHandler);
        this.scrollableTable.setTransferHandler(this.rowMoveTransferHandler);
        return this.rowMoveTransferHandler;
    }
    
    /**
     * Returns the handler made by {@link #makeRowsMovable()}, or null if the rows cannot be moved.
     */
    public @Nullable RowMoveTransferHandler getRowMoveTransferHandler() {
        return this.rowMoveTransferHandler;
    }
    
    /**
     * Takes the table of the fixed columns out of the view, so that those columns are not shown.
     */
    public void removeStickyTableFromView() {
        this.setRowHeaderView(null);
        this.setCorner(JScrollPane.UPPER_LEFT_CORNER, null);
    }
    
    /**
     * Copies the content of {@code baseModel} into the main model, as {@link OMTableModel#copyFromModel(OMTableModel)}
     * does, or makes {@code baseModel} the main model if there is none yet.
     */
    public void setModelData(OMTableModel baseModel) {
        if (this.model == null) {
            this.setModel(baseModel);
            return;
        }
        this.model.copyFromModel(baseModel);
    }
    
    /**
     * Makes {@code baseModel} the main model and splits it into the models of the two tables.
     */
    public void setModel(OMTableModel baseModel) {
        if (this.model != null) {
            this.model.removeTableModelListener(this.onModelChange);
        }
        if (this.stickyTableModel != null) {
            this.stickyTableModel.removeTableModelListener(this.onModelChange);
        }
        if (this.scrollableTableModel != null) {
            this.scrollableTableModel.removeTableModelListener(this.onModelChange);
        }
        
        this.tableModelListenersAreEnabled = true;
        var split = baseModel.split(this.frozenColumns);
        this.stickyTableModel = split.v0();
        this.scrollableTableModel = split.v1();
        this.stickyTable.setModel(this.stickyTableModel);
        this.scrollableTable.setModel(this.scrollableTableModel);
        this.model = baseModel;
        
        this.model.addTableModelListener(this.onModelChange);
        this.stickyTableModel.addTableModelListener(this.onModelChange);
        this.scrollableTableModel.addTableModelListener(this.onModelChange);
    }
    
    
    private void onModelChange(TableModelEvent tableModelEvent) {
        if (!this.tableModelListenersAreEnabled) {
            return;
        }
        int firstRow = tableModelEvent.getFirstRow();
        int lastRow = tableModelEvent.getLastRow();
        var source = (OMTableModel) tableModelEvent.getSource();
        var sourceKind = Optional.ofNullable(this.getSourceKind(source)).orElse(Source.MAIN);
        this.tableModelListenersAreEnabled = false;
        if (firstRow == TableModelEvent.HEADER_ROW) {
            switch (sourceKind) {
                case MAIN -> {
                    while (this.stickyTableModel.getRowCount() > 0) {
                        this.stickyTableModel.removeRow(0);
                    }
                    while (this.scrollableTableModel.getRowCount() > 0) {
                        this.scrollableTableModel.removeRow(0);
                    }
                    for (var vector : this.model.getDataVector()) {
                        this.stickyTableModel.setColumnIdentifiers(new Vector<>(this.model.getColumnIdentifiers()
                                                                                          .subList(0, frozenColumns)));
                        this.stickyTableModel.addRow(new Vector<>(vector.subList(0, this.frozenColumns)));
                        this.scrollableTableModel.setColumnIdentifiers(new Vector<>(this.model.getColumnIdentifiers()
                                                                                              .subList(this.frozenColumns, this.getColumnCount())));
                        this.scrollableTableModel.addRow(new Vector<>(vector.subList(this.frozenColumns, this.getColumnCount())));
                    }
                }
                case STICKY -> {
                    throw new UnsupportedOperationException();
                }
                case SCROLLABLE -> {
                    throw new UnsupportedOperationException();
                }
            }
            
            this.tableModelListenersAreEnabled = true;
            return;
        }
        try {
            switch (tableModelEvent.getType()) {
                case TableModelEvent.INSERT -> IntStream.rangeClosed(firstRow, lastRow)
                                                        .boxed()
                                                        .toList()
                                                        .reversed()
                                                        .stream()
                                                        .forEach(rowIndex -> {
                                                            switch (sourceKind) {
                                                                case MAIN -> {
                                                                    var rowContents = source.getDataVector()
                                                                                            .get(rowIndex);
                                                                    this.stickyTableModel.insertRow(firstRow, new Vector<>(rowContents.subList(0, this.frozenColumns)));
                                                                    this.scrollableTableModel.insertRow(firstRow, new Vector<>(rowContents.subList(this.frozenColumns, this.model.getColumnCount())));
                                                                }
                                                                case STICKY -> {
                                                                    var rowContents = source.getDataVector()
                                                                                            .get(rowIndex);
                                                                    for (int i = 0; i < this.model.getColumnCount() - this.stickyTableModel.getColumnCount(); i++) {
                                                                        rowContents.addLast(null);
                                                                    }
                                                                    this.model.insertRow(firstRow, rowContents);
                                                                    this.scrollableTableModel.insertRow(firstRow, new Vector<>(rowContents.subList(this.frozenColumns, this.model.getColumnCount())));
                                                                }
                                                                case SCROLLABLE -> {
                                                                    var rowContents = source.getDataVector()
                                                                                            .get(rowIndex);
                                                                    for (int i = 0; i < this.model.getColumnCount() - this.scrollableTableModel.getColumnCount(); i++) {
                                                                        rowContents.addFirst(null);
                                                                    }
                                                                    this.model.insertRow(firstRow, rowContents);
                                                                    this.stickyTableModel.insertRow(firstRow, new Vector<>(rowContents.subList(0, this.frozenColumns)));
                                                                }
                                                            }
                                                        });
                case TableModelEvent.DELETE -> Stream.of(this.model, this.stickyTableModel, this.scrollableTableModel)
                                                     .filter(targetModel -> targetModel != source)
                                                     .forEach(targetModel -> IntStream.rangeClosed(firstRow, lastRow)
                                                                                      .map(row -> firstRow + lastRow - row)
                                                                                      .forEach(targetModel::removeRow));
                case TableModelEvent.UPDATE -> {
                    int column = tableModelEvent.getColumn();
                    int firstRowAppliedToUpdate = firstRow;
                    int lastRowAppliedToUpdate = lastRow;
                    
                    if (firstRowAppliedToUpdate == -1 && lastRowAppliedToUpdate == -1) {
                        firstRowAppliedToUpdate = 0;
                        lastRowAppliedToUpdate = 0;
                    }
                    IntStream.rangeClosed(firstRowAppliedToUpdate, lastRowAppliedToUpdate).forEach(updatedRow -> {
                        if (column == TableModelEvent.ALL_COLUMNS) {
                            IntStream.range(0, source.getColumnCount()).forEach(individualColumn -> {
                                this.updateCell(updatedRow, individualColumn, sourceKind);
                            });
                        } else {
                            this.updateCell(updatedRow, column, sourceKind);
                        }
                    });
                }
            }
        } finally {
            this.tableModelListenersAreEnabled = true;
        }
    }
    
    public OMTableModel getModel() {
        return this.model;
    }
    
    private void updateCell(int row, int column, Source sourceKind) {
        Object value = (switch (sourceKind) {
            case MAIN -> this.model;
            case STICKY -> this.stickyTableModel;
            case SCROLLABLE -> this.scrollableTableModel;
        }).getValueAt(row, column);
        switch (sourceKind) {
            case MAIN -> {
                if (column < this.frozenColumns) {
                    this.stickyTableModel.setValueAt(value, row, column);
                } else {
                    this.scrollableTableModel.setValueAt(value, row, column - this.frozenColumns);
                }
            }
            case STICKY -> this.model.setValueAt(value, row, column);
            case SCROLLABLE -> this.model.setValueAt(value, row, column + this.frozenColumns);
        }
        
    }
    
    private @Nullable Source getSourceKind(@Nullable Object source) {
        if (source == this.model) {
            return Source.MAIN;
        }
        if (source == this.scrollableTableModel || source == this.scrollableTable) {
            return Source.SCROLLABLE;
        }
        if (source == this.stickyTableModel || source == this.stickyTable) {
            return Source.STICKY;
        }
        return Source.MAIN;
    }
    
    private @NotNull Source getSourceKindOf(@Nullable Object source) {
        Source sourceKind = this.getSourceKind(source);
        if (sourceKind != null) {
            return sourceKind;
        }
        if (source instanceof Component component) {
            sourceKind = ComponentUtilities.parentsWithSelf(component)
                                           .stream()
                                           .map(this::getSourceKind)
                                           .filter(Objects::nonNull)
                                           .findFirst()
                                           .orElse(null);
        }
        if (sourceKind != null) {
            return sourceKind;
        }
        return Source.MAIN;
    }
    
    
    /**
     * Runs the action on the two tables, the one of the fixed columns first.
     */
    public void onTables(Consumer<? super OMJTable> consumer) {
        consumer.accept(this.stickyTable);
        consumer.accept(this.scrollableTable);
    }
    
    public void onScrollableTable(Consumer<? super OMJTable> consumer) {
        consumer.accept(this.scrollableTable);
    }
    
    public void onStickyTable(Consumer<? super OMJTable> consumer) {
        consumer.accept(this.stickyTable);
    }
    
    public void onStickyModel(Consumer<? super OMTableModel> consumer) {
        consumer.accept(this.stickyTableModel);
    }
    
    public void onScrollableModel(Consumer<? super OMTableModel> consumer) {
        consumer.accept(this.scrollableTableModel);
    }
    
    public void onMainModel(Consumer<? super OMTableModel> consumer) {
        consumer.accept(this.model);
    }
    
    /**
     * Runs the action on the models of the two tables and then on the main model.
     */
    public void onModels(Consumer<? super OMTableModel> consumer) {
        consumer.accept(this.stickyTableModel);
        consumer.accept(this.scrollableTableModel);
        consumer.accept(this.model);
    }
    
    public int getSelectedRow() {
        if (this.stickyTable.getSelectedRow() != -1) {
            return this.stickyTable.getSelectedRow();
        }
        return this.scrollableTable.getSelectedRow();
    }
    
    public int getSelectedRowCount() {
        if (this.stickyTable.getSelectedRowCount() != 0) {
            return this.stickyTable.getSelectedRowCount();
        }
        return this.scrollableTable.getSelectedRowCount();
    }
    
    public int[] getSelectedRows() {
        if (this.stickyTable.getSelectedRowCount() != 0) {
            return this.stickyTable.getSelectedRows();
        }
        return this.scrollableTable.getSelectedRows();
    }
    
    public void setRowSelectionInterval(int index0, int index1) {
        this.stickyTable.setRowSelectionInterval(index0, index1);
        this.scrollableTable.setRowSelectionInterval(index0, index1);
    }
    
    /**
     * Returns the selected column, or -1 if there is none. For a source that is neither table nor its model, the
     * column is an index of the main model.
     */
    public int getSelectedColumn(Object source) {
        return switch (this.getSourceKindOf(source)) {
            case MAIN -> {
                if (this.stickyTable.getSelectedColumn() != -1) {
                    yield this.stickyTable.getSelectedColumn();
                }
                if (this.scrollableTable.getSelectedColumn() != -1) {
                    yield this.scrollableTable.getSelectedColumn() + this.frozenColumns;
                }
                yield -1;
            }
            case STICKY -> this.stickyTable.getSelectedColumn();
            case SCROLLABLE -> this.scrollableTable.getSelectedColumn();
        };
    }
    
    public int getColumnCount() {
        return this.model.getColumnCount();
    }
    
    /**
     * Returns the row at the point of the table {@code source}; -1 if {@code source} is neither table nor its model.
     */
    public int rowAtPoint(Point point, Object source) {
        return switch (this.getSourceKindOf(source)) {
            case MAIN -> -1;
            case STICKY -> this.stickyTable.rowAtPoint(point);
            case SCROLLABLE -> this.scrollableTable.rowAtPoint(point);
        };
    }
    
    /**
     * Returns the column at the point of the table {@code source}, as an index of the main model; -1 if
     * {@code source} is neither table nor its model.
     */
    public int columnAtPoint(Point point, Object source) {
        return switch (this.getSourceKindOf(source)) {
            case MAIN -> -1;
            case STICKY -> this.stickyTable.columnAtPoint(point);
            case SCROLLABLE -> this.scrollableTable.columnAtPoint(point) + this.frozenColumns;
        };
    }
    
    public Object getValueAt(int row, int column, @Nullable Object source) {
        return switch (this.getSourceKindOf(source)) {
            case MAIN -> {
                if (column < this.frozenColumns) {
                    yield this.stickyTableModel.getValueAt(row, column);
                }
                yield this.scrollableTableModel.getValueAt(row, column - this.frozenColumns);
            }
            case STICKY -> this.stickyTableModel.getValueAt(row, column);
            case SCROLLABLE -> this.scrollableTableModel.getValueAt(row, column);
        };
    }
    
    public void setValueAt(Object newValue, int row, int column, Object source) {
        switch (this.getSourceKindOf(source)) {
            case MAIN -> {
                if (column < this.frozenColumns) {
                    this.stickyTableModel.setValueAt(newValue, row, column);
                }
                this.scrollableTableModel.setValueAt(newValue, row, column - this.frozenColumns);
            }
            case STICKY -> this.stickyTableModel.setValueAt(newValue, row, column);
            case SCROLLABLE -> this.scrollableTableModel.setValueAt(newValue, row, column);
        }
    }
    
    public boolean editCellAt(int row, int column, Object source) {
        return switch (this.getSourceKindOf(source)) {
            case MAIN -> {
                if (column < this.frozenColumns) {
                    yield this.stickyTable.editCellAt(row, column);
                }
                yield this.scrollableTable.editCellAt(row, column - this.frozenColumns);
            }
            case STICKY -> this.stickyTable.editCellAt(row, column);
            case SCROLLABLE -> this.scrollableTable.editCellAt(row, column);
        };
    }
    
    /**
     * Returns the component that is editing a cell of the table {@code source} or, for any other source, of either
     * table; null if there is none.
     */
    public Component getEditorComponent(Object source) {
        return switch (this.getSourceKindOf(source)) {
            case MAIN -> {
                if (this.scrollableTable.getEditorComponent() != null) {
                    yield this.scrollableTable.getEditorComponent();
                }
                yield this.stickyTable.getEditorComponent();
            }
            case STICKY -> this.stickyTable.getEditorComponent();
            case SCROLLABLE -> this.scrollableTable.getEditorComponent();
        };
    }
    
    /**
     * Returns the column of the main model with index {@code i}, from the table that shows it.
     */
    public TableColumn getColumn(int i) {
        if (i < this.frozenColumns) {
            return this.stickyTable.getColumnModel().getColumn(i);
        }
        return this.scrollableTable.getColumnModel().getColumn(i - this.frozenColumns);
    }
    
    public boolean isCellEditable(int row, int column, Object source) {
        return switch (this.getSourceKindOf(source)) {
            case MAIN -> {
                if (column < this.frozenColumns) {
                    yield this.stickyTable.isCellEditable(row, column);
                }
                yield this.scrollableTable.isCellEditable(row, column - this.frozenColumns);
            }
            case STICKY -> this.stickyTable.isCellEditable(row, column);
            case SCROLLABLE -> this.scrollableTable.isCellEditable(row, column);
        };
    }
    
    public TableColumn getHeaderColumn(int i) {
        if (i < this.frozenColumns) {
            return this.stickyTable.getTableHeader().getColumnModel().getColumn(i);
        }
        return this.scrollableTable.getTableHeader().getColumnModel().getColumn(i - this.frozenColumns);
        
    }
    
    
    /**
     * Converts a column index of one of the two tables into an index of the main model; -1 for any other table.
     */
    public int resolveMainColumnIndex(JTable table, int column) {
        if (this.stickyTable == table) {
            return column;
        }
        if (this.scrollableTable == table) {
            return column + this.frozenColumns;
        }
        return -1;
    }
    
    /**
     * Adds a condition, on the row and on the column of the main model, that a cell must meet to get an editor.
     */
    public void canGenerateEditorWhen(BiPredicate<Integer, Integer> canGenerateEditor) {
        this.stickyTable.canGenerateEditorWhen(canGenerateEditor);
        this.scrollableTable.canGenerateEditorWhen((row, column) -> canGenerateEditor.test(row, column + this.frozenColumns));
    }
    
}