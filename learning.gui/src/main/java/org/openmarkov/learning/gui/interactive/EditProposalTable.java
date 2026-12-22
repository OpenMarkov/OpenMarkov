/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.gui.interactive;

import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.gui.configuration.GUIColors;
import org.openmarkov.learning.algorithm.hillclimbing.HillClimbingAlgorithm;
import org.openmarkov.learning.core.LearningManager;
import org.openmarkov.learning.core.util.LearningEditMotivation;
import org.openmarkov.learning.core.util.LearningEditProposal;

import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableColumnModel;
import java.awt.Color;
import java.awt.Component;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Table that lists edits proposed by a learning algorithm, with the description and the motivation (for
 * example, the score) of each, sorted at first by motivation, highest first. Each click on a column header
 * sorts by that column, switching between ascending and descending order; double-clicking a row notifies the
 * {@link EditSelectionListener}s.
 *
 * @author Inigo
 */
@SuppressWarnings("serial")
public class EditProposalTable extends JTable {
    
    public static final boolean ASCENDING = false;
    public static final boolean DESCENDING = true;
    
    private boolean sortStatus = DESCENDING;
    private int sortColumn = 1;
    private List<EditionsTableRow> rows;
    private final List<EditSelectionListener> listeners;
    private final EditionsTableModel tableModel;
    
    /**
     * Creates an empty table with a column for the description of each edit and another for its motivation.
     */
    public EditProposalTable(LearningManager learningManager) {
        super();
        listeners = new ArrayList<EditSelectionListener>();
        
        tableModel = new EditionsTableModel(
                new String[]{StringDatabase.getUniqueInstance().getString("Learning.Interactive.EditDescription"),
                        learningManager != null && learningManager.getLearningAlgorithm()
                                                                  .getClass() == HillClimbingAlgorithm.class ? "Score increase" :
                                
                                StringDatabase.getUniqueInstance().getString("Learning.Interactive.Motivation"),
                    
                });
        
        this.getSelectionModel().setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        //this.getTableHeader().addMouseListener(new TableHeaderMouseListener());
        MouseListener rowListener = new DoubleClickMouseListener();
        this.addMouseListener(rowListener);
        this.setModel(tableModel);
        this.setDefaultRenderer(Object.class, new EditionsTableRenderer());
        this.getColumnModel().getColumn(0).setMinWidth(300);
        this.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Component rendererComponent = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                if (rendererComponent instanceof JLabel label) {
                    label.setHorizontalAlignment(SwingConstants.LEFT);
                    label.setOpaque(true);
                    label.setForeground(GUIColors.Learning.EditTable.HEADER_FOREGROUND.get());
                    label.setBackground(GUIColors.Learning.EditTable.HEADER_BACKGROUND.get());
                }
                return rendererComponent;
            }
            
            @Override
            public void setBackground(Color bg) {
                super.setBackground(GUIColors.Learning.EditTable.HEADER_BACKGROUND.get());
            }
            
