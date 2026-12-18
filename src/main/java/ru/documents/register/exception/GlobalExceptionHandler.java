package ru.documents.register.exception;

import ru.documents.register.document.persistence.DocumentStorageException;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.KeyboardFocusManager;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.NoSuchElementException;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class GlobalExceptionHandler {
    private static final Logger LOG = Logger.getLogger(GlobalExceptionHandler.class.getName());

    private GlobalExceptionHandler() {}

    public static void install() {
        Thread.setDefaultUncaughtExceptionHandler((thread, failure) -> handle(null, "работа приложения", failure, null));
    }

    public static void handle(Component owner, String action, Throwable failure, Consumer<String> validationMessage) {
        Throwable cause = unwrap(failure);
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> handle(owner, action, cause, validationMessage));
            return;
        }

        String message = messageFor(action, cause);
        if (cause instanceof IllegalArgumentException && validationMessage != null) {
            validationMessage.accept(message);
            return;
        }

        Component parent = owner == null
                ? KeyboardFocusManager.getCurrentKeyboardFocusManager().getActiveWindow()
                : owner;
        JOptionPane.showMessageDialog(parent, message, "Реестр документов", JOptionPane.ERROR_MESSAGE);
    }

    private static Throwable unwrap(Throwable failure) {
        while ((failure instanceof ExecutionException || failure instanceof InvocationTargetException)
                && failure.getCause() != null) {
            failure = failure.getCause();
        }
        return failure;
    }

    private static String messageFor(String action, Throwable failure) {
        String context = "Ошибка операции «" + action + "»";
        return switch (failure) {
            case DocumentStorageException ex -> {
                LOG.log(Level.WARNING, context, ex);
                yield ex.getMessage();
            }
            case IllegalArgumentException ex -> {
                LOG.log(Level.WARNING, "{0}. Неверные данные.", context);
                yield ex.getMessage();
            }
            case NoSuchElementException ex -> {
                LOG.log(Level.WARNING, "{0}. Документ не найден.", context);
                yield ex.getMessage();
            }
            case IOException ex -> {
                LOG.log(Level.WARNING, "{0}. Ошибка чтения или записи файла.", context);
                yield "Ошибка файла. " + ex.getMessage();
            }
            default -> {
                LOG.log(Level.SEVERE, context, failure);
                yield "Не удалось выполнить операцию.";
            }
        };
    }
}
