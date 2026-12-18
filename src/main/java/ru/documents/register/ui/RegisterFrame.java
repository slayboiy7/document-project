package ru.documents.register.ui;

import ru.documents.register.document.DocumentType;
import ru.documents.register.document.StoredDocument;
import ru.documents.register.document.service.DocumentService;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class RegisterFrame extends JFrame {
    private static final Logger LOG = Logger.getLogger(RegisterFrame.class.getName());

    private final DocumentService service;
    private final RegisterTableModel model = new RegisterTableModel();
    private final RegisterTable table = new RegisterTable(model, this::showCurrent);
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
            table.selectRow(0);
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

        exit.addActionListener(event -> {
            LOG.info("Запрошен выход из реестра.");
            dispatchEvent(new java.awt.event.WindowEvent(this, java.awt.event.WindowEvent.WINDOW_CLOSING));
        });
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

    private void showCurrent() {
        var selected = table.current();
        if (selected != null && !busy) {
            LOG.log(Level.INFO, "Открыт просмотр документа. ID: {0}.", selected.id());
            DocumentDialogs.view(this, selected.document());
            LOG.log(Level.INFO, "Просмотр документа закрыт. ID: {0}.", selected.id());
        }
    }

    private JFileChooser fileChooser(String title) {
        var chooser = new JFileChooser(lastDirectory);
        chooser.setDialogTitle(title);
        chooser.setFileFilter(new FileNameExtensionFilter("Текстовые документы (*.txt)", "txt"));
        return chooser;
    }

    private void saveCurrent() {
        var selected = table.current();
        if (selected == null) {
            return;
        }
        LOG.log(Level.INFO, "Запрошен экспорт документа. ID: {0}.", selected.id());
        var chooser = fileChooser("Сохранить документ");
        String number = selected.document().header().number().replaceAll("[^\\p{L}\\p{N}._-]", "_");
        String fileName = number.substring(0, Math.min(60, number.length()));
        chooser.setSelectedFile(new File(chooser.getCurrentDirectory(), "Документ-" + fileName + ".txt"));
        if (!fileSelected(chooser.showSaveDialog(this), "Экспорт")) {
            return;
        }
        lastDirectory = chooser.getCurrentDirectory();
        var file = chooser.getSelectedFile().toPath();
        if (Files.exists(file) && !confirm("Файл уже существует. Заменить его?", "Сохранить документ", "Заменить")) {
            LOG.info("Экспорт отменён при подтверждении замены файла.");
            return;
        }
        runOperation("экспорт документа", "Сохраняем документ…", () -> {
            service.exportFile(selected.id(), file);
            return file.getFileName();
        }, name -> {
            LOG.log(Level.INFO, "Документ экспортирован. ID: {0}.", selected.id());
            status.setText("Сохранено в «" + name + "».");
        });
    }

    private void importDocument() {
        LOG.info("Запрошен импорт документа.");
        var chooser = fileChooser("Загрузить документ");
        if (!fileSelected(chooser.showOpenDialog(this), "Импорт")) {
            return;
        }
        lastDirectory = chooser.getCurrentDirectory();
        runOperation("импорт документа", "Загружаем документ…", () -> service.importFile(chooser.getSelectedFile().toPath()), stored -> {
            append(stored);
            LOG.log(Level.INFO, "Документ импортирован. Тип: {0}, ID: {1}.",
                    new Object[]{stored.document().type().name(), stored.id()});
            status.setText("Документ загружен из файла.");
        });
    }

    private void deleteChecked() {
        table.finishEditing();
        var ids = model.checked();
        if (ids.isEmpty()) {
            return;
        }
        LOG.log(Level.INFO, "Запрошено удаление документов. Отмечено: {0}.", ids.size());
        if (!confirm("Удалить отмеченные документы (" + ids.size() + ")?", "Удаление документов", "Удалить")) {
            LOG.info("Удаление документов отменено.");
            return;
        }
        var previous = table.current();
        int previousIndex = table.getSelectedRow();
        runOperation("удаление документов", "Удаляем документы…", () -> service.delete(ids), removed -> {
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
                table.selectRow(next);
            }
            LOG.log(Level.INFO, "Документы удалены. Количество: {0}.", removed);
            status.setText("Удалено: " + removed + ".");
        });
    }

    private boolean fileSelected(int result, String action) {
        if (result == JFileChooser.APPROVE_OPTION) {
            return true;
        }
        if (result == JFileChooser.ERROR_OPTION) {
            LOG.log(Level.WARNING, "{0}: ошибка диалога выбора файла.", action);
        } else {
            LOG.log(Level.INFO, "{0} отменён в диалоге выбора файла.", action);
        }
        return false;
    }

    private boolean confirm(String message, String title, String action) {
        String[] options = {action, "Отмена"};
        return JOptionPane.showOptionDialog(this, message, title, JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE, null, options, options[1]) == 0;
    }

    private void append(StoredDocument stored) {
        model.append(stored);
        table.selectRow(model.getRowCount() - 1);
    }

    private <T> void runOperation(String action, String working, Callable<T> operation, Consumer<T> success) {
        busy = true;
        status.setText(working);
        refreshControls();
        UiTask.run(this, action, operation, success, () -> {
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
        boolean hasCurrent = table.current() != null;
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
