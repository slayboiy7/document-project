package ru.documents.register.document.service;

import ru.documents.register.document.Document;

import java.io.IOException;
import java.nio.file.Path;

public interface DocumentFile {
    Document read(Path file) throws IOException;

    void write(Path file, Document document) throws IOException;
}
