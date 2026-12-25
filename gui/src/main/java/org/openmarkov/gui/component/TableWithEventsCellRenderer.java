package org.openmarkov.gui.component;

import org.openmarkov.gui.configuration.GUIColors;

import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Renderer of the cells of the table of a {@code TableWithEvents} potential, which paints the header rows, the first
 * column and the cells of values with different colors.
 * @author cmyago
 * @version 2.0
 */
public class TableWithEventsCellRenderer extends DefaultTableCellRenderer {

	/**
	 * default serial ID
	 */
	private static final long serialVersionUID = 1L;
	private static final DecimalFormat formatter = new DecimalFormat("0.######", new DecimalFormatSymbols(Locale.US));
	/**
	 * to define the first editable row of the table
	 */
	protected int firstEditableRow;
	/**
	 * column of the whole table that is the first one of the table painted
	 */
	private final int firstColumn;

	public TableWithEventsCellRenderer(int firstEditableRow, int firstColumn) {
		this.firstEditableRow = firstEditableRow;
		this.firstColumn = firstColumn;
	}


	/**
	 * Paints the cell: gray backgrounds for the header rows (those above the first editable row) and for the first
	 * column of the whole table, a text color that changes from one header row to the next, and alternating row colors for the cells of
	 * values. Decimal numbers are written with at most six decimals.
	 */
	public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus,
												   int row, int column) {
		setHorizontalAlignment(SwingConstants.CENTER);
		setCellFonts(table, value, isSelected, hasFocus, row, column + firstColumn);
		setCellColors(table, value, isSelected, hasFocus, row, column + firstColumn);
		setCellBorders(table, value, isSelected, hasFocus, row, column);
		setMinimumSize(table, value, isSelected, hasFocus, row, column);
		if (value instanceof Double) {
			value = formatter.format(value);
		}
		return super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
	}



	private void setMinimumSize(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
	}

	/**
	 * set cell fonts
	 *
	 * @param table      - table where the cell is located
	 * @param value      - the value of the cell in edition
	 * @param isSelected - true if the cell is selected by the user
	 * @param hasFocus   - true if the cell has the focus by the user
	 * @param row        - row of the cell
	 * @param column     - column of the cell in the whole table
	 */
	private void setCellFonts(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
		Font sansboldFont = new Font("SansSerif", Font.BOLD, 30);
		Font sansFont = new Font("SansSerif", Font.PLAIN, 14);
		if ((column < ValuesTable.FIRST_EDITABLE_COLUMN) & (row < firstEditableRow)) {
			// PARENTS CELLS
			setFont(sansboldFont);
		}
		if ((column < ValuesTable.FIRST_EDITABLE_COLUMN) & (row >= firstEditableRow)) {
			// NODE STATES CELLS
			setFont(sansboldFont);
		}
		if ((column >= ValuesTable.FIRST_EDITABLE_COLUMN) & (row < firstEditableRow)) {
			// HEADER CELLS
			setFont(sansboldFont);
		}
		if ((column >= ValuesTable.FIRST_EDITABLE_COLUMN) & (row >= firstEditableRow)) {
			// DATA CELLS
			setFont(sansFont);
		}
	}

	/**
	 * set cell colors
	 *
	 * @param table      - table where the cell is located
	 * @param value      - the value of the cell in edition
	 * @param isSelected - true if the cell is selected by the user
	 * @param hasFocus   - true if the cell has the focus by the user
	 * @param row        - row of the cell
	 * @param column     - column of the cell in the whole table
	 */
	protected void setCellColors(JTable table, Object value, boolean isSelected, boolean hasFocus, int row,
			int column) {
		if ((column < ValuesTable.FIRST_EDITABLE_COLUMN) & (row < firstEditableRow)) {
			// PARENTS CELLS set alternate colors
			setBackground(GUIColors.Tables.HEADER_BACKGROUND.getColor());
			setForeground(GUIColors.Tables.HEADER_FOREGROUND_COLORS.get(row%GUIColors.Tables.HEADER_FOREGROUND_COLORS.size()).getColor());
		}
		if ((column < ValuesTable.FIRST_EDITABLE_COLUMN) & (row >= firstEditableRow)) {
			// NODE STATES CELLS
			setBackground(GUIColors.Tables.HEADER_BACKGROUND.getColor());
			setForeground(GUIColors.Tables.FROZEN_CELL_FOREGROUND.getColor());
		}
		if ((column >= ValuesTable.FIRST_EDITABLE_COLUMN) & (row < firstEditableRow)) {
			// HEADER CELLS
			setBackground(GUIColors.Tables.HEADER_BACKGROUND.getColor());
			setForeground(GUIColors.Tables.HEADER_FOREGROUND_COLORS.get(row%GUIColors.Tables.HEADER_FOREGROUND_COLORS.size()).getColor());
		}
		if ((column >= ValuesTable.FIRST_EDITABLE_COLUMN) && firstEditableRow >= 0 && (row >= firstEditableRow)) {
			ValuesTableCellRenderer.CellColor editableCellColor = GUIColors.Tables.EDITABLE_CELL_COLOR.getEditableCellColor(hasFocus && table.isCellEditable(row, column - firstColumn), row, column);
			setBackground(editableCellColor.background.getColor());
			setForeground(editableCellColor.foreground.getColor());
		}
	}

	/**
	 * set cell borders
	 *
	 * @param table      - table where the cell is located
	 * @param value      - the value of the cell in edition
	 * @param isSelected - true if the cell is selected by the user
	 * @param hasFocus   - true if the cell has the focus by the user
	 * @param row        - row of the cell
	 * @param column     - column of the cell
	 */
	private void setCellBorders(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
		setBorder(new LineBorder(Color.BLACK, 5));
		if (hasFocus) {
			setBorder(UIManager.getBorder("Table.focusCellHighlightBorder"));
		}
	}

	public int getFirstEditableRow() {
		return firstEditableRow;
	}

	public void setFirstEditableRow(int firstEditableRow) {
		this.firstEditableRow = firstEditableRow;
	}
}
