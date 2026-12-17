package ru.documents.register.ui;

import ru.documents.register.document.Document;
import ru.documents.register.document.DocumentField;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.stream.Collectors;

final class DocumentPresentation {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.uuuu");

    private DocumentPresentation() {}

    static String name(Document document) {
        return "%s от %s номер %s".formatted(document.type().label(), date(document.header().date()),
                document.header().number());
    }

    static String memo(Document document) {
        return document.type().fields().stream()
                .map(field -> field.label() + ": " + value(document, field))
                .collect(Collectors.joining("\n"));
    }

    static String date(LocalDate date) {
        return date.format(DATE_FORMAT);
    }

    static String value(Document document, DocumentField field) {
        return switch (document.value(field)) {
            case LocalDate date -> date(date);
            case BigDecimal decimal -> decimal.toPlainString();
            case Object text -> text.toString();
            case null -> "";
        };
    }
}
