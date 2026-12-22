/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.component;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.action.base.StateAction;
import org.openmarkov.core.action.core.NodeStateEdit;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.PartitionedInterval;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.StandardDomain;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.TemporalNetOperations;
import org.openmarkov.core.model.network.Util;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.gui.action.NodePartitionedIntervalEdit;
import org.openmarkov.gui.action.PartitionedIntervalEdit;
import org.openmarkov.gui.dialog.common.KeyTablePanel;
import org.openmarkov.gui.exception.WrongIntervalException;
import org.openmarkov.gui.loader.element.IconBind;
import org.openmarkov.gui.util.GUIDefaultStates;

import javax.swing.DefaultCellEditor;
import javax.swing.GroupLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.LayoutStyle;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.event.TableModelEvent;
import javax.swing.event.TableModelListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import java.awt.Component;
import java.awt.event.ActionEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Vector;

/**
 * Panel with the table of the states of the variable of a node and, for a numeric or discretized variable, the
 * intervals of values they cover. Each change is made on the node at once through an edit; adding, removing, moving
 * and renaming states is also done on the nodes of the same variable in other time slices.
 * <ul>
 * <li>The first column holds a key made of a prefix and the index of the row, and is hidden.</li>
 * <li>The names of the states and the values of the bounds can be edited, and the symbols of the bounds are chosen
 * from a list.</li>
 * <li>States can be added, with a default name, and removed.</li>
 * <li>A state can be moved up or down with the buttons or by dragging its row.</li>
 * <li>Two buttons set an infinite lower or upper limit.</li>
 * </ul>
 *
 * @author jlgozalo
 * @author myebra
 * @version 1.0
 */
public class DiscretizeTablePanel extends KeyTablePanel implements TableModelListener, MouseListener {
    
    /**
     * number of the columns in this type of table
     */
    protected static final int ID_COLUMN_INDEX = 0;
    protected static final int INTERVAL_NAME_COLUMN_INDEX = 1;
    protected static final int LOWER_BOUND_SYMBOL_COLUMN_INDEX = 2;
    protected static final int LOWER_BOUND_VALUE_COLUMN_INDEX = 3;
    protected static final int VALUES_SEPARATOR_COLUMN_INDEX = 4;
    protected static final int UPPER_BOUND_VALUE_COLUMN_INDEX = 5;
    protected static final int UPPER_BOUND_SYMBOL_COLUMN_INDEX = 6;
    /**
     * default serial id
     */
    private static final long serialVersionUID = 1L;
    private static final String INFINITY = "\u221E";
    private static final String POSITIVE_INFINITY = "+" + "\u221E";
    private static final String NEGATIVE_INFINITY = "-" + "\u221E";
    /**
     * ComboBox for intervals symbols
     */
    private static final String[] intervalLowerSymbols = new String[]{"[", "("};
    private static final String[] intervalUpperSymbols = new String[]{"]", ")"};
    /**
     * Size of the states table
     */
    private static final int STATES_TABLE_WIDTH = 406;
    /**
     * Width of the parenthesis and brackets in the state's table
     */
    private static final int LIMITS_WIDTH = 40;
    /**
     * Width of the separator used in intervals
     */
    private static final int SEPARATOR_WIDTH = 10;
    private static final int DISCRETIZED_STATES_WIDTH = 120;
    /**
     * Button to select variable states.
     */
    protected JButton standardDomainButton = null;
    /**
     * String database
     */
    protected final StringDatabase stringDatabase = StringDatabase.getUniqueInstance();
    protected final Node node;
    private JComboBox<String> lowerSymbolComboBox = null;
    private JComboBox<String> upperSymbolComboBox = null;
    /**
     * monotony of the items in the table - true = up; false=down;
     */
    private boolean upMonotony = true;   // default=UP
    /**
     * Key prefix (required to maintain the index of the table even if it is not
     * shown to the user)
     */
    private final String keyPrefix;
    /**
     * Infinite Positive Button
     */
    private JButton positiveInfinityButton = null;
    /**
     * Infinite Negative Button
     */
    private JButton negativeInfinityButton = null;
    /**
     * discretize table model
     */
    private DiscretizeTableModel discretizeTableModel = null;
    
    /**
     * Creates the panel for the states of the variable of {@code node}, with an empty table.
     */
    public DiscretizeTablePanel(String[] newColumns, Node node) {
        this(newColumns, new Object[0][0], "s", node);
        // s = keyPrefix for id column; not shown to user
    }
    
    /**
     * Creates the panel with the given rows; dragging a row moves the state on the node.
     *
     * @param noKeyData    the rows of the table, without the key column
     * @param newKeyPrefix the prefix of the keys of the rows
     */
    public DiscretizeTablePanel(String[] newColumns, Object[][] noKeyData, String newKeyPrefix, Node node) {
        super(newColumns, new Object[0][0], true, true, false, true);// , notifier);
        this.node = node;
        keyPrefix = newKeyPrefix;
        initialize();
        setData(noKeyData); // also it is setting the model for the table
        // define the look and feel for the table element
        defineTableLookAndFeel();
        // define specific listeners
        valuesTable.addMouseListener(this);
        valuesTable.canGenerateEditorWhen((row, column) -> valuesTable.getModel().isCellEditable(row, column));
        valuesTable.makeRowsMovable()
                   .onRowMoved((from, to) -> {
                       int movedRows = Math.abs(from - to);
                       boolean directionIsUp = from < to;
                       StateAction stateAction = directionIsUp ? StateAction.UP : StateAction.DOWN;
                       for (int i = 0; i < movedRows; i++) {
                           var selectedRow = from + (i * (directionIsUp ? 1 : -1)) - 1;
                           try {
                               new NodeStateEdit(node, stateAction, selectedRow, "").executeEdit();
                               propagateNodeStateEditRelatedVariables(stateAction, selectedRow, "");
                           } catch (DoEditException e) {
                               throw new UnrecoverableException(e);
                           }
                       }
                   });
        getTableModel().addTableModelListener(this);
    }
    
    /**
     * This method initializes this instance.
     */
    @Override protected void initialize() {
        // define the border and layout for the panel
        setBorder(new EmptyBorder(0, 0, 0, 0));
        final GroupLayout groupLayout = new GroupLayout(this);
        groupLayout.setHorizontalGroup(groupLayout.createParallelGroup(GroupLayout.Alignment.LEADING).addGroup(
                groupLayout.createSequentialGroup()
                           .addContainerGap()
                           .addComponent(getValuesTableScrollPane(), GroupLayout.PREFERRED_SIZE, DiscretizeTablePanel.STATES_TABLE_WIDTH,
                                         GroupLayout.PREFERRED_SIZE)
                           .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                           .addComponent(getButtonPanel(), GroupLayout.DEFAULT_SIZE, 67, Short.MAX_VALUE)));
        groupLayout.setVerticalGroup(groupLayout.createParallelGroup(GroupLayout.Alignment.TRAILING).addGroup(
                groupLayout.createSequentialGroup().addContainerGap().addGroup(
                        groupLayout.createParallelGroup(GroupLayout.Alignment.TRAILING)
                                   .addComponent(getValuesTableScrollPane(), GroupLayout.Alignment.LEADING,
                                                 GroupLayout.DEFAULT_SIZE,
                                           /* 131 */200, Short.MAX_VALUE)
                                   .addComponent(getButtonPanel(), GroupLayout.PREFERRED_SIZE,
                                                 GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)).addGap(24, 24, 24)));
        setLayout(groupLayout);
    }
    
