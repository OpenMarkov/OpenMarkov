package org.openmarkov.gui.component;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.gui.configuration.GUIColors;

import javax.swing.JComponent;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.border.Border;
import javax.swing.border.LineBorder;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.TableCellEditor;
import javax.swing.text.JTextComponent;
import java.awt.Component;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EventObject;
import java.util.List;
import java.util.function.BiPredicate;

/**
 * Table over an {@link OMTableModel} to which other objects can add conditions for a cell to get an editor, and actions
 * run when an editor is prepared or a cell starts being edited. When an editor loses the focus to a component outside
 * the table, the editing stops and the new value is kept. A cell whose new value is refused with an exception stays
 * open, with a red border.
 */
public class OMJTable extends JTable {
    
    /**
     * Outer object that listens to the changes of the table selection.
     */
    private ListSelectionListener listener = null;
    
    private List<BiPredicate<Integer, Integer>> canGenerateEditor = new ArrayList<>();
    
    private final ArrayList<OnPrepareEditor> onPrepareEditor;
    private final ArrayList<OnEditCell> onEditCell;
    
    private @Nullable PrepareEditor prepareEditorAs;
    
    /** What the editor had when its value was refused, or null. */
    private @Nullable Object refusedValue;
    private @Nullable Border borderBeforeTheRefusal;
    
    private final FocusListener editorFocusListener = new FocusAdapter() {
        @Override public void focusLost(FocusEvent e) {
            Component componentToFocus = e.getOppositeComponent();
            boolean isFocusingASubComponent = componentToFocus == OMJTable.this
                    || Arrays.asList(OMJTable.this.getComponents()).contains(componentToFocus);
            // A value already refused is not refused again: the message that says so also takes the focus
            if (!isFocusingASubComponent && (refusedValue == null || !refusedValue.equals(whatTheEditorHas()))) {
                OMJTable.this.stopCellEditing();
            }
        }
    };
    
    public OMJTable(OMTableModel dm) {
        this.onPrepareEditor = new ArrayList<OnPrepareEditor>();
        this.onEditCell = new ArrayList<OnEditCell>();
        super(dm);
    }
    
    @Override public final OMTableModel getModel() {
        return (OMTableModel) super.getModel();
    }
    
    /**
     * Prepares the editor with the function given to {@link #prepareEditorAs(PrepareEditor)}, or as {@link JTable}
     * does if there is none, and runs the actions added with {@link #onPrepareEditor(OnPrepareEditor)}.
     */
    @Override public final Component prepareEditor(TableCellEditor editor, int row, int column) {
        Component component = this.prepareEditorAs != null ?
                this.prepareEditorAs.prepareEditor(editor, row, column) :
                super.prepareEditor(editor, row, column);
        this.onPrepareEditor.forEach(onPrepareEditor -> onPrepareEditor.onPrepareEditor(component, row, column));
        component.removeFocusListener(this.editorFocusListener);
        component.addFocusListener(this.editorFocusListener);
        return component;
    }
    
    private Object whatTheEditorHas() {
        return this.getEditorComponent() instanceof JTextComponent text ?
                text.getText() : this.getCellEditor().getCellEditorValue();
    }
    
    /**
     * Stores the new value and closes the editor, which stays open with a red border when {@code setValueAt} throws an
     * exception.
     */
    @Override public void editingStopped(ChangeEvent e) {
        try {
            super.editingStopped(e);
        } catch (RuntimeException refusal) {
            this.refusedValue = whatTheEditorHas();
            if (this.borderBeforeTheRefusal == null && this.getEditorComponent() instanceof JComponent component) {
                this.borderBeforeTheRefusal = component.getBorder();
                component.setBorder(new LineBorder(GUIColors.General.WRONG.getColor()));
            }
            throw refusal;
        }
    }
    
    @Override public void removeEditor() {
        if (this.borderBeforeTheRefusal != null && this.getEditorComponent() instanceof JComponent component) {
            component.setBorder(this.borderBeforeTheRefusal);
        }
        this.borderBeforeTheRefusal = null;
        this.refusedValue = null;
        super.removeEditor();
    }
    
    /**
     * Returns the editor that {@link JTable} gives for the cell if the cell meets every condition added with
     * {@link #canGenerateEditorWhen(BiPredicate)}, and null otherwise.
     *
     * @param row    the row of the cell to edit, where 0 is the first row.
     * @param column the column of the cell to edit, where 0 is the first column.
     */
    @Override public final @Nullable TableCellEditor getCellEditor(int row, int column) {
        if (this.canGenerateEditor.stream().allMatch(verifier -> verifier.test(row, column))) {
            return super.getCellEditor(row, column);
        }
        return null;
    }
    
