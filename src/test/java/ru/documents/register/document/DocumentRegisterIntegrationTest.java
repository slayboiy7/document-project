package ru.documents.register.document;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import ru.documents.register.document.persistence.JdbcDocumentRepository;
import ru.documents.register.document.persistence.StoredDocument;
import ru.documents.register.document.service.DocumentService;
import ru.documents.register.document.transfer.DocumentTextFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;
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

    private DocumentService openRegister() {
        String separator = DB_URL.contains("?") ? "&" : "?";
        String scopedUrl = DB_URL + separator + "currentSchema=" + schema;
        return new DocumentService(new JdbcDocumentRepository(scopedUrl, DB_USER, DB_PASSWORD), new DocumentTextFile());
    }

    private static List<Long> ids(DocumentService service) {
        return service.list().stream().map(StoredDocument::id).toList();
    }

    private static void assertDocumentProperties(Document expected, Document actual) {
        assertEquals(expected.type(), actual.type());
        assertEquals(expected.name(), actual.name());
        for (DocumentField field : DocumentSamples.fields(expected.type())) {
            if (expected.value(field) instanceof BigDecimal expectedNumber) {
                BigDecimal actualNumber = assertInstanceOf(BigDecimal.class, actual.value(field));
                assertEquals(0, expectedNumber.compareTo(actualNumber), field.name());
            } else {
                assertEquals(expected.value(field), actual.value(field), field.name());
            }
        }
        assertEquals(expected.memo(), actual.memo());
    }
}
