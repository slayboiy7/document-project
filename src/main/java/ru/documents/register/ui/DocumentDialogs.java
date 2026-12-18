package ru.documents.register.ui;

import ru.documents.register.document.Document;
import ru.documents.register.document.DocumentField;
import ru.documents.register.document.DocumentType;
import ru.documents.register.document.StoredDocument;
import ru.documents.register.document.service.DocumentService;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

final class DocumentDialogs {
    private static final Logger LOG = Logger.getLogger(DocumentDialogs.class.getName());

    private DocumentDialogs() {}

    static void create(JFrame owner, DocumentType type, DocumentService service, Consumer<StoredDocument> onCreated) {
        LOG.log(Level.INFO, "Открыта форма создания документа. Тип: {0}.", type.name());
        var dialog = new JDialog(owner, "Новый документ", true);
        var body = body();
        var title = heading(type.label(), "Все поля обязательны.");
        body.add(title, BorderLayout.NORTH);

        var fields = new EnumMap<DocumentField, JTextField>(DocumentField.class);
        var grid = new JPanel(new GridLayout(0, 2, 14, 14));
        grid.setOpaque(false);
        for (DocumentField field : type.fields()) {
            var input = new JTextField(12);
            fields.put(field, input);
            input.setFont(Theme.font(14, Font.PLAIN));
            input.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.LINE),
                    BorderFactory.createEmptyBorder(8, 10, 8, 10)));
            if (field == DocumentField.DATE) {
                input.setText(DocumentPresentation.date(LocalDate.now()));
                input.setToolTipText("ДД.ММ.ГГГГ");
            }
            var label = Theme.label(field.label(), 13, Font.BOLD, Theme.INK);
            label.setLabelFor(input);
            var pair = new JPanel(new BorderLayout(0, 6));
            pair.setOpaque(false);
            pair.add(label, BorderLayout.NORTH);
            pair.add(input, BorderLayout.CENTER);
            grid.add(pair);
        }
        var fieldsPane = new JPanel(new BorderLayout());
        fieldsPane.setOpaque(false);
        fieldsPane.add(grid, BorderLayout.NORTH);
        var scroll = new JScrollPane(fieldsPane);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.SURFACE);
        body.add(scroll, BorderLayout.CENTER);

        var create = Theme.action("Создать", Theme.BLUE, Color.WHITE, Theme.BLUE);
        var cancel = Theme.action("Отмена", Theme.SURFACE, Theme.INK, Theme.LINE);
        Runnable logCancellation = () -> LOG.log(Level.INFO, "Создание документа отменено. Тип: {0}.", type.name());
        cancel.addActionListener(event -> {
            logCancellation.run();
            dialog.dispose();
        });
        dialog.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                if (cancel.isEnabled()) {
                    logCancellation.run();
                }
            }
        });
        var error = new JTextArea(2, 1);
        error.setEditable(false);
        error.setFocusable(false);
        error.setOpaque(false);
        error.setFont(Theme.font(13, Font.PLAIN));
        error.setForeground(Theme.DANGER);
        error.setLineWrap(true);
        error.setWrapStyleWord(true);
        var footer = new JPanel(new BorderLayout(0, 8));
        footer.setOpaque(false);
        footer.add(error, BorderLayout.NORTH);
        footer.add(actions(cancel, create), BorderLayout.SOUTH);
        body.add(footer, BorderLayout.SOUTH);

        create.addActionListener(event -> {
            LOG.log(Level.INFO, "Запрошено создание документа. Тип: {0}.", type.name());
            var input = new EnumMap<DocumentField, String>(DocumentField.class);
            fields.forEach((field, component) -> input.put(field, component.getText()));
            error.setText("Добавляем документ…");
            create.setEnabled(false);
            cancel.setEnabled(false);
            fields.values().forEach(field -> field.setEnabled(false));
            dialog.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
            UiTask.run(dialog, "создание документа (" + type.name() + ")", () -> service.create(type, input), stored -> {
                LOG.log(Level.INFO, "Документ создан. Тип: {0}, ID: {1}.", new Object[]{type.name(), stored.id()});
                onCreated.accept(stored);
                dialog.dispose();
            }, () -> {
                error.setText(" ");
                create.setEnabled(true);
                cancel.setEnabled(true);
                fields.values().forEach(field -> field.setEnabled(true));
                dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
            }, error::setText);
        });

        show(dialog, body, create, () -> {
            if (cancel.isEnabled()) {
                cancel.doClick(0);
            }
        }, 548, type.fields().size() > 5 ? 500 : 442);
    }

    static void view(JFrame owner, Document document) {
        var dialog = new JDialog(owner, "Просмотр документа", true);
        var body = body();
        String caption = "От %s, № %s".formatted(DocumentPresentation.date(document.header().date()),
                document.header().number());
        var title = heading(document.type().label(), caption);
        body.add(title, BorderLayout.NORTH);

        var memo = new JTextArea(DocumentPresentation.memo(document));
        memo.getAccessibleContext().setAccessibleName("Реквизиты документа");
        memo.setEditable(false);
        memo.setCaretPosition(0);
        memo.setLineWrap(true);
        memo.setWrapStyleWord(true);
        memo.setFont(Theme.font(15, Font.PLAIN));
        memo.setForeground(Theme.INK);
        memo.setBackground(Theme.BACKGROUND);
        memo.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        var scroll = new JScrollPane(memo);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.LINE));
        body.add(scroll, BorderLayout.CENTER);

        var close = Theme.action("Закрыть", Theme.BLUE, Color.WHITE, Theme.BLUE);
        close.addActionListener(event -> dialog.dispose());
        body.add(actions(close), BorderLayout.SOUTH);
        show(dialog, body, close, dialog::dispose, 540, 430);
    }

    private static JPanel body() {
        var panel = new JPanel(new BorderLayout(0, 16));
        panel.setBackground(Theme.SURFACE);
        panel.setBorder(BorderFactory.createEmptyBorder(22, 24, 20, 24));
        return panel;
    }

    private static JPanel heading(String title, String subtitle) {
        var panel = new JPanel(new GridLayout(0, 1, 0, 4));
        panel.setOpaque(false);
        panel.add(Theme.label(title, 24, Font.BOLD, Theme.INK));
        var description = Theme.label(subtitle, 13, Font.PLAIN, Theme.MUTED);
        description.setToolTipText(subtitle);
        panel.add(description);
        return panel;
    }

    private static JPanel actions(JButton... buttons) {
        var panel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        panel.setOpaque(false);
        for (JButton button : buttons) {
            panel.add(button);
        }
        return panel;
    }

    private static void show(JDialog dialog, JPanel body, JButton defaultButton, Runnable escape,
                             int width, int height) {
        dialog.setContentPane(body);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.setMinimumSize(new Dimension(415, 280));
        dialog.setSize(width, height);
        dialog.setLocationRelativeTo(dialog.getOwner());
        dialog.getRootPane().setDefaultButton(defaultButton);
        dialog.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "close");
        dialog.getRootPane().getActionMap().put("close", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                escape.run();
            }
        });
        dialog.setVisible(true);
    }
}