    /**
     * Returns the model of the table, creating it the first time.
     */
    @Override protected DiscretizeTableModel getTableModel() {
        if (discretizeTableModel == null) {
            discretizeTableModel = new DiscretizeTableModel(data, columns);
        }
        return discretizeTableModel;
    }
    
    /**
     * defines the look and feel of the table (column width, etc...)
     */
    protected void defineTableLookAndFeel() {
        // center the data in all columns
        DefaultTableCellRenderer tcr = new DefaultTableCellRenderer();
        tcr.setHorizontalAlignment(SwingConstants.CENTER);
        DefaultTableCellRenderer statesRender = new DefaultTableCellRenderer();
        statesRender.setHorizontalAlignment(SwingConstants.LEFT);
        
        for (int i = 1; i < valuesTable.getColumnCount(); i++) {
            TableColumn aColumn = valuesTable.getColumn(i);
            aColumn.setCellRenderer(tcr);
            valuesTable.getHeaderColumn(i).setCellRenderer(tcr);
        }
        
        // set special columns for each variable type
        if (node.getVariable().getVariableType() == VariableType.NUMERIC) {
            
            //In Numeric cases we must hide the two first columns
            valuesTable.getHeaderColumn(0).setPreferredWidth(0);
            valuesTable.getHeaderColumn(0).setMinWidth(0);
            valuesTable.getHeaderColumn(0).setMaxWidth(0);
            
            valuesTable.getHeaderColumn(1).setPreferredWidth(0);
            valuesTable.getHeaderColumn(1).setMinWidth(0);
            valuesTable.getHeaderColumn(1).setMaxWidth(0);
            
        } else if (node.getVariable().getVariableType() == VariableType.FINITE_STATES) {
            //In Finite States we set all the width of the table
            TableColumn aColumn = valuesTable.getColumn(1);
            aColumn.setCellRenderer(statesRender);
            valuesTable.getColumn(1).setPreferredWidth(DiscretizeTablePanel.STATES_TABLE_WIDTH);
            valuesTable.getColumn(1).setMaxWidth(DiscretizeTablePanel.STATES_TABLE_WIDTH);
            valuesTable.getColumn(1).setMinWidth(DiscretizeTablePanel.STATES_TABLE_WIDTH);
            // The rest of the columns will be hided
            for (int i = 2; i < valuesTable.getColumnCount(); i++) {
                TableColumn columni = valuesTable.getColumn(i);
                columni.setCellRenderer(tcr);
                columni.setPreferredWidth(0);
                columni.setMaxWidth(0);
                columni.setMinWidth(0);
                valuesTable.getColumn(i).setCellRenderer(tcr);
            }
        } else if (node.getVariable().getVariableType() == VariableType.DISCRETIZED) {
            TableColumn aColumn = valuesTable.getColumn(1);
            aColumn.setCellRenderer(statesRender);
            
            //If the variable type is discrete, we hide the first column and fix the width of the state name column
            valuesTable.getColumn(0).setPreferredWidth(0);
            valuesTable.getColumn(0).setMaxWidth(0);
            valuesTable.getColumn(0).setMinWidth(0);
            
            valuesTable.getColumn(1).setPreferredWidth(DiscretizeTablePanel.DISCRETIZED_STATES_WIDTH);
            valuesTable.getColumn(1).setMaxWidth(DiscretizeTablePanel.DISCRETIZED_STATES_WIDTH);
            valuesTable.getColumn(1).setMinWidth(DiscretizeTablePanel.DISCRETIZED_STATES_WIDTH);
        }
        // set Columns = Up and Low limits
        if (node.getVariable().getVariableType() == VariableType.NUMERIC
                || node.getVariable().getVariableType() == VariableType.DISCRETIZED) {
            lowerSymbolComboBox = getLowerSymbolComboBox();
            upperSymbolComboBox = getUpperSymbolComboBox();
            TableColumn lowLimitSymbolColumn = valuesTable.getColumn(DiscretizeTablePanel.LOWER_BOUND_SYMBOL_COLUMN_INDEX);
            lowLimitSymbolColumn.setCellEditor(new DefaultCellEditor(lowerSymbolComboBox));
            lowLimitSymbolColumn.setCellRenderer(new DiscretizeComboBoxRenderer(DiscretizeTablePanel.intervalLowerSymbols));
            lowLimitSymbolColumn.setMinWidth(DiscretizeTablePanel.LIMITS_WIDTH);
            lowLimitSymbolColumn.setPreferredWidth(DiscretizeTablePanel.LIMITS_WIDTH);
            lowLimitSymbolColumn.setMaxWidth(DiscretizeTablePanel.LIMITS_WIDTH);
            TableColumn upperLimitSymbolColumn = valuesTable.getColumn(DiscretizeTablePanel.UPPER_BOUND_SYMBOL_COLUMN_INDEX);
            upperLimitSymbolColumn.setCellEditor(new DefaultCellEditor(upperSymbolComboBox));
            upperLimitSymbolColumn.setCellRenderer(new DiscretizeComboBoxRenderer(DiscretizeTablePanel.intervalUpperSymbols));
            upperLimitSymbolColumn.setMinWidth(DiscretizeTablePanel.LIMITS_WIDTH);
            upperLimitSymbolColumn.setPreferredWidth(40);
            upperLimitSymbolColumn.setMaxWidth(DiscretizeTablePanel.LIMITS_WIDTH);
            // set Column = valuesSeparator = ","
            TableColumn valuesSeparatorColumn = valuesTable.getColumn(DiscretizeTablePanel.VALUES_SEPARATOR_COLUMN_INDEX);
            valuesSeparatorColumn.setMinWidth(DiscretizeTablePanel.SEPARATOR_WIDTH);
            valuesSeparatorColumn.setPreferredWidth(DiscretizeTablePanel.SEPARATOR_WIDTH);
            valuesSeparatorColumn.setMaxWidth(DiscretizeTablePanel.SEPARATOR_WIDTH);
        }
        
    }
    
    private JComboBox<String> getLowerSymbolComboBox() {
        if (lowerSymbolComboBox == null) {
            lowerSymbolComboBox = new JComboBox<>(DiscretizeTablePanel.intervalLowerSymbols);
        }
        return lowerSymbolComboBox;
    }
    
