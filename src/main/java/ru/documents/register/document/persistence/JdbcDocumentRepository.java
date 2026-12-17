package ru.documents.register.document.persistence;

import ru.documents.register.document.Document;
import ru.documents.register.document.DocumentField;
import ru.documents.register.document.DocumentType;
import ru.documents.register.document.DocumentInput;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class JdbcDocumentRepository implements DocumentRepository {
    private static final List<DocumentField> FIELDS = List.of(
            DocumentField.NUMBER, DocumentField.DATE, DocumentField.USER, DocumentField.AMOUNT,
            DocumentField.CURRENCY, DocumentField.EXCHANGE_RATE, DocumentField.PRODUCT, DocumentField.QUANTITY,
            DocumentField.EMPLOYEE, DocumentField.COUNTERPARTY, DocumentField.COMMISSION);

    private static final String CREATE_TABLE = """
            CREATE TABLE IF NOT EXISTS documents (
                id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                kind TEXT NOT NULL,
                number_text TEXT NOT NULL,
                document_date DATE NOT NULL,
                author_name TEXT NOT NULL,
                amount NUMERIC NOT NULL,
                currency TEXT,
                exchange_rate NUMERIC,
                product TEXT,
                quantity NUMERIC,
                employee TEXT,
                counterparty TEXT,
                commission NUMERIC,
                CONSTRAINT documents_fields_match_kind CHECK (
                    (kind = 'INVOICE' AND currency IS NOT NULL AND exchange_rate IS NOT NULL
                        AND product IS NOT NULL AND quantity IS NOT NULL
                        AND employee IS NULL AND counterparty IS NULL AND commission IS NULL)
                    OR
                    (kind = 'PAYMENT' AND employee IS NOT NULL AND currency IS NULL AND exchange_rate IS NULL
                        AND product IS NULL AND quantity IS NULL AND counterparty IS NULL AND commission IS NULL)
                    OR
                    (kind = 'PAYMENT_REQUEST' AND currency IS NOT NULL AND exchange_rate IS NOT NULL
                        AND counterparty IS NOT NULL AND commission IS NOT NULL AND employee IS NULL
                        AND product IS NULL AND quantity IS NULL)
                )
            )
            """;

    private static final String INSERT = """
            INSERT INTO documents (kind, number_text, document_date, author_name, amount, currency, exchange_rate,
                                   product, quantity, employee, counterparty, commission)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
            """;

    private final String jdbcUrl;
    private final String user;
    private final String password;

    public JdbcDocumentRepository(String jdbcUrl, String user, String password) {
        this.jdbcUrl = jdbcUrl;
        this.user = user;
        this.password = password;
        try (var connection = connect(); var statement = connection.createStatement()) {
            statement.execute(CREATE_TABLE);
        } catch (SQLException ex) {
            throw new DocumentStorageException("Не удалось открыть реестр. Проверьте подключение к PostgreSQL.", ex);
        }
    }

    @Override
    public StoredDocument insert(Document document) {
        try (var connection = connect(); var statement = connection.prepareStatement(INSERT)) {
            statement.setString(1, document.type().name());
            for (int index = 0; index < FIELDS.size(); index++) {
                statement.setObject(index + 2, document.value(FIELDS.get(index)));
            }
            try (var rows = statement.executeQuery()) {
                rows.next();
                return new StoredDocument(rows.getLong("id"), document);
            }
        } catch (SQLException ex) {
            throw new DocumentStorageException("Не удалось добавить документ в реестр.", ex);
        }
    }

    @Override
    public List<StoredDocument> findAll() {
        try (var connection = connect();
             var statement = connection.prepareStatement("SELECT * FROM documents ORDER BY id");
             var rows = statement.executeQuery()) {
            var documents = new ArrayList<StoredDocument>();
            while (rows.next()) {
                documents.add(readDocument(rows));
            }
            return List.copyOf(documents);
        } catch (SQLException ex) {
            throw new DocumentStorageException("Не удалось прочитать реестр.", ex);
        }
    }

    @Override
    public Optional<StoredDocument> findById(long id) {
        try (var connection = connect(); var statement = connection.prepareStatement("SELECT * FROM documents WHERE id = ?")) {
            statement.setLong(1, id);
            try (var rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(readDocument(rows)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DocumentStorageException("Не удалось открыть документ из реестра.", ex);
        }
    }

    @Override
    public int deleteByIds(Set<Long> ids) {
        if (ids.isEmpty()) {
            return 0;
        }
        String placeholders = String.join(", ", Collections.nCopies(ids.size(), "?"));
        String sql = "DELETE FROM documents WHERE id IN (" + placeholders + ")";
        try (var connection = connect(); var statement = connection.prepareStatement(sql)) {
            int parameter = 1;
            for (long id : ids) {
                statement.setLong(parameter++, id);
            }
            return statement.executeUpdate();
        } catch (SQLException ex) {
            throw new DocumentStorageException("Не удалось удалить отмеченные документы.", ex);
        }
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(jdbcUrl, user, password);
    }

    private StoredDocument readDocument(ResultSet rows) throws SQLException {
        try {
            var type = DocumentType.valueOf(rows.getString("kind"));
            var values = new EnumMap<DocumentField, String>(DocumentField.class);
            for (DocumentField field : type.fields()) {
                values.put(field, rows.getString(column(field)));
            }
            return new StoredDocument(rows.getLong("id"), DocumentInput.parse(type, values));
        } catch (IllegalArgumentException ex) {
            throw new SQLException("Некорректные реквизиты в PostgreSQL.", ex);
        }
    }

    private String column(DocumentField field) {
        return switch (field) {
            case NUMBER -> "number_text";
            case DATE -> "document_date";
            case USER -> "author_name";
            case AMOUNT -> "amount";
            case CURRENCY -> "currency";
            case EXCHANGE_RATE -> "exchange_rate";
            case PRODUCT -> "product";
            case QUANTITY -> "quantity";
            case EMPLOYEE -> "employee";
            case COUNTERPARTY -> "counterparty";
            case COMMISSION -> "commission";
        };
    }
}
