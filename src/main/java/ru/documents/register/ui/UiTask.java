package ru.documents.register.ui;

import ru.documents.register.exception.GlobalExceptionHandler;

import javax.swing.SwingWorker;
import java.awt.Component;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

final class UiTask {
    private UiTask() {}

    static <T> void run(Component owner, String action, Callable<T> operation, Consumer<T> success, Runnable finished) {
        run(owner, action, operation, success, finished, null);
    }

    static <T> void run(Component owner, String action, Callable<T> operation, Consumer<T> success, Runnable finished,
                        Consumer<String> validationMessage) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return operation.call();
            }

            @Override
            protected void done() {
                Throwable failure = null;
                try {
                    success.accept(get());
                } catch (ExecutionException | RuntimeException ex) {
                    failure = ex;
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } finally {
                    finished.run();
                }

                if (failure != null) {
                    GlobalExceptionHandler.handle(owner, action, failure, validationMessage);
                }
            }
        }.execute();
    }
}
