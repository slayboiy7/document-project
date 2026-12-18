package ru.documents.register;

import org.hibernate.SessionFactory;
import ru.documents.register.document.StoredDocument;
import ru.documents.register.document.persistence.HibernateConfiguration;
import ru.documents.register.document.persistence.HibernateDocumentRepository;
import ru.documents.register.document.service.DocumentService;
import ru.documents.register.document.transfer.DocumentTextFile;
import ru.documents.register.exception.GlobalExceptionHandler;
import ru.documents.register.ui.RegisterFrame;

import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.sql.DriverManager;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class DocumentsApplication {
    private static final Logger LOG = Logger.getLogger(DocumentsApplication.class.getName());

    private DocumentsApplication() {}

    public static void main(String[] args) throws IOException, InterruptedException, InvocationTargetException {
        if (GraphicsEnvironment.isHeadless()) {
            System.err.println("Для запуска реестра требуется графическая среда.");
            return;
        }
        GlobalExceptionHandler.install();
        LOG.info("Запуск реестра документов.");

        var settings = DatabaseSettings.load();
        DriverManager.setLoginTimeout(settings.loginTimeoutSeconds());
        var sessions = HibernateConfiguration.createSessionFactory(settings.url(), settings.user(), settings.password());
        openRegister(sessions);
    }

    private static void openRegister(SessionFactory sessions) throws InterruptedException, InvocationTargetException {
        boolean opened = false;
        try {
            var repository = new HibernateDocumentRepository(sessions);
            var documentFile = new DocumentTextFile();
            var service = new DocumentService(repository, documentFile);
            var entries = service.list();
            SwingUtilities.invokeAndWait(() -> showRegisterWindow(sessions, service, entries));
            opened = true;
        } finally {
            if (!opened) {
                sessions.close();
            }
        }
    }

    private static void showRegisterWindow(SessionFactory sessions, DocumentService service, List<StoredDocument> entries) {
        var window = new RegisterFrame(service, entries);
        window.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent event) {
                sessions.close();
                LOG.info("Реестр документов закрыт.");
            }
        });
        window.setVisible(true);
        LOG.log(Level.INFO, "Реестр открыт. Записей: {0}.", entries.size());
    }
}
