package ru.documents.register.document;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static ru.documents.register.document.DocumentField.*;

final class DocumentSamples {
    private DocumentSamples() {
    }

    static List<DocumentField> fields(DocumentType type) {
        return switch (type) {
            case INVOICE -> List.of(NUMBER, DATE, USER, AMOUNT, CURRENCY, EXCHANGE_RATE, PRODUCT, QUANTITY);
            case PAYMENT -> List.of(NUMBER, DATE, USER, AMOUNT, EMPLOYEE);
            case PAYMENT_REQUEST -> List.of(NUMBER, DATE, USER, COUNTERPARTY, AMOUNT, CURRENCY, EXCHANGE_RATE, COMMISSION);
        };
    }

    static Map<DocumentField, String> values(DocumentType type) {
        var values = new EnumMap<DocumentField, String>(DocumentField.class);
        values.put(NUMBER, "К45");
        values.put(DATE, "13.07.2008");
        values.put(USER, "Самоделкин");
        values.put(AMOUNT, "-10364,8900123456789");
        switch (type) {
            case INVOICE -> {
                values.put(CURRENCY, "RUB");
                values.put(EXCHANGE_RATE, "1.0000123");
                values.put(PRODUCT, "Кабель = марка А\\Б");
                values.put(QUANTITY, "2,5");
            }
            case PAYMENT -> values.put(EMPLOYEE, "Умельцев");
            case PAYMENT_REQUEST -> {
                values.put(COUNTERPARTY, "ООО Вектор");
                values.put(CURRENCY, "EUR");
                values.put(EXCHANGE_RATE, "93,1234567");
                values.put(COMMISSION, "0");
            }
        }
        return values;
    }
}
