package ru.documents.register.ui;

import ru.documents.register.document.persistence.DocumentStorageException;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.util.NoSuchElementException;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class UiTask {
    private static final Logger LOG = Logger.getLogger(UiTask.class.getName());

    private UiTask() {}

    static <T> void run(Component owner, Callable<T> operation, Consumer<T> success, Runnable finished) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return operation.call();
            }

            @Override
            protected void done() {
                try {
                    success.accept(get());
                } catch (ExecutionException ex) {
                    showError(owner, ex.getCause());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } finally {
                    finished.run();
                }
            }
        }.execute();
    }

    public static void showError(Component owner, Throwable failure) {
        String message = switch (failure) {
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
        JOptionPane.showMessageDialog(owner, message, "Реестр документов", JOptionPane.ERROR_MESSAGE);
    }
}