    private JComboBox<String> getUpperSymbolComboBox() {
        if (upperSymbolComboBox == null) {
            upperSymbolComboBox = new JComboBox<>(DiscretizeTablePanel.intervalUpperSymbols);
        }
        return upperSymbolComboBox;
    }
    
    
    enum IntervalSide {
        LOWER(DiscretizeTablePanel.LOWER_BOUND_VALUE_COLUMN_INDEX, DiscretizeTablePanel.LOWER_BOUND_SYMBOL_COLUMN_INDEX, "(", "[", 1),
        UPPER(DiscretizeTablePanel.UPPER_BOUND_VALUE_COLUMN_INDEX, DiscretizeTablePanel.UPPER_BOUND_SYMBOL_COLUMN_INDEX, ")", "]", -1);
        
        final int valueColumnIndex;
        final int symbolColumnIndex;
        final String openIntervalSymbol;
        final String closedIntervalSymbol;
        final int relativeNextIntervalColumn;
        
        IntervalSide(int valueColumnIndex, int symbolColumnIndex, String openIntervalSymbol, String closedIntervalSymbol, int relativeNextIntervalColumn) {
            this.valueColumnIndex = valueColumnIndex;
            this.symbolColumnIndex = symbolColumnIndex;
            this.openIntervalSymbol = openIntervalSymbol;
            this.closedIntervalSymbol = closedIntervalSymbol;
            this.relativeNextIntervalColumn = relativeNextIntervalColumn;
        }
    }
    
    /**
     * This method is used to change the interval's type in a discretize Table
     * To closed from opened To opened from closed
     */
    private void changeLimitIntervalDiscretize(int row, int column, Object source) throws DoEditException, WrongIntervalException.InfinityInIntervalNotAllowed, WrongIntervalException.LimitsValuesAreWrong {
        if (column != DiscretizeTablePanel.LOWER_BOUND_SYMBOL_COLUMN_INDEX && column != DiscretizeTablePanel.UPPER_BOUND_SYMBOL_COLUMN_INDEX) {
            return;
        }
        String value = (String) valuesTable.getValueAt(row, column, source);
        boolean lower = column == DiscretizeTablePanel.LOWER_BOUND_SYMBOL_COLUMN_INDEX;
        IntervalSide editingLimit = lower ? IntervalSide.LOWER : IntervalSide.UPPER;
        IntervalSide oppositeLimit = switch (editingLimit) {
            case LOWER -> IntervalSide.UPPER;
            case UPPER -> IntervalSide.LOWER;
        };
        boolean isNotFirstOrLastSideOfIntervals = switch (editingLimit) {
            case LOWER -> row + 1 < valuesTable.getRowCount();
            case UPPER -> row > 0;
        };
        
        if (value.equals(editingLimit.openIntervalSymbol)) {
            if (valuesTable.getValueAt(row, editingLimit.valueColumnIndex, source) == DiscretizeTablePanel.INFINITY
                    || valuesTable.getValueAt(row, editingLimit.valueColumnIndex, source) == DiscretizeTablePanel.POSITIVE_INFINITY
                    || valuesTable.getValueAt(row, editingLimit.valueColumnIndex, source) == DiscretizeTablePanel.NEGATIVE_INFINITY) {
                throw new WrongIntervalException.InfinityInIntervalNotAllowed();
            }
            if (isNotFirstOrLastSideOfIntervals
                    && valuesTable.getValueAt(row + editingLimit.relativeNextIntervalColumn, editingLimit.symbolColumnIndex, source)
                    == editingLimit.closedIntervalSymbol
                    && valuesTable.getValueAt(row + editingLimit.relativeNextIntervalColumn, DiscretizeTablePanel.LOWER_BOUND_VALUE_COLUMN_INDEX, source)
                    == valuesTable.getValueAt(row + editingLimit.relativeNextIntervalColumn, DiscretizeTablePanel.UPPER_BOUND_VALUE_COLUMN_INDEX, source)) {
                throw new WrongIntervalException.LimitsValuesAreWrong();
            }
            valuesTable.setValueAt(editingLimit.closedIntervalSymbol, row, column, source);
            if (isNotFirstOrLastSideOfIntervals) {
                valuesTable.setValueAt(oppositeLimit.openIntervalSymbol, row + editingLimit.relativeNextIntervalColumn, editingLimit.symbolColumnIndex, source);
            }
        } else if (value.equals(editingLimit.closedIntervalSymbol)) {
            if (valuesTable.getValueAt(row, DiscretizeTablePanel.LOWER_BOUND_VALUE_COLUMN_INDEX, source) == valuesTable
                    .getValueAt(row, DiscretizeTablePanel.UPPER_BOUND_VALUE_COLUMN_INDEX, source)
                    && valuesTable.getValueAt(row, oppositeLimit.symbolColumnIndex, source) == oppositeLimit.closedIntervalSymbol) {
                throw new WrongIntervalException.LimitsValuesAreWrong();
            }
            valuesTable.setValueAt(editingLimit.openIntervalSymbol, row, column, source);
            if (isNotFirstOrLastSideOfIntervals) {
                valuesTable.setValueAt(oppositeLimit.closedIntervalSymbol, row + editingLimit.relativeNextIntervalColumn, oppositeLimit.symbolColumnIndex, source);
            }
        } else {
            //There is nothing to do if the value doesn't match an interval start, that is (, [, ), or ].
            return;
        }
        NodePartitionedIntervalEdit nodePartitionedIntervalEdit =
                new NodePartitionedIntervalEdit(node, StateAction.MODIFY_DELIMITER_INTERVAL, row, lower);
        nodePartitionedIntervalEdit.executeEdit();
        propagateNodePartitionedIntervalEditRelatedVariables(StateAction.MODIFY_DELIMITER_INTERVAL, row, lower);
    }
    