            @Override
            public void setForeground(Color fg) {
                super.setForeground(GUIColors.Learning.EditTable.HEADER_FOREGROUND.get());
            }
        });

        setAutoResizeMode(AUTO_RESIZE_LAST_COLUMN);
    }
    
    /**
     * Shows {@code edits} in place of the rows shown before, sorted by the current column and order,
     * and selects the first row.
     */
    public void fill(List<LearningEditProposal> edits) {
        rows = new ArrayList<EditionsTableRow>();
        
        for (LearningEditProposal edit : edits) {
            rows.add(new EditionsTableRow(edit));
        }
        
        populateTable(rows);
        sortTable(sortStatus);
    }
    
    public void addEditSelectionListener(EditSelectionListener listener) {
        listeners.add(listener);
    }
    
    /**
     * Sends the edit of the selected row ({@code null} if no row is selected) to every listener.
     *
     * @throws Exception whatever a listener throws
     */
    public void notifyListeners() throws Exception {
        EditionEvent action = new EditionEvent(this, getSelectedEdit());
        for (EditSelectionListener listener : listeners) {
            listener.editionPerformed(action);
        }
    }
    
    /** Returns the edit of the selected row, or {@code null} if no row is selected. */
    public PNEdit getSelectedEdit() {
        
        return (getSelectedRow() >= 0) ? rows.get(getSelectedRow()).edit : null;
    }
    
    /**
     * Returns a new proposal with the edit and the motivation of the selected row, or {@code null} if no row
     * is selected.
     */
    public LearningEditProposal getSelectedEditProposal() {
        return (getSelectedRow() >= 0) ?
                new LearningEditProposal(rows.get(getSelectedRow()).edit, rows.get(getSelectedRow()).motivation) :
                null;
    }
    
    public void removeSelectedRow() {
        this.tableModel.removeRow(getSelectedRow());
    }
    
    private void populateTable(List<EditionsTableRow> rows) {
        tableModel.setRowCount(0);
        
        for (EditionsTableRow row : rows)
            tableModel.addRow(row.toArray());
        
        if (!rows.isEmpty()) {
            getSelectionModel().setSelectionInterval(0, 0);
        }
    }
    
    @SuppressWarnings("unchecked") private void sortTable(boolean sortMode) {
        
        Collections.sort(rows);
        populateTable(rows);
    }
    
    /** Listener told when the user double-clicks a row of the table. */
    public interface EditSelectionListener {
        void editionPerformed(EditionEvent edition) throws Exception;
    }
    
    private class EditionsTableRenderer extends DefaultTableCellRenderer {
        
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus,
                                                       int row, int col) {
            Component comp = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col);
            
            if (!rows.get(row).isAllowed) {
                comp.setForeground(GUIColors.General.WRONG.getColor());
                comp.setBackground(null);
            } else if (isSelected) {
                comp.setForeground(GUIColors.Learning.EditTable.SELECTED_FOREGROUND.getColor());
                comp.setBackground(GUIColors.Learning.EditTable.SELECTED_BACKGROUND.getColor());
            } else {
                comp.setForeground(null);
                comp.setBackground(null);
            }
            
            if (value != null) {
                setToolTipText(value.toString());
            }
            return (comp);
        }
    }
    
    @SuppressWarnings("rawtypes") private class EditionsTableRow implements Comparable {
        
        private final PNEdit edit;
        private final String description;
        private final boolean isAllowed;
        private final LearningEditMotivation motivation;
        
        public EditionsTableRow(LearningEditProposal editAndScore) {
            this.edit = editAndScore.getEdit();
            this.description = this.edit.toString();
            this.isAllowed = LearningEditProposal.isAllowed();
            this.motivation = editAndScore.getMotivation();
        }
        
        public Object[] toArray() {
            return new Object[]{this.description, this.motivation};
        }
        
        @SuppressWarnings("unused") public PNEdit getEdit() {
            return this.edit;
        }
        
        @Override public int compareTo(Object o) {
            
            EditionsTableRow row = (EditionsTableRow) o;
            
            int comparison = 0;
            // Define null less than everything, except null.
            if (o == null) {
                comparison = -1;
            } else {
                comparison = switch (sortColumn) {
                    case 0 -> description.compareTo(row.description);
                    case 1 -> (motivation != null) ? motivation.compareTo(row.motivation) : -1;
                    default -> comparison;
                };
            }
            if (comparison != 0) {
                return sortStatus == DESCENDING ? -comparison : comparison;
            }
            return 0;
        }
    }
    
    private static class EditionsTableModel extends DefaultTableModel {
        public EditionsTableModel(String[] header) {
            super(header, 0);
        }
        
        @Override public boolean isCellEditable(int arg0, int arg1) {
            return false;
        }
    }
    
    private class TableHeaderMouseListener extends MouseAdapter {
        @Override public void mouseClicked(MouseEvent e) {
            JTableHeader h = (JTableHeader) e.getSource();
            TableColumnModel columnModel = h.getColumnModel();
            int viewColumn = h.columnAtPoint(e.getPoint());
            int column = columnModel.getColumn(viewColumn).getModelIndex();
            if (column != -1) {
                // Cycle the sorting states through {ASCENDING, DESCENDING}
                sortStatus = !sortStatus;
                sortColumn = column;
                sortTable(sortStatus);
            }
        }
    }
    
    private static class DoubleClickMouseListener extends MouseAdapter {
        
        @Override public void mouseClicked(MouseEvent e) {
            super.mouseClicked(e);
            EditProposalTable table = (EditProposalTable) e.getSource();
            if (e.getClickCount() <= 1) {
                return;
            }
            try {
                table.notifyListeners();
            } catch (Exception ex) {
                throw new UnrecoverableException(ex);
            }
            
        }
    }
    
    /** Event sent to the listeners: the table and the edit of its selected row. */
    public static class EditionEvent {
        private final Object source;
        private final PNEdit edition;
        
        public EditionEvent(Object source, PNEdit edition) {
            this.source = source;
            this.edition = edition;
        }
        
        public Object getSource() {
            return this.source;
        }
        
        public PNEdit getEdition() {
            return this.edition;
        }
    }
}
