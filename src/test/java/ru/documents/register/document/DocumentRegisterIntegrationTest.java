package ru.documents.register.document;

import org.hibernate.SessionFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import ru.documents.register.document.persistence.HibernateConfiguration;
import ru.documents.register.document.persistence.HibernateDocumentRepository;
import ru.documents.register.document.StoredDocument;
import ru.documents.register.document.service.DocumentService;
import ru.documents.register.document.transfer.DocumentTextFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static ru.documents.register.document.DocumentField.AMOUNT;
import static ru.documents.register.document.DocumentField.NUMBER;
import static ru.documents.register.document.DocumentField.USER;
import static ru.documents.register.document.DocumentType.*;

class DocumentRegisterIntegrationTest {
    private static final String DB_URL = System.getenv().getOrDefault("DOCUMENTS_DB_URL",
            "jdbc:postgresql://127.0.0.1:" + System.getenv().getOrDefault("DOCUMENTS_DB_PORT", "5437") + "/documents");
    private static final String DB_USER = System.getenv().getOrDefault("DOCUMENTS_DB_USER", "documents");
    private static final String DB_PASSWORD = System.getenv().getOrDefault("DOCUMENTS_DB_PASSWORD", "documents-local");

    @TempDir
    Path workspace;

    private String schema;
    private final List<SessionFactory> sessionFactories = new ArrayList<>();

    @BeforeEach
    void createIsolatedSchema() throws SQLException {
        String testSchema = "documents_test_" + UUID.randomUUID().toString().replace("-", "");
        try (var connection = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
             var statement = connection.createStatement()) {
            statement.execute("CREATE SCHEMA " + testSchema);
            schema = testSchema;
        }
    }

    @AfterEach
    void dropIsolatedSchema() throws SQLException {
        sessionFactories.forEach(SessionFactory::close);
        if (schema == null) {
            return;
        }
        try (var connection = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
             var statement = connection.createStatement()) {
            statement.execute("DROP SCHEMA " + schema + " CASCADE");
        }
    }

    @ParameterizedTest
    @EnumSource(DocumentType.class)
    void exportsTheCurrentDocumentAndAppendsAnIndependentCopy(DocumentType type) throws IOException {
        var service = openRegister();
        var currentValues = DocumentSamples.values(type);
        currentValues.put(AMOUNT, "." + "1".repeat(126));
        currentValues.put(USER, "Самоделкин = оператор");
        var current = service.create(type, currentValues);
        var laterValues = DocumentSamples.values(PAYMENT);
        laterValues.put(NUMBER, "В99");
        var later = service.create(PAYMENT, laterValues);
        Path file = workspace.resolve("документ.txt");

        service.exportFile(current.id(), file);
        assertTrue(Files.readString(file, StandardCharsets.UTF_8).contains("Самоделкин"));

        var imported = service.importFile(file);
        assertTrue(imported.id() > later.id());
        assertEquals(List.of(current.id(), later.id(), imported.id()), ids(service));
        assertDocumentProperties(current.document(), imported.document());
        assertDocumentProperties(current.document(), openRegister().list().getLast().document());
    }

    @Test
    void removesOnlyCheckedRecordsAndKeepsTheRestAcrossReopening() {
        var service = openRegister();
        var invoice = service.create(INVOICE, DocumentSamples.values(INVOICE));
        var payment = service.create(PAYMENT, DocumentSamples.values(PAYMENT));
        var request = service.create(PAYMENT_REQUEST, DocumentSamples.values(PAYMENT_REQUEST));

        var reopened = openRegister();
        assertEquals(List.of(invoice.id(), payment.id(), request.id()), ids(reopened));
        reopened.delete(Set.of(invoice.id(), request.id()));

        var remaining = openRegister().list();
        assertEquals(List.of(payment.id()), remaining.stream().map(StoredDocument::id).toList());
        assertDocumentProperties(payment.document(), remaining.getFirst().document());
    }

    @Test
    void rejectsTruncatedAndInvalidUtf8FilesWithoutChangingTheRegister() throws IOException {
        var service = openRegister();
        var payment = service.create(PAYMENT, DocumentSamples.values(PAYMENT));
        Path exported = workspace.resolve("платёжка.txt");
        service.exportFile(payment.id(), exported);
        String contents = Files.readString(exported, StandardCharsets.UTF_8);
        Path truncated = workspace.resolve("неполный.txt");
        Files.writeString(truncated, contents.substring(0, contents.length() / 2), StandardCharsets.UTF_8);
        Path invalidEncoding = workspace.resolve("повреждённый.txt");
        Files.write(invalidEncoding, new byte[] {(byte) 0xc3, (byte) 0x28});

        assertThrows(IOException.class, () -> service.importFile(truncated));
        assertThrows(IOException.class, () -> service.importFile(invalidEncoding));
        assertEquals(List.of(payment.id()), ids(openRegister()));
    }

