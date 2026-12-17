package ru.documents.register.document.service;

import ru.documents.register.document.Document;
import ru.documents.register.document.StoredDocument;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface DocumentRepository {
    StoredDocument insert(Document document);

    List<StoredDocument> findAll();

    Optional<StoredDocument> findById(long id);

    int deleteByIds(Set<Long> ids);
}
