package ru.documents.register.document.persistence;

import jakarta.persistence.PersistenceException;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import ru.documents.register.document.Document;
import ru.documents.register.document.StoredDocument;
import ru.documents.register.document.service.DocumentRepository;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

public final class HibernateDocumentRepository implements DocumentRepository {
    private final SessionFactory sessions;

    public HibernateDocumentRepository(SessionFactory sessions) {
        this.sessions = sessions;
    }

    @Override
    public StoredDocument insert(Document document) {
        return run("Не удалось добавить документ в реестр.", session -> {
            var entity = new DocumentEntity(document);
            session.persist(entity);
            return new StoredDocument(entity.id(), document);
        });
    }

    @Override
    public List<StoredDocument> findAll() {
        return run("Не удалось прочитать реестр.", session -> session
                .createSelectionQuery("from DocumentEntity order by id", DocumentEntity.class)
                .getResultList().stream().map(DocumentEntity::toStoredDocument).toList());
    }

    @Override
    public Optional<StoredDocument> findById(long id) {
        return run("Не удалось открыть документ из реестра.", session ->
                Optional.ofNullable(session.find(DocumentEntity.class, id)).map(DocumentEntity::toStoredDocument));
    }

    @Override
    public int deleteByIds(Set<Long> ids) {
        if (ids.isEmpty()) {
            return 0;
        }
        return run("Не удалось удалить отмеченные документы.", session -> session
                .createMutationQuery("delete from DocumentEntity where id in :ids")
                .setParameterList("ids", ids)
                .executeUpdate());
    }

    private <T> T run(String errorMessage, Function<Session, T> operation) {
        try {
            return sessions.fromTransaction(operation);
        } catch (PersistenceException | IllegalArgumentException ex) {
            throw new DocumentStorageException(errorMessage, ex);
        }
    }
}
