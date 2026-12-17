package ru.documents.register;

import org.hibernate.SessionFactory;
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

public final class DocumentsApplication {
    private DocumentsApplication() {}

    public static void main(String[] args) throws IOException, InterruptedException, InvocationTargetException {
        if (GraphicsEnvironment.isHeadless()) {
            System.err.println("Для запуска реестра требуется графическая среда.");
            return;
        }
        GlobalExceptionHandler.install();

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
            SwingUtilities.invokeAndWait(() -> {
                var window = new RegisterFrame(service, entries);
                window.addWindowListener(new WindowAdapter() {
                    @Override
                    public void windowClosed(WindowEvent event) {
                        sessions.close();
                    }
                });
                window.setVisible(true);
            });
            opened = true;
        } finally {
            if (!opened) {
                sessions.close();
            }
        }
    }
}
