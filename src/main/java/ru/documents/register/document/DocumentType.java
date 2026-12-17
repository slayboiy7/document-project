package ru.documents.register.document;

import java.util.List;

import static ru.documents.register.document.DocumentField.*;

public enum DocumentType {
    INVOICE("Накладная", NUMBER, DATE, USER, AMOUNT, CURRENCY, EXCHANGE_RATE, PRODUCT, QUANTITY),
    PAYMENT("Платёжка", NUMBER, DATE, USER, AMOUNT, EMPLOYEE),
    PAYMENT_REQUEST("Заявка на оплату", NUMBER, DATE, USER, COUNTERPARTY, AMOUNT, CURRENCY,
            EXCHANGE_RATE, COMMISSION);

    private final String label;
    private final List<DocumentField> fields;

    DocumentType(String label, DocumentField... fields) {
        this.label = label;
        this.fields = List.of(fields);
    }

    public String label() {
        return label;
    }

    public List<DocumentField> fields() {
        return fields;
    }
}
