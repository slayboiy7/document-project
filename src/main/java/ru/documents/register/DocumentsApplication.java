package ru.documents.register;

import ru.documents.register.document.persistence.DocumentStorageException;
import ru.documents.register.document.persistence.JdbcDocumentRepository;
import ru.documents.register.document.service.DocumentService;
import ru.documents.register.document.transfer.DocumentTextFile;
import ru.documents.register.ui.RegisterFrame;
import ru.documents.register.ui.UiTask;

import javax.swing.*;
import java.awt.*;
import java.sql.DriverManager;

public final class DocumentsApplication {
    private DocumentsApplication() {}

    public static void main(String[] args) {
        if (GraphicsEnvironment.isHeadless()) {
            System.err.println("Для запуска реестра требуется графическая среда.");
            return;
        }
        DriverManager.setLoginTimeout(5);
        String port = environment("DOCUMENTS_DB_PORT", "5437");
        String url = environment("DOCUMENTS_DB_URL", "jdbc:postgresql://127.0.0.1:" + port + "/documents");
        String user = environment("DOCUMENTS_DB_USER", "documents");
        String password = environment("DOCUMENTS_DB_PASSWORD", "documents-local");

        try {
            var service = new DocumentService(new JdbcDocumentRepository(url, user, password), new DocumentTextFile());
            var entries = service.list();
            SwingUtilities.invokeLater(() -> new RegisterFrame(service, entries).setVisible(true));
        } catch (DocumentStorageException ex) {
            SwingUtilities.invokeLater(() -> UiTask.showError(null, ex));
        }
    }

    private static String environment(String key, String defaultValue) {
        String value = System.getenv(key);
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
