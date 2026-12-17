package ru.documents.register.ui;

import ru.documents.register.document.DocumentType;
import ru.documents.register.document.persistence.StoredDocument;
import ru.documents.register.document.service.DocumentService;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

public final class RegisterFrame extends JFrame {
    private static final Border CELL_PADDING = BorderFactory.createEmptyBorder(0, 12, 0, 12);
    private static final Border FOCUSED_CELL = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BLUE), BorderFactory.createEmptyBorder(0, 11, 0, 11));

    private final DocumentService service;
    private final RegisterTableModel model = new RegisterTableModel();
    private final JTable table = new JTable(model) {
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
    };
    private final JLabel count = Theme.label("", 13, Font.PLAIN, Theme.MUTED);
    private final JLabel status = Theme.label(" ", 13, Font.PLAIN, Theme.MUTED);
    private final JButton load = Theme.action("Загрузить из файла", Theme.NAV_ACTION, Theme.NAV_TEXT, Theme.NAV_ACTION);
    private final JButton save = Theme.action("Сохранить в файл", Theme.NAV_ACTION, Theme.NAV_TEXT, Theme.NAV_ACTION);
    private final JButton exit = Theme.action("Выход", Theme.NAV, Theme.NAV_TEXT, new Color(0x40516F));
    private final JButton view = Theme.action("Просмотр", Theme.SURFACE, Theme.BLUE, Theme.LINE);
    private final JButton delete = Theme.action("Удалить отмеченные", Theme.SURFACE, Theme.DANGER, Theme.LINE);
    private final List<JButton> createButtons = new ArrayList<>();
    private final CardLayout contentCards = new CardLayout();
    private final JPanel listContent = new JPanel(contentCards);
    private boolean busy;
    private File lastDirectory;

    public RegisterFrame(DocumentService service, List<StoredDocument> entries) {
        super("Реестр документов");
        this.service = service;
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(880, 560));
        setSize(1100, 708);
        setLocationRelativeTo(null);
        configureTable();

        var content = new JPanel(new BorderLayout());
        content.add(sidebar(), BorderLayout.WEST);
        content.add(workspace(), BorderLayout.CENTER);
        setContentPane(content);

        view.addActionListener(event -> showCurrent());
        save.addActionListener(event -> saveCurrent());
        load.addActionListener(event -> importDocument());
        delete.addActionListener(event -> deleteChecked());
        model.addTableModelListener(event -> refreshControls());
        table.getSelectionModel().addListSelectionListener(event -> refreshControls());
        model.load(entries);
        if (!entries.isEmpty()) {
            selectRow(0);
        }
        refreshControls();
    }

    private JPanel sidebar() {
        var panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(Theme.NAV);
        panel.setPreferredSize(new Dimension(224, 0));
        panel.setBorder(BorderFactory.createEmptyBorder(31, 23, 24, 23));

        var brand = Theme.label("Реестр", 23, Font.BOLD, Color.WHITE);
        brand.setIcon(Theme.glyph("REGISTER", Theme.BLUE, Color.WHITE, 37));
        brand.setIconTextGap(10);
        panel.add(brand);
        panel.add(Box.createVerticalStrut(49));
        panel.add(Theme.label("Файлы", 13, Font.BOLD, Theme.NAV_TEXT));
        panel.add(Box.createVerticalStrut(13));
        addSidebarButton(panel, load);
        panel.add(Box.createVerticalStrut(8));
        addSidebarButton(panel, save);
        panel.add(Box.createVerticalGlue());

        exit.addActionListener(event -> dispatchEvent(new java.awt.event.WindowEvent(this,
                java.awt.event.WindowEvent.WINDOW_CLOSING)));
        addSidebarButton(panel, exit);
        return panel;
    }

    private void addSidebarButton(JPanel panel, JButton button) {
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, button.getPreferredSize().height));
        panel.add(button);
    }

    private JPanel workspace() {
        var panel = new JPanel(new BorderLayout(0, 19));
        panel.setBackground(Theme.BACKGROUND);
        panel.setBorder(BorderFactory.createEmptyBorder(28, 29, 17, 29));

        var header = new JPanel(new BorderLayout(0, 19));
        header.setOpaque(false);
        header.add(Theme.label("Документы", 34, Font.BOLD, Theme.INK), BorderLayout.NORTH);

        var actions = new JPanel(new BorderLayout(0, 8));
        actions.setOpaque(false);
        actions.add(Theme.label("Создать документ", 13, Font.BOLD, Theme.MUTED), BorderLayout.NORTH);
        var tiles = new JPanel(new GridLayout(1, 0, 9, 0));
        tiles.setOpaque(false);
        tiles.add(createTile(DocumentType.INVOICE, new Color(0xE7EEFF), Theme.BLUE));
        tiles.add(createTile(DocumentType.PAYMENT, new Color(0xDEF3EC), new Color(0x156950)));
        tiles.add(createTile(DocumentType.PAYMENT_REQUEST, new Color(0xF0E7FF), new Color(0x6744AE)));
        actions.add(tiles);
        header.add(actions, BorderLayout.CENTER);
        panel.add(header, BorderLayout.NORTH);
        panel.add(documentList(), BorderLayout.CENTER);
        panel.add(status, BorderLayout.SOUTH);
        return panel;
    }

    private JButton createTile(DocumentType type, Color fill, Color ink) {
        var tile = Theme.action(type.label(), Theme.SURFACE, Theme.INK, Theme.LINE);
        tile.setIcon(Theme.glyph(type.name(), fill, ink, 34));
        tile.setIconTextGap(9);
        tile.setHorizontalAlignment(SwingConstants.LEFT);
        tile.setPreferredSize(new Dimension(150, 61));
        tile.setToolTipText("Создать документ «" + type.label() + "»");
        tile.addActionListener(event -> DocumentDialogs.create(this, type, service, stored -> {
            append(stored);
            status.setText("Документ создан.");
        }));
        createButtons.add(tile);
        return tile;
    }

    private JPanel documentList() {
        var list = new JPanel(new BorderLayout());
        list.setBackground(Theme.SURFACE);
        list.setBorder(BorderFactory.createLineBorder(Theme.LINE));

        var bar = new JPanel(new BorderLayout(10, 0));
        bar.setBackground(Theme.SURFACE);
        bar.setBorder(BorderFactory.createEmptyBorder(13, 15, 13, 12));
        var heading = new JPanel(new BorderLayout(0, 3));
        heading.setOpaque(false);
        heading.add(Theme.label("Список документов", 16, Font.BOLD, Theme.INK), BorderLayout.NORTH);
        heading.add(count, BorderLayout.CENTER);
        bar.add(heading, BorderLayout.CENTER);

        var tools = new JPanel(new FlowLayout(FlowLayout.RIGHT, 7, 0));
        tools.setOpaque(false);
        tools.add(view);
        tools.add(delete);
        bar.add(tools, BorderLayout.EAST);
        list.add(bar, BorderLayout.NORTH);

        var scroll = new JScrollPane(table);
        scroll.getViewport().setBackground(Theme.SURFACE);
        scroll.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.LINE));
        listContent.add(scroll, "rows");
        listContent.add(emptyState(), "empty");
        list.add(listContent);
        return list;
    }

    private JPanel emptyState() {
        var panel = new JPanel(new GridBagLayout());
        panel.setBackground(Theme.SURFACE);
        panel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.LINE));
        var message = new JPanel();
        message.setOpaque(false);
        message.setLayout(new BoxLayout(message, BoxLayout.Y_AXIS));
        var icon = new JLabel(Theme.glyph("REGISTER", Theme.SELECTED, Theme.BLUE, 57));
        var title = Theme.label("В реестре пока нет документов", 17, Font.BOLD, Theme.INK);
        var hint = Theme.label("Создайте первый документ или загрузите его из файла.", 13, Font.PLAIN, Theme.MUTED);
        for (JLabel item : List.of(icon, title, hint)) {
            item.setAlignmentX(Component.CENTER_ALIGNMENT);
            message.add(item);
            message.add(Box.createVerticalStrut(9));
        }
        panel.add(message);
        return panel;
    }

    private void configureTable() {
        table.getAccessibleContext().setAccessibleName("Документы в реестре");
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(40);
        table.setFont(Theme.font(14, Font.PLAIN));
        table.setForeground(Theme.INK);
        table.setGridColor(Theme.LINE);
        table.setShowVerticalLines(false);
        table.setSelectionBackground(Theme.SELECTED);
        table.setSelectionForeground(Theme.INK);
        table.setFillsViewportHeight(true);
        var header = table.getTableHeader();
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
        var columns = table.getColumnModel();
        columns.getColumn(0).setMinWidth(76);
        columns.getColumn(0).setMaxWidth(84);
        columns.getColumn(1).setPreferredWidth(380);
        columns.getColumn(2).setPreferredWidth(140);
        columns.getColumn(3).setPreferredWidth(122);
        var textRenderer = new DefaultTableCellRenderer();
        textRenderer.putClientProperty("html.disable", true);
        table.setDefaultRenderer(String.class, textRenderer);
        var amountRenderer = new DefaultTableCellRenderer();
        amountRenderer.setHorizontalAlignment(SwingConstants.RIGHT);
        columns.getColumn(3).setCellRenderer(amountRenderer);

        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (SwingUtilities.isLeftMouseButton(event) && event.getClickCount() == 2
                        && table.rowAtPoint(event.getPoint()) >= 0 && table.columnAtPoint(event.getPoint()) > 0) {
                    showCurrent();
                }
            }
        });
        bindTableKey(KeyEvent.VK_ENTER, "viewDocument", this::showCurrent);
        bindTableKey(KeyEvent.VK_SPACE, "markDocument", () -> {
            int row = table.getSelectedRow();
            if (row >= 0 && !busy) {
                finishEditing();
                model.setValueAt(!Boolean.TRUE.equals(model.getValueAt(row, 0)), row, 0);
            }
        });
    }

    private void bindTableKey(int key, String name, Runnable operation) {
        table.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(key, 0), name);
        table.getActionMap().put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                operation.run();
            }
        });
    }

    private StoredDocument current() {
        int row = table.getSelectedRow();
        return row < 0 || row >= model.getRowCount() ? null : model.row(row);
    }

    private void showCurrent() {
        var selected = current();
        if (selected != null && !busy) {
            DocumentDialogs.view(this, selected.document());
        }
    }

    private JFileChooser fileChooser(String title) {
        var chooser = new JFileChooser(lastDirectory);
        chooser.setDialogTitle(title);
        chooser.setFileFilter(new FileNameExtensionFilter("Текстовые документы (*.txt)", "txt"));
        return chooser;
    }

    private void saveCurrent() {
        var selected = current();
        if (selected == null) {
            return;
        }
        var chooser = fileChooser("Сохранить документ");
        String number = selected.document().header().number().replaceAll("[^\\p{L}\\p{N}._-]", "_");
        String fileName = number.substring(0, Math.min(60, number.length()));
        chooser.setSelectedFile(new File(chooser.getCurrentDirectory(), "Документ-" + fileName + ".txt"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        lastDirectory = chooser.getCurrentDirectory();
        var file = chooser.getSelectedFile().toPath();
        if (Files.exists(file) && !confirm("Файл уже существует. Заменить его?", "Сохранить документ", "Заменить")) {
            return;
        }
        runOperation("Сохраняем документ…", () -> {
            service.exportFile(selected.id(), file);
            return file.getFileName();
        }, name -> status.setText("Сохранено в «" + name + "»."));
    }

    private void importDocument() {
        var chooser = fileChooser("Загрузить документ");
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        lastDirectory = chooser.getCurrentDirectory();
        runOperation("Загружаем документ…", () -> service.importFile(chooser.getSelectedFile().toPath()), stored -> {
            append(stored);
            status.setText("Документ загружен из файла.");
        });
    }

    private void deleteChecked() {
        finishEditing();
        var ids = model.checked();
        if (ids.isEmpty() || !confirm("Удалить отмеченные документы (" + ids.size() + ")?",
                "Удаление документов", "Удалить")) {
            return;
        }
        var previous = current();
        int previousIndex = table.getSelectedRow();
        runOperation("Удаляем документы…", () -> service.delete(ids), removed -> {
            model.remove(ids);
            if (model.getRowCount() > 0) {
                int next = Math.clamp(previousIndex, 0, model.getRowCount() - 1);
                if (previous != null && !ids.contains(previous.id())) {
                    for (int row = 0; row < model.getRowCount(); row++) {
                        if (model.row(row).id() == previous.id()) {
                            next = row;
                            break;
                        }
                    }
                }
                selectRow(next);
            }
            status.setText("Удалено: " + removed + ".");
        });
    }

    private boolean confirm(String message, String title, String action) {
        String[] options = {action, "Отмена"};
        return JOptionPane.showOptionDialog(this, message, title, JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE, null, options, options[1]) == 0;
    }

    private void append(StoredDocument stored) {
        model.append(stored);
        selectRow(model.getRowCount() - 1);
    }

    private void selectRow(int row) {
        table.getSelectionModel().setSelectionInterval(row, row);
        table.scrollRectToVisible(table.getCellRect(row, 1, true));
    }

    private void finishEditing() {
        if (table.isEditing()) {
            table.getCellEditor().stopCellEditing();
        }
    }

    private <T> void runOperation(String working, Callable<T> operation, Consumer<T> success) {
        busy = true;
        status.setText(working);
        refreshControls();
        UiTask.run(this, operation, success, () -> {
            busy = false;
            if (working.equals(status.getText())) {
                status.setText("Операция не завершена.");
            }
            refreshControls();
        });
    }

    private void refreshControls() {
        int total = model.getRowCount();
        int marked = model.checked().size();
        count.setText("%d %s%s".formatted(total, pluralDocuments(total),
                marked > 0 ? "   •   Отмечено: " + marked : ""));
        contentCards.show(listContent, total > 0 ? "rows" : "empty");
        boolean hasCurrent = current() != null;
        table.setEnabled(!busy);
        exit.setEnabled(!busy);
        setDefaultCloseOperation(busy ? WindowConstants.DO_NOTHING_ON_CLOSE : WindowConstants.DISPOSE_ON_CLOSE);
        view.setEnabled(!busy && hasCurrent);
        save.setEnabled(!busy && hasCurrent);
        load.setEnabled(!busy);
        delete.setEnabled(!busy && marked > 0);
        createButtons.forEach(button -> button.setEnabled(!busy));
    }

    private String pluralDocuments(int count) {
        if (count % 100 >= 11 && count % 100 <= 14) {
            return "документов";
        }
        return switch (count % 10) {
            case 1 -> "документ";
            case 2, 3, 4 -> "документа";
            default -> "документов";
        };
    }
}