    /**
     * This method initializes buttonPanel.
     *
     * @return a new button panel.
     */
    @Override protected JPanel getButtonPanel() {
        if (buttonPanel == null) {
            buttonPanel = new JPanel();
            buttonPanel.setName("DiscretizeTablePanel.buttonPanel");
            final GroupLayout groupLayout = new GroupLayout(buttonPanel);
            groupLayout.setHorizontalGroup(groupLayout.createParallelGroup(GroupLayout.Alignment.TRAILING).addGroup(
                    groupLayout.createSequentialGroup()
                               .addGroup(
                                       groupLayout.createParallelGroup(GroupLayout.Alignment.TRAILING)
                                                  .addComponent(getStandardDomainButton(), GroupLayout.DEFAULT_SIZE, 55,
                                                                Short.MAX_VALUE)
                                                  .addComponent(getAddValueButton(), GroupLayout.DEFAULT_SIZE, 55, Short.MAX_VALUE)
                                                  .addComponent(getDownValueButton(), GroupLayout.Alignment.LEADING,
                                                                GroupLayout.DEFAULT_SIZE, 55, Short.MAX_VALUE)
                                                  .addComponent(getUpValueButton(), GroupLayout.Alignment.LEADING,
                                                                GroupLayout.DEFAULT_SIZE, 55, Short.MAX_VALUE)
                                                  .addComponent(getRemoveValueButton(), GroupLayout.Alignment.LEADING,
                                                                GroupLayout.DEFAULT_SIZE, 55, Short.MAX_VALUE)
                                                  .addComponent(getPositiveInfinityButton(), GroupLayout.Alignment.LEADING,
                                                                GroupLayout.DEFAULT_SIZE, 55, Short.MAX_VALUE)
                                                  .addComponent(getNegativeInfinityButton(), GroupLayout.Alignment.LEADING,
                                                                GroupLayout.DEFAULT_SIZE, 55, Short.MAX_VALUE))
                               .addContainerGap()));
            groupLayout.setVerticalGroup(groupLayout.createParallelGroup(GroupLayout.Alignment.LEADING).addGroup(
                    groupLayout.createSequentialGroup().addComponent(getStandardDomainButton()).addGap(5, 5, 5)
                               .addComponent(getAddValueButton()).addGap(5, 5, 5).addComponent(getRemoveValueButton())
                               .addGap(5, 5, 5).addComponent(getUpValueButton()).addGap(5, 5, 5)
                               .addComponent(getDownValueButton()).addGap(5, 5, 5)
                               .addComponent(getPositiveInfinityButton()).addGap(5, 5, 5)
                               .addComponent(getNegativeInfinityButton()).addGap(48, 48, 48)));
            buttonPanel.setLayout(groupLayout);
        }
        return buttonPanel;
    }
    
    /**
     * Returns the button to choose a standard domain of states, creating it the first time.
     */
    public JButton getStandardDomainButton() {
        if (standardDomainButton == null) {
            standardDomainButton = new JButton();
            standardDomainButton.setName("KeyTablePanel.standardDomainButton");
            standardDomainButton.setRequestFocusEnabled(false);
            standardDomainButton.setText(stringDatabase.getString("StandardDomain.Text"));
            standardDomainButton.setVisible(true);
            standardDomainButton.setEnabled(true);
            standardDomainButton.setActionCommand("StandardDomain");
            // standardDomainButton.addActionListener( this );
        }
        return standardDomainButton;
    }
    
    /**
     * Returns the button that makes plus infinity the upper limit of the last interval, creating it the first time;
     * it starts hidden and disabled.
     */
    public JButton getPositiveInfinityButton() {
        if (positiveInfinityButton == null) {
            positiveInfinityButton = new JButton();
            positiveInfinityButton.setName("DiscretizeTablePanel.jButtonInfinitePositiveDouble");
            positiveInfinityButton.setRequestFocusEnabled(false);
            positiveInfinityButton.setText(stringDatabase.getString("InfinitePositive.Text"));
            positiveInfinityButton.setIcon(IconBind.INFINITE_POSITIVE_ENABLED.icon());
            // jButtonInfinitePositiveDouble.setVisible(reorderEnabled);
            positiveInfinityButton.setEnabled(false);
            positiveInfinityButton.addActionListener(this);
            positiveInfinityButton.setVisible(false);
        }
        return positiveInfinityButton;
    }
    
    /**
     * Returns the button that makes minus infinity the lower limit of the first interval, creating it the first time;
     * it starts hidden and disabled.
     */
    public JButton getNegativeInfinityButton() {
        if (negativeInfinityButton == null) {
            negativeInfinityButton = new JButton();
            negativeInfinityButton.setName("DiscretizeTablePanel.jButtonInfiniteNegativeDouble");
            negativeInfinityButton.setRequestFocusEnabled(false);
            negativeInfinityButton.setText(stringDatabase.getString("InfiniteNegative.Text"));
            negativeInfinityButton.setIcon(IconBind.INFINITE_NEGATIVE_ENABLED.icon());
            // jButtonInfiniteNegativeDouble.setVisible(reorderEnabled);
            negativeInfinityButton.setEnabled(false);
            negativeInfinityButton.addActionListener(this);
            negativeInfinityButton.setVisible(false);
        }
        return negativeInfinityButton;
    }
    
    public static int getLowerLimitSymbolColumnNum() {
        return DiscretizeTablePanel.LOWER_BOUND_SYMBOL_COLUMN_INDEX;
    }
    
    public boolean isUpMonotony() {
        return upMonotony;
    }
    
    public void setUpMonotony(boolean upMonotony) {
        this.upMonotony = upMonotony;
    }
    
    /**
     * Fills the table with the states of the standard domain at {@code selectedIndex}, each with an interval of width
     * 2 starting at 0, given out from the first state upwards or, if the monotony is down, backwards; an index out of
     * range gives a single state over all the real numbers. Only the table changes, not the node.
     */
    public void setNewDataInTable(int selectedIndex) {
        StandardDomain[] domains = StandardDomain.values();
        if ((selectedIndex < 0) || (selectedIndex >= domains.length)) {
            setData(new Object[][]{{GUIDefaultStates.getString("nonamed"), "(", Double.NEGATIVE_INFINITY, ",",
                    Double.POSITIVE_INFINITY, ")"}});
            return;
        }
        List<String> stateNames = domains[selectedIndex].getStateNames();
        int lastState = stateNames.size() - 1;
        Object[][] newData = new Object[stateNames.size()][];
        for (int state = 0; state <= lastState; state++) {
            // The catalogue writes every domain from the least to the most ---absent before
            // present, low before high---, so an upwards monotony gives the first state the lowest
            // interval and a downwards one hands the intervals out backwards.
            int interval = upMonotony ? state : lastState - state;
            double lowerBound = 2.0 * interval;
            newData[state] = new Object[]{GUIDefaultStates.getString(stateNames.get(state)),
                    (interval == 0) ? "[" : "(", lowerBound, ",", lowerBound + 2.0, "]"};
        }
        setData(newData);
    }
    
    /**
     * Fills the table with the intervals of the variable of the node and the names of its states, in reverse order.
     */
    public void setPartitionedInterval() {
        PartitionedInterval partitionInterval = node.getVariable().getPartitionedInterval();
        Object[][] intervalTable = partitionInterval.convertToTableFormat();
        State[] states = node.getVariable().getStates();
        int rows = intervalTable.length;
        // invert states to display in the correct order
        State[] reorderedStates = states.clone();
        Collections.reverse(Arrays.asList(reorderedStates));
        for (int i = 0; i < rows; i++) {
            intervalTable[i][0] = GUIDefaultStates.getString(reorderedStates[i].getName());
        }
        setData(intervalTable);
    }
    