    /**
     * Adds a condition, on the row and the column, that a cell must meet to get an editor.
     */
    public final void canGenerateEditorWhen(BiPredicate<Integer, Integer> canGenerateEditor) {
        this.canGenerateEditor.add(canGenerateEditor);
    }
    
    /**
     * Stops the editing in any cell of the table, recording the new value.
     */
    public final void stopCellEditing() {
        TableCellEditor currentEditor = this.getCellEditor();
        if (currentEditor != null) {
            currentEditor.stopCellEditing();
        }
    }
    
    /**
     * Sets the value of the cell unless it equals the value the cell has.
     */
    @Override public void setValueAt(Object newValue, int row, int col) {
        Object oldValue = this.getValueAt(row, col);
        if (newValue.equals(oldValue)) {
            return;
        }
        super.setValueAt(newValue, row, col);
    }
    
    @Override public Class<?> getColumnClass(int column) {
        return this.getModel().getColumnClass(column);
    }
    
    /**
     * Sets a new list selection listener.
     *
     * @param newListener new list selection listener.
     */
    public final void setListSelectionListener(ListSelectionListener newListener) {
        this.listener = newListener;
    }
    
    /**
     * Invoked when the row selection changes; also tells the listener set with
     * {@link #setListSelectionListener(ListSelectionListener)}.
     *
     * @param e selection event information.
     */
    @Override public final void valueChanged(ListSelectionEvent e) {
        super.valueChanged(e);
        if (this.listener != null) {
            this.listener.valueChanged(e);
        }
    }
    
    
    /**
     * Starts editing the cell and then runs the actions added with {@link #onEditCell(OnEditCell)}. When all of them
     * agree and the editor is a text component, selects its whole text.
     *
     * @param row    - the row of the edited cell
     * @param column - the column of the edited cell
     * @param e      - the event that starts the editing, or null
     * @return whether the editing started and every action agreed
     */
    @Override public final boolean editCellAt(int row, int column, EventObject e) {
        boolean result = super.editCellAt(row, column, e) &&
                this.onEditCell.stream().allMatch(onEditCell -> onEditCell.editCellAt(row, column, e));
        if (!result) {
            return result;
        }
        // Returns the component that is handling the editing session.
        final Component editor = this.getEditorComponent();
        if (editor instanceof JTextComponent) {
            switch (e) {
                case null -> ((JTextComponent) editor).selectAll();
                // Typing in the cell was used to activate the editor
                case KeyEvent _ -> ((JTextComponent) editor).selectAll();
                // F2 was used to activate the editor
                case ActionEvent _ -> ((JTextComponent) editor).selectAll();
                // A mouse click was used to activate the editor.
                // Generally this is a double click and the second mouse click is
                // passed to the editor which would remove the foreground selection unless
                // we use the invokeLater()
                case MouseEvent _ -> SwingUtilities.invokeLater(() -> ((JTextComponent) editor).selectAll());
                default -> {
                }
            }
        }
        return result;
    }
    
    
    /**
     * Adds an action run on the editor component each time an editor is prepared.
     */
    public void onPrepareEditor(OnPrepareEditor onPrepareEditor) {
        this.onPrepareEditor.add(onPrepareEditor);
    }
    
    /**
     * Action run on the editor component prepared for a cell.
     */
    @FunctionalInterface
    public interface OnPrepareEditor {
        void onPrepareEditor(Component editorComponent, int row, int column);
    }
    
    /**
     * Sets the function that prepares the editors in place of {@link JTable#prepareEditor(TableCellEditor, int, int)};
     * null goes back to that of {@link JTable}.
     */
    public void prepareEditorAs(PrepareEditor prepareEditorAs) {
        this.prepareEditorAs = prepareEditorAs;
    }
    
    /**
     * Function that prepares the editor component of a cell.
     */
    @FunctionalInterface
    public interface PrepareEditor {
        Component prepareEditor(TableCellEditor editor, int row, int column);
    }
    
    /**
     * Adds an action run when a cell starts being edited.
     */
    public void onEditCell(OnEditCell onEditCell) {
        this.onEditCell.add(onEditCell);
    }
    
    /**
     * Action run when the table starts editing a cell.
     */
    @FunctionalInterface
    public interface OnEditCell {
        /**
         * Called once the table has started editing the cell.
         *
         * @param row    the row being edited
         * @param column the column being edited
         * @param e      the event that started the editing, or null
         *
         * @return false to make {@link OMJTable#editCellAt(int, int, EventObject)} return false
         */
        boolean editCellAt(int row, int column, EventObject e);
    }
}