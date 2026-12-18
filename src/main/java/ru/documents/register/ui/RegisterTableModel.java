package ru.documents.register.ui;

import ru.documents.register.document.DocumentField;
import ru.documents.register.document.StoredDocument;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

final class RegisterTableModel extends AbstractTableModel {
    private static final Logger LOG = Logger.getLogger(RegisterTableModel.class.getName());
    private static final String[] COLUMNS = {"Отметка", "Наименование", "Пользователь", "Сумма"};
    private final List<StoredDocument> rows = new ArrayList<>();
    private final Set<Long> checked = new HashSet<>();

    void load(List<StoredDocument> entries) {
        rows.clear();
        rows.addAll(entries);
        checked.clear();
        fireTableDataChanged();
    }

    void append(StoredDocument entry) {
        rows.add(entry);
        int row = rows.size() - 1;
        fireTableRowsInserted(row, row);
    }

    void remove(Set<Long> ids) {
        rows.removeIf(row -> ids.contains(row.id()));
        checked.removeAll(ids);
        fireTableDataChanged();
    }

    StoredDocument row(int row) {
        return rows.get(row);
    }

    Set<Long> checked() {
        return Set.copyOf(checked);
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Class<?> getColumnClass(int column) {
        return column == 0 ? Boolean.class : String.class;
    }

    @Override
    public boolean isCellEditable(int row, int column) {
        return column == 0;
    }

    @Override
    public Object getValueAt(int row, int column) {
        var entry = rows.get(row);
        return switch (column) {
            case 0 -> checked.contains(entry.id());
            case 1 -> DocumentPresentation.name(entry.document());
            case 2 -> entry.document().header().user();
            case 3 -> DocumentPresentation.value(entry.document(), DocumentField.AMOUNT);
            default -> throw new IndexOutOfBoundsException(column);
        };
    }

    @Override
    public void setValueAt(Object value, int row, int column) {
        long id = rows.get(row).id();
        boolean marked = Boolean.TRUE.equals(value);
        boolean changed = marked ? checked.add(id) : checked.remove(id);
        if (changed) {
            LOG.log(Level.INFO, marked ? "Документ отмечен. ID: {0}." : "Отметка снята. ID: {0}.", id);
        }
        fireTableCellUpdated(row, column);
    }
}
