package ru.documents.register;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

record DatabaseSettings(String url, String user, String password, int loginTimeoutSeconds) {
    static DatabaseSettings load() throws IOException {
        var properties = new Properties();
        try (var defaults = DatabaseSettings.class.getResourceAsStream("/application.properties")) {
            if (defaults == null) {
                throw new IOException("В приложении отсутствует application.properties.");
            }
            properties.load(defaults);
        }

        Path localFile = Path.of("application.properties");
        if (Files.exists(localFile)) {
            try (var local = Files.newBufferedReader(localFile)) {
                properties.load(local);
            }
        }

        String port = environment("DOCUMENTS_DB_PORT", properties.getProperty("db.port"));
        String defaultUrl = "jdbc:postgresql://%s:%s/%s".formatted(
                properties.getProperty("db.host"), port, properties.getProperty("db.name"));
        String url = environment("DOCUMENTS_DB_URL", properties.getProperty("db.url", defaultUrl));
        String user = environment("DOCUMENTS_DB_USER", properties.getProperty("db.user"));
        String password = environment("DOCUMENTS_DB_PASSWORD", properties.getProperty("db.password"));

        try {
            int timeout = Integer.parseInt(properties.getProperty("db.login-timeout-seconds"));
            if (timeout < 0) {
                throw new NumberFormatException();
            }
            return new DatabaseSettings(url, user, password, timeout);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("В application.properties укажите целое число от 0 для db.login-timeout-seconds.");
        }
    }

    private static String environment(String key, String fallback) {
        String value = System.getenv(key);
        return value == null || value.isBlank() ? fallback : value;
    }
}
