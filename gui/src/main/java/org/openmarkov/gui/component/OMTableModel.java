package org.openmarkov.gui.component;

import io.github.jorgericovivas.rust_essentials.tuples.Tuple2Record;
import io.github.jorgericovivas.rust_essentials.tuples.Tuples;
import org.jetbrains.annotations.NotNull;
import org.openmarkov.java.cloneUtils.CloneUtils;

import javax.swing.table.DefaultTableModel;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.Vector;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Table model that can be split by columns into two new models, whose cells can be made editable or not one by one or
 * through rules, and whose new values can be transformed before they are stored.
 */
public class OMTableModel extends DefaultTableModel {
    
    /**
     * Whether the model has column names: when true, {@link #split(int)} and {@link #copyFromModel(OMTableModel)}
     * keep them, and {@link #construct(boolean, Stream)} takes them from the first row.
     */
    public boolean firstColumnIsHeader;
    
    public OMTableModel(Object[][] body, Object[] head, boolean firstColumnIsHeader) {
        super(body, head);
        this.firstColumnIsHeader = firstColumnIsHeader;
        this.cellEditability = new HashMap<>();
        this.editabilityChecker = new ArrayList<>();
        this.mapValues = new ArrayList<>();
    }
    
    /**
     * Splits the model into two new models, one with the columns before {@code columnSplit} and one with the rest. The
     * new models copy the cells and the column names, but not the editability or the transformations of values.
     */
    public @NotNull Tuple2Record<OMTableModel, OMTableModel> split(int columnSplit) {
        var rows = new Vector<>(this.getDataVector());
        if (this.firstColumnIsHeader) {
            rows.addFirst(this.columnIdentifiers);
        }
        OMTableModel left = OMTableModel.construct(this.firstColumnIsHeader, rows
                .stream()
                .map(vec -> vec.subList(0, columnSplit)
                               .stream()));
        OMTableModel right = OMTableModel.construct(this.firstColumnIsHeader, rows
                .stream()
                .map(vec -> vec.subList(columnSplit, vec.size())
                               .stream()));
        return Tuples.record(
                left,
                right
        );
    }
    
    /**
     * Builds a model from rows, as {@link #construct(boolean, Stream)} does.
     */
    public static OMTableModel construct(boolean firstColumnIsHeader, Vector<Vector<Object>> vector) {
        return OMTableModel.construct(firstColumnIsHeader, vector.stream().map(Collection::stream));
    }
    
    /**
     * Builds a model from rows, as {@link #construct(boolean, Stream)} does.
     */
    public static OMTableModel construct(boolean firstColumnIsHeader, Object[][] rows) {
        return OMTableModel.construct(firstColumnIsHeader, Arrays.stream(rows).map(Arrays::stream));
    }
    
    /**
     * Builds a model from rows; rows shorter than the longest are filled with null.
     *
     * @param firstColumnIsHeader if true, the first row gives the names of the columns
     */
    public static OMTableModel construct(boolean firstColumnIsHeader, Stream<Stream<Object>> rows) {
        var rowsList = new ArrayList<>(rows.map(Stream::toList).map(ArrayList::new).toList());
        var maxRowCount = rowsList.stream().mapToInt(ArrayList::size).max().orElse(0);
        for (var row : rowsList) {
            while (row.size() < maxRowCount) {
                row.addLast(null);
            }
        }
        var header = firstColumnIsHeader ? rowsList.removeFirst() : new ArrayList<>();
        while (header.size() < maxRowCount) {
            header.addLast(null);
        }
        Object[][] body = rowsList.stream().map(r -> r.toArray(Object[]::new)).toArray(Object[][]::new);
        Object[] head = header.toArray(Object[]::new);
        return new OMTableModel(body, head, firstColumnIsHeader);
    }
    
    public static OMTableModel emptyModel(){
        return OMTableModel.construct(false, Stream.empty());
    }
    
    private static final List<Class<?>> SPECIALLY_HANDLED_CLASSES = java.util.List.of(Boolean.class, Integer.class, Double.class, String.class);
    
    /**
     * Returns the class of the first value of the column that is not null when it is {@code Boolean},
     * {@code Integer}, {@code Double} or {@code String}, so that the table uses their renderers and editors;
     * otherwise, the class that {@link DefaultTableModel} gives.
     */
    @Override public Class<?> getColumnClass(int columnIndex) {
        Class<?> columnClass = super.getColumnClass(columnIndex);
        if (columnIndex >= this.getColumnCount()) {
            return columnClass;
        }
        Object firstValue = IntStream.range(0, this.getRowCount())
                                     .mapToObj(i -> this.getValueAt(i, columnIndex))
                                     .filter(Objects::nonNull)
                                     .findFirst()
                                     .orElse(null);
        if (firstValue != null) {
            var valueClass = firstValue.getClass();
            for (var clazz : SPECIALLY_HANDLED_CLASSES) {
                if (clazz.isAssignableFrom(valueClass)) {
                    return clazz;
                }
            }
        }
        return columnClass;
    }
    
    /**
     * Returns the names of the columns; the vector is that of the model, not a copy.
     */
    public Vector getColumnIdentifiers() {
        return this.columnIdentifiers;
    }
    