    /**
     * Fills the table with the intervals of {@code partitionInterval} and the names of {@code states}, the last state
     * in the first row; the limits are written as {@link #convertToStringLimitValues(double[], String)} does, with the
     * precision of the variable of the node.
     */
    public void setDataFromPartitionedInterval(PartitionedInterval partitionInterval, State[] states) {
        int i;
        int numColumns = 6; // name-symbol-value-separator-value-symbol
        int numIntervals = partitionInterval.getNumSubintervals();
        double[] values = partitionInterval.getLimits();
        String[] limits = DiscretizeTablePanel.convertToStringLimitValues(values, Double.toString(node.getVariable()
                                                                                                      .getPrecision()));
        boolean[] belongsToLeftSide = partitionInterval.getBelongsToLeftSide();
        Object[][] data = new Object[numIntervals][numColumns];
        for (i = 0; i < numIntervals; i++) {
            int row = numIntervals - i - 1;
            data[row][0] = GUIDefaultStates.getString(states[i].getName()); // name
            // 2015/06/17 - Issue #256
            // https://bitbucket.org/cisiad/org.openmarkov.issues/issue/256/numeric-variable-with-closed-interval
            // low interval symbol
            if (limits[i].equals(DiscretizeTablePanel.NEGATIVE_INFINITY)) {
                data[row][1] = "(";
            } else {
                data[row][1] = (belongsToLeftSide[i] ? "(" : "[");
                // symbol
            }
            data[row][2] = limits[i]; // low interval value
            data[row][3] = ","; // separator ","
            data[row][4] = limits[i + 1]; // high interval value
            // high interval symbol
            if (limits[i + 1].equals(DiscretizeTablePanel.INFINITY) || limits[i + 1].equals(DiscretizeTablePanel.POSITIVE_INFINITY)) {
                data[row][5] = ")";
            } else {
                data[row][5] = (belongsToLeftSide[i + 1] ? "]" : ")");
            }
        }
        setData(data);
    }
    
    /**
     * Writes the limits as text: the infinite ones with the infinity sign, and the others cut or filled with zeros to
     * the number of decimals of {@code precision}, or as they are when {@code precision} is not a finite number.
     */
    public static String[] convertToStringLimitValues(double[] limits, String precision) {
        String[] tableLimits = new String[limits.length];
        String rounded;
        // A precision that is not a finite number asks for no number of decimals: the limits are written as they are
        boolean asTheyAre = !Double.isFinite(Double.parseDouble(precision));
        int numDecimals = asTheyAre ? 0 : Util.numDecimalsOf(precision);
        for (int i = 0; i < limits.length; i++) {
            if (limits[i] == Double.POSITIVE_INFINITY) {
                tableLimits[i] = DiscretizeTablePanel.POSITIVE_INFINITY;
            } else if (limits[i] == Double.NEGATIVE_INFINITY) {
                tableLimits[i] = DiscretizeTablePanel.NEGATIVE_INFINITY;
            } else if (asTheyAre) {
                tableLimits[i] = Double.toString(limits[i]);
            } else {
                rounded = BigDecimal.valueOf(limits[i]).toPlainString();
                // adding final zeros
                int roundedStringDecimalPlace = rounded.indexOf('.');
                if (roundedStringDecimalPlace == -1) {
                    rounded += ".0";
                }
                roundedStringDecimalPlace = rounded.indexOf('.');
                int finalLength = numDecimals == 0 ? roundedStringDecimalPlace
                        : roundedStringDecimalPlace + numDecimals + 1;
                if (finalLength <= rounded.length()) {
                    rounded = rounded.substring(0, finalLength);
                } else {
                    while (finalLength > rounded.length()) {
                        rounded += "0";
                    }
                }
                // rounded = rounded.replace(',', '.');
                tableLimits[i] = rounded;
            }
        }
        return tableLimits;
    }
    
    /**
     * Returns the content of the table.
     *
     * @return the content of the table.
     */
    @SuppressWarnings("rawtypes") @Override public Object[][] getData() {
        DiscretizeTableModel model = (DiscretizeTableModel) valuesTable.getModel();
        int columnCount = model.getColumnCount();
        int rowCount = model.getRowCount();
        int i;
        int j;
        Object[][] datatmp = new Object[rowCount][columnCount];
        Vector vectorData = model.getDataVector();
        Vector vectorRow;
        for (i = 0; i < rowCount; i++) {
            vectorRow = (Vector) vectorData.get(i);
            for (j = 0; j < columnCount; j++) {
                datatmp[i][j] = vectorRow.get(j);
            }
        }
        return datatmp;
    }
    
    /**
     * Sets a new table model with new data.
     *
     * @param newData new data for the table without the key column.
     */
    @Override public void setData(Object[][] newData) {
        if (newData != null) {
            data = fillDataKeys(newData);
            discretizeTableModel = new DiscretizeTableModel(data, columns);
            valuesTable.setModel(discretizeTableModel);
            this.defineTableLookAndFeel();
            valuesTable.getModel().addTableModelListener(this);
        }
    }
    
    /**
     * This method takes a data object and creates a new column that content a
     * row key. This key begins with the key prefix following a number that
     * starts at 0.
     *
     * @param oldData data to add a key column.
     *
     * @return a data object with one more column that contains the keys.
     */
    private Object[][] fillDataKeys(Object[][] oldData) {
        Object[][] newData;
        int i1; // aux int
        int i2; // aux int
        int l2; // num of columns
        // num of rows
        int l1 = oldData.length;
        if (l1 > 0) {
            l2 = oldData[0].length + 1;
            newData = new Object[l1][l2];
            for (i1 = 0; i1 < l1; i1++) {
                newData[i1][0] = getKeyString(i1);
                for (i2 = 1; i2 < l2; i2++) {
                    newData[i1][i2] = oldData[i1][i2 - 1];
                }
            }
            return newData;
        }
        return new Object[0][0];
    }
    
    /**
     * Invoked when an action occurs.
     *
     * @param e event information.
     */
    @Override public void actionPerformed(ActionEvent e) {
        super.actionPerformed(e);
        try {
            if (e.getSource().equals(this.positiveInfinityButton)) {
                actionPerformedPositiveInfinityValue(e);
            } else if (e.getSource().equals(this.negativeInfinityButton)) {
                actionPerformedNegativeInfinityValue(e);
            }
        } catch (DoEditException ex) {
            throw new UnrecoverableException(ex);
        }
        /*
         * else if (e.getSource().equals(this.standardDomainButton)) {
         * actionPerformedStandardDomain(); }
         */
    }
    
