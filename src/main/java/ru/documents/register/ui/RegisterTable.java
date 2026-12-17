package ru.documents.register.ui;

import ru.documents.register.document.StoredDocument;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

final class RegisterTable extends JTable {
    private static final Border CELL_PADDING = BorderFactory.createEmptyBorder(0, 12, 0, 12);
    private static final Border FOCUSED_CELL = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BLUE), BorderFactory.createEmptyBorder(0, 11, 0, 11));

    private final RegisterTableModel model;

    RegisterTable(RegisterTableModel model, Runnable onView) {
        super(model);
        this.model = model;
        configureTable(onView);
    }

    @Override
    public void changeSelection(int row, int column, boolean toggle, boolean extend) {
        if (column == 0 && getSelectedRow() >= 0 && EventQueue.getCurrentEvent() instanceof MouseEvent) {
            return;
        }
        super.changeSelection(row, column, toggle, extend);
    }

    @Override
    public Component prepareRenderer(TableCellRenderer renderer, int row, int column) {
        Component cell = super.prepareRenderer(renderer, row, column);
        cell.setBackground(isRowSelected(row) ? Theme.SELECTED : Theme.SURFACE);
        if (cell instanceof JLabel label) {
            label.setBorder(hasFocus() && getSelectedRow() == row && column == 1
                    ? FOCUSED_CELL : CELL_PADDING);
        }
        return cell;
    }

    @Override
    public JToolTip createToolTip() {
        JToolTip tooltip = super.createToolTip();
        tooltip.putClientProperty("html.disable", true);
        return tooltip;
    }

    @Override
    public String getToolTipText(MouseEvent event) {
        int row = rowAtPoint(event.getPoint());
        int column = columnAtPoint(event.getPoint());
        return row >= 0 && column > 0 ? (String) getValueAt(row, column) : null;
    }

    private void configureTable(Runnable onView) {
        getAccessibleContext().setAccessibleName("Документы в реестре");
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setRowHeight(40);
        setFont(Theme.font(14, Font.PLAIN));
        setForeground(Theme.INK);
        setGridColor(Theme.LINE);
        setShowVerticalLines(false);
        setSelectionBackground(Theme.SELECTED);
        setSelectionForeground(Theme.INK);
        setFillsViewportHeight(true);
        var header = getTableHeader();
        header.setReorderingAllowed(false);
        var headerBorder = BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.LINE), CELL_PADDING);
        var headerRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                                                           boolean focused, int row, int column) {
                super.getTableCellRendererComponent(source, value, selected, focused, row, column);
                setFont(Theme.font(12, Font.BOLD));
                setForeground(Theme.MUTED);
                setBackground(Theme.BACKGROUND);
                setHorizontalAlignment(column == 3 ? SwingConstants.RIGHT : SwingConstants.LEFT);
                setBorder(headerBorder);
                return this;
            }
        };
        header.setDefaultRenderer(headerRenderer);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 33));
        var columns = getColumnModel();
        columns.getColumn(0).setMinWidth(76);
        columns.getColumn(0).setMaxWidth(84);
        columns.getColumn(1).setPreferredWidth(380);
        columns.getColumn(2).setPreferredWidth(140);
        columns.getColumn(3).setPreferredWidth(122);
        var textRenderer = new DefaultTableCellRenderer();
        textRenderer.putClientProperty("html.disable", true);
        setDefaultRenderer(String.class, textRenderer);
        var amountRenderer = new DefaultTableCellRenderer();
        amountRenderer.setHorizontalAlignment(SwingConstants.RIGHT);
        columns.getColumn(3).setCellRenderer(amountRenderer);

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (SwingUtilities.isLeftMouseButton(event) && event.getClickCount() == 2
                        && rowAtPoint(event.getPoint()) >= 0 && columnAtPoint(event.getPoint()) > 0) {
                    onView.run();
                }
            }
        });
        bindTableKey(KeyEvent.VK_ENTER, "viewDocument", onView);
        bindTableKey(KeyEvent.VK_SPACE, "markDocument", () -> {
            int row = getSelectedRow();
            if (row >= 0 && isEnabled()) {
                finishEditing();
                model.setValueAt(!Boolean.TRUE.equals(model.getValueAt(row, 0)), row, 0);
            }
        });
    }

    private void bindTableKey(int key, String name, Runnable operation) {
        getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(key, 0), name);
        getActionMap().put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                operation.run();
            }
        });
    }

    StoredDocument current() {
        int row = getSelectedRow();
        return row < 0 || row >= model.getRowCount() ? null : model.row(row);
    }

    void selectRow(int row) {
        getSelectionModel().setSelectionInterval(row, row);
        scrollRectToVisible(getCellRect(row, 1, true));
    }

    void finishEditing() {
        if (isEditing()) {
            getCellEditor().stopCellEditing();
        }
    }
}