    /**
     * Puts in this model the rows, the column names (when {@code baseModel} has them), the editability and the
     * transformations of values of {@code baseModel}. The rows are shared with {@code baseModel}, not copied.
     */
    public void copyFromModel(OMTableModel baseModel) {
        Vector<String> columnHeaders = new Vector<>();
        if (baseModel.firstColumnIsHeader) {
            for (int i = 0; i < baseModel.getColumnCount(); i++) {
                columnHeaders.add(baseModel.getColumnName(i));
            }
        }
        Vector<Vector> data = new Vector<>(baseModel.getDataVector());
        this.setDataVector(data, columnHeaders);
        this.firstColumnIsHeader = baseModel.firstColumnIsHeader;
        
        this.cellEditability.clear();
        this.cellEditability.putAll(CloneUtils.safeClone(baseModel.cellEditability));
        
        this.editabilityChecker.clear();
        this.editabilityChecker.addAll(baseModel.editabilityChecker);
        
        this.mapValues.clear();
        this.mapValues.addAll(baseModel.mapValues);
    }
    
    
    private HashMap<Integer, HashMap<Integer, Boolean>> cellEditability;
    
    /**
     * Sets whether one cell is editable; the rules added with
     * {@link #addEditabilityChecker(BiFunction)} take precedence.
     */
    public void setEditabilityOfCell(int row, int column, boolean editable) {
        if (!cellEditability.containsKey(row)) {
            cellEditability.put(row, new HashMap<>());
        }
        cellEditability.get(row).put(column, editable);
    }
    
    /**
     * Removes the editability set for one cell with {@link #setEditabilityOfCell(int, int, boolean)}, only if it is
     * {@code editable}.
     */
    public void removeEditabilityOfCell(int row, int column, boolean editable) {
        if (!cellEditability.containsKey(row)) {
            return;
        }
        cellEditability.get(row).remove(column, editable);
    }
    
    /**
     * Returns the answer of the first rule, in the order they were added, that is not
     * {@link Editability#UNSPECIFIED}; if there is none, the editability set for the cell; if none was set, true.
     */
    @Override public boolean isCellEditable(int row, int column) {
        for (var checker : this.editabilityChecker) {
            var editability = checker.apply(row, column);
            if (editability == Editability.EDITABLE) {
                return true;
            }
            if (editability == Editability.NON_EDITABLE) {
                return false;
            }
        }
        if (this.cellEditability.get(row) instanceof HashMap<Integer, Boolean> rowMap && rowMap.get(column) instanceof Boolean editability) {
            return editability;
        }
        return super.isCellEditable(row, column);
    }
    
    private final List<BiFunction<Integer, Integer, Editability>> editabilityChecker;
    
    /**
     * Adds a rule that tells, from the row and the column, whether a cell is editable.
     */
    public void addEditabilityChecker(BiFunction<Integer, Integer, Editability> editabilityChecker) {
        this.editabilityChecker.add(editabilityChecker);
    }
    
    public void removeEditabilityChecker(BiFunction<Integer, Integer, Editability> editabilityChecker) {
        this.editabilityChecker.remove(editabilityChecker);
    }
    
    /**
     * Removes all the rules and the editability set for single cells, so that every cell is editable.
     */
    public void clearEditability() {
        this.editabilityChecker.clear();
        this.cellEditability.clear();
    }
    
    /**
     * Answer of a rule of editability; {@link #UNSPECIFIED} leaves the decision to the next rule.
     */
    public enum Editability {
        EDITABLE, NON_EDITABLE, UNSPECIFIED
    }
    
    private final List<MapValue> mapValues;
    
    /**
     * Stores the value as changed by the last transformation added with {@link #valuesAreMappedWith(MapValue)} whose
     * condition it meets; each condition and transformation receives the value as it was given.
     */
    @Override public void setValueAt(Object value, int row, int column) {
        var valInfo = new MapValue.NewValueInfo(value, row, column);
        for (var mapValue : this.mapValues) {
            if (mapValue.when.test(valInfo)) {
                value = mapValue.map.apply(valInfo);
            }
        }
        super.setValueAt(value, row, column);
    }
    
    /**
     * Adds a transformation of the values set in the cells.
     */
    public void valuesAreMappedWith(MapValue mapValue) {
        this.mapValues.add(mapValue);
    }
    
    /**
     * A transformation of the values set in the cells, applied only when its condition holds (always, by default).
     */
    public static class MapValue {
        /**
         * A value being set and the cell it goes to.
         */
        public record NewValueInfo(Object value, int row, int column) {
        }
        
        private @NotNull Predicate<NewValueInfo> when;
        private final @NotNull Function<NewValueInfo, Object> map;
        
        public MapValue(@NotNull Function<NewValueInfo, Object> map) {
            this.map = map;
            this.when = _ -> true;
        }
        
        /**
         * Sets the condition under which the transformation applies, and returns this transformation.
         */
        public MapValue when(@NotNull Predicate<NewValueInfo> when) {
            this.when = when;
            return this;
        }
    }
}
