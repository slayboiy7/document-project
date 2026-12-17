package ru.documents.register.document.persistence;

import ru.documents.register.document.Document;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface DocumentRepository {
    StoredDocument insert(Document document);

    List<StoredDocument> findAll();

    Optional<StoredDocument> findById(long id);

    int deleteByIds(Set<Long> ids);
}
