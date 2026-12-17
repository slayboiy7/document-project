package ru.documents.register.document.transfer;

import ru.documents.register.document.Document;
import ru.documents.register.document.DocumentField;
import ru.documents.register.document.DocumentType;
import ru.documents.register.document.DocumentInput;
import ru.documents.register.document.service.DocumentFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.EnumMap;
import java.util.Iterator;

public final class DocumentTextFile implements DocumentFile {
    private static final String HEADER = "DOCUMENT-REGISTER 1";
    private static final int MAX_BYTES = 64 * 1024;

    @Override
    public Document read(Path file) throws IOException {
        byte[] bytes;
        try (var input = Files.newInputStream(file)) {
            bytes = input.readNBytes(MAX_BYTES + 1);
        }
        if (bytes.length > MAX_BYTES) {
            throw new IOException("Файл документа превышает 64 КБ.");
        }
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException ex) {
            throw new IOException("Файл документа должен быть в кодировке UTF-8.", ex);
        }
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1);
        }
        var lines = text.lines().iterator();
        if (!lines.hasNext() || !HEADER.equals(lines.next())) {
            throw new IOException("Выберите текстовый файл, сохранённый из реестра документов (версия 1).");
        }

        try {
            var type = DocumentType.valueOf(readValue(lines, "TYPE"));
            var fields = new EnumMap<DocumentField, String>(DocumentField.class);
            for (DocumentField field : type.fields()) {
                fields.put(field, readValue(lines, field.name()));
            }
            if (lines.hasNext()) {
                throw new IOException("В файле есть лишние строки после реквизитов.");
            }
            return DocumentInput.parse(type, fields);
        } catch (IllegalArgumentException ex) {
            throw new IOException("Не удалось прочитать тип или реквизиты документа.", ex);
        }
    }

    private String readValue(Iterator<String> lines, String key) throws IOException {
        String prefix = key + "=";
        if (lines.hasNext()) {
            String line = lines.next();
            if (line.startsWith(prefix)) {
                return line.substring(prefix.length());
            }
        }
        throw new IOException("В файле отсутствует ожидаемая строка " + key + ".");
    }

    @Override
    public void write(Path file, Document document) throws IOException {
        var text = new StringBuilder(HEADER).append('\n')
                .append("TYPE=").append(document.type().name()).append('\n');
        for (DocumentField field : document.type().fields()) {
            Object value = document.value(field);
            String serialized = value instanceof BigDecimal decimal ? decimal.toPlainString() : value.toString();
            text.append(field.name()).append('=').append(serialized).append('\n');
        }

        Path destination = file.toAbsolutePath();
        Path pending = Files.createTempFile(destination.getParent(), ".documents-", ".tmp");
        try {
            Files.writeString(pending, text, StandardCharsets.UTF_8);
            try {
                Files.move(pending, destination, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(pending, destination, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(pending);
        }
    }
}
