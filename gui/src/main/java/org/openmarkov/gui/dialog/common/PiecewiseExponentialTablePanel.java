package org.openmarkov.gui.dialog.common;

import org.openmarkov.core.model.network.potential.PiecewiseExponentialPotential;
import org.openmarkov.gui.loader.element.IconBind;

import javax.swing.GroupLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.border.TitledBorder;
import javax.swing.event.ListSelectionEvent;
import java.awt.event.ActionEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Table of the stretches of a {@link PiecewiseExponentialPotential}, titled "Life Table": one row per stretch, with
 * the time at which it starts and its probability or rate, and buttons to load the rows from a CSV file, add a row
 * and remove the selected one.
 */
public class PiecewiseExponentialTablePanel extends KeyTablePanel {

    /** Column of the time where each stretch starts; the first column is hidden. */
    private static final int TIME_COLUMN = 1;
    /** Column of the probability, or the rate, of each stretch. */
    private static final int VALUE_COLUMN = 2;

    /** Whether the values are rates instead of probabilities. */
    private boolean rates;

    protected JFileChooser chooser = new JFileChooser();
//    protected Pattern dataPattern = Pattern.compile(".*(\\d+)\\s*;\\s*(\\d+\\.?\\d*).*");
    /** A line of a data file: a time and a value, separated by a semicolon or a comma. */
    protected Pattern dataPattern = Pattern.compile("(\\d+\\.?\\d*)\\s*[;,]\\s*(\\d+\\.?\\d*)");
    protected JButton loadButton = null;

    public PiecewiseExponentialTablePanel(Object[][] data) {
        // The first column is hidden
        super(new String[]{"Hidden", "Time", "Probability"}, data, true, true, true, true);
        Object[][] newData = new Object[data.length][3];
//        for (int i = 0;  i< data.length ; i++) {
//            Object[] dataRow= data[i];
//            Arrays.parallelSetAll(newData[i], j->j==0?0:dataRow[j-1]);
//        }
        initialize();
        this.setBorder(new TitledBorder("Life Table"));

        chooser.setDialogTitle("Choose a CSV data file");
        chooser.setApproveButtonText("Load data");
    }

    protected JButton getLoadButton() {
        if (loadButton == null) {
            loadButton = new JButton();
            loadButton.setName("KeyTablePanel.loadButton");
            loadButton.setText("Load data file");
//			loadButton.setMnemonic(stringDatabase.getString("Up.Text.Mnemonic").charAt(0));
            loadButton.setIcon(IconBind.OPEN_ENABLED.icon());
            loadButton.setVisible(reorderable);
            loadButton.setEnabled(true);
            loadButton.addActionListener(this);
        }
        return loadButton;
    }

    /**
     * Returns the panel with the buttons to load a data file, add a row and remove the selected one, creating it the
     * first time. There are no buttons to move a row up or down: the stretches are saved in the order of their
     * times, whatever the order of the rows.
     */
    @Override
    protected JPanel getButtonPanel() {

        if (buttonPanel == null) {
            buttonPanel = new JPanel();
            buttonPanel.setName("KeyTablePanel.buttonPanel");
            final GroupLayout groupLayout = new GroupLayout((JComponent) buttonPanel);
            groupLayout.setHorizontalGroup(groupLayout.createParallelGroup(GroupLayout.Alignment.TRAILING).addGroup(
                    groupLayout.createSequentialGroup().addGroup(
                            groupLayout.createParallelGroup(GroupLayout.Alignment.TRAILING)
                                    .addComponent(getLoadButton(), GroupLayout.DEFAULT_SIZE, 62, Short.MAX_VALUE)
                                    .addComponent(getAddValueButton(), GroupLayout.Alignment.LEADING,
                                            GroupLayout.DEFAULT_SIZE, 62, Short.MAX_VALUE)
                                    .addComponent(getRemoveValueButton(), GroupLayout.Alignment.LEADING,
                                            GroupLayout.DEFAULT_SIZE, 62, Short.MAX_VALUE)).addContainerGap()));
            groupLayout.setVerticalGroup(groupLayout.createParallelGroup(GroupLayout.Alignment.LEADING).addGroup(
                    groupLayout.createSequentialGroup()
                            .addComponent(getLoadButton()).addGap(5, 5, 5)
                            .addComponent(getAddValueButton()).addGap(5, 5, 5)
                            .addComponent(getRemoveValueButton()).addGap(88, 88, 88)));
            buttonPanel.setLayout(groupLayout);
        }
        return buttonPanel;
    }

