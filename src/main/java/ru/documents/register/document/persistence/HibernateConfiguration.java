package ru.documents.register.document.persistence;

import jakarta.persistence.PersistenceException;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.hibernate.cfg.JdbcSettings;
import org.hibernate.cfg.SchemaToolingSettings;

public final class HibernateConfiguration {
    private HibernateConfiguration() {}

    public static SessionFactory createSessionFactory(String jdbcUrl, String user, String password) {
        try {
            return new Configuration()
                    .addAnnotatedClass(DocumentEntity.class)
                    .setProperty(JdbcSettings.JAKARTA_JDBC_URL, jdbcUrl)
                    .setProperty(JdbcSettings.JAKARTA_JDBC_USER, user)
                    .setProperty(JdbcSettings.JAKARTA_JDBC_PASSWORD, password)
                    .setProperty(JdbcSettings.POOL_SIZE, "3")
                    .setProperty(SchemaToolingSettings.HBM2DDL_AUTO, "update")
                    .setProperty(SchemaToolingSettings.HBM2DDL_HALT_ON_ERROR, "true")
                    .buildSessionFactory();
        } catch (PersistenceException ex) {
            throw new DocumentStorageException("Не удалось открыть реестр. Проверьте подключение к PostgreSQL.", ex);
        }
    }
}