    /**
     * Invoked when the button 'add' is pressed.
     */
    @Override protected void actionPerformedAddValue(ActionEvent e) throws DoEditException {
        String newStateName = generateNewStateName();
        Variable variable = node.getVariable();
        int newIndex = Math.max(this.valuesTable.getSelectedRow(), 0);
        // The states shown in the table are reversed from the real order, so the index inside the variable is not 'i',
        // but 'length-1'.
        int newStateIndex = node.getVariable().getNumStates() - newIndex;
        NodeStateEdit nodeStateEdit = new NodeStateEdit(node, StateAction.ADD, newStateIndex, newStateName);
        ProbNet probNet = node.getProbNet();
        nodeStateEdit.executeEdit();
        propagateNodeStateEditRelatedVariables(StateAction.ADD, newIndex, newStateName);
        //
        if (variable.getVariableType() == VariableType.DISCRETIZED) {
            PartitionedInterval newPartitionedInterval = variable.getPartitionedInterval();
            setDataFromPartitionedInterval(newPartitionedInterval, variable.getStates());
        } else {
            getTableModel().insertRow(newIndex, new Object[]{getKeyString(newIndex), newStateName});
        }
        valuesTable.setRowSelectionInterval(newIndex, newIndex);
        valuesTable.requestFocus();
        valuesTable.editCellAt(newIndex, 1, e.getSource());
        if (variable.getVariableType() != VariableType.DISCRETIZED) {
            valuesTable.setValueAt(newStateName, newIndex, 1, e.getSource());
        }
        var stateNameField = (JTextField) valuesTable.getEditorComponent(e.getSource());
        stateNameField.requestFocus();
        stateNameField.selectAll();
        stateNameField.setText(newStateName);
    }
    
    private String generateNewStateName() {
        String newStateName = null;
        for (int i = 1; newStateName == null || node.getVariable().isStateNameTaken(newStateName, null); i++) {
            newStateName = stringDatabase.getString("AddState.DefaultValue") + " " + i;
        }
        return newStateName;
    }
    
    /**
     * Invoked when the button 'remove' is pressed.
     */
    @Override protected void actionPerformedRemoveValue(ActionEvent e) throws DoEditException {
        int selectedRow = valuesTable.getSelectedRow();
        removeState(selectedRow, e);
    }
    
    /**
     * Removes the state of the row from the node, and from the nodes of the same variable in other time slices, and
     * then from the table.
     */
    protected void removeState(int selectedRow, ActionEvent e) throws DoEditException {
        int rowCount;
        NodeStateEdit nodeStateEdit = new NodeStateEdit(node, StateAction.REMOVE, selectedRow, "");
        ProbNet probNet = node.getProbNet();
        nodeStateEdit.executeEdit();
        propagateNodeStateEditRelatedVariables(StateAction.REMOVE, selectedRow, "");
        //
        cancelCellEditing();
        getTableModel().removeRow(selectedRow);
        rowCount = valuesTable.getRowCount();
        if (rowCount > 0) {
            if (selectedRow < rowCount) {
                valuesTable.setRowSelectionInterval(selectedRow, selectedRow);
                // update key column
                int auxSelectedRow = selectedRow;
                while (auxSelectedRow < rowCount) {
                    getTableModel().setValueAt(getKeyString(auxSelectedRow), auxSelectedRow, 0);
                    auxSelectedRow++;
                }
            } else {
                valuesTable.setRowSelectionInterval(selectedRow - 1, selectedRow - 1);
            }
            // after eliminating row check the lower limit, only if the variable type is discretized of numeric
            if (node.getVariable().getVariableType() == VariableType.DISCRETIZED
                    || node.getVariable().getVariableType() == VariableType.NUMERIC) {
                if (selectedRow > 0 && selectedRow < rowCount) {
                    Object lowerBoundSymbol = valuesTable
                            .getValueAt(selectedRow - 1, DiscretizeTablePanel.LOWER_BOUND_SYMBOL_COLUMN_INDEX, e.getSource());
                    Object nextRowUpperBoundSymbol = (lowerBoundSymbol.equals("[")) ? ")" : "]";
                    valuesTable.setValueAt(nextRowUpperBoundSymbol, selectedRow, DiscretizeTablePanel.UPPER_BOUND_SYMBOL_COLUMN_INDEX, e.getSource());
                    Object nextRowLowerBound = valuesTable
                            .getValueAt(selectedRow - 1, DiscretizeTablePanel.LOWER_BOUND_VALUE_COLUMN_INDEX, e.getSource());
                    valuesTable.setValueAt(nextRowLowerBound, selectedRow, DiscretizeTablePanel.UPPER_BOUND_VALUE_COLUMN_INDEX, e.getSource());
                }
            }
        }
        
        // TODO if variable is numeric or discretized it is necessary also to
        // change partitioned interval values
    }
    
    
    /**
     * Invoked when the button 'down' is pressed.
     */
    @Override protected void actionPerformedDownValue(ActionEvent e) throws DoEditException {
        int selectedRow = valuesTable.getSelectedRow();
        Object swap;
        NodeStateEdit nodeStateEdit = new NodeStateEdit(node, StateAction.DOWN, selectedRow, "");
        nodeStateEdit.executeEdit();
        propagateNodeStateEditRelatedVariables(StateAction.DOWN, selectedRow, "");
        //
        stopCellEditing();
        cancelCellEditing();
        swap = valuesTable.getValueAt(selectedRow, 1, e.getSource());
        valuesTable.setValueAt(valuesTable.getValueAt(selectedRow + 1, 1, e.getSource()), selectedRow, 1, e.getSource());
        valuesTable.setValueAt(swap, selectedRow + 1, 1, e.getSource());
        valuesTable.setRowSelectionInterval(selectedRow + 1, selectedRow + 1);
    }
    
    /**
     * Invoked when the button 'up' is pressed.
     */
    @Override protected void actionPerformedUpValue(ActionEvent e) throws DoEditException {
        int selectedRow = valuesTable.getSelectedRow();
        Object swap;
        NodeStateEdit nodeStateEdit = new NodeStateEdit(node, StateAction.UP, selectedRow, "");
        nodeStateEdit.executeEdit();
        propagateNodeStateEditRelatedVariables(StateAction.UP, selectedRow, "");
        //
        stopCellEditing();
        cancelCellEditing();
        swap = valuesTable.getValueAt(selectedRow, 1, e.getSource());
        valuesTable.setValueAt(valuesTable.getValueAt(selectedRow - 1, 1, e.getSource()), selectedRow, 1, e.getSource());
        valuesTable.setValueAt(swap, selectedRow - 1, 1, e.getSource());
        valuesTable.setRowSelectionInterval(selectedRow - 1, selectedRow - 1);
    }
    
    /**
     * Invoked when the button 'InfinitePositive' is pressed.
     */
    protected void actionPerformedPositiveInfinityValue(ActionEvent e) throws DoEditException {
        int selectedRow = valuesTable.getSelectedRow();
        int selectedColumn = valuesTable.getSelectedColumn(e.getSource());
        cancelCellEditing();
        double[] limits = node.getVariable().getPartitionedInterval().getLimits();
        boolean[] belongs = node.getVariable().getPartitionedInterval().getBelongsToLeftSide();
        limits[limits.length - 1] = Double.POSITIVE_INFINITY;
        belongs[limits.length - 1] = false;
        PartitionedInterval newPartitionedInterval = new PartitionedInterval(limits, belongs);
        new PartitionedIntervalEdit(node, newPartitionedInterval).executeEdit();
        valuesTable.setValueAt(DiscretizeTablePanel.POSITIVE_INFINITY, selectedRow, selectedColumn, e.getSource());
    }
    
