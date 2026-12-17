package ru.documents.register.document.persistence;

import ru.documents.register.document.Document;

public record StoredDocument(long id, Document document) {}
