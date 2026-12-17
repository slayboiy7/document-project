package ru.documents.register.document.persistence;

import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import ru.documents.register.document.Document;
import ru.documents.register.document.DocumentField;
import ru.documents.register.document.DocumentInput;
import ru.documents.register.document.DocumentType;
import ru.documents.register.document.StoredDocument;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.EnumMap;

import static ru.documents.register.document.DocumentField.*;

@Entity
@Table(name = "documents", check = @CheckConstraint(
        name = "documents_fields_match_kind",
        constraint = """
                (kind = 'INVOICE' AND currency IS NOT NULL AND exchange_rate IS NOT NULL
                    AND product IS NOT NULL AND quantity IS NOT NULL
                    AND employee IS NULL AND counterparty IS NULL AND commission IS NULL)
                OR
                (kind = 'PAYMENT' AND employee IS NOT NULL AND currency IS NULL AND exchange_rate IS NULL
                    AND product IS NULL AND quantity IS NULL AND counterparty IS NULL AND commission IS NULL)
                OR
                (kind = 'PAYMENT_REQUEST' AND currency IS NOT NULL AND exchange_rate IS NOT NULL
                    AND counterparty IS NOT NULL AND commission IS NOT NULL AND employee IS NULL
                    AND product IS NULL AND quantity IS NULL)
                """
))
class DocumentEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, columnDefinition = "text")
    private String kind;

    @Column(name = "number_text", nullable = false, columnDefinition = "text")
    private String number;

    @Column(name = "document_date", nullable = false)
    private LocalDate date;

    @Column(name = "author_name", nullable = false, columnDefinition = "text")
    private String author;

    @Column(nullable = false, columnDefinition = "numeric")
    private BigDecimal amount;

    @Column(columnDefinition = "text")
    private String currency;

    @Column(name = "exchange_rate", columnDefinition = "numeric")
    private BigDecimal exchangeRate;

    @Column(columnDefinition = "text")
    private String product;

    @Column(columnDefinition = "numeric")
    private BigDecimal quantity;

    @Column(columnDefinition = "text")
    private String employee;

    @Column(columnDefinition = "text")
    private String counterparty;

    @Column(columnDefinition = "numeric")
    private BigDecimal commission;

    protected DocumentEntity() {}

    DocumentEntity(Document document) {
        kind = document.type().name();
        number = document.header().number();
        date = document.header().date();
        author = document.header().user();
        amount = document.header().amount();
        currency = (String) document.value(CURRENCY);
        exchangeRate = (BigDecimal) document.value(EXCHANGE_RATE);
        product = (String) document.value(PRODUCT);
        quantity = (BigDecimal) document.value(QUANTITY);
        employee = (String) document.value(EMPLOYEE);
        counterparty = (String) document.value(COUNTERPARTY);
        commission = (BigDecimal) document.value(COMMISSION);
    }

    long id() {
        return id;
    }

    StoredDocument toStoredDocument() {
        DocumentType type = DocumentType.valueOf(kind);
        var values = new EnumMap<DocumentField, String>(DocumentField.class);
        for (DocumentField field : type.fields()) {
            values.put(field, switch (field) {
                case NUMBER -> number;
                case DATE -> date.toString();
                case USER -> author;
                case AMOUNT -> amount.toPlainString();
                case CURRENCY -> currency;
                case EXCHANGE_RATE -> exchangeRate.toPlainString();
                case PRODUCT -> product;
                case QUANTITY -> quantity.toPlainString();
                case EMPLOYEE -> employee;
                case COUNTERPARTY -> counterparty;
                case COMMISSION -> commission.toPlainString();
            });
        }
        return new StoredDocument(id, DocumentInput.parse(type, values));
    }
}