    /**
     * Invoked when the button 'InfiniteNegative' is pressed.
     */
    protected void actionPerformedNegativeInfinityValue(ActionEvent e) throws DoEditException {
        int selectedRow = valuesTable.getSelectedRow();
        int selectedColumn = valuesTable.getSelectedColumn(e.getSource());
        cancelCellEditing();
        double[] limits = node.getVariable().getPartitionedInterval().getLimits();
        boolean[] belongs = node.getVariable().getPartitionedInterval().getBelongsToLeftSide();
        limits[0] = Double.NEGATIVE_INFINITY;
        belongs[0] = true;
        PartitionedInterval newPartitionedInterval = new PartitionedInterval(limits, belongs);
        PartitionedIntervalEdit partitionedIntervalEdit = new PartitionedIntervalEdit(node, newPartitionedInterval);
        ProbNet probNet = node.getProbNet();
        partitionedIntervalEdit.executeEdit();
        valuesTable.setValueAt(DiscretizeTablePanel.NEGATIVE_INFINITY, selectedRow, selectedColumn, e.getSource());
    }
    
    /**
     * Returns a key represented by an index.
     *
     * @param index index of the key which will be returned
     *
     * @return the string that content the key.
     */
    private String getKeyString(int index) {
        return keyPrefix + index;
    }
    
    /**
     * Applies to the node a change typed in the table: a new name of a state, refused with a warning when the network
     * does not accept it, or a new value or symbol of a bound, after which the table is filled again from the
     * variable.
     */
    @Override public void tableChanged(TableModelEvent tableEvent) {
        int column = tableEvent.getColumn();
        int row = tableEvent.getLastRow();
        // We save the index of the modified state
        int indexState = node.getVariable().getNumStates() - row - 1;
        if (tableEvent.getType() != TableModelEvent.UPDATE || restoringName) {
            return;
        }
        if (this.valuesTable.getRowMoveTransferHandler() instanceof RowMoveTransferHandler rowMoveTransferHandler && rowMoveTransferHandler.isMovingRows()) {
            return;
        }
        Object value = ((DiscretizeTableModel) tableEvent.getSource()).getValueAt(row, column);
        boolean lower = column <= DiscretizeTablePanel.LOWER_BOUND_VALUE_COLUMN_INDEX;
        if (value instanceof String && column == DiscretizeTablePanel.INTERVAL_NAME_COLUMN_INDEX) {
            String newName = value.toString();
            // We only execute the Edit if the name really changed
            if (!newName.equals(node.getVariable().getStateName(indexState))) {
                NodeStateEdit nodeStateEdit = new NodeStateEdit(node, StateAction.RENAME, row, newName);
                try {
                    nodeStateEdit.executeEdit();
                    propagateNodeStateEditRelatedVariables(StateAction.RENAME, row, newName);
                    //
                } catch (DoEditException e) {
                    // A name that is empty or that another state has is told to the user
                    boolean refusedByTheNetwork = e instanceof DoEditException.CannotDoEditException refused
                            && refused.originException instanceof ConstraintViolatedException;
                    if (refusedByTheNetwork) {
                        warnStateRenameRejected(e.getExceptionMessage());
                    }
                    // The cell loses the focus with the warning, and then writes what it has again
                    restoreName(node.getVariable().getStateName(indexState), row, column);
                    if (!refusedByTheNetwork) {
                        throw new UnrecoverableException(e);
                    }
                }
            }
            return;
        }
        boolean isNumericOrDiscrete = node.getVariable().getVariableType() == VariableType.NUMERIC || node.getVariable()
                                                                                                          .getVariableType() == VariableType.DISCRETIZED;
        if (!isNumericOrDiscrete) {
            return;
        }
        var newValue = ModifiedValue.of(value);
        Variable variable = node.getVariable();
        if (newValue == null) {
            setDataFromPartitionedInterval(variable.getPartitionedInterval(), variable.getStates());
            warnLimitNotANumber(String.valueOf(value));
            return;
        }
        // setting precision to the new value according with the
        // precision value introduced by the user
        double precision = variable.getPrecision();
        double[] currentLimits = variable.getPartitionedInterval().getLimits();
        int numLimits = currentLimits.length;
        boolean[] currentBelongsToLeft = variable.getPartitionedInterval().getBelongsToLeftSide();
        int limitsIndex = numLimits - row - (lower ? 2 : 1);
        switch (newValue) {
            case ModifiedValue.Limit limit -> {
                currentBelongsToLeft[limitsIndex] = limit.belongsToLeft;
            }
            case ModifiedValue.NumDouble numDouble -> {
                currentLimits[limitsIndex] = Util.roundWithPrecision(numDouble.value, Double.toString(precision));
                correctLimits(limitsIndex, currentLimits, currentBelongsToLeft, precision, limitsIndex);
            }
        }
        PartitionedInterval newPartitionedInterval = new PartitionedInterval(currentLimits, currentBelongsToLeft);
        try {
            new PartitionedIntervalEdit(node, newPartitionedInterval).executeEdit();
        } catch (DoEditException e) {
            throw new UnrecoverableException(e);
        }
        setDataFromPartitionedInterval(variable.getPartitionedInterval(), variable.getStates());
    }
    
    /**
     * Tells the user that {@code typed} is not a number, so the limit keeps its value. Tests override it to silence the
     * dialog.
     */
    protected void warnLimitNotANumber(String typed) {
        JOptionPane.showMessageDialog(this, stringDatabase.getString("LimitNotANumber.Text").formatted(typed),
                                      stringDatabase.getString("LimitNotANumber.Title"), JOptionPane.WARNING_MESSAGE);
    }

    private sealed interface ModifiedValue {
        public record NumDouble(double value) implements ModifiedValue {
        }
        
        public record Limit(boolean belongsToLeft) implements ModifiedValue {
        }
        
        static @Nullable ModifiedValue of(Object value) {
            if (DiscretizeTablePanel.getValueAsDouble(value) instanceof Double newDouble && !newDouble.isNaN()) {
                return new NumDouble(newDouble);
            }
            if (value instanceof String newString) {
                return switch (newString) {
                    case "(", "]" -> new Limit(true);
                    case "[", ")" -> new Limit(false);
                    case null, default -> null;
                };
            }
            return null;
        }
    }
    
    private static void correctLimits(int from, double[] currentLimits, boolean[] currentBelongsToLeft, double precision, int limitsIndex) {
        while (from + 1 < currentLimits.length && currentLimits[from] >= currentLimits[from + 1]) {
            if (!currentBelongsToLeft[from] && currentBelongsToLeft[from + 1]) {
                currentLimits[from + 1] = currentLimits[from];
            } else {
                if (from + 1 == currentLimits.length - 1) {
                    currentLimits[from + 1] = Double.POSITIVE_INFINITY;
                    break;
                }
                currentLimits[from + 1] = currentLimits[from] + precision;
            }
            from++;
        }
        // previous limits
        int k = limitsIndex;
        while (k - 1 >= 0 && currentLimits[k] <= currentLimits[k - 1]) {
            if (currentBelongsToLeft[k] && !currentBelongsToLeft[k - 1]) {
                currentLimits[k - 1] = currentLimits[k];
            } else {
                if (k - 1 == 0) {
                    currentLimits[k - 1] = Double.NEGATIVE_INFINITY;
                    break;
                }
                currentLimits[k - 1] = currentLimits[k] - precision;
            }
            k--;
        }
        for (int m = 0; m < currentLimits.length; m++) {
            if (currentLimits[m] != Double.POSITIVE_INFINITY && currentLimits[m] != Double.NEGATIVE_INFINITY) {
                currentLimits[m] = Util.roundWithPrecision(currentLimits[m], Double.toString(precision));
            }
        }
    }
    
