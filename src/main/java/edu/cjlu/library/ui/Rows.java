package edu.cjlu.library.ui;

import java.util.List;
import java.util.function.Function;
import javax.swing.table.AbstractTableModel;

final class Rows<T> extends AbstractTableModel {
    record Column<T>(String label, Class<?> type, Function<T, ?> value) {
    }

    private final List<Column<T>> columns;
    private List<T> entries = List.of();

    Rows(List<Column<T>> columns) {
        this.columns = List.copyOf(columns);
    }

    void replace(List<T> rows) {
        entries = List.copyOf(rows);
        fireTableDataChanged();
    }

    T get(int modelRow) {
        return entries.get(modelRow);
    }

    @Override public int getRowCount() {
        return entries.size();
    }

    @Override public int getColumnCount() {
        return columns.size();
    }

    @Override public String getColumnName(int column) {
        return columns.get(column).label();
    }

    @Override public Class<?> getColumnClass(int column) {
        return columns.get(column).type();
    }

    @Override public Object getValueAt(int row, int column) {
        return columns.get(column).value().apply(get(row));
    }
}