    /**
     * Invoked when an action occurs.
     *
     * @param e event information.
     */
    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource().equals(loadButton)) {
            actionPerformedLoadValues();
        } else super.actionPerformed(e);
    }

    /**
     * Asks the user for a CSV file and replaces the rows of the table with the lines of the file that match
     * {@link #dataPattern}; the other lines are ignored. Nothing changes, and the user is told, if two lines have the
     * same time or a value is out of range; nothing changes either if no line matches.
     */
    protected void actionPerformedLoadValues() {
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                Path dataFile = chooser.getSelectedFile().toPath();
                List<Double[]> data = new ArrayList<>();
                for (String line : Files.readAllLines(dataFile)) {
                    final Matcher matcher = dataPattern.matcher(line);
                    if (matcher.matches()) {
                        try {
                            data.add(new Double[]{
                                    0.0,
                                    Double.valueOf(matcher.group(1)),
                                    Double.valueOf(matcher.group(2))
                            });
                        } catch (NumberFormatException ignored) {
                            // Line matches dataPattern, but has an invalid number.
                            // This should not happen, but here we silently ignore that, just in case.
                        }
                    }
                }
                Set<Double> times = new HashSet<>();
                for (Double[] row : data) {
                    if (!times.add(row[TIME_COLUMN])) {
                        warnRepeatedTimeInFile(row[TIME_COLUMN]);
                        return;
                    }
                    if (!PiecewiseExponentialPotential.isValidValue(row[VALUE_COLUMN], rates)) {
                        warnValueOutOfRange(row[TIME_COLUMN], row[VALUE_COLUMN], rates);
                        return;
                    }
                }
                if (!data.isEmpty()) {
                    // Any better way to replace all rows?
                    while (tableModel.getRowCount() > 0) {
                        tableModel.removeRow(0);
                    }
                    for (Object[] row : data)
                        tableModel.addRow(row);
                }
            } catch (IOException e) {
                JOptionPane.showMessageDialog(this, "Could not load data: " + e.getMessage(), "Error loading data", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    /**
     * Invoked when the button 'add' is pressed: adds a row with value 0 and a time one more than the largest time in
     * the table, or 0 if there is none.
     */
    @Override
    protected void actionPerformedAddValue(ActionEvent e) {
        // A time no other row has, so that the new row does not replace a stretch when saving
        double nextTime = times(-1).stream().mapToDouble(Double::doubleValue).map(time -> time + 1).max().orElse(0);
        tableModel.addRow(new Object[]{0, nextTime, 0.0});
    }

    /**
     * Returns the table, creating it the first time. The table refuses a time or a value that is not a number, a
     * value out of range and a time that another row already has: the cell keeps its value and the user is told.
     */
    @Override
    public KeyTable getValuesTable() {
        if (valuesTable == null) {
            valuesTable = new KeyTable(getTableModel(), true, true, true) {
                @Override
                public void setValueAt(Object newValue, int row, int column, Object source) {
                    if ((column == TIME_COLUMN || column == VALUE_COLUMN) && number(newValue) == null) {
                        warnNotANumber();
                        return;
                    }
                    if (column == VALUE_COLUMN && !PiecewiseExponentialPotential.isValidValue(number(newValue), rates)) {
                        warnValueOutOfRange(tableModel.getValueAt(row, TIME_COLUMN), number(newValue), rates);
                        return;
                    }
                    if (column == TIME_COLUMN && times(row).contains(number(newValue))) {
                        warnRepeatedTime();
                        return;
                    }
                    super.setValueAt(newValue, row, column, source);
                }
            };
            valuesTable.setName("KeyTablePanel.valuesTable");
            valuesTable.onTables(omjTable -> omjTable.setListSelectionListener(this));
        }
        return valuesTable;
    }

    /**
     * Makes the values of the table rates, or probabilities, and titles their column so. Refused, and the user told, if
     * a value would be out of range.
     *
     * @return whether the values are now what was asked
     */
    public boolean setRates(boolean rates) {
        for (int row = 0; row < tableModel.getRowCount(); row++) {
            Double value = number(tableModel.getValueAt(row, VALUE_COLUMN));
            if (value != null && !PiecewiseExponentialPotential.isValidValue(value, rates)) {
                warnValueOutOfRange(tableModel.getValueAt(row, TIME_COLUMN), value, rates);
                return false;
            }
        }
        this.rates = rates;
        String title = stringDatabase.getString(rates ? "LifeTable.Columns.Rate" : "LifeTable.Columns.Probability");
        getValuesTable().onScrollableTable(scrollable -> {
            // The hidden column is not in the scrollable table
            scrollable.getColumnModel().getColumn(VALUE_COLUMN - 1).setHeaderValue(title);
            scrollable.getTableHeader().repaint();
        });
        return true;
    }

    /**
     * @param skippedRow a row whose time is left out, or -1
     *
     * @return the times of the rows that are numbers; the others are left out
     */
    private List<Double> times(int skippedRow) {
        List<Double> times = new ArrayList<>();
        for (int row = 0; row < tableModel.getRowCount(); row++) {
            Double time = number(tableModel.getValueAt(row, TIME_COLUMN));
            if (row != skippedRow && time != null) {
                times.add(time);
            }
        }
        return times;
    }

    /** Returns the number in a cell, or null if it is not a number. */
    private static Double number(Object value) {
        try {
            return value == null ? null : Double.valueOf(value.toString().strip());
        } catch (NumberFormatException notANumber) {
            return null;
        }
    }

    /**
     * Tells the user that the time was refused because another row already has it. Tests override it to silence the
     * dialog.
     */
    protected void warnRepeatedTime() {
        JOptionPane.showMessageDialog(this, stringDatabase.getString("RepeatedLifeTableTime.Text"),
                                      stringDatabase.getString("RepeatedLifeTableTime.Title"),
                                      JOptionPane.WARNING_MESSAGE);
    }

    /**
     * Tells the user that a time or a probability was refused because it is not a number. Tests override it to
     * silence the dialog.
     */
    protected void warnNotANumber() {
        JOptionPane.showMessageDialog(this, stringDatabase.getString("LifeTableValueNotANumber.Text"),
                                      stringDatabase.getString("LifeTableValueNotANumber.Title"),
                                      JOptionPane.WARNING_MESSAGE);
    }

    /**
     * Tells the user that {@code value}, in the stretch that starts at {@code time}, was refused because it is not a
     * probability between 0 and 1 or, if {@code rates}, a finite rate not below 0. Tests override it to silence the
     * dialog.
     */
    protected void warnValueOutOfRange(Object time, double value, boolean rates) {
        String message = rates ? "LifeTableRateOutOfRange" : "LifeTableProbabilityOutOfRange";
        JOptionPane.showMessageDialog(this, stringDatabase.getString(message + ".Text").formatted(time, value),
                                      stringDatabase.getString(message + ".Title"), JOptionPane.WARNING_MESSAGE);
    }

    /**
     * Tells the user that the data file was not loaded because more than one of its rows starts at {@code time}.
     * Tests override it to silence the dialog.
     */
    protected void warnRepeatedTimeInFile(double time) {
        JOptionPane.showMessageDialog(this, stringDatabase.getString("RepeatedLifeTableTimeInFile.Text").formatted(time),
                                      stringDatabase.getString("RepeatedLifeTableTimeInFile.Title"),
                                      JOptionPane.WARNING_MESSAGE);
    }

    /**
     * Invoked when the button 'remove' is pressed.
     */
    protected void actionPerformedRemoveValue(ActionEvent e) {
        int selectedRowIndex = valuesTable.getSelectedRow();
        if (selectedRowIndex > -1) tableModel.removeRow(selectedRowIndex);
    }

    /**
     * Invoked when the row selection changes.
     *
     * @param e selection event information.
     */
    public void valueChanged(ListSelectionEvent e) {
        removeValueButton.setEnabled(valuesTable.getRowCount() > 1 && valuesTable.getSelectedRow() != -1);
    }

}