    /**
     * Returns the value as a number: a {@code Double} as it is, a text with the infinity sign as an infinity, and any
     * other text as the number it writes; null when it is none of these.
     */
    public static @Nullable Double getValueAsDouble(Object value) {
        return switch (value) {
            case Double val -> val;
            case String str -> {
                if (str.equals(DiscretizeTablePanel.POSITIVE_INFINITY) || str.equals(DiscretizeTablePanel.INFINITY)) {
                    yield Double.POSITIVE_INFINITY;
                }
                if (str.equals(DiscretizeTablePanel.NEGATIVE_INFINITY)) {
                    yield Double.NEGATIVE_INFINITY;
                }
                try {
                    yield Double.valueOf(str);
                } catch (NumberFormatException _) {
                    yield null;
                }
            }
            case null, default -> null;
        };
    }
    
    /**
     * Enables or disables the button to add a state; disabling it also disables those to remove and to move states.
     */
    public void setEnablePanelButton(boolean b) {
        addValueButton.setEnabled(b);
        if (!b) {
            upValueButton.setEnabled(false);
            downValueButton.setEnabled(false);
            removeValueButton.setEnabled(false);
        }
    }
    
    public void setVisibleButtonPanel(boolean b) {
        getButtonPanel().setVisible(b);
    }
    
    @Override public void mouseClicked(MouseEvent e) {
        int row = valuesTable.rowAtPoint(e.getPoint(), e.getSource());
        int column = valuesTable.columnAtPoint(e.getPoint(), e.getSource());
        Variable variable = node.getVariable();
        if (variable.getVariableType() == VariableType.NUMERIC
                || variable.getVariableType() == VariableType.DISCRETIZED) {
            if (column == DiscretizeTablePanel.LOWER_BOUND_SYMBOL_COLUMN_INDEX || column == DiscretizeTablePanel.UPPER_BOUND_SYMBOL_COLUMN_INDEX) {
                try {
                    changeLimitIntervalDiscretize(row, column, e.getSource());
                } catch (WrongIntervalException.InfinityInIntervalNotAllowed |
                         WrongIntervalException.LimitsValuesAreWrong ex) {
                    throw new UnrecoverableException(ex);
                } catch (DoEditException ex) {
                    throw new UnreachableException(ex);
                }
            } else if (column == DiscretizeTablePanel.LOWER_BOUND_VALUE_COLUMN_INDEX || column == DiscretizeTablePanel.UPPER_BOUND_VALUE_COLUMN_INDEX) {
                // infinity buttons management
                int numIntervals = variable.getPartitionedInterval().getNumSubintervals();
                
                boolean showNegInfinity = (column == DiscretizeTablePanel.LOWER_BOUND_VALUE_COLUMN_INDEX) && (
                        isUpMonotony() ? row == numIntervals - 1 : row == 0
                );
                boolean showInfinity = (column == DiscretizeTablePanel.UPPER_BOUND_VALUE_COLUMN_INDEX) && (
                        isUpMonotony() ? row == 0 : row == numIntervals - 1
                );
                getNegativeInfinityButton().setVisible(showNegInfinity);
                getNegativeInfinityButton().setEnabled(showNegInfinity);
                getPositiveInfinityButton().setVisible(showInfinity);
                getPositiveInfinityButton().setEnabled(showInfinity);
            }
        }
    }
    
    @Override public void mouseEntered(MouseEvent e) {
    }
    
    @Override public void mouseExited(MouseEvent e) {
    }
    
    @Override public void mousePressed(MouseEvent e) {
    }
    
    @Override public void mouseReleased(MouseEvent e) {
    }
    
    private void propagateNodeStateEditRelatedVariables(StateAction stateAction, int selectedRow, String option) throws DoEditException {
        // First we get the nodes in the same time slide as the node currently being edited
        List<Node> nodeRelatedNodes = TemporalNetOperations.getRelatedNodesOtherTimeSlices(node);
        // We create a variable to store the edit of the related node
        NodeStateEdit nodeStateEdit;
        // We iterate the related nodes, if any
        if (nodeRelatedNodes != null) {
            if (!nodeRelatedNodes.isEmpty()) {
                for (Node relatedNode : nodeRelatedNodes) {
                    // we create the edit for the realted node
                    nodeStateEdit = new NodeStateEdit(relatedNode, stateAction, selectedRow, option);
                    // and we perform the edit
                    ProbNet probNet = relatedNode.getProbNet();
                    nodeStateEdit.executeEdit();
                }
            }
        }
    }
    
    private void propagateNodePartitionedIntervalEditRelatedVariables(StateAction stateAction, int selectedRow,
                                                                      boolean option) throws DoEditException {
        // First we get the nodes in the same time slide as the node currently being edited
        List<Node> nodeRelatedNodes = TemporalNetOperations.getRelatedNodesOtherTimeSlices(node);
        // We create a variable to store the edit of the related node
        NodePartitionedIntervalEdit nodePartitionedIntervalEdit;
        // We iterate the related nodes, if any
        if (nodeRelatedNodes != null) {
            if (!nodeRelatedNodes.isEmpty()) {
                for (Node relatedNode : nodeRelatedNodes) {
                    // we create the edit for the realted node
                    nodePartitionedIntervalEdit = new NodePartitionedIntervalEdit(relatedNode, stateAction,
                                                                                  selectedRow, option);
                    // and we perform the edit
                    ProbNet probNet = relatedNode.getProbNet();
                    nodePartitionedIntervalEdit.executeEdit();
                }
            }
        }
        
    }
    
    /**
     * Renderer that shows the symbol of a bound of an interval as a combo box with that symbol selected.
     *
     * @author Alberto Ruiz
     */
    public static class DiscretizeComboBoxRenderer extends JComboBox<String> implements TableCellRenderer {
        private static final long serialVersionUID = 1L;
        
        public DiscretizeComboBoxRenderer(String[] items) {
            super(items);
        }
        
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            if (isSelected) {
                setForeground(table.getSelectionForeground());
                super.setBackground(table.getSelectionBackground());
            } else {
                setForeground(table.getForeground());
                setBackground(table.getBackground());
            }
            // Select the current value
            setSelectedItem(value);
            return this;
        }
    }
    
}
