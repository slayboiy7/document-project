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
        Thread.setDefaultUncaughtExceptionHandler((thread, failure) -> handle(null, failure));
    }

    public static void handle(Component owner, Throwable failure) {
        handle(owner, failure, null);
    }

    public static void handle(Component owner, Throwable failure, Consumer<String> validationMessage) {
        Throwable cause = unwrap(failure);
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> handle(owner, cause, validationMessage));
            return;
        }

        String message = messageFor(cause);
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

    private static String messageFor(Throwable failure) {
        return switch (failure) {
            case DocumentStorageException ex -> {
                LOG.log(Level.WARNING, ex.getMessage(), ex);
                yield ex.getMessage();
            }
            case IllegalArgumentException ex -> ex.getMessage();
            case NoSuchElementException ex -> ex.getMessage();
            case IOException ex -> "Ошибка файла. " + ex.getMessage();
            default -> {
                LOG.log(Level.SEVERE, "Ошибка приложения", failure);
                yield "Не удалось выполнить операцию.";
            }
        };
    }
}
