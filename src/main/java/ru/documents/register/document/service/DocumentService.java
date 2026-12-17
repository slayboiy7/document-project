package ru.documents.register.document.service;

import ru.documents.register.document.DocumentField;
import ru.documents.register.document.DocumentInput;
import ru.documents.register.document.DocumentType;
import ru.documents.register.document.persistence.DocumentRepository;
import ru.documents.register.document.persistence.StoredDocument;
import ru.documents.register.document.transfer.DocumentTextFile;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;

public final class DocumentService {
    private final DocumentRepository documents;
    private final DocumentTextFile textFiles;

    public DocumentService(DocumentRepository documents, DocumentTextFile textFiles) {
        this.documents = documents;
        this.textFiles = textFiles;
    }

    public List<StoredDocument> list() {
        return documents.findAll();
    }

    public StoredDocument create(DocumentType type, Map<DocumentField, String> fields) {
        return documents.insert(DocumentInput.parse(type, fields));
    }

    public StoredDocument importFile(Path file) throws IOException {
        return documents.insert(textFiles.read(file));
    }

    public void exportFile(long id, Path file) throws IOException {
        var document = documents.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Документ уже удалён. Обновите список."));
        textFiles.write(file, document.document());
    }

    public int delete(Set<Long> ids) {
        return documents.deleteByIds(Set.copyOf(ids));
    }
}