    @Test
    void createsTableWithDocumentConstraintsOnAnEmptySchema() throws SQLException {
        var service = openRegister();
        assertTrue(service.list().isEmpty());

        try (var connection = scopedConnection(); var statement = connection.createStatement()) {
            var failure = assertThrows(SQLException.class, () -> statement.executeUpdate("""
                    INSERT INTO documents (kind, number_text, document_date, author_name, amount)
                    VALUES ('PAYMENT', 'bad', DATE '2026-12-17', 'Оператор', 1)
                    """));
            assertEquals("23514", failure.getSQLState());
            assertTrue(failure.getMessage().contains("documents_fields_match_kind"));
        }

        assertTrue(service.list().isEmpty());
    }

    @Test
    void opensLegacyTableWithoutRewritingItsDataOrIdentity() throws IOException, SQLException {
        long legacyId;
        String legacyAmount = "123456789012345678901234567890.000000000000000000123";
        try (var ddl = getClass().getResourceAsStream("/legacy-documents.sql");
             var connection = scopedConnection();
             var statement = connection.createStatement()) {
            assertNotNull(ddl);
            statement.execute(new String(ddl.readAllBytes(), StandardCharsets.UTF_8));
            statement.execute("ALTER TABLE documents ALTER COLUMN id RESTART WITH 42");
            try (var insert = connection.prepareStatement("""
                    INSERT INTO documents (kind, number_text, document_date, author_name, amount, employee)
                    VALUES ('PAYMENT', 'старый-42', DATE '2026-12-17', 'Оператор', ?, 'Сотрудник')
                    RETURNING id
                    """)) {
                insert.setBigDecimal(1, new BigDecimal(legacyAmount));
                try (var result = insert.executeQuery()) {
                    assertTrue(result.next());
                    legacyId = result.getLong("id");
                }
            }
        }

        var service = openRegister();
        var legacy = service.list().getFirst();
        assertEquals(42L, legacyId);
        assertEquals(legacyId, legacy.id());
        assertEquals("старый-42", legacy.document().header().number());
        assertEquals(new BigDecimal(legacyAmount), legacy.document().header().amount());

        var added = service.create(INVOICE, DocumentSamples.values(INVOICE));
        assertEquals(43L, added.id());
        assertEquals(List.of(legacyId, added.id()), ids(service));

        try (var connection = scopedConnection(); var statement = connection.createStatement();
             var row = statement.executeQuery("""
                     SELECT identity_generation FROM information_schema.columns
                     WHERE table_schema = current_schema() AND table_name = 'documents' AND column_name = 'id'
                     """)) {
            assertTrue(row.next());
            assertEquals("ALWAYS", row.getString(1));
        }
    }

    private DocumentService openRegister() {
        var sessions = HibernateConfiguration.createSessionFactory(scopedUrl(), DB_USER, DB_PASSWORD);
        sessionFactories.add(sessions);
        return new DocumentService(new HibernateDocumentRepository(sessions), new DocumentTextFile());
    }

    private Connection scopedConnection() throws SQLException {
        return DriverManager.getConnection(scopedUrl(), DB_USER, DB_PASSWORD);
    }

    private String scopedUrl() {
        String separator = DB_URL.contains("?") ? "&" : "?";
        return DB_URL + separator + "currentSchema=" + schema;
    }

    private static List<Long> ids(DocumentService service) {
        return service.list().stream().map(StoredDocument::id).toList();
    }

    private static void assertDocumentProperties(Document expected, Document actual) {
        assertEquals(expected.type(), actual.type());
        for (DocumentField field : DocumentSamples.fields(expected.type())) {
            if (expected.value(field) instanceof BigDecimal expectedNumber) {
                BigDecimal actualNumber = assertInstanceOf(BigDecimal.class, actual.value(field));
                assertEquals(0, expectedNumber.compareTo(actualNumber), field.name());
            } else {
                assertEquals(expected.value(field), actual.value(field), field.name());
            }
        }
    }
}
